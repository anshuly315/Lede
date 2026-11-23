package me.ash.reader.brief.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.edit
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.data.BriefArticleDao

/**
 * Lede: pictures for articles whose feed sends none, after Feeder's "Enhance thumbnails from article
 * metadata". After a refresh, the newest articles without a picture (at most [MAX_PER_REFRESH], from the
 * last two days) have the start of their page read for its share picture (`og:image`, else
 * `twitter:image`), which then shows in the lists like any other. Only on Wi-Fi or another unmetered
 * network, and a page is read only once. On by default; Color & style → Lists → "Find missing pictures".
 */
object PictureFinder {
    private const val PREFS = "lede_pictures"
    private const val KEY_ON = "on"
    private const val KEY_TRIED = "tried"
    private const val MAX_PER_REFRESH = 30
    private const val READ_BYTES = 96 * 1024

    fun enabled(c: Context): Boolean = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, true)

    fun setEnabled(c: Context, on: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ON, on) }

    private val META = Regex(
        """<meta\s+[^>]*?(?:property|name)\s*=\s*["'](?:og:image(?::secure_url|:url)?|twitter:image(?::src)?)["'][^>]*?>""",
        RegexOption.IGNORE_CASE,
    )
    private val CONTENT = Regex("""content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

    /** Never throws; quietly does nothing when off, on a metered network, or offline. */
    suspend fun afterRefresh(context: Context, dao: BriefArticleDao, accountId: Int) {
        runCatching {
            if (!enabled(context) || !unmetered(context)) return
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val tried = prefs.getStringSet(KEY_TRIED, emptySet()).orEmpty().toMutableSet()
            val since = Date(System.currentTimeMillis() - 2 * 86_400_000L)
            val todo = dao.queryWithoutPicture(accountId, since, MAX_PER_REFRESH * 2).filter { it.id !in tried }.take(MAX_PER_REFRESH)
            if (todo.isEmpty()) return
            withContext(Dispatchers.IO) {
                for (a in todo) {
                    tried += a.id
                    find(a.link)?.let { dao.setPicture(a.id, it) }
                }
            }
            // Keep the "already tried" list short: the newest ids are the ones that can come back.
            prefs.edit { putStringSet(KEY_TRIED, tried.toList().takeLast(600).toSet()) }
        }
    }

    /** The page's share picture, as an absolute https/http address, or null. */
    fun find(link: String): String? = runCatching {
        val conn = (URL(link).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Lede")
            setRequestProperty("Accept", "text/html")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            if (conn.contentType?.contains("html", true) == false) return null
            val bytes = conn.inputStream.use { input ->
                val buf = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (buf.size() < READ_BYTES) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                }
                buf.toByteArray()
            }
            val head = String(bytes, Charsets.UTF_8)
            val tag = META.find(head)?.value ?: return null
            val raw = CONTENT.find(tag)?.groupValues?.get(1)?.replace("&amp;", "&")?.trim() ?: return null
            val abs = URL(conn.url, raw).toString()
            abs.takeIf { it.startsWith("http") }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun unmetered(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)
}
