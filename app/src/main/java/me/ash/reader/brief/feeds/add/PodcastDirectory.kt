package me.ash.reader.brief.feeds.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Lede (owner, 6 Dec): finds podcasts the way GlassCast does (GlassCast for Android, PodcastSearch.kt,
 * GPL-3.0, github.com/anixitea/GlassCast-for-Android): Apple's podcast directory, asked in the phone's own
 * country store so local shows are found too, and its top charts for the Podcasts page.
 */
object PodcastDirectory {
    data class Show(val title: String, val author: String, val feedUrl: String, val artwork: String?, val genre: String)

    private fun get(url: String): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "Lede/1.0 (Android)")
        }
        return try {
            if (conn.responseCode !in 200..299) null else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Lede (owner, 19 Dec): set by Places & languages ("Podcasts in India"); null: the phone's own country. */
    @Volatile var countryOverride: String? = null
    private fun country() = countryOverride ?: Locale.getDefault().country.ifBlank { "US" }

    private fun shows(body: String?): List<Show> {
        val results = runCatching { JSONObject(body ?: return emptyList()).optJSONArray("results") }.getOrNull() ?: return emptyList()
        val seen = HashSet<String>() // Apple lists the same show twice often enough
        return buildList {
            for (i in 0 until results.length()) {
                val o = results.optJSONObject(i) ?: continue
                val feed = o.optString("feedUrl")
                if (feed.isBlank() || !seen.add(feed)) continue
                add(Show(
                    o.optString("collectionName").ifBlank { o.optString("trackName") },
                    o.optString("artistName"),
                    feed,
                    o.optString("artworkUrl600").ifBlank { o.optString("artworkUrl100") }.ifBlank { null },
                    o.optString("primaryGenreName"),
                ))
            }
        }
    }

    /**
     * Shows whose name, host or subject matches [term]. Lede (owner, 8 Dec): Apple first; with a Podcast
     * Index key (Advanced → Add feeds), Podcast Index adds indie shows and matches on descriptions,
     * so a topic ("sleep and the brain") finds shows too.
     */
    suspend fun search(term: String): List<Show> = withContext(Dispatchers.IO) {
        if (term.isBlank()) return@withContext emptyList()
        val q = URLEncoder.encode(term.trim(), "UTF-8")
        val apple = shows(get("https://itunes.apple.com/search?media=podcast&entity=podcast&limit=30&country=${country()}&term=$q"))
        val index = PodcastIndex.search(term).filter { s -> apple.none { it.feedUrl == s.feedUrl } }
        apple + index
    }

    /** The country's top shows (the chart has no feed addresses, so they are looked up in one request). */
    suspend fun top(limit: Int = 30): List<Show> = withContext(Dispatchers.IO) {
        val body = get("https://itunes.apple.com/${country().lowercase(Locale.ROOT)}/rss/toppodcasts/limit=$limit/json") ?: return@withContext emptyList()
        val entries = runCatching { JSONObject(body).optJSONObject("feed")?.optJSONArray("entry") }.getOrNull() ?: return@withContext emptyList()
        val ids = (0 until entries.length()).mapNotNull { i ->
            entries.optJSONObject(i)?.optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id")?.takeIf { it.isNotBlank() }
        }
        if (ids.isEmpty()) return@withContext emptyList()
        val found = shows(get("https://itunes.apple.com/lookup?id=" + ids.joinToString(",")))
        found // lookup keeps Apple's chart order closely enough for a list of suggestions
    }

    fun entryOf(s: Show) = FeedCatalogue.Entry(
        title = s.title, url = s.feedUrl, desc = listOf(s.author, s.genre).filter { it.isNotBlank() }.joinToString(" · "),
        category = FeedCatalogue.Category.Music, region = "", language = "", kind = FeedCatalogue.Kind.Podcast,
        image = s.artwork, // Lede (owner, 6 Dec): podcast results showed only a letter
    )
}


/**
 * Lede (owner, 8 Dec): Podcast Index (podcastindex.org), the open podcast directory. It needs a free
 * key and secret, which the reader adds in Advanced → Add feeds; without them it is skipped.
 */
object PodcastIndex {
    var key by androidx.compose.runtime.mutableStateOf(""); private set
    var secret by androidx.compose.runtime.mutableStateOf(""); private set
    private var ready = false
    fun init(context: android.content.Context) {
        if (ready) return
        val p = context.applicationContext.getSharedPreferences("lede_podcast_index", android.content.Context.MODE_PRIVATE)
        key = p.getString("key", "").orEmpty(); secret = p.getString("secret", "").orEmpty(); ready = true
    }
    fun set(context: android.content.Context, newKey: String, newSecret: String) {
        key = newKey.trim(); secret = newSecret.trim(); ready = true
        context.applicationContext.getSharedPreferences("lede_podcast_index", android.content.Context.MODE_PRIVATE).edit()
            .putString("key", key).putString("secret", secret).apply()
    }
    val configured get() = key.isNotBlank() && secret.isNotBlank()

    fun search(term: String): List<PodcastDirectory.Show> {
        if (!configured) return emptyList()
        return runCatching {
            val time = (System.currentTimeMillis() / 1000).toString()
            val hash = java.security.MessageDigest.getInstance("SHA-1").digest((key + secret + time).toByteArray()).joinToString("") { "%02x".format(it) }
            val conn = (URL("https://api.podcastindex.org/api/1.0/search/byterm?max=25&q=" + URLEncoder.encode(term.trim(), "UTF-8")).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000; readTimeout = 15_000
                setRequestProperty("User-Agent", "Lede/1.0 (Android)")
                setRequestProperty("X-Auth-Key", key)
                setRequestProperty("X-Auth-Date", time)
                setRequestProperty("Authorization", hash)
            }
            try {
                val feeds = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("feeds") ?: return emptyList()
                List(feeds.length()) { i -> feeds.getJSONObject(i) }.mapNotNull { o ->
                    val url = o.optString("url").ifBlank { null } ?: return@mapNotNull null
                    PodcastDirectory.Show(o.optString("title"), o.optString("author"), url, o.optString("artwork").ifBlank { o.optString("image") }.ifBlank { null }, "Podcast Index")
                }
            } finally { conn.disconnect() }
        }.getOrDefault(emptyList())
    }
}
