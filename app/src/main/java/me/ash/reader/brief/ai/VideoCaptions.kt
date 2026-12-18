package me.ash.reader.brief.ai

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.webview.LedeYouTube
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

/**
 * Lede (owner, 18 Dec): AI summaries of a whole YouTube video, not just its description.
 *
 * [ArticleText] marks a YouTube item's text with the video's id ([mark]). The summarizer then
 * either sends the video's link to Gemini, which watches the video itself, or (other providers,
 * Pocket AI, or when Gemini can't) summarises the video's captions from [transcript].
 *
 * The captions come the way the open-source youtube-transcript-api reads them: the watch page
 * gives the player key, YouTube's player answer lists the caption tracks, and a track is plain
 * timed text. This is not an official YouTube API, so it can stop working; every failure just
 * returns null, and the summary falls back to the description as before.
 */
object VideoCaptions {
    private const val MARK_START = "<!--lede-video:"
    private const val MARK_END = "-->"
    private val MARK = Regex("<!--lede-video:([\\w-]{11})-->")
    private val API_KEY = Regex("\"INNERTUBE_API_KEY\":\\s*\"([a-zA-Z0-9_-]+)\"")
    private val CONSENT_V = Regex("name=\"v\" value=\"(.*?)\"")
    private const val TIMEOUT_MS = 25_000L
    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    /** Captions already read, by video id (a video's summary, box and questions reuse them). */
    private val kept = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 12
    }

    /** [html] marked as the text of the YouTube video at [link]; unchanged for anything else. */
    fun mark(html: String, link: String?): String {
        val id = LedeYouTube.videoId(link) ?: return html
        return MARK_START + id + MARK_END + html
    }

    /** The video id [mark] put in [html], or null. */
    fun markedId(html: String): String? = MARK.find(html.take(64))?.groupValues?.get(1)

    fun watchUrl(id: String): String = "https://www.youtube.com/watch?v=$id"

    /** The video's spoken words from its captions (its own captions first, then automatic ones), or null. */
    suspend fun transcript(id: String): String? {
        synchronized(kept) { kept[id] }?.let { return it }
        val text =
            withContext(Dispatchers.IO) {
                withTimeoutOrNull(TIMEOUT_MS) { runCatching { fetch(id) }.getOrNull() }
            }?.takeIf { it.length >= MIN_CHARS } ?: return null
        synchronized(kept) { kept[id] = text }
        return text
    }

    private fun fetch(id: String): String? {
        val tracks = tracksFromPlayer(id) ?: return null
        val track = pick(tracks) ?: return null
        val url = track.optString("baseUrl").replace("&fmt=srv3", "").takeIf { it.startsWith("https://") } ?: return null
        val xml = get(url) ?: return null
        return parse(xml)
    }

    private fun tracksFromPlayer(id: String): JSONArray? {
        var cookie: String? = null
        var html = get(watchUrl(id)) ?: return null
        // The European consent page comes first for some: agree, as a browser would, and ask again.
        if (html.contains("action=\"https://consent.youtube.com/s\"")) {
            val v = CONSENT_V.find(html)?.groupValues?.get(1) ?: return null
            cookie = "CONSENT=YES+$v"
            html = get(watchUrl(id), cookie) ?: return null
        }
        val key = API_KEY.find(html)?.groupValues?.get(1)
        if (key != null) {
            val body = JSONObject()
                .put("context", JSONObject().put("client", JSONObject().put("clientName", "ANDROID").put("clientVersion", "20.10.38")))
                .put("videoId", id)
            val request = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?key=$key")
                .apply { if (cookie != null) header("Cookie", cookie) }
                .post(body.toString().toRequestBody(JSON))
                .build()
            val answer = runCatching {
                client.newCall(request).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
            }.getOrNull()
            val tracks = answer?.let { runCatching { captionTracks(JSONObject(it)) }.getOrNull() }
            if (tracks != null) return tracks
        }
        // Older way: the tracks written into the watch page itself.
        val start = html.indexOf("\"captions\":")
        if (start < 0) return null
        val end = html.indexOf(",\"videoDetails", start).takeIf { it > start } ?: return null
        return runCatching { captionTracks(JSONObject("{" + html.substring(start, end) + "}")) }.getOrNull()
    }

    private fun captionTracks(player: JSONObject): JSONArray? =
        player.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")?.optJSONArray("captionTracks")
            ?.takeIf { it.length() > 0 }

    /** A track made by the channel beats an automatic one; English first, then the first listed. */
    private fun pick(tracks: JSONArray): JSONObject? {
        val all = (0 until tracks.length()).mapNotNull { tracks.optJSONObject(it) }
        val own = all.filter { it.optString("kind") != "asr" }
        val auto = all.filter { it.optString("kind") == "asr" }
        fun english(list: List<JSONObject>) = list.firstOrNull { it.optString("languageCode").startsWith("en") }
        return english(own) ?: own.firstOrNull() ?: english(auto) ?: auto.firstOrNull()
    }

    /** Timed text (<text> lines, or <p> lines in the newer format) as plain sentences. */
    private fun parse(xml: String): String? {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val lines = doc.select("text").ifEmpty { doc.select("p") }
        val text = lines.joinToString(" ") { el ->
            Parser.unescapeEntities(el.text(), false).let { Jsoup.parse(it).text() }
        }.replace(Regex("\\s+"), " ").trim()
        return text.ifEmpty { null }
    }

    private fun get(url: String, cookie: String? = null): String? =
        runCatching {
            val request = Request.Builder().url(url)
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36")
                .apply { if (cookie != null) header("Cookie", cookie) }
                .build()
            client.newCall(request).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        }.getOrNull()

    /** Less than this is not worth summarising instead of the description. */
    private const val MIN_CHARS = 200
}
