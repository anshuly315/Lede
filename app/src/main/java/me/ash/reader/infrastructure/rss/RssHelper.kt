package me.ash.reader.infrastructure.rss

import me.ash.reader.brief.feeds.IconLookups // Brief You
import me.ash.reader.brief.reading.FeedContent // Brief You

import android.content.Context
import android.util.Log
import com.rometools.modules.mediarss.MediaEntryModule
import com.rometools.modules.mediarss.MediaModule
import com.rometools.modules.mediarss.types.UrlReference
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndImageImpl
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import java.io.ByteArrayInputStream
import dagger.hilt.android.qualifiers.ApplicationContext
import java.nio.charset.Charset
import java.util.*
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.html.Readability
import me.ash.reader.ui.ext.currentAccountId
import me.ash.reader.ui.ext.decodeHTML
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.ext.isFuture
import me.ash.reader.ui.ext.spacerDollar
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync // Brief You: its package in OkHttp 5
import okio.IOException
import org.jsoup.Jsoup

val enclosureRegex = """<enclosure\s+url="([^"]+)"\s+type=".*"\s*/>""".toRegex()
val imgRegex = """img.*?src=(["'])((?!data).*?)\1""".toRegex(RegexOption.DOT_MATCHES_ALL)

/** Some operations on RSS. */
class RssHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val okHttpClient: OkHttpClient,
) {

    data class SearchFeedResult(
        val feed: SyndFeed,
        val feedLink: String,
    )

    @Throws(Exception::class)
    suspend fun searchFeed(feedLink: String): SearchFeedResult {
        return withContext(ioDispatcher) {
            me.ash.reader.brief.discover.VirtualFeeds.find(feedLink)?.let { source -> // Lede (19 Dec): a feed Lede builds itself
                val feed = source.build(okHttpClient, feedLink)
                if (feed.entries.isEmpty()) throw IOException("Nothing found there yet")
                feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = source.siteOf(feedLink) ?: feed.link); url = link }
                return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
            }
            if (me.ash.reader.brief.feeds.WebFeed.isWeb(feedLink)) { // Lede (6 Dec): a page without RSS, read as a feed
                val page = response(okHttpClient, me.ash.reader.brief.feeds.WebFeed.pageOf(feedLink))
                if (!page.isSuccessful) throw IOException(page.message) // Brief You
                val feed = me.ash.reader.brief.feeds.WebFeed.build(feedLink, page.body.string())
                if (feed.entries.isEmpty()) throw IOException("No list of stories found on that page")
                feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = me.ash.reader.brief.feeds.WebFeed.pageOf(feedLink)); url = link } // Brief You (Lede): the page's site
                return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
            }
            val directResponse = response(okHttpClient, feedLink)
            if (!directResponse.isSuccessful) { // Brief You
                // Lede (19 Dec): a YouTube channel whose RSS is down for the moment is read from its Videos tab.
                me.ash.reader.brief.discover.VirtualFeeds.fallbackFor(feedLink)?.let { fallback ->
                    runCatching { fallback.build(okHttpClient, feedLink) }.getOrNull()?.takeIf { it.entries.isNotEmpty() }?.let { feed ->
                        feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = fallback.siteOf(feedLink)); url = link }
                        return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
                    }
                }
                throw IOException(directResponse.message)
            }
            val directBody = directResponse.body.bytes()
            val directHttpContentType = toHttpContentType(directResponse.header("Content-Type"))

            val parsedDirectFeed = runCatching { parseFeed(directBody, directHttpContentType) }.getOrNull()

            // Lede (owner, 12 Dec): no advertised feed: look for one the site has but doesn't announce
            // (a feed link in the page, or the usual addresses like /feed and /rss.xml).
            val guessed =
                if (parsedDirectFeed != null || discoverFeedLink(feedLink, directBody) != null) null
                else FeedGuess.find(okHttpClient, feedLink, directBody) { body, type -> parseFeed(body, toHttpContentType(type)) }
                    ?: throw IOException(NO_FEED)

            val resolvedFeedLink =
                if (parsedDirectFeed != null) feedLink
                else guessed?.first ?: discoverFeedLink(feedLink, directBody)
                    ?: throw IOException(NO_FEED)


            val feed = parsedDirectFeed ?: guessed?.second ?: run {
                val discoveredResponse = response(okHttpClient, resolvedFeedLink)
                if (!discoveredResponse.isSuccessful) { // Brief You
                    throw IOException(discoveredResponse.message)
                }
                parseFeed(
                    discoveredResponse.body.bytes(),
                    toHttpContentType(discoveredResponse.header("Content-Type")),
                )
            }

            feed.also {
                me.ash.reader.brief.feeds.FeedPictures.foundForAdding(resolvedFeedLink, it) // Brief You: its own picture, before the website's icon replaces it (kept on subscribe)
                it.icon = SyndImageImpl()
                it.icon.link = queryRssIconLink(resolvedFeedLink, siteLink = it.link ?: resolvedFeedLink) // Brief You (Lede): the website's icon
                it.icon.url = it.icon.link
            }

            SearchFeedResult(feed = feed, feedLink = resolvedFeedLink)
        }
    }

    companion object {
        /** Lede (12 Dec): the Add feeds page offers "Make a feed from this page" on this message. */
        const val NO_FEED = "No feed found on this site"
    }

    private fun toHttpContentType(contentType: String?): String =
        contentType?.let {
            if (it.contains("charset=", ignoreCase = true)) it else "$it; charset=UTF-8"
        } ?: "text/xml; charset=UTF-8"

    private fun parseFeed(body: ByteArray, httpContentType: String): SyndFeed =
        if (me.ash.reader.brief.feeds.JsonFeed.looksLike(body, httpContentType)) me.ash.reader.brief.feeds.JsonFeed.build(String(body, Charsets.UTF_8)) // Lede (8 Dec): JSON Feed
        else ByteArrayInputStream(body).use { inputStream ->
            SyndFeedInput().build(XmlReader(inputStream, httpContentType))
        }

    private fun discoverFeedLink(pageUrl: String, body: ByteArray): String? {
        val document = Jsoup.parse(String(body, Charsets.UTF_8), pageUrl)
        val links = document.select("head link[rel~=(?i)alternate][href]")
        val preferred =
            links.firstOrNull {
                val type = it.attr("type").lowercase(Locale.ROOT)
                type == "application/rss+xml" ||
                    type == "application/atom+xml" ||
                    type == "application/rdf+xml" ||
                    type == "application/feed+json" || type == "application/json" // Lede (8 Dec): JSON Feed
            }
        val fallback = links.firstOrNull()
        return (preferred ?: fallback)?.absUrl("href")?.takeIf { it.isNotBlank() }
    }

    @Throws(Exception::class)
    suspend fun parseFullContent(link: String, title: String): String {
        return withContext(ioDispatcher) {
            // Lede (owner, 21 Dec): a story's page is asked for as the phone's browser would (feeds themselves are not).
            me.ash.reader.brief.readlater.BrowserSites.init(context)
            val response = okHttpClient.newCall(me.ash.reader.brief.readlater.BrowserSites.pageRequest(link)).executeAsync()
            if (response.isSuccessful) { // Brief You
                val responseBody = response.body
                val charset = responseBody.contentType()?.charset()
                val content =
                    responseBody.source().use {
                        if (charset != null) {
                            return@use it.readString(charset)
                        }

                        val peekContent = it.peek().readString(Charsets.UTF_8)

                        val charsetFromMeta =
                            runCatching {
                                    val element =
                                        Jsoup.parse(peekContent, link)
                                            .selectFirst("meta[http-equiv=content-type]")
                                    return@runCatching if (element == null) Charsets.UTF_8
                                    else {
                                        element
                                            .attr("content")
                                            .substringAfter("charset=")
                                            .removeSurrounding("\"")
                                            .lowercase()
                                            .let { Charset.forName(it) }
                                    }
                                }
                                .getOrDefault(Charsets.UTF_8)

                        if (charsetFromMeta == Charsets.UTF_8) {
                            peekContent
                        } else {
                            it.readString(charsetFromMeta)
                        }
                    }

                val articleContent = Readability.parseToElement(content, link)
                articleContent?.let {
                    val h1Element = articleContent.selectFirst("h1")
                    if (h1Element != null && h1Element.hasText() && h1Element.text() == title) {
                        h1Element.remove()
                    }
                    articleContent.toString()
                } ?: throw IOException("articleContent is null")
            } else throw IOException(response.message)
        }
    }

    suspend fun queryRssXml(
        feed: Feed,
        latestLink: String?,
        preDate: Date = Date(),
    ): List<Article> =
        try {
            val accountId = context.currentAccountId
            val virtual = me.ash.reader.brief.discover.VirtualFeeds.find(feed.url) // Lede (19 Dec): a feed Lede builds itself
            if (virtual != null) {
                virtual.build(okHttpClient, feed.url).entries.asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            } else if (me.ash.reader.brief.feeds.WebFeed.isWeb(feed.url)) { // Lede (6 Dec): a web feed is the page itself, read again
                val page = response(okHttpClient, me.ash.reader.brief.feeds.WebFeed.pageOf(feed.url))
                me.ash.reader.brief.feeds.WebFeed.build(feed.url, page.body.string()).entries.asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            } else {
            val response = response(okHttpClient, feed.url)
            val contentType = response.header("Content-Type")

            val httpContentType =
                contentType?.let {
                    if (it.contains("charset=", ignoreCase = true)) it
                    else "$it; charset=UTF-8"
                } ?: "text/xml; charset=UTF-8"

            val bytes = response.body.bytes()
            java.io.ByteArrayInputStream(bytes).use { inputStream ->
                (if (me.ash.reader.brief.feeds.JsonFeed.looksLike(bytes, contentType)) me.ash.reader.brief.feeds.JsonFeed.build(String(bytes, Charsets.UTF_8)) // Lede (8 Dec): JSON Feed
                else SyndFeedInput()
                    .apply { isPreserveWireFeed = true }
                    .build(XmlReader(inputStream, httpContentType)))
                    .also { me.ash.reader.brief.feeds.FeedPictures.found(context, feed.url, it) } // Brief You: its own picture
                    .entries
                    .asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            }
            } // Lede: end of the web-feed branch
                .also { me.ash.reader.brief.feeds.FeedHealth.worked(context, feed.id) } // Lede (8 Dec)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("RLog", "queryRssXml[${feed.name}]: ${e.message}")
            // Lede (19 Dec): a second way to read some feeds when their own address fails (YouTube channel RSS 404s).
            val rescued = if (e is kotlinx.coroutines.CancellationException) null else me.ash.reader.brief.discover.VirtualFeeds.fallbackFor(feed.url)?.let { fallback ->
                runCatching {
                    val accountId = context.currentAccountId
                    fallback.build(okHttpClient, feed.url).entries.asSequence()
                        .takeWhile { latestLink == null || latestLink != it.link }
                        .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                        .toList()
                }.onFailure { Log.e("RLog", "queryRssXml[${feed.name}] fallback: ${it.message}") }.getOrNull()
            }
            if (rescued != null) {
                me.ash.reader.brief.feeds.FeedHealth.worked(context, feed.id)
                rescued
            } else {
                if (e !is kotlinx.coroutines.CancellationException) me.ash.reader.brief.feeds.FeedHealth.failed(context, feed.id, feed.name) // Lede (8 Dec)
                listOf()
            }
        }

    fun buildArticleFromSyndEntry(
        feed: Feed,
        accountId: Int,
        syndEntry: SyndEntry,
        preDate: Date = Date(),
    ): Article {
        val desc = syndEntry.description?.value
        val content =
            syndEntry.contents
                .takeIf { it.isNotEmpty() }
                ?.let { it.joinToString("\n") { it.value } }
        //        Log.i(
        //            "RLog",
        //            "request rss:\n" +
        //                    "name: ${feed.name}\n" +
        //                    "feedUrl: ${feed.url}\n" +
        //                    "url: ${syndEntry.link}\n" +
        //                    "title: ${syndEntry.title}\n" +
        //                    "desc: ${desc}\n" +
        //                    "content: ${content}\n"
        //        )
        // Lede (from Brief You 151a237): some feeds give the item link and files as paths with no domain;
        // they are completed with the feed's own address.
        val itemLink = FeedContent.absoluteUrl(syndEntry.link, feed.url) ?: syndEntry.link
        return Article(
            id = accountId.spacerDollar(UUID.randomUUID().toString()),
            accountId = accountId,
            feedId = feed.id,
            date =
                (syndEntry.publishedDate ?: syndEntry.updatedDate)?.takeIf { !it.isFuture(preDate) }
                    ?: preDate,
            title = syndEntry.title.decodeHTML() ?: feed.name,
            author = syndEntry.author,
            rawDescription = content ?: desc ?: "",
            shortDescription = Readability.parseToText(desc ?: content, itemLink).take(280), // Brief You
            //            fullContent = content,
            img = // Brief You
                FeedContent.listImage(
                    findThumbnail(syndEntry) ?: findThumbnail(content ?: desc),
                    itemLink, // Brief You
                ),
            link = itemLink ?: "", // Brief You
            updateAt = preDate,
        ).let { me.ash.reader.brief.reading.EmailContent.adjust(it) } // Brief You: newsletters read as feeds
            .also { me.ash.reader.brief.media.ArticleMedia.found(listOf(me.ash.reader.brief.media.FeedMedia.fromSyndEntry(it.id, syndEntry, itemLink))) }
            .also { me.ash.reader.brief.media.PodcastExtras.found(context, it.id, syndEntry) } // Lede (8 Dec): chapters and transcript // Brief You: its episode, video and comments
    }

    fun findThumbnail(syndEntry: SyndEntry): String? {
        // Brief You: only a picture attachment; a podcast's MP3 (or a video) was taken as the
        // list's picture, which then failed to load.
        syndEntry.enclosures?.firstOrNull { it.url != null && me.ash.reader.brief.media.MediaFiles.kindOf(it.url, it.type) == null }?.let { // Brief You
            return it.url // Brief You
        } // Brief You

        val mediaModule = syndEntry.getModule(MediaModule.URI) as? MediaEntryModule
        if (mediaModule != null) {
            return findThumbnail(mediaModule)
        }

        return null
    }

    private fun findThumbnail(mediaModule: MediaEntryModule): String? {
        val candidates =
            buildList {
                    add(mediaModule.metadata)
                    addAll(mediaModule.mediaGroups.map { mediaGroup -> mediaGroup.metadata })
                    addAll(mediaModule.mediaContents.map { content -> content.metadata })
                }
                .flatMap { it.thumbnail.toList() }

        val thumbnail = candidates.firstOrNull()

        if (thumbnail != null) {
            return thumbnail.url.toString()
        } else {
            val imageMedia = mediaModule.mediaContents.firstOrNull { it.medium == "image" }
            if (imageMedia != null) {
                return (imageMedia.reference as? UrlReference)?.url.toString()
            }
        }
        return null
    }

    fun findThumbnail(text: String?): String? {
        text ?: return null
        val enclosure = enclosureRegex.find(text)?.groupValues?.get(1)
        if (enclosure?.isNotBlank() == true && !me.ash.reader.brief.media.MediaFiles.isMedia(enclosure)) { // Brief You: pictures only
            return enclosure
        }
        // From https://gitlab.com/spacecowboy/Feeder
        // Using negative lookahead to skip data: urls, being inline base64
        // And capturing original quote to use as ending quote
        // Base64 encoded images can be quite large - and crash database cursors
        return imgRegex.find(text)?.groupValues?.get(2)?.takeIf { !it.startsWith("data:") }
    }

    /**
     * Lede (owner, 9 Dec): the icon is looked up on the feed's website (the feed's own <link>), not on the
     * host the feed is served from: feeds.feedburner.com, rss.example.com or feeds.example.net would
     * otherwise get that host's icon, or none. [siteLink] is that website when the caller already has it;
     * otherwise the feed is read once to find it, falling back to the feed's address.
     */
    suspend fun queryRssIconLink(feedLink: String?, force: Boolean = false, siteLink: String? = null): String? { // Brief You: force
        if (feedLink.isNullOrEmpty()) return null
        val iconFinder = me.ash.reader.brief.feeds.SiteIconFinder(okHttpClient) // Brief You: the sharpest square icon (was BestIconFinder)
        // Brief You: a site whose icon wasn't found is searched again once a week, not every sync
        val site = feedLink.extractDomain() ?: feedLink
        if (!force && !IconLookups.shouldTry(context, site)) return null
        val website = (siteLink ?: websiteOf(feedLink))?.takeIf { it.startsWith("http", ignoreCase = true) }
        val domain = website.extractDomain() ?: feedLink.extractDomain()
        return iconFinder.find(domain ?: feedLink).also { // Brief You
            Log.i("RLog", "queryRssIconByLink: get $it from $domain (feed $feedLink)")
            IconLookups.record(context, site, found = !it.isNullOrEmpty()) // Brief You
        }
    }

    /** Lede: the website a feed belongs to (its <link>), or null when the feed can't be read. */
    private suspend fun websiteOf(feedLink: String): String? =
        withContext(ioDispatcher) {
            runCatching {
                me.ash.reader.brief.discover.VirtualFeeds.find(feedLink)?.let { return@runCatching it.siteOf(feedLink) } // Lede (19 Dec)
                if (me.ash.reader.brief.feeds.WebFeed.isWeb(feedLink)) return@runCatching me.ash.reader.brief.feeds.WebFeed.pageOf(feedLink)
                response(okHttpClient, feedLink).use { r ->
                    if (!r.isSuccessful) return@use null
                    parseFeed(r.body.bytes(), toHttpContentType(r.header("Content-Type"))).link
                }
            }.getOrNull()
        }

    suspend fun saveRssIcon(feedDao: FeedDao, feed: Feed, iconLink: String) {
        feedDao.update(feed.copy(icon = iconLink))
    }

    private suspend fun response(client: OkHttpClient, url: String): okhttp3.Response =
        client.newCall(Request.Builder().url(url).build()).executeAsync()
}
