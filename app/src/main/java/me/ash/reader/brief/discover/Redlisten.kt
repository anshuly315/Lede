package me.ash.reader.brief.discover

import me.ash.reader.brief.accounts.secret
import me.ash.reader.brief.accounts.putSecret
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.io.IOException
import java.net.HttpURLConnection
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.net.LedeHttp
import org.json.JSONObject

/**
 * Lede (owner, 26 Dec): Redlisten (redlisten.com) has every post of a public subreddit, for whoever has a key of their own. A free
 * key reads 1,000 pages a month, so its use is counted here from what each answer says, and [RedlistenBudget] spreads it over the
 * month (owner: "free key a limit on it so something can be there as a warning or something").
 *
 * The key is kept sealed in a file of its own that no backup takes, goes only to api.redlisten.com and only in the Authorization header
 * (never in an address, where logs and exports would show it), and is in no message.
 */
internal object Redlisten {
    const val SITE = "https://app.redlisten.com"
    private const val API = "https://api.redlisten.com"
    private const val FILE = "lede_redlisten_key"
    private const val MOST_BYTES = 8 * 1024 * 1024

    class Answer(val bytes: ByteArray)

    /** It didn't read: [message] says why in words for a screen. [unknown]: it has no such subreddit. */
    class Refused(message: String, val unknown: Boolean = false) : IOException(message)

