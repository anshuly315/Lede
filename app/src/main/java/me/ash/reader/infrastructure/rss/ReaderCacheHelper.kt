package me.ash.reader.infrastructure.rss

import android.content.Context
import androidx.annotation.CheckResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import me.ash.reader.brief.discover.RedditPosts
import me.ash.reader.brief.documents.DocumentFiles
import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.di.IODispatcher
import dagger.hilt.android.EntryPointAccessors
import java.io.IOException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.ash.reader.brief.offline.OfflineCopies
import me.ash.reader.brief.readlater.BrowserSites
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.reading.Notice
import me.ash.reader.brief.readlater.HiddenPage
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.readlater.ReadLaterEntryPoint

class ReaderCacheHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val rssHelper: RssHelper,
    private val accountService: AccountService,
    private val documents: DocumentFiles,
) {
    private val cacheDir = context.cacheDir.resolve("readability")

    private val currentCacheDir: File
        get() = cacheDir.resolve(accountService.getCurrentAccountId().toString())

    @OptIn(ExperimentalStdlibApi::class)
    private fun getFileNameFor(articleId: String): String {
        val bytes = articleId.toByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes) // Lede (audit, 26 Dec, F22): one for all was shared by two pages at once, and names got mixed
        return digest.toHexString() + ".html"
    }

    private suspend fun writeContentToCache(content: String, articleId: String): Boolean {
        return withContext(ioDispatcher) {
            runCatching {
                    currentCacheDir.run {
                        mkdirs()
                        resolve(getFileNameFor(articleId)).run {
                            createNewFile()
                            writeText(content)
                        }
                    }
                }
                .fold(onSuccess = { true }, onFailure = { false })
        }
    }

    @CheckResult
    suspend fun readFullContent(articleId: String): Result<String> {
        return withContext(ioDispatcher) {
            runCatching {
                val file = currentCacheDir.resolve(getFileNameFor(articleId))
                // Lede (26 Dec): a page with nothing to see in it used to be kept like any other, and opened blank every time.
                file.takeIf { it.exists() }?.readText()?.takeIf(FeedContent::hasSomething)
                    // Brief You: a starred article's offline copy (kept when the cache is cleared)
                    ?: OfflineCopies.fullText(context, articleId)?.takeIf(FeedContent::hasSomething) // Brief You
                    ?: throw FileNotFoundException()
            }
        }
    }

    /** Lede: stories whose page the hidden browser was already tried for, this run (a thin page isn't tried over and over). */
    private val browserTried = Collections.synchronizedSet(HashSet<String>())

    /**
     * Lede (owner, 21 Dec: "i want those too", as Smart RSS's Scrape Web): when the plain page has no story, the page
     * is loaded in the hidden browser and read there. Only when a story is opened ([browser]); the background fetch
     * for Full content feeds keeps to plain requests, so a refresh never opens dozens of hidden pages.
     */
    private suspend fun throughBrowser(article: Article, plain: String?, ahead: Boolean): String? {
        if (PageStories.ENTRY in article.link || PageStories.isPaper(article.link) || RedditPosts.isPost(article.link)) return null // not a page of its own, or one that is closed to apps
        val seen = plain?.let { ReadLater.seenLength(it) } ?: 0
        if (seen >= 500 || plain?.let(NoticePage::hasDocuments) == true) return null
        // Lede (25 Dec): a story with nothing to show is asked for again each time. It failed once (no connection, a slow
        // site) and "Couldn't load the full article. Try again" then never tried again until the app was started anew.
        if (!browserTried.add(article.id) && seen > 0) return null
        return runCatching {
            EntryPointAccessors.fromApplication(context.applicationContext, ReadLaterEntryPoint::class.java)
                .readLater().browserStory(article.link, article.title, ahead)
        }.getOrNull()?.takeIf { ReadLater.seenLength(it) > seen }
    }

    private suspend fun page(article: Article, browser: Boolean, ahead: Boolean): String {
        BrowserSites.init(context)
        val plain = if (browser && BrowserSites.needs(article.link)) null
            else runCatching { rssHelper.parseFullContent(article.link, article.title) }.getOrNull()
        val page = (if (browser) throughBrowser(article, plain, ahead) else null) ?: plain ?: throw IOException("The page couldn't be loaded")
        return NoticePage.joined(article.rawDescription, page, article.link)
    }

    /**
     * Lede (26 Dec): a post on Reddit. Reddit's pages are closed to apps, and fetching one gave an empty article. The full article of a
     * post that shares a story is that story, with the way to the comments under it; any other post is all here already.
     */
    private suspend fun post(article: Article, browser: Boolean, ahead: Boolean): String {
        val to = RedditPosts.leadsTo(article.rawDescription, article.link) ?: return article.rawDescription
        if (!ahead) HiddenPage.first(to)
        val story = page(article.copy(link = to), browser, ahead).takeIf(FeedContent::hasSomething) ?: throw IOException("Nothing to see on that page")
        return RedditPosts.withStory(article.rawDescription, article.link, story)
    }

    /**
     * Lede (owner, 25 Dec): an entry on a notice board has no page of its own, so what the board says is all of it (its
     * link opened the whole board: 27 events in place of one). A story that is a PDF is told in the document's words.
     */
    private suspend fun everything(article: Article, browser: Boolean, ahead: Boolean): String = when {
        PageStories.ENTRY in article.link ->
            if (Notice.documentOf(article.link, article.rawDescription) != null) inWords(article, article.rawDescription)
            else NoticePage.withWay(article.rawDescription, article.link)
        PageStories.isPaper(article.link) -> try { NoticePage.joined(article.rawDescription, documents.story(article.link), article.link, wordsToo = true) } catch (_: DocumentFiles.NotADocument) { page(article, browser, ahead) }
        RedditPosts.isPost(article.link) -> post(article, browser, ahead)
        else -> page(article, browser, ahead)
    }

    /** [html], the story of [article], with the words of its document in the document's place. */
    private suspend fun inWords(article: Article, html: String): String =
        Notice.documentOf(article.link, html)?.let { NoticePage.joined(html, documents.story(it), it, wordsToo = true) } ?: html

    /** The same for the summary, for reading aloud and for translation: a notice's own page shows its document's pages, which are pictures. */
    suspend fun withDocumentWords(article: Article, html: String): Result<String> = runCatching { withContext(ioDispatcher) { inWords(article, html) } }

    private suspend fun fetchFullContentInternal(article: Article, browser: Boolean = false, ahead: Boolean = false): Result<String> {
        return withContext(ioDispatcher) {
            runCatching {
                val fullContent = everything(article, browser, ahead)
                if (FeedContent.hasSomething(fullContent)) { // Lede (26 Dec): was "not blank", which tags without a word in them are not
                    writeContentToCache(fullContent, article.id)
                    fullContent
                } else return@withContext Result.failure(Exception())
            }
        }
    }

    /** Lede (25 Dec): one fetch of a story at a time: the page beside the open one and the page turned to ask for the same. */
    private val fetching = ConcurrentHashMap<String, Mutex>()

    /** [ahead]: got ready for later, not for a story on the screen; it lets those go first. */
    @CheckResult
    suspend fun readOrFetchFullContent(article: Article, ahead: Boolean = false): Result<String> {
        if (!ahead) HiddenPage.first(article.link)
        return fetching.getOrPut(article.id) { Mutex() }.withLock { readOrFetch(article, ahead) }
    }

    private suspend fun readOrFetch(article: Article, ahead: Boolean): Result<String> {
        return withContext(ioDispatcher) {
            runCatching {
                val result = readFullContent(article.id)
                if (result.isSuccess) {
                    // Lede: a kept copy with no story in it (fetched the plain way) gets one try in the hidden browser.
                    val better = throughBrowser(article, result.getOrNull(), ahead)
                    if (better != null) { writeContentToCache(better, article.id); return@withContext Result.success(better) }
                    return@withContext result
                }
                return@withContext fetchFullContentInternal(article, browser = true, ahead = ahead)
            }
        }
    }

    suspend fun checkOrFetchFullContent(article: Article): Boolean {
        // Lede (25 Dec): a document is downloaded when somebody opens it, and an entry on a board has no page of its own.
        if (PageStories.isPaper(article.link) || PageStories.ENTRY in article.link) return true
        return withContext(ioDispatcher) {
            val file = currentCacheDir.resolve(getFileNameFor(article.id))
            try {
                if (!file.exists()) {
                    return@withContext fetchFullContentInternal(article)
                        .fold(onFailure = { false }, onSuccess = { true })
                } else {
                    return@withContext true
                }
            } catch (_: SecurityException) {
                return@withContext false
            }
        }
    }

    suspend fun deleteCacheFor(articleId: String): Boolean {
        return withContext(ioDispatcher) {
            runCatching {
                    val file = currentCacheDir.resolve(getFileNameFor(articleId))
                    if (!file.exists()) return@runCatching false
                    return@runCatching file.delete()
                }
                .fold(onSuccess = { true }, onFailure = { false })
        }
    }

    suspend fun clearCache(): Boolean {
        return withContext(ioDispatcher) {
            runCatching {
                    return@withContext currentCacheDir.deleteRecursively()
                }
                .fold(onSuccess = { true }, onFailure = { false })
        }
    }
}
