package me.ash.reader.brief.readlater

import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.SignedLinks
import me.ash.reader.brief.feeds.WebPages
import me.ash.reader.brief.app.hasInternet
import java.io.IOException
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.html.Readability
import me.ash.reader.ui.ext.getDefaultGroupId
import me.ash.reader.ui.ext.spacerDollar
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync // Brief You: its package in OkHttp 5
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URI
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.ui.component.SAVED_ARTICLES_ICON
import org.json.JSONArray
import org.json.JSONObject

/**
 * Read later: a web page shared to Brief You from another app is saved as a starred article, with
 * its full text, so it reads offline like any other article.
 *
 * Saved pages belong to a feed of their own, "Saved Articles" (with a bookmark icon), that is
 * never synced (it has no real address) and lives in the default group. Only local accounts can save: a sync service
 * (FreshRSS, Fever) would drop articles it doesn't know about at the next sync.
 */
@Singleton
class ReadLater
@Inject
constructor(
    private val accountService: AccountService,
    private val feedDao: FeedDao,
    private val articleDao: ArticleDao,
    private val groupDao: GroupDao, // Lede: the "Saved" group
    private val okHttpClient: OkHttpClient,
    @param:IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:ApplicationContext private val context: Context, // Lede: HiddenPage
) {

    /** A saved page, for the confirmation sheet. */
    data class Saved(
        val articleId: String,
        val feedId: String,
        val title: String,
        val site: String,
        val image: String?,
        val minutes: Int?,
        val alreadySaved: Boolean,
        /** False when the page couldn't be loaded now and only the link was saved. */
        val fetched: Boolean = true,
        /** Lede (21 Dec): the page's address when only the link was saved, so the sheet can open it. */
        val link: String? = null,
        /** Lede (audit, 25 Dec): only the link was saved because the phone had no internet, not because the site refused. */
        val offline: Boolean = false,
    )

    class NotLocalAccount : Exception()

    /** Whether the current account can save pages (only local accounts). */
    suspend fun canSave(): Boolean =
        withContext(ioDispatcher) { accountService.getCurrentAccount().type.id == AccountType.Local.id }

    /**
     * Saves the page at [url] (fetched now, with its full text) as a starred article. When the
     * page can't be loaded (offline, blocked, or not a web page, like a PDF), the link is saved
     * anyway, titled [sharedTitle] when the sharing app gave one, so nothing shared is lost.
     */
    suspend fun save(url: String, sharedTitle: String? = null, star: Boolean = true, forYou: Boolean = false, sharedText: String? = null): Saved =
        saveNow(url, sharedTitle, star, forYou, sharedText).also { savedListChanged() }

    /**
     * Lede (audit, 24 Dec): the home-screen widgets follow a page that was saved or deleted at once. Seen on the
     * emulator: a page shared into Lede did not reach the Read later widget until the app was opened.
     */
    private suspend fun savedListChanged() {
        runCatching { me.ash.reader.ui.widget.LedeWidgetStyle.updateAllWidgets(context) }
    }

    private suspend fun saveNow(url: String, sharedTitle: String?, star: Boolean, forYou: Boolean, sharedText: String?): Saved =
        withContext(ioDispatcher) {
            val account = accountService.getCurrentAccount()
            if (account.type.id != AccountType.Local.id) throw NotLocalAccount()
            val accountId = account.id!!
            val feed = savedFeed(accountId, forYou)

            // Saved before: starred (again) and shown as it is.
            articleDao.queryArticlesByLinks(listOf(url), feed.id, accountId).firstOrNull()?.let {
                if (star && !it.isStarred) articleDao.update(it.copy(isStarred = true))
                return@withContext Saved(
                    articleId = it.id,
                    feedId = feed.id,
                    title = it.title,
                    site = siteName(null, url),
                    image = it.img,
                    minutes = me.ash.reader.brief.reading.estimateReadingMinutes(it.rawDescription),
                    alreadySaved = true,
                )
            }

            // A web page, read up to a size limit (a shared link to a big file can't run the app
            // out of memory); anything else saves the link only.
            BrowserSites.init(context)
            val html =
                runCatching {
                        if (BrowserSites.needs(url)) throw IOException("this site reads in the hidden browser")
                        okHttpClient.newCall(BrowserSites.pageRequest(url)).executeAsync().use {
                            if (!it.isSuccessful) throw IOException(it.message)
                            val type = it.body.contentType()
                            if (type != null && type.subtype != "html" && type.subtype != "xhtml+xml") {
                                throw IOException("Not a web page: $type")
                            }
                            it.peekBody(MAX_PAGE_BYTES).string()
                        }
                    }
                    .getOrNull()
                    // Lede (owner, 21 Dec, NYT "Eisenkot"): a page with no story in it (only the site's shell) is
                    // tried in the hidden browser too; the plain one is kept if that fails.
                    ?.let { plain -> if (storyLength(plain, url) >= 500) plain else browserPage(url)?.takeIf { storyLength(it, url) > storyLength(plain, url) }?.also { BrowserSites.remember(url) } ?: plain }
                    // Lede (owner, 21 Dec): a site that refuses the plain request may still show the page to a browser.
                    ?: browserPage(url)?.also { if (storyLength(it, url) >= 500) BrowserSites.remember(url) }
                    ?: return@withContext saveLinkOnly(url, sharedTitle, accountId, feed, star, sharedText)
            val page = Jsoup.parse(html, url)
            val title = meta(page, "og:title") ?: page.title().takeIf { it.isNotBlank() } ?: url
            val description = meta(page, "og:description") ?: meta(page, "description")
            val content =
                story(html, url, title, page)
                    ?: description?.let { "<p>${Entities.escape(it)}</p>" }
                    ?: ""
            // Lede (owner, 21 Dec): the story's own first picture when it starts with one; a page's share picture
            // (og:image) can be an advert (Nomadic Matt's was a screenshot of a sponsor's site).
            val image = storyPicture(content, url) ?: FeedContent.listImage(meta(page, "og:image"), url)
            val now = Date()
            val article =
                Article(
                    id = accountId.spacerDollar(UUID.randomUUID().toString()),
                    accountId = accountId,
                    feedId = feed.id,
                    date = now,
                    title = title,
                    author = ReadLater.readableAuthor(meta(page, "author") ?: meta(page, "article:author")), // Lede: a name, not a profile address
                    rawDescription = content,
                    shortDescription =
                        (description ?: Readability.parseToText(content, url)).take(280),
                    img = image,
                    link = url,
                    isUnread = true,
                    isStarred = star,
                    updateAt = now,
                )
            articleDao.insert(article)
            Saved(
                articleId = article.id,
                feedId = feed.id,
                title = title,
                site = siteName(page, url),
                image = image,
                minutes = me.ash.reader.brief.reading.estimateReadingMinutes(content),
                alreadySaved = false,
            )
        }

    /** Saves only the link (the page couldn't be loaded): open it later to read it. */
    private suspend fun saveLinkOnly(url: String, sharedTitle: String?, accountId: Int, feed: Feed, star: Boolean = true, sharedText: String? = null): Saved {
        // Lede (owner, 21 Dec): the words the sharing app sent with the link (often its headline and a summary) are kept:
        // the first line can be the title, and all of it is shown above the link in the reader.
        val words = sharedText?.replace(url, "")?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() && findUrl(it) == null }.orEmpty()
        val title =
            sharedTitle?.trim()?.takeIf { it.isNotEmpty() && it != url }
                ?: words.firstOrNull()?.takeIf { it.length in 8..200 }
                ?: linkTitle(url)
                ?: runCatching { URI(url).let { it.host.removePrefix("www.") + it.path.trimEnd('/') } }.getOrNull()
                ?: url
        val now = Date()
        val article =
            Article(
                id = accountId.spacerDollar(UUID.randomUUID().toString()),
                accountId = accountId,
                feedId = feed.id,
                date = now,
                title = title,
                rawDescription = words.joinToString("") { "<p>${Entities.escape(it)}</p>" } + "<p><a href=\"${Entities.escape(url)}\">${Entities.escape(url)}</a></p>",
                shortDescription = url,
                link = url,
                isUnread = true,
                isStarred = star,
                updateAt = now,
            )
        articleDao.insert(article)
        return Saved(
            articleId = article.id,
            feedId = feed.id,
            title = title,
            site = siteName(null, url),
            image = null,
            minutes = null,
            alreadySaved = false,
            fetched = false,
            link = url,
            offline = !context.hasInternet(),
        )
    }

    /** The "Saved Articles" feed of [accountId], for restoring a backup's saved pages. */
    suspend fun savedFeedFor(accountId: Int, forYou: Boolean = false): Feed = withContext(ioDispatcher) { savedFeed(accountId, forYou) }

    /**
     * Lede: the "Saved" group on the Feeds page: one already called Saved (made by you), or a new one.
     */
    private suspend fun savedGroupId(accountId: Int): String {
        groupDao.queryAll(accountId).firstOrNull { it.name.equals(SAVED_GROUP_NAME, ignoreCase = true) }?.let { return it.id }
        val group = Group(
            id = accountId.spacerDollar(SAVED_GROUP), name = SAVED_GROUP_NAME, accountId = accountId)
        groupDao.insert(group)
        return group.id
    }

    /** The "Saved Articles" feed of [accountId], made the first time something is saved. */
    private suspend fun savedFeed(accountId: Int, forYou: Boolean = false): Feed {
        if (forYou) { // Lede: stories saved from For you live in a feed of their own, so Starred can tag them
            val forYouId = accountId.spacerDollar(FOR_YOU_FEED)
            // Lede (30 Nov): stories saved from Discover live in the "Saved" group on the Feeds page.
            val savedGroup = savedGroupId(accountId)
            feedDao.queryById(forYouId)?.let {
                // Lede: renamed from "For you" to "Discover" (28 Nov); older installs get the new name.
                if (it.name != FOR_YOU_NAME || it.groupId != savedGroup) {
                    val moved = it.copy(name = FOR_YOU_NAME, groupId = savedGroup); feedDao.update(moved); return moved
                }
                return it
            }
            return Feed(
                id = forYouId,
                name = FOR_YOU_NAME,
                icon = SAVED_FEED_ICON,
                url = FOR_YOU_URL,
                groupId = savedGroup,
                accountId = accountId,
            ).also { feedDao.insert(it) }
        }
        val id = accountId.spacerDollar(SAVED_FEED)
        feedDao.queryById(id)?.let { return upToDate(it) }
        val feed =
            Feed(
                id = id,
                name = SAVED_FEED_NAME,
                icon = SAVED_FEED_ICON,
                url = SAVED_FEED_URL,
                groupId = savedGroupId(accountId), // Lede: new installs keep it in the "Saved" group
                accountId = accountId,
            )
        feedDao.insert(feed)
        return feed
    }

    /**
     * Gives an existing saved feed of the current account its current name and icon (it was
     * called "Saved for later", without an icon, in a test build). A custom icon you set is kept.
     */
    suspend fun refreshSavedFeed() =
        withContext(ioDispatcher) {
            runCatching {
                val accountId = accountService.getCurrentAccountId()
                feedDao.queryById(accountId.spacerDollar(SAVED_FEED))?.let { upToDate(it) }
                // Lede (owner, 21 Dec): link-only pages saved before today were titled with their bare address.
                listOf(SAVED_FEED_URL, FOR_YOU_URL).forEach { u ->
                    feedDao.queryByLink(accountId, u).forEach { f ->
                        articleDao.queryLinkOnly(f.id).forEach { a ->
                            val nice = linkTitle(a.link)
                            if (nice != null && nice != a.title && !a.title.contains(' ')) articleDao.update(a.copy(title = nice))
                        }
                    }
                }
            }
        }

    private suspend fun upToDate(feed: Feed): Feed {
        val icon = feed.icon?.takeIf { it != OLD_SAVED_FEED_ICON } ?: SAVED_FEED_ICON
        if (feed.name == SAVED_FEED_NAME && feed.icon == icon) return feed
        return feed.copy(name = SAVED_FEED_NAME, icon = icon).also { feedDao.update(it) }
    }

    /**
     * Lede (owner, 21 Dec): a saved page that only has its link (the site refused the fetch when it was
     * shared) is loaded again, in the hidden browser view if need be, and filled in with its story.
     * Returns whether it now has its text.
     */
    /**
     * Lede (owner, 24 Dec: "a way to delete a single saved article"): removes one saved page for good. Only a page
     * of the Saved or For you list is removed this way: a story of a real feed would only come back with the next
     * refresh, so for one of those nothing is touched and the answer is false.
     */
    suspend fun delete(articleId: String): Boolean =
        withContext(ioDispatcher) { deleteSaved(articleDao, articleId) }.also { if (it) savedListChanged() }

    suspend fun refetch(articleId: String): Boolean = withContext(ioDispatcher) {
        val a = articleDao.queryById(articleId)?.article ?: return@withContext false
        val url = a.link.takeIf { it.startsWith("http") } ?: return@withContext false
        // Lede (owner, 21 Dec, NYT "Eisenkot"): the plain page counts only when it holds the story; a page shell
        // with menus and no story (the New York Times) goes on to the hidden browser.
        BrowserSites.init(context)
        val html = runCatching {
            if (BrowserSites.needs(url)) throw IOException("this site reads in the hidden browser")
            okHttpClient.newCall(BrowserSites.pageRequest(url)).executeAsync().use {
                if (!it.isSuccessful) throw IOException(it.message)
                it.peekBody(MAX_PAGE_BYTES).string()
            }
        }.getOrNull()?.takeIf { storyLength(it, url) >= 500 }
            ?: browserPage(url)?.also { if (storyLength(it, url) >= 500) BrowserSites.remember(url) }
            ?: return@withContext false
        val page = Jsoup.parse(html, url)
        val title = meta(page, "og:title") ?: page.title().takeIf { it.isNotBlank() } ?: a.title
        val content = story(html, url, title, page)
            ?.takeIf { seenLength(it) >= 500 } // Lede: the same floor as LinkOnlyCard, so a thin page never reloads in a loop
            ?: return@withContext false
        val description = meta(page, "og:description") ?: meta(page, "description")
        articleDao.update(
            a.copy(
                title = title,
                rawDescription = content,
                shortDescription = (description ?: Readability.parseToText(content, url)).take(280).takeIf { it != url } ?: title,
                img = storyPicture(content, url) ?: FeedContent.listImage(meta(page, "og:image"), url) ?: a.img,
                author = readableAuthor(meta(page, "author") ?: meta(page, "article:author")) ?: a.author,
                updateAt = Date(),
            )
        )
        true
    }

    /**
     * Lede (21 Dec, The Times of India): Readability sometimes keeps the wrong block (the author's bio). News
     * sites give search engines the whole story as "articleBody" in their NewsArticle details (JSON-LD); when
     * that is clearly longer than what Readability found, it is used instead, one paragraph per line.
     */
    /** Lede: how much story text Lede would keep from [html] (what Readability or the page's articleBody gives). */
    /** The page as the hidden browser shows it (never for Reddit, which refuses apps on purpose). */
    private suspend fun browserPage(url: String, headline: String = "", ahead: Boolean = false): String? =
        if (BrowserSites.isReddit(url) || !context.hasInternet()) null else HiddenPage.html(context, url, headline, ahead)

    /**
     * Lede (owner, 21 Dec: "i want those too"): the full article of a feed's story through the hidden browser, for the
     * full-article button and feeds set to Full content, when the plain page had no story. Null when it has none either.
     * [ahead]: got ready for later, so it waits for its turn.
     */
    suspend fun browserStory(url: String, title: String, ahead: Boolean = false): String? {
        BrowserSites.init(context)
        val html = browserPage(url, title, ahead) ?: return null
        val page = Jsoup.parse(html, url)
        if (WebPages.isRefusal(html)) return null
        SignedLinks.keep(context, url, html)
        // Lede (25 Dec): a notice's page is often two lines and a PDF: short, and all there is.
        return NoticePage.withDocuments(story(html, url, title, page).orEmpty(), html, url, title)
            .takeIf { seenLength(it) >= 500 || NoticePage.hasDocuments(it) }?.also { BrowserSites.remember(url) }
    }

    private fun storyLength(html: String, url: String): Int = runCatching {
        story(html, url, null, Jsoup.parse(html, url))?.let { Jsoup.parse(it).text().length } ?: 0
    }.getOrDefault(0)

    /**
     * Lede (owner, 21 Dec): the story in [html]. Lede's own reader reads the HTML; when the hidden browser loaded this
     * address, Mozilla's Readability read the live page too (HiddenPage.story), and its story is used when it has real
     * length and isn't much shorter than what Lede's reader found. The page's articleBody still wins when clearly longer.
     */
    private fun story(html: String, url: String, title: String?, page: Document): String? {
        val own = Readability.parseToElement(html, url)
            ?.apply { selectFirst("h1")?.takeIf { title != null && it.text() == title }?.remove() }
            ?.toString()
        val ownLength = own?.let { Jsoup.parse(it).text().length } ?: 0
        val live = HiddenPage.story(url)?.takeIf { Jsoup.parse(it).text().length.let { n -> n >= 500 && n >= ownLength * 0.6 } }
        return fuller(live ?: own, page)
    }

    private fun fuller(readable: String?, page: Document): String? {
        val found = readable?.let { Jsoup.parse(it).text().length } ?: 0
        val body = articleBody(page) ?: return readable
        if (body.length < 600 || body.length < found * 2) return readable
        val lines = body.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val parts = if (lines.size > 1) lines else
            // One long run of text: paragraphs of about three sentences.
            SENTENCE_END.split(body).chunked(3).map { it.joinToString(" ") }
        return parts.joinToString("") { "<p>${Entities.escape(it)}</p>" }
    }

    private fun articleBody(page: Document): String? {
        var best: String? = null
        fun look(any: Any?) {
            when (any) {
                is JSONObject -> {
                    any.optString("articleBody").takeIf { it.length > (best?.length ?: 0) }?.let { best = it }
                    any.keys().forEach { look(any.opt(it)) }
                }
                is JSONArray -> for (i in 0 until any.length()) look(any.opt(i))
            }
        }
        for (s in page.select("script[type=application/ld+json]")) {
            val text = s.data().trim()
            runCatching { look(if (text.startsWith("[")) JSONArray(text) else JSONObject(text)) }
        }
        // The text keeps its line breaks (paragraphs); any markup in it is dropped.
        return best?.let { b -> b.split('\n').joinToString("\n") { Jsoup.parse(it).text() } }?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Lede: the picture the story itself starts with (before any real text), if any. */
    private fun storyPicture(content: String, url: String): String? =
        runCatching { FeedContent.extractHero(FeedContent.forReader(content, url)).first }.getOrNull()
            ?.let { FeedContent.listImage(it, url) }

    private fun meta(page: Document, name: String): String? =
        (page.selectFirst("meta[property=\"$name\"]") ?: page.selectFirst("meta[name=\"$name\"]"))
            ?.attr("content")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun siteName(page: Document?, url: String): String =
        page?.let { meta(it, "og:site_name") }
            ?: runCatching { URI(url).host.removePrefix("www.") }.getOrNull()
            ?: url

    companion object {
        private const val SAVED_FEED = "brief_you_saved_for_later"
        /** Pages are read up to this size. */
        /** Lede: where one sentence ends and the next begins (for articleBody given as one run of text). */
        private val SENTENCE_END = Regex("(?<=[.!?][\"'\u2019\u201D]?)\\s+(?=[A-Z\"\u201C\u2018])")
        private const val MAX_PAGE_BYTES = 5L * 1024 * 1024
        private const val SAVED_FEED_NAME = "Saved Articles"
        /** A bookmark icon, drawn by FeedIcon. */
        private const val SAVED_FEED_ICON = SAVED_ARTICLES_ICON

        /** The emoji icon the feed had in a test build, replaced by the bookmark icon. */
        private const val OLD_SAVED_FEED_ICON = "emoji:\uD83D\uDD16"

        /** Not a real address: the saved feed is never fetched (see [isSavedFeed]). */
        const val SAVED_FEED_URL = "briefyou://saved-for-later"

        private const val SAVED_GROUP = "lede_saved_group"
        private const val SAVED_GROUP_NAME = "Saved"
        private const val FOR_YOU_FEED = "lede_for_you_saved"
        /** The name of the feed that holds stories saved from For you; the star mark is what Starred shows. */
        const val FOR_YOU_NAME = "\u2726 Discover"
        /** Not a real address either. */
        const val FOR_YOU_URL = "briefyou://for-you"

        /**
         * Lede (21 Dec): the source named above a story's title. Saved pages all sit in the Saved
         * (or Discover) feed, so they name their own site instead ("techradar.com", not "Saved Articles").
         */
        /** Lede: whether a story shown under [feedName] is a saved page (the Saved or Discover feed). */
        fun isSavedName(feedName: String?): Boolean = feedName != null && (feedName.equals(SAVED_FEED_NAME, ignoreCase = true) || feedName == FOR_YOU_NAME)

        fun shownSource(feedName: String, link: String?): String =
            if ((feedName.equals(SAVED_FEED_NAME, ignoreCase = true) || feedName == FOR_YOU_NAME) && !link.isNullOrBlank()) linkSite(link) ?: feedName
            else feedName

        /**
         * Lede (21 Dec): an author given as a web address (Open Graph's article:author is the
         * author's profile page, e.g. TechRadar's) becomes a name from its last part:
         * ".../author/demi-williams" gives "Demi Williams". Anything else is returned as it is.
         */
        fun readableAuthor(author: String?): String? {
            val a = author?.trim()?.takeIf { it.isNotEmpty() } ?: return author
            if (!a.startsWith("http://") && !a.startsWith("https://")) return a
            val last = runCatching { URI(a).path }.getOrNull().orEmpty().trimEnd('/').substringAfterLast('/')
            val words = last.split('-', '_', '+', '.').filter { w -> w.isNotEmpty() && w.any { it.isLetter() } }
            if (words.isEmpty()) return null
            return words.joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }
        }

        /** Whether [feed] is the saved pages' feed (or the For you one), which syncing and OPML exports skip. */
        /** Lede: how many characters of [html] a reader would see (hidden blocks and page-frame leftovers don't count). */
        fun seenLength(html: String): Int = runCatching {
            val doc = Jsoup.parse(html)
            doc.select("script, style, noscript, template, [hidden], [aria-hidden=true], [style*=display:none], [style*=display: none], [style*=visibility:hidden]").remove()
            doc.text().trim().length
        }.getOrDefault(0)

        fun isSavedFeed(feed: Feed): Boolean = feed.url == SAVED_FEED_URL || feed.url == FOR_YOU_URL

        /** The rule of [delete], on its own so a test can run it against a real database. */
        suspend fun deleteSaved(articleDao: ArticleDao, articleId: String): Boolean {
            val a = articleDao.queryById(articleId) ?: return false
            if (!isSavedFeed(a.feed)) return false
            articleDao.delete(a.article)
            return true
        }

        /**
         * Lede (owner, 21 Dec, board 4 item 2): a saved page whose site refused the fetch (the New York Times, for one),
         * so only its link was kept (see saveLinkOnly: the short text is the address itself). It opens as the page.
         */
        fun isLinkOnly(feed: Feed, article: Article): Boolean =
            isSavedFeed(feed) && article.link.isNotBlank() && article.shortDescription == article.link

        /**
         * Lede (owner, 21 Dec): a headline read from a link's own words when the page couldn't be loaded:
         * ".../middleeast/eisenkot-violent-protests-netanyahu.html" gives "Eisenkot violent protests Netanyahu"-like
         * words ("Eisenkot violent protests netanyahu"). Null when the address has no worded part.
         */
        fun linkTitle(url: String): String? = runCatching {
            val slug = URI(url).path.orEmpty().trimEnd('/').split('/')
                .map { it.substringBeforeLast('.').replace(Regex("^article\\d+$"), "") }
                .lastOrNull { part -> part.count { it == '-' || it == '_' } >= 2 && part.any { it.isLetter() } } ?: return@runCatching null
            val words = slug.split('-', '_').filter { it.isNotBlank() && !(it.length >= 6 && it.all { ch -> ch.isDigit() }) }
            if (words.size < 3) return@runCatching null
            words.joinToString(" ").replaceFirstChar { it.uppercase() }
        }.getOrNull()

        /** The site a link is on, without "www." ("nytimes.com"). */
        fun linkSite(url: String): String? = runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()

        /** Whether [feed] holds stories saved from For you (Starred tags them). */
        fun isForYouFeed(feed: Feed): Boolean = feed.url == FOR_YOU_URL

        /** The web address in text shared from another app ("Title https://…" counts too). */
        fun findUrl(text: String?): String? =
            text?.let { Regex("""https?://\S+""").find(it)?.value?.trimEnd('.', ',', ')', '"', '\'') }
    }
}
