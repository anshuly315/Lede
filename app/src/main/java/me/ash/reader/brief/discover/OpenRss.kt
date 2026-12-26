package me.ash.reader.brief.discover

import android.os.SystemClock
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (owner, 26 Dec): Open RSS (openrss.org) turns a Reddit page into a feed for anyone, without an account. It is paid for by
 * gifts, so its rules for apps are kept to the letter: Lede says its own name, asks one thing at a time with a rest between two,
 * asks nothing again before the answer's own time (max-age) is over, waits as long as it is told to, and never tries to get round
 * a limit. Who is asked and when is RedditRoutes' business; this only asks.
 */
internal object OpenRss {
    /** An answer, and for how long it is still good. */
    class Answer(val bytes: ByteArray, val goodForMs: Long) {
        /** Its time was over before it came: it is the copy from the ask before, and this ask has a newer one made. */
        val old get() = goodForMs <= 0
    }

    /** It wants no more questions at all for [ms]. */
    class Rest(val ms: Long, message: String) : IOException(message)

    /** It doesn't have this page. */
    class Gone(message: String) : IOException(message)

    /** It has trouble with this page alone ("This feed is temporarily unavailable while it recovers"): the others may well be fine. */
    class Down(message: String) : IOException(message)

    /** It is still fetching this page ("It's taking a while for this page to load"), and gives the same answer to everyone for [ms]. */
    class Slow(val ms: Long, message: String) : IOException(message)

    private const val BETWEEN = 1_500L
    private const val MOST_BYTES = 4 * 1024 * 1024
    private val turn = Mutex()
    private var last = 0L

    suspend fun ask(url: String): Answer = turn.withLock {
        val wait = last + BETWEEN - SystemClock.elapsedRealtime()
        if (last > 0 && wait > 0) delay(wait)
        try {
            withContext(Dispatchers.IO) { get(url) }
        } finally {
            last = SystemClock.elapsedRealtime()
        }
    }

    private fun get(url: String): Answer {
        val conn = LedeHttp.open(url, connectMs = 15_000, readMs = 30_000, headers = mapOf("Accept" to "application/atom+xml, application/rss+xml, application/xml"))
        try {
            return when (val code = conn.responseCode) {
                in 200..299 -> Answer(body(conn, MOST_BYTES), goodFor(conn.getHeaderField("Cache-Control"), conn.getHeaderField("Age")))
                404, 410 -> throw Gone("Open RSS has no such page")
                408 -> throw Slow(goodFor(conn.getHeaderField("Cache-Control"), conn.getHeaderField("Age")).coerceIn(60_000L, 60 * 60_000L), "Open RSS is still fetching this page")
                429 -> throw Rest(restOf(conn.getHeaderField("Retry-After"), 30 * 60_000L), "Open RSS asks for a pause")
                in 500..599 -> throw conn.getHeaderField("Retry-After")?.let { Rest(restOf(it, 5 * 60_000L), "Open RSS asks for a pause") } ?: Down("Open RSS can't read this page just now ($code)")
                else -> throw IOException("Open RSS answered $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * What is left of `max-age=1800`, in ms: less the `Age` the copy has already, as every browser counts it. Half an hour when it
     * says nothing. Its guide asks apps to wait until that time is over, and nought or less says it is over already.
     */
    internal fun goodFor(cacheControl: String?, age: String? = null): Long {
        val most = Regex("max-age=(\\d{1,8})").find(cacheControl.orEmpty())?.groupValues?.get(1)?.toLongOrNull() ?: (30 * 60L)
        return (most - (age?.trim()?.toLongOrNull() ?: 0L).coerceAtLeast(0L)) * 1000
    }

    /** `Retry-After` in ms: seconds, or a date. Between a minute and a day. */
    internal fun restOf(header: String?, otherwise: Long, now: Long = System.currentTimeMillis()): Long {
        val said = header?.trim().orEmpty()
        val ms = said.toLongOrNull()?.let { it * 1000 }
            ?: runCatching { SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply { timeZone = TimeZone.getTimeZone("GMT") }.parse(said)?.time?.minus(now) }.getOrNull()
            ?: otherwise
        return ms.coerceIn(60_000L, 24 * 60 * 60_000L)
    }

    /** The body, no longer than [most] bytes. */
    internal fun body(conn: HttpURLConnection, most: Int): ByteArray = conn.inputStream.use { input ->
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(chunk)
            if (n < 0) break
            if (out.size() + n > most) throw IOException("The answer is too long")
            out.write(chunk, 0, n)
        }
        out.toByteArray()
    }
}
