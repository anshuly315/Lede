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
    data class Show(val title: String, val author: String, val feedUrl: String, val artwork: String?, val genre: String, val language: String? = null)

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
        category = FeedCatalogue.Category.Music, region = "", language = s.language.orEmpty(), kind = FeedCatalogue.Kind.Podcast,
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
                    PodcastDirectory.Show(o.optString("title"), o.optString("author"), url, o.optString("artwork").ifBlank { o.optString("image") }.ifBlank { null }, "Podcast Index", o.optString("language").ifBlank { null }) // Lede (step 7): its language field
                }
            } finally { conn.disconnect() }
        }.getOrDefault(emptyList())
    }
}


/**
 * Lede (19 Dec, discovery step 7): a show's language, as its own feed states it (`<language>` near the top
 * of every podcast feed). Only the first 16 KB is read; answers are kept for the session.
 */
object PodcastLanguage {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val TAG = Regex("<(?:language|itunes:language|dc:language)>\\s*(?:<!\\[CDATA\\[)?\\s*([A-Za-z]{2,3})", RegexOption.IGNORE_CASE) // CDATA: Spotify/Anchor feeds

    suspend fun of(feedUrl: String): String? = withContext(Dispatchers.IO) {
        cache[feedUrl]?.let { return@withContext it.ifBlank { null } }
        val found = runCatching {
            // Redirects between http and https are followed by hand (HttpURLConnection won't).
            var address = feedUrl
            var conn: HttpURLConnection
            var hops = 0
            while (true) {
                conn = (URL(address).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000; readTimeout = 8_000; instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Lede/1.0 (Android)")
                }
                val code = conn.responseCode
                val next = conn.getHeaderField("Location")
                if (code in 300..399 && next != null && hops++ < 4) { conn.disconnect(); address = URL(URL(address), next).toString(); continue }
                break
            }
            try {
                if (conn.responseCode !in 200..299) null else conn.inputStream.use { input ->
                    val buf = ByteArray(16_384)
                    var n = 0
                    while (n < buf.size) { val r = input.read(buf, n, buf.size - n); if (r < 0) break; n += r }
                    TAG.find(String(buf, 0, n, Charsets.UTF_8))?.groupValues?.get(1)?.lowercase(Locale.ROOT)
                }
            } finally { conn.disconnect() }
        }.getOrNull()
        cache[feedUrl] = found.orEmpty()
        found
    }
}

/**
 * Lede (19 Dec, step 7): for a show whose feed states no language, a guess from the script of its name and
 * description: the languages written in it (Devanagari: Hindi or Marathi…), "latin" for Latin letters only,
 * or null when it can't tell.
 */
object ScriptGuess {
    private val SCRIPTS = listOf(
        Character.UnicodeScript.DEVANAGARI to setOf("hi", "mr", "ne"), Character.UnicodeScript.BENGALI to setOf("bn", "as"),
        Character.UnicodeScript.TAMIL to setOf("ta"), Character.UnicodeScript.TELUGU to setOf("te"), Character.UnicodeScript.MALAYALAM to setOf("ml"),
        Character.UnicodeScript.GUJARATI to setOf("gu"), Character.UnicodeScript.GURMUKHI to setOf("pa"), Character.UnicodeScript.KANNADA to setOf("kn"),
        Character.UnicodeScript.ARABIC to setOf("ar", "ur", "fa"), Character.UnicodeScript.HAN to setOf("zh", "ja"), Character.UnicodeScript.HIRAGANA to setOf("ja"),
        Character.UnicodeScript.KATAKANA to setOf("ja"), Character.UnicodeScript.HANGUL to setOf("ko"), Character.UnicodeScript.CYRILLIC to setOf("ru", "uk"),
        Character.UnicodeScript.GREEK to setOf("el"), Character.UnicodeScript.HEBREW to setOf("he"), Character.UnicodeScript.THAI to setOf("th"),
    ).toMap()
    /** Languages written in Latin letters (others have their own script). */
    private val NON_LATIN = SCRIPTS.values.flatten().toSet()

    fun of(text: String): Set<String>? {
        val counts = HashMap<Character.UnicodeScript, Int>()
        text.codePoints().forEach { cp -> if (Character.isLetter(cp)) runCatching { Character.UnicodeScript.of(cp) }.getOrNull()?.let { counts.merge(it, 1, Int::plus) } }
        val top = counts.filterKeys { it != Character.UnicodeScript.COMMON && it != Character.UnicodeScript.INHERITED }.maxByOrNull { it.value }?.key ?: return null
        return SCRIPTS[top] ?: if (top == Character.UnicodeScript.LATIN) setOf("latin") else null
    }

    /** Whether a show with no stated language may be in one of [langs], judged by its script. */
    fun mayBe(text: String, langs: Set<String>): Boolean {
        val guess = of(text) ?: return true
        return if ("latin" in guess) langs.any { it !in NON_LATIN } else guess.any { it in langs }
    }
}

/** Lede (19 Dec, step 7): the languages the Podcasts tab keeps (empty: any). Starts from Places & languages. */
object PodcastLanguageChoice {
    var chosen by androidx.compose.runtime.mutableStateOf<Set<String>?>(null)
    fun langs(c: android.content.Context): Set<String> = chosen ?: Places.savedLangs(c)?.map { Places.base(it) }?.toSet().orEmpty()
}
