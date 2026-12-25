package me.ash.reader.brief.feeds

import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import java.util.zip.GZIPInputStream
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (19 Dec, discovery step 8): a site's sitemap as a feed. Many news sites list their stories for
 * search engines; a *news* sitemap has each story's title, date and picture, an ordinary one only its
 * address and date (the title is then made from the address). A sitemap index points to other sitemaps:
 * the newest of them is read. Everything is read on the phone.
 *
 * A sitemap feed is the sitemap's own address with `#lede-web=@sitemap` (see [WebFeed]).
 */
object WebSitemap {
    const val HINT = "@sitemap"
    private const val AGENT = LedeHttp.BROWSER

    /** One answer from a site: its code and text (text empty when it refused). */
    private fun read(url: String, limit: Int = 6_000_000): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 20_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", AGENT)
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) code to "" else code to conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16_384)
                while (out.size() < limit) { val n = input.read(buf); if (n < 0) break; out.write(buf, 0, n) }
                // A .gz sitemap: unpacked here.
                val bytes = out.toByteArray()
                if (bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte())
                    GZIPInputStream(bytes.inputStream()).bufferedReader().use { it.readText() }
                else String(bytes, Charsets.UTF_8)
            }
        } finally { conn.disconnect() }
    }

    fun isSitemap(text: String) = text.contains("<urlset") || text.contains("<sitemapindex")

    private fun child(e: Element, tag: String): String? = e.getElementsByTag(tag).firstOrNull()?.text()?.trim()?.ifBlank { null }

    private fun date(s: String?): Date? = s?.let {
        runCatching { Date.from(OffsetDateTime.parse(it).toInstant()) }.getOrNull()
            ?: runCatching { Date.from(Instant.parse(it)) }.getOrNull()
            ?: runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it.take(10)) }.getOrNull()
    }

    /** "kerala-local-body-results-2026" → "Kerala local body results 2026". */
    fun titleFromAddress(link: String): String {
        val path = runCatching { URI(link).path }.getOrDefault("").trim('/')
        val part = path.split('/').lastOrNull { seg -> seg.any { it.isLetter() } && seg.count { it.isLetter() } >= 4 }
            ?.substringBeforeLast('.')?.replace(Regex("[-_+]+"), " ")?.replace(Regex("\\b\\d{5,}\\b"), "")?.trim()
        return part?.ifBlank { null }?.replaceFirstChar { it.uppercase() } ?: link
    }

    /**
     * The stories in a sitemap's text, newest first (at most [max]). For a sitemap index, its newest
     * sitemap is read first (one more request). [leaveOut]: words that drop a story.
     */
    fun entries(text: String, base: String, leaveOut: List<String> = emptyList(), max: Int = 40): List<SyndEntry> {
        var doc = Jsoup.parse(text, base, Parser.xmlParser())
        val maps = doc.getElementsByTag("sitemap")
        if (maps.isNotEmpty()) {
            val newest = maps.maxByOrNull { date(child(it, "lastmod"))?.time ?: 0L }?.takeIf { m -> maps.any { date(child(it, "lastmod")) != null } }
                ?: maps.firstOrNull { child(it, "loc")?.contains("news", true) == true } ?: maps[maps.lastIndex]
            val next = child(newest, "loc") ?: return emptyList()
            val more = runCatching { read(next).second }.getOrDefault("")
            if (!isSitemap(more) || more.contains("<sitemapindex")) return emptyList()
            doc = Jsoup.parse(more, next, Parser.xmlParser())
        }
        val now = System.currentTimeMillis()
        val words = leaveOut.map { it.lowercase() }.filter { it.isNotBlank() }
        return doc.getElementsByTag("url").mapNotNull { u ->
            val link = child(u, "loc")?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
            val title = child(u, "news:title") ?: child(u, "image:title") ?: titleFromAddress(link)
            if (words.any { w -> w in title.lowercase() || w in link.lowercase() }) return@mapNotNull null
            Triple(link, title, date(child(u, "news:publication_date") ?: child(u, "lastmod"))) to child(u, "image:loc")
        }
            .let { list -> if (list.any { it.first.third != null }) list.sortedByDescending { it.first.third?.time ?: 0L } else list }
            .distinctBy { it.first.first }
            .take(max)
            .mapIndexed { i, (story, image) ->
                SyndEntryImpl().apply {
                    title = story.second
                    link = story.first
                    uri = story.first
                    publishedDate = story.third ?: Date(now - i * 60_000L)
                    description = SyndContentImpl().apply { type = "text/html"; value = image?.takeIf { it.startsWith("http") }?.let { "<img src=\"$it\"/>" }.orEmpty() }
                }
            }
    }

    /** What [find] tells the Web page pane. */
    sealed interface Result {
        class Found(val address: String, val news: Boolean, val stories: List<SyndEntry>) : Result
        object Blocked : Result
        object None : Result
    }

    /**
     * The best sitemap of [page]'s site: those named in robots.txt and the usual places, news ones first;
     * the first that lists at least three stories.
     */
    suspend fun find(page: String, leaveOut: List<String> = emptyList()): Result = withContext(Dispatchers.IO) {
        val site = runCatching { URI(if (page.startsWith("http")) page else "https://$page").let { "${it.scheme}://${it.host}" } }.getOrNull() ?: return@withContext Result.None
        val named = runCatching { read("$site/robots.txt", 200_000).second }.getOrDefault("")
            .lines().mapNotNull { l -> l.trim().takeIf { it.startsWith("sitemap:", true) }?.substringAfter(':')?.trim()?.takeIf { it.startsWith("http") } }
        val usual = listOf("/news-sitemap.xml", "/sitemap_news.xml", "/news_sitemap.xml", "/sitemap/news-sitemap.xml", "/sitemap-news.xml", "/sitemap.xml", "/sitemap_index.xml").map { site + it }
        val candidates = (named + usual).distinct()
            .sortedByDescending { it.contains("news", true) }
            .filterNot { it.endsWith(".rss") || it.contains("video", true) || it.contains("image", true) }
            .take(6)
        var blocked = false
        for (c in candidates) {
            val (code, text) = runCatching { read(c) }.getOrDefault(0 to "")
            if (code == 401 || code == 403) { blocked = true; continue }
            if (!isSitemap(text)) continue
            val stories = runCatching { entries(text, c, leaveOut) }.getOrDefault(emptyList())
            if (stories.size >= 3) return@withContext Result.Found(c, c.contains("news", true) || text.contains("news:news"), stories)
        }
        if (blocked) Result.Blocked else Result.None
    }
}