    /** What the key has used this month, as the last answer said. */
    data class Use(
        val used: Int = 0, val limit: Int = 1_000, val posts: Int = 0, val postLimit: Int = 50_000,
        /** When that was said; 0: never yet. */
        val at: Long = 0,
        /** It refuses until then (its month is used up, or too many at once). */
        val restUntil: Long = 0,
    ) {
        /** How many more pages may be read: requests left, or posts left at 50 to a page, whichever is fewer. */
        val left get() = minOf(limit - used, (postLimit - posts) / PAGE).coerceAtLeast(0)
        val share get() = maxOf(used.toFloat() / limit.coerceAtLeast(1), posts.toFloat() / postLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    const val PAGE = 50

    var key by mutableStateOf(""); private set
    /** The key was turned down: nothing more is asked with it until it is changed. */
    var turnedDown by mutableStateOf(false); private set
    var use by mutableStateOf(Use()); private set
    val hasKey get() = key.isNotBlank()

    @Volatile private var app: Context? = null
    private val two = Semaphore(2) // the free plan answers two at once

    private fun prefs() = app?.ledePrefs(FILE)

    fun init(context: Context) {
        if (app != null) return
        synchronized(this) {
            if (app != null) return
            val p = context.applicationContext.ledePrefs(FILE)
            key = p.secret("key") // Lede (audit, 26 Dec, F106): sealed
            turnedDown = p.getBoolean("turnedDown", false)
            use = Use(p.getInt("used", 0), p.getInt("limit", 1_000), p.getInt("posts", 0), p.getInt("postLimit", 50_000), p.getLong("at", 0), p.getLong("restUntil", 0))
            app = context.applicationContext
        }
    }

    internal fun readAgain(context: Context) { app = null; init(context) }

    /** A new key starts with a clean count: the first answer tells what it has used. */
    fun set(context: Context, value: String) {
        init(context)
        val clean = clean(value)
        if (clean == key && !turnedDown) return
        key = clean
        turnedDown = false
        use = Use()
        prefs()?.edit { clear(); putSecret("key", clean) }
    }

    private val AROUND = Regex("""^["'<\s]*(?:authorization\s*:\s*)?(?:bearer(?:\s+|$))?""", RegexOption.IGNORE_CASE)

    /** What was pasted, without the spaces, quotes or "Bearer" that came along ("Bearer" alone is no key). */
    internal fun clean(value: String): String = value.trim().replace(AROUND, "").trim('"', '\'', '<', '>').filter { it.code in 33..126 }

    /** What the key has used at [now]: a new month starts at nothing until an answer says otherwise. */
    fun useNow(now: Long): Use = if (use.at > 0 && RedlistenBudget.monthOf(use.at) != RedlistenBudget.monthOf(now)) use.copy(used = 0, posts = 0, restUntil = 0) else use

    /** Whether a page may be read now. */
    fun ready(now: Long): Boolean = hasKey && !turnedDown && useNow(now).let { now >= it.restUntil && it.left > 0 }

    /** The address of [path] in its API. */
    fun address(path: String) = "$API/$path"

    /** Reads one page of [url], an address of its API. */
    suspend fun ask(url: String): Answer {
        require(url.startsWith("$API/")) { "not Redlisten's address" }
        val with = key.ifBlank { throw Refused("There is no Redlisten key yet") }
        return two.withPermit { withContext(Dispatchers.IO) { Answer(get(url, with, count = true)) } }
    }

    private fun get(url: String, with: String, count: Boolean): ByteArray {
        val conn = LedeHttp.open(url, connectMs = 15_000, readMs = 30_000, headers = mapOf("Authorization" to "Bearer $with", "Accept" to "application/atom+xml, application/json"))
        conn.instanceFollowRedirects = false // the key is for this address only
        return read(conn, with, count)
    }

    /** The answer on [conn], asked for with the key [with]; [count]: what it says about the month is noted. */
    internal fun read(conn: HttpURLConnection, with: String, count: Boolean): ByteArray {
        try {
            val code = conn.responseCode
            if (count && with == key) note(conn)
            if (code in 200..299) return OpenRss.body(conn, MOST_BYTES)
            val said = runCatching { conn.errorStream?.use { LedeHttp.readCapped(it, 64 * 1024) } }.getOrNull()
            val now = System.currentTimeMillis()
            val why = whyNot(code, runCatching { JSONObject(said.orEmpty()).optJSONObject("error")?.optString("code") }.getOrNull())
            if (count && with == key) when (why) {
                Why.Key -> { turnedDown = true; prefs()?.edit { putBoolean("turnedDown", true) } }
                Why.Month -> save(use.copy(at = now, restUntil = RedlistenBudget.nextTry(now, conn.getHeaderField("Retry-After"))))
                Why.Busy -> save(use.copy(restUntil = now + OpenRss.restOf(conn.getHeaderField("Retry-After"), 60_000L).coerceAtMost(15 * 60_000L)))
                Why.Other -> if (code >= 500) save(use.copy(restUntil = now + 10 * 60_000L)) // it is down: left alone for a while
                Why.Unknown -> Unit
            }
            throw Refused(why.words(code), unknown = why == Why.Unknown)
        } finally {
            conn.disconnect()
        }
    }

    internal enum class Why {
        Key, Month, Busy, Unknown, Other;

        fun words(code: Int) = when (this) {
            Key -> "Redlisten didn't accept the key"
            Month -> "This month's free checks are used up"
            Busy -> "Redlisten asks for a short pause"
            Unknown -> "Redlisten doesn't know this subreddit"
            Other -> "Redlisten isn't answering just now ($code)"
        }
    }

    /** What an answer that isn't 2xx means. */
    internal fun whyNot(code: Int, said: String?): Why = when {
        said == "quota_exceeded" || said == "items_quota_exceeded" -> Why.Month
        code == 401 || said == "plan_required" -> Why.Key
        code == 429 -> Why.Busy
        code == 403 || code == 404 || code == 410 -> Why.Unknown // a 403 for one subreddit says nothing about the key
        else -> Why.Other
    }

    /** Its answers say what was used before this one: this one is added. */
    private fun note(conn: HttpURLConnection) {
        fun number(name: String) = conn.getHeaderField(name)?.trim()?.toIntOrNull()
        val used = number("x-quota-used") ?: return
        val was = use
        save(
            was.copy(
                used = used + 1, limit = number("x-quota-limit")?.takeIf { it > 0 } ?: was.limit,
                posts = (number("x-items-used") ?: was.posts) + PAGE, postLimit = number("x-items-limit")?.takeIf { it > 0 } ?: was.postLimit,
                at = System.currentTimeMillis(), restUntil = 0,
            ),
        )
    }

    @Synchronized
    private fun save(now: Use) {
        use = now
        prefs()?.edit { putInt("used", now.used).putInt("limit", now.limit).putInt("posts", now.posts).putInt("postLimit", now.postLimit).putLong("at", now.at).putLong("restUntil", now.restUntil) }
    }

    /** Reads the newest posts of r/space with [value], for the box where a key is added: one check. A plain sentence either way. */
    suspend fun test(value: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        runCatching {
            val with = clean(value).ifBlank { throw Refused("Paste the key first") }
            val body = two.withPermit { get("$API/r/space/new.rss?limit=10", with, count = with == key) }
            val posts = RedditPosts.feed(RedditAddress.of("https://www.reddit.com/r/space/.rss")!!, body).entries.size
            if (posts == 0) false to "Redlisten answered, but with no posts" else true to "It works: r/space's newest posts came"
        }.getOrElse { false to if (it is Refused) it.message.orEmpty() else "Redlisten can't be reached just now" }
    }
}

/** Lede (owner, 26 Dec): spreads a key's pages over the month, so that they last to its end. */
internal object RedlistenBudget {
    private const val HOUR = 60 * 60_000L
    /** The shortest time between two looks at one subreddit. */
    const val SHORTEST = 3 * HOUR
    /** From this share on the reader is told. */
    const val WARN = .8f

    private fun utc(now: Long) = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { timeInMillis = now }

    /** The month [now] is in, as a number. */
    fun monthOf(now: Long): Int = utc(now).let { it.get(Calendar.YEAR) * 12 + it.get(Calendar.MONTH) }

    /** When the next month begins. */
    fun monthEnds(now: Long): Long = utc(now).apply {
        set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, 1)
    }.timeInMillis

    /** The time between two looks at one subreddit while [pages] pages in all are read at each round of looks. */
    fun gap(now: Long, use: Redlisten.Use, pages: Int): Long {
        val left = (use.left - use.limit / 50).coerceAtLeast(1) // a few are kept for a look by hand and a search
        return maxOf(SHORTEST, (monthEnds(now) - now) * pages.coerceAtLeast(1) / left)
    }

    /** The month is used up: when to try again. As long as it says; else in a day, and at the latest when the month turns. */
    fun nextTry(now: Long, retryAfter: String?): Long =
        minOf(monthEnds(now), now + (retryAfter?.trim()?.toLongOrNull()?.let { it * 1000 }?.coerceAtLeast(HOUR) ?: (24 * HOUR)))
}
