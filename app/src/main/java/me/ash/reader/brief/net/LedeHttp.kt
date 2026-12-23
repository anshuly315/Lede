package me.ash.reader.brief.net

import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Lede (owner, 24 Dec, pick 16): twenty files each opened their own connection, and between them Lede told sites
 * thirteen different names for itself. The plain requests go through here now, with three names:
 *
 * - [APP]: for services with an API, which ask an app to say who it is (Wikimedia, Apple's podcast directory,
 *   Lemmy, Stack Exchange, Europe PMC…).
 * - [PAGE]: for ordinary web pages, many of which refuse anything that does not begin like a browser. It still
 *   says Lede, so no site is told Lede is something else.
 * - [BROWSER]: see its note.
 *
 * Left as they were, on purpose: YouTube's search (it answers a desktop browser differently, and its reader expects
 * that page), Reddit (its rules ask for a name in its own form: RedditKey.UA), the sync and feed fetching (OkHttp,
 * with the build's own name for it), and the web view's requests, which carry the web view's name.
 */
object LedeHttp {
    const val APP = "Lede/1.0 (RSS reader; https://github.com/anshuly315/Lede)"
    const val PAGE = "Mozilla/5.0 (Linux; Android 14) Lede/1.0"

    /**
     * For the few readers that need the very page a phone's browser is given: a web page someone pasted, a site's
     * sitemap, a public Telegram channel's page. One name for all of them (there were six, a version apart).
     */
    const val BROWSER = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    /** A connection to [url] with Lede's name and timeouts set; the caller reads it and disconnects it. */
    fun open(
        url: String,
        agent: String = APP,
        connectMs: Int = 12_000,
        readMs: Int = 15_000,
        headers: Map<String, String> = emptyMap(),
    ): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = connectMs
        readTimeout = readMs
        setRequestProperty("User-Agent", agent)
        headers.forEach { (name, value) -> setRequestProperty(name, value) }
    }

    /** The body of a 2xx answer as text (gzip is read when [gzip] asks for it), or null on any failure. */
    fun text(
        url: String,
        agent: String = APP,
        connectMs: Int = 12_000,
        readMs: Int = 15_000,
        headers: Map<String, String> = emptyMap(),
        gzip: Boolean = false,
    ): String? {
        val conn = try {
            open(url, agent, connectMs, readMs, if (gzip) headers + ("Accept-Encoding" to "gzip") else headers)
        } catch (_: Exception) {
            return null
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else {
                val raw = conn.inputStream
                val stream = if (conn.contentEncoding.orEmpty().contains("gzip", ignoreCase = true)) GZIPInputStream(raw) else raw
                stream.bufferedReader().use { it.readText() }
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
