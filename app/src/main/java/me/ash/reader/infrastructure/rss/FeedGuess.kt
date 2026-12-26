package me.ash.reader.infrastructure.rss

import me.ash.reader.brief.feeds.LongFeeds
import me.ash.reader.brief.net.readable
import me.ash.reader.brief.net.bytesAtMost
import com.rometools.rome.feed.synd.SyndFeed
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import org.jsoup.Jsoup

/**
 * Lede (owner, 12 Dec): many sites have a feed but don't announce it in the page's head. When the page
 * names none, this tries, in order: links in the page that look like a feed ("RSS", "/feed", ".xml"),
 * then the usual addresses (/feed, /rss, /rss.xml, /atom.xml …) under the page and under the site.
 * The first one that reads as a feed wins. All tries run together with short time limits, so a site
 * with no feed at all answers in a few seconds.
 */
internal object FeedGuess {

    private val FEEDISH_HREF = Regex("(?i)(\\.rss$|\\.atom$|/rss/?$|/feed/?$|/atom/?$|rss\\.xml|atom\\.xml|feed\\.xml|index\\.xml|[?&](feed|format)=(rss|atom|rss2))")
    private val FEEDISH_TEXT = Regex("(?i)^\\s*(rss|atom|feed|rss feed|subscribe via rss)\\s*$")

    private val PATHS = listOf("/feed", "/rss", "/rss.xml", "/feed.xml", "/atom.xml", "/index.xml", "/feed/rss", "/?feed=rss2", "/feeds/posts/default")

    private const val MAX_TRIES = 14

    suspend fun find(
        client: OkHttpClient,
        pageUrl: String,
        pageBody: ByteArray,
        parse: (ByteArray, String?) -> SyndFeed,
    ): Pair<String, SyndFeed>? {
        val candidates = candidates(pageUrl, pageBody)
        if (candidates.isEmpty()) return null
        val quick = client.newBuilder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
        return coroutineScope {
            candidates.map { url -> async { runCatching { tryOne(quick, url, parse) }.getOrNull()?.let { url to it } } }
                .awaitAll()
                .firstOrNull { it != null }
        }
    }

    /** The addresses to try, best first, without repeats or the page itself. */
    fun candidates(pageUrl: String, pageBody: ByteArray): List<String> {
        val page = pageUrl.substringBefore('#')
        val uri = runCatching { URI(page) }.getOrNull() ?: return emptyList()
        val origin = "${uri.scheme ?: "https"}://${uri.rawAuthority ?: return emptyList()}"
        val inPage = runCatching {
            Jsoup.parse(String(pageBody, Charsets.UTF_8), page).select("a[href]")
                .filter { a -> FEEDISH_HREF.containsMatchIn(a.attr("href")) || FEEDISH_TEXT.matches(a.text()) }
                .map { it.absUrl("href") }
                .filter { it.startsWith("http") }
        }.getOrDefault(emptyList())
        val dir = page.substringBefore('?').trimEnd('/')
        val bases = listOf(dir, origin).distinct()
        val guessed = bases.flatMap { b -> PATHS.map { b + it } }
        return (inPage + guessed)
            .map { it.substringBefore('#') }
            .filter { it.trimEnd('/') != page.trimEnd('/') }
            .distinct()
            .take(MAX_TRIES)
    }

    private suspend fun tryOne(client: OkHttpClient, url: String, parse: (ByteArray, String?) -> SyndFeed): SyndFeed? =
        client.newCall(Request.Builder().url(url).build()).executeAsync().use { r ->
            if (!r.isSuccessful) return null
            val type = r.header("Content-Type")
            val body = r.readable().body.bytesAtMost(LongFeeds.MOST) // Lede (audit, 26 Dec, F03)
            // A web page (many sites answer every address with their home page) is not a feed.
            val head = String(body, 0, minOf(body.size, 512), Charsets.UTF_8).trimStart().lowercase()
            if (head.startsWith("<!doctype html") || head.startsWith("<html")) return null
            parse(body, type).takeIf { it.entries.isNotEmpty() || !it.title.isNullOrBlank() }
        }
}
