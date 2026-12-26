package me.ash.reader.infrastructure.rss

import me.ash.reader.brief.reading.StoryTitle
import me.ash.reader.brief.net.LedeHttp
import me.ash.reader.brief.net.readable
import me.ash.reader.brief.net.bytesAtMost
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
import kotlinx.coroutines.CancellationException
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.RedditIcons
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.discover.VirtualFeeds
import me.ash.reader.brief.feeds.FeedHealth
import me.ash.reader.brief.feeds.FeedPictures
import me.ash.reader.brief.feeds.JsonFeed
import me.ash.reader.brief.feeds.LongFeeds
import me.ash.reader.brief.feeds.SiteIconFinder
import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.SignedLinks
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.feeds.WebPages
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.FeedMedia
import me.ash.reader.brief.media.MediaFiles
import me.ash.reader.brief.media.PodcastExtras
import me.ash.reader.brief.reading.EmailContent
import me.ash.reader.brief.readlater.BrowserSites
import okhttp3.Response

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
            VirtualFeeds.find(feedLink)?.let { source -> // Lede (19 Dec): a feed Lede builds itself
                val feed = try {
                    source.build(okHttpClient, feedLink).also { if (it.entries.isEmpty()) throw IOException("Nothing found there yet") }
                } catch (e: RedditRoutes.NotYet) {
                    RedditRoutes.withoutPosts(context, feedLink) ?: throw e // Lede (26 Dec): a subreddit that is there; its posts come with a refresh
                }
                feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = source.siteOf(feedLink) ?: feed.link); url = link }
                return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
            }
            if (WebFeed.isWeb(feedLink)) { // Lede (6 Dec): a page without RSS, read as a feed
                val feed = WebFeed.build(feedLink, WebPages.html(context, okHttpClient, feedLink)) // Lede (25 Dec): as the preview read it
                if (feed.entries.isEmpty()) throw IOException("No list of stories found on that page")
                feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = WebFeed.pageOf(feedLink)); url = link } // Brief You (Lede): the page's site
                return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
            }
            val directResponse = response(okHttpClient, feedLink)
            if (!directResponse.isSuccessful) { // Brief You
                // Lede (19 Dec): a YouTube channel whose RSS is down for the moment is read from its Videos tab.
                VirtualFeeds.fallbackFor(feedLink)?.let { fallback ->
                    runCatching { fallback.build(okHttpClient, feedLink) }.getOrNull()?.takeIf { it.entries.isNotEmpty() }?.let { feed ->
                        feed.icon = SyndImageImpl().apply { link = queryRssIconLink(feedLink, siteLink = fallback.siteOf(feedLink)); url = link }
                        return@withContext SearchFeedResult(feed = feed, feedLink = feedLink)
                    }
                }
                directResponse.close() // Lede (audit, 26 Dec, F24): a refused answer kept its connection
                throw WebPages.Answered(directResponse.code) // Lede (25 Dec): in words; a newer connection sends none, and the page said "Something went wrong"
            }
            directResponse.readable() // Lede (audit, 26 Dec, F03)
            val directHttpContentType = toHttpContentType(directResponse.header("Content-Type"))

            // Lede (owner, 24 Dec): a long feed is read and turned into stories one at a time (LongFeeds), so
            // following one while a refresh reads others cannot run the app out of memory.
            val (directBody, parsedDirectFeed) = directResponse.use { r ->
                LongFeeds.read(r.body.source(), again = { bytesOf(feedLink) }) { bytes ->
                    bytes to runCatching { parseFeed(bytes, directHttpContentType) }.getOrNull()
                }
            }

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
                    discoveredResponse.close() // Lede (audit, 26 Dec, F24)
                    throw WebPages.Answered(discoveredResponse.code)
                }
                discoveredResponse.readable() // Lede (audit, 26 Dec, F03)
                val discoveredType = toHttpContentType(discoveredResponse.header("Content-Type"))
                discoveredResponse.use { r ->
                    LongFeeds.read(r.body.source(), again = { bytesOf(resolvedFeedLink) }) { parseFeed(it, discoveredType) } // Lede (24 Dec)
                }
            }

            feed.also {
                FeedPictures.foundForAdding(resolvedFeedLink, it) // Brief You: its own picture, before the website's icon replaces it (kept on subscribe)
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
        if (JsonFeed.looksLike(body, httpContentType)) JsonFeed.build(String(body, Charsets.UTF_8)) // Lede (8 Dec): JSON Feed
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

    /** Lede (25 Dec): what "Follow any website" shows before following: the page, the way later refreshes will read it. */
    suspend fun lookAtPage(address: String): WebPages.Look = WebPages.look(context, okHttpClient, address)

    @Throws(Exception::class)
    suspend fun parseFullContent(link: String, title: String): String {
        return withContext(ioDispatcher) {
            // Lede (25 Dec): a story that is a PDF has no page to read; it gets the line that opens it.
            PageStories.documentLine(link).takeIf { it.isNotEmpty() }?.let { return@withContext it }
            // Lede (owner, 21 Dec): a story's page is asked for as the phone's browser would (feeds themselves are not).
            BrowserSites.init(context)
            val response = okHttpClient.newCall(BrowserSites.pageRequest(link)).executeAsync()
            if (response.isSuccessful) { // Brief You
                val responseBody = response.body
                if (responseBody.contentType()?.subtype == "pdf") return@withContext response.use { PageStories.documentLines(listOf("Open the document (PDF)" to PageStories.plainAddress(link) + PageStories.PAPER)) }
                response.readable() // Lede (audit, 26 Dec, F03): a story can link to an episode's sound file: 400 MB were read as a page
                val charset = responseBody.contentType()?.charset()
                val content =
                    responseBody.bytesAtMost(LedeHttp.MAX_TEXT_BYTES.toLong()).let {
                        if (charset != null) {
                            return@let String(it, charset)
                        }

                        val peekContent = String(it, Charsets.UTF_8)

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
                            String(it, charsetFromMeta)
                        }
                    }

                // Lede (25 Dec): a protection's refusal is not the story.
                if (WebPages.isRefusal(content)) throw WebPages.Refused()
                SignedLinks.keep(context, link, content)
                val articleContent = Readability.parseToElement(content, link)
                articleContent?.let {
                    val h1Element = articleContent.selectFirst("h1")
                    if (h1Element != null && h1Element.hasText() && h1Element.text() == title) {
                        h1Element.remove()
                    }
                    NoticePage.withDocuments(articleContent.toString(), content, link, title)
                } ?: throw IOException("articleContent is null")
            } else {
                response.close() // Lede (audit, 26 Dec, F24)
                throw WebPages.Answered(response.code)
            }
        }
    }

    suspend fun queryRssXml(
        feed: Feed,
        latestLink: String?,
        preDate: Date = Date(),
    ): List<Article> =
        try {
            val accountId = context.currentAccountId
            val virtual = VirtualFeeds.find(feed.url) // Lede (19 Dec): a feed Lede builds itself
            if (virtual != null) {
                virtual.build(okHttpClient, feed.url).entries.asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            } else if (WebFeed.isWeb(feed.url)) { // Lede (6 Dec): a web feed is the page itself, read again
                val entries = WebFeed.build(feed.url, WebPages.html(context, okHttpClient, feed.url), arrived = preDate).entries
                // Lede (25 Dec): a page that used to have a list and has none now is a feed that failed, not one with no news.
                if (entries.isEmpty() && WebFeed.expectsStories(feed.url)) throw IOException("No list of stories found on that page")
                entries.asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            } else {
            val response = response(okHttpClient, feed.url).readable() // Lede (audit, 26 Dec, F03)
            val contentType = response.header("Content-Type")

            val httpContentType =
                contentType?.let {
                    if (it.contains("charset=", ignoreCase = true)) it
                    else "$it; charset=UTF-8"
                } ?: "text/xml; charset=UTF-8"

            // Lede (owner, 24 Dec): a long feed (a podcast with every episode, 5 to 27 MB) is downloaded and turned into
            // stories one at a time, see LongFeeds. A feed under a megabyte goes sixteen at once, as before.
            response.use { r ->
            LongFeeds.read(r.body.source(), again = { bytesOf(feed.url) }) { bytes ->
            ByteArrayInputStream(bytes).use { inputStream ->
                (if (JsonFeed.looksLike(bytes, contentType)) JsonFeed.build(String(bytes, Charsets.UTF_8)) // Lede (8 Dec): JSON Feed
                else SyndFeedInput()
                    .apply { isPreserveWireFeed = true }
                    .build(XmlReader(inputStream, httpContentType)))
                    .also { FeedPictures.found(context, feed.url, it) } // Brief You: its own picture
                    .entries
                    .asSequence()
                    .takeWhile { latestLink == null || latestLink != it.link }
                    .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                    .toList()
            }
            } // Lede: LongFeeds.read
            } // Lede: response.use
            } // Lede: end of the web-feed branch
                .also { FeedHealth.worked(context, feed.id) } // Lede (8 Dec)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("RLog", "queryRssXml[${feed.name}]: ${e.message}")
            // Lede (19 Dec): a second way to read some feeds when their own address fails (YouTube channel RSS 404s).
            val rescued = if (e is CancellationException) null else VirtualFeeds.fallbackFor(feed.url)?.let { fallback ->
                runCatching {
                    val accountId = context.currentAccountId
                    fallback.build(okHttpClient, feed.url).entries.asSequence()
                        .takeWhile { latestLink == null || latestLink != it.link }
                        .map { buildArticleFromSyndEntry(feed, accountId, it, preDate) }
                        .toList()
                }.onFailure { Log.e("RLog", "queryRssXml[${feed.name}] fallback: ${it.message}") }.getOrNull()
            }
            if (rescued != null) {
                FeedHealth.worked(context, feed.id)
                rescued
            } else {
                if (e !is CancellationException) FeedHealth.failed(context, feed.id, feed.name) // Lede (8 Dec)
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
            title = StoryTitle.of(syndEntry.title.decodeHTML(), content ?: desc) ?: feed.name, // Lede (audit, 26 Dec, F78)
            author = syndEntry.author,
            rawDescription = content ?: desc ?: "",
            shortDescription = ((if (WebFeed.isWeb(feed.url)) NoticePage.excerpt(desc.orEmpty(), syndEntry.title.orEmpty()) else null) // Lede (25 Dec): a notice's facts, set apart
                ?: Readability.parseToText(desc ?: content, itemLink)).take(280), // Brief You
            //            fullContent = content,
            img = // Brief You
                FeedContent.listImage(
                    findThumbnail(syndEntry) ?: findThumbnail(content ?: desc),
                    itemLink, // Brief You
                ),
            link = itemLink ?: "", // Brief You
            updateAt = preDate,
        ).let { EmailContent.adjust(it) } // Brief You: newsletters read as feeds
            .also { ArticleMedia.found(listOf(FeedMedia.fromSyndEntry(it.id, syndEntry, itemLink))) }
            .also { PodcastExtras.found(context, it.id, syndEntry) } // Lede (8 Dec): chapters and transcript // Brief You: its episode, video and comments
    }

    fun findThumbnail(syndEntry: SyndEntry): String? {
        // Brief You: only a picture attachment; a podcast's MP3 (or a video) was taken as the
        // list's picture, which then failed to load.
        syndEntry.enclosures?.firstOrNull { it.url != null && MediaFiles.kindOf(it.url, it.type) == null }?.let { // Brief You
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
        if (enclosure?.isNotBlank() == true && !MediaFiles.isMedia(enclosure)) { // Brief You: pictures only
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
        val iconFinder = SiteIconFinder(okHttpClient) // Brief You: the sharpest square icon (was BestIconFinder)
        // Brief You: a site whose icon wasn't found is searched again once a week, not every sync
        val site = feedLink.extractDomain() ?: feedLink
        if (!force && !IconLookups.shouldTry(context, site)) return null
        withContext(ioDispatcher) { Communities.iconFor(feedLink) }?.let { return it } // Lede (owner, 26 Dec): a community's own icon, not its server's
        if (RedditRoutes.covers(feedLink)) RedditIcons.of(context, feedLink)?.let { return it } // and a subreddit's, for someone with a free key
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
                VirtualFeeds.find(feedLink)?.let { return@runCatching it.siteOf(feedLink) } // Lede (19 Dec)
                if (WebFeed.isWeb(feedLink)) return@runCatching WebFeed.pageOf(feedLink)
                response(okHttpClient, feedLink).use { r ->
                    if (!r.isSuccessful) return@use null
                    val type = toHttpContentType(r.header("Content-Type"))
                    LongFeeds.read(r.body.source(), again = { bytesOf(feedLink) }) { parseFeed(it, type).link } // Lede (24 Dec)
                }
            }.getOrNull()
        }

    suspend fun saveRssIcon(feedDao: FeedDao, feed: Feed, iconLink: String) {
        feedDao.update(feed.copy(icon = iconLink))
    }

    private suspend fun response(client: OkHttpClient, url: String): Response =
        client.newCall(Request.Builder().url(url).build()).executeAsync()

    /** Lede (24 Dec): [url] fetched afresh and read whole; LongFeeds uses it once when a site hung up on a long feed that was waiting its turn. */
    private suspend fun bytesOf(url: String): ByteArray = response(okHttpClient, url).use { it.body.bytesAtMost(LongFeeds.MOST) }
}
