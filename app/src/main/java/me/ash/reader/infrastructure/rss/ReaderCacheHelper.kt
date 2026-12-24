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
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.di.IODispatcher
import dagger.hilt.android.EntryPointAccessors
import java.io.IOException
import java.util.Collections
import me.ash.reader.brief.offline.OfflineCopies
import me.ash.reader.brief.readlater.BrowserSites
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.readlater.ReadLaterEntryPoint

class ReaderCacheHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val rssHelper: RssHelper,
    private val accountService: AccountService,
) {
    private val cacheDir = context.cacheDir.resolve("readability")
    private val md = MessageDigest.getInstance("SHA-256")

    private val currentCacheDir: File
        get() = cacheDir.resolve(accountService.getCurrentAccountId().toString())

    @OptIn(ExperimentalStdlibApi::class)
    private fun getFileNameFor(articleId: String): String {
        val bytes = articleId.toByteArray()
        val digest = md.digest(bytes)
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
                if (!file.exists()) {
                    // Brief You: a starred article's offline copy (kept when the cache is cleared)
                    OfflineCopies.fullText(context, articleId)?.let { return@withContext Result.success(it) } // Brief You
                    return@withContext Result.failure(FileNotFoundException())
                }
                file.readText()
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
    private suspend fun throughBrowser(article: Article, plain: String?): String? {
        if (!browserTried.add(article.id)) return null
        val seen = plain?.let { ReadLater.seenLength(it) } ?: 0
        if (seen >= 500) return null
        return runCatching {
            EntryPointAccessors.fromApplication(context.applicationContext, ReadLaterEntryPoint::class.java)
                .readLater().browserStory(article.link, article.title)
        }.getOrNull()?.takeIf { ReadLater.seenLength(it) > seen }
    }

    private suspend fun fetchFullContentInternal(article: Article, browser: Boolean = false): Result<String> {
        return withContext(ioDispatcher) {
            runCatching {
                BrowserSites.init(context)
                val plain = if (browser && BrowserSites.needs(article.link)) null
                    else runCatching { rssHelper.parseFullContent(article.link, article.title) }.getOrNull()
                val fullContent = (if (browser) throughBrowser(article, plain) else null) ?: plain ?: throw IOException("The page couldn't be loaded")
                if (fullContent.isNotBlank()) {
                    writeContentToCache(fullContent, article.id)
                    fullContent
                } else return@withContext Result.failure(Exception())
            }
        }
    }

    @CheckResult
    suspend fun readOrFetchFullContent(article: Article): Result<String> {
        return withContext(ioDispatcher) {
            runCatching {
                val result = readFullContent(article.id)
                if (result.isSuccess) {
                    // Lede: a kept copy with no story in it (fetched the plain way) gets one try in the hidden browser.
                    val better = throughBrowser(article, result.getOrNull())
                    if (better != null) { writeContentToCache(better, article.id); return@withContext Result.success(better) }
                    return@withContext result
                }
                return@withContext fetchFullContentInternal(article, browser = true)
            }
        }
    }

    suspend fun checkOrFetchFullContent(article: Article): Boolean {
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
