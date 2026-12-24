package me.ash.reader.brief.feeds.add

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.discover.OwnServices
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (19 Dec, discovery step 7): Buttondown and Beehiiv newsletters.
 *  - Buttondown: every newsletter has a feed at buttondown.com/<name>/rss.
 *  - Beehiiv: a feed exists only when the writer turns it on; Lede looks for it on the page (or at /feed)
 *    and, if there is none, says so (Kill the Newsletter can still bring it by email).
 * Neither has a public search, so search goes through the owner's own SearXNG (site search).
 */
object NewsletterPlatforms {
    private val BUTTONDOWN = Regex("^(?:https?://)?(?:www\\.)?buttondown\\.(?:com|email)/([A-Za-z0-9_-]{2,})(?:[/?#].*)?$", RegexOption.IGNORE_CASE)
    private val BUTTONDOWN_PAGES = setOf("archive", "features", "pricing", "login", "register", "blog", "docs", "about", "legal", "changelog", "api", "settings", "emails", "subscribers", "features-and-pricing", "use-cases", "customers", "comparisons", "stack", "rss")
    private val BEEHIIV = Regex("^(?:https?://)?([a-z0-9-]+)\\.beehiiv\\.com(?:[/?#].*)?$", RegexOption.IGNORE_CASE)
    private val BEEHIIV_PAGES = setOf("www", "app", "rss", "media", "blog", "help", "embeds", "product", "status", "support", "careers")

    fun buttondownName(text: String): String? = BUTTONDOWN.matchEntire(text.trim())?.groupValues?.get(1)?.takeIf { it.lowercase() !in BUTTONDOWN_PAGES }
    fun buttondownFeed(name: String) = "https://buttondown.com/$name/rss"

    fun beehiivHome(text: String): String? = BEEHIIV.matchEntire(text.trim())?.groupValues?.get(1)?.lowercase()?.takeIf { it !in BEEHIIV_PAGES }?.let { "https://$it.beehiiv.com" }

    private val feeds = ConcurrentHashMap<String, String>()
    private val FEED_LINK = Regex("https://rss\\.beehiiv\\.com/feeds/[A-Za-z0-9_-]+\\.xml")
    private val ALTERNATE = Regex("<link[^>]+type=[\"']application/(?:rss|atom)\\+xml[\"'][^>]*>", RegexOption.IGNORE_CASE)
    private val HREF = Regex("href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    private fun read(url: String, limit: Int): Pair<Int, String>? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 8_000
            setRequestProperty("User-Agent", LedeHttp.PAGE)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) code to "" else conn.inputStream.use { input ->
                val buf = ByteArray(limit)
                var n = 0
                while (n < buf.size) { val r = input.read(buf, n, buf.size - n); if (r < 0) break; n += r }
                code to String(buf, 0, n, Charsets.UTF_8)
            }
        } finally { conn.disconnect() }
    }.getOrNull()

    /** A Beehiiv newsletter's feed, or null when the writer hasn't turned one on (or it didn't answer). */
    suspend fun beehiivFeed(home: String): String? = withContext(Dispatchers.IO) {
        feeds[home]?.let { return@withContext it.ifBlank { null } }
        val page = read(home, 400_000)?.second.orEmpty()
        val found = FEED_LINK.find(page)?.value
            ?: ALTERNATE.find(page)?.value?.let { tag -> HREF.find(tag)?.groupValues?.get(1) }?.let { if (it.startsWith("/")) home + it else it }
            ?: read("$home/feed", 4_000)?.second?.takeIf { it.contains("<rss") || it.contains("<feed") }?.let { "$home/feed" }
        feeds[home] = found.orEmpty()
        found
    }

    /** A Buttondown or Beehiiv result: its feed (null: none), its page and its name. */
    class Found(val title: String, val home: String, val feed: String?)

    private fun clean(title: String) = title.substringBefore(" | ").substringBefore(" — ").substringBefore(" - Buttondown").trim()

    /** Buttondown newsletters about [term], found through the owner's SearXNG. */
    suspend fun buttondown(term: String): List<Found> =
        OwnServices.search("site:buttondown.com $term")
            .mapNotNull { r -> buttondownName(r.url)?.let { Found(clean(r.title).ifBlank { it }, "https://buttondown.com/$it", buttondownFeed(it)) } }
            .distinctBy { it.feed }.take(8)

    /** Beehiiv newsletters about [term], each checked for a feed. */
    suspend fun beehiiv(term: String): List<Found> {
        val homes = OwnServices.search("site:beehiiv.com $term")
            .mapNotNull { r -> beehiivHome(r.url)?.let { r.title to it } }
            .distinctBy { it.second }.take(8)
        val gate = Semaphore(4)
        return coroutineScope {
            homes.map { (title, home) -> async { gate.withPermit { Found(clean(title).ifBlank { home.substringAfter("//").substringBefore('.') }, home, beehiivFeed(home)) } } }.awaitAll()
        }
    }
}
