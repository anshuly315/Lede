package me.ash.reader.brief.readlater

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
    private val groupDao: me.ash.reader.domain.repository.GroupDao, // Lede: the "Saved" group
    private val okHttpClient: OkHttpClient,
    @param:IODispatcher private val ioDispatcher: CoroutineDispatcher,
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
            val html =
                runCatching {
                        okHttpClient.newCall(Request.Builder().url(url).build()).executeAsync().use {
                            if (!it.isSuccessful) throw IOException(it.message)
                            val type = it.body.contentType()
                            if (type != null && type.subtype != "html" && type.subtype != "xhtml+xml") {
                                throw IOException("Not a web page: $type")
                            }
                            it.peekBody(MAX_PAGE_BYTES).string()
                        }
                    }
                    .getOrNull()
                    ?: return@withContext saveLinkOnly(url, sharedTitle, accountId, feed, star, sharedText)
            val page = Jsoup.parse(html, url)
            val title = meta(page, "og:title") ?: page.title().takeIf { it.isNotBlank() } ?: url
            val description = meta(page, "og:description") ?: meta(page, "description")
            val image = FeedContent.listImage(meta(page, "og:image"), url)
            val content =
                Readability.parseToElement(html, url)
                    ?.apply { selectFirst("h1")?.takeIf { it.text() == title }?.remove() }
                    ?.toString()
                    ?: description?.let { "<p>${Entities.escape(it)}</p>" }
                    ?: ""
            val now = Date()
            val article =
                Article(
                    id = accountId.spacerDollar(UUID.randomUUID().toString()),
                    accountId = accountId,
                    feedId = feed.id,
                    date = now,
                    title = title,
                    author = meta(page, "author") ?: meta(page, "article:author"),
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
                ?: runCatching { java.net.URI(url).let { it.host.removePrefix("www.") + it.path.trimEnd('/') } }.getOrNull()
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
        )
    }

    /** The "Saved Articles" feed of [accountId], for restoring a backup's saved pages. */
    suspend fun savedFeedFor(accountId: Int, forYou: Boolean = false): Feed = withContext(ioDispatcher) { savedFeed(accountId, forYou) }

    /**
     * Lede: the "Saved" group on the Feeds page: one already called Saved (made by you), or a new one.
     */
    private suspend fun savedGroupId(accountId: Int): String {
        groupDao.queryAll(accountId).firstOrNull { it.name.equals(SAVED_GROUP_NAME, ignoreCase = true) }?.let { return it.id }
        val group = me.ash.reader.domain.model.group.Group(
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

    private fun meta(page: Document, name: String): String? =
        (page.selectFirst("meta[property=\"$name\"]") ?: page.selectFirst("meta[name=\"$name\"]"))
            ?.attr("content")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun siteName(page: Document?, url: String): String =
        page?.let { meta(it, "og:site_name") }
            ?: runCatching { java.net.URI(url).host.removePrefix("www.") }.getOrNull()
            ?: url

    companion object {
        private const val SAVED_FEED = "brief_you_saved_for_later"
        /** Pages are read up to this size. */
        private const val MAX_PAGE_BYTES = 5L * 1024 * 1024
        private const val SAVED_FEED_NAME = "Saved Articles"
        /** A bookmark icon, drawn by FeedIcon. */
        private const val SAVED_FEED_ICON = me.ash.reader.ui.component.SAVED_ARTICLES_ICON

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

        /** Whether [feed] is the saved pages' feed (or the For you one), which syncing and OPML exports skip. */
        fun isSavedFeed(feed: Feed): Boolean = feed.url == SAVED_FEED_URL || feed.url == FOR_YOU_URL

        /**
         * Lede (owner, 21 Dec, board 4 item 2): a saved page whose site refused the fetch (the New York Times, for one),
         * so only its link was kept (see saveLinkOnly: the short text is the address itself). It opens as the page.
         */
        fun isLinkOnly(feed: Feed, article: me.ash.reader.domain.model.article.Article): Boolean =
            isSavedFeed(feed) && article.link.isNotBlank() && article.shortDescription == article.link

        /**
         * Lede (owner, 21 Dec): a headline read from a link's own words when the page couldn't be loaded:
         * ".../middleeast/eisenkot-violent-protests-netanyahu.html" gives "Eisenkot violent protests Netanyahu"-like
         * words ("Eisenkot violent protests netanyahu"). Null when the address has no worded part.
         */
        fun linkTitle(url: String): String? = runCatching {
            val slug = java.net.URI(url).path.orEmpty().trimEnd('/').split('/')
                .map { it.substringBeforeLast('.').replace(Regex("^article\\d+$"), "") }
                .lastOrNull { part -> part.count { it == '-' || it == '_' } >= 2 && part.any { it.isLetter() } } ?: return@runCatching null
            val words = slug.split('-', '_').filter { it.isNotBlank() && !(it.length >= 6 && it.all { ch -> ch.isDigit() }) }
            if (words.size < 3) return@runCatching null
            words.joinToString(" ").replaceFirstChar { it.uppercase() }
        }.getOrNull()

        /** The site a link is on, without "www." ("nytimes.com"). */
        fun linkSite(url: String): String? = runCatching { java.net.URI(url).host?.removePrefix("www.") }.getOrNull()

        /** Whether [feed] holds stories saved from For you (Starred tags them). */
        fun isForYouFeed(feed: Feed): Boolean = feed.url == FOR_YOU_URL

        /** The web address in text shared from another app ("Title https://…" counts too). */
        fun findUrl(text: String?): String? =
            text?.let { Regex("""https?://\S+""").find(it)?.value?.trimEnd('.', ',', ')', '"', '\'') }
    }
}
