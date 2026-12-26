package me.ash.reader.brief.discover

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndFeedImpl
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.feeds.add.NewsBlurCatalogue
import org.json.JSONObject

/**
 * Lede (owner, 26 Dec: "you go ahead with build for both"). Reddit has closed every way in for an app without an account: its
 * RSS (17 Nov 2026), its logged-out pages, and new app keys (31 Oct). Two services still bring its posts, and Lede uses both:
 *
 * - **Open RSS** (openrss.org): no account. Three posts at a time, a few times a day (see [missed]).
 * - **Redlisten** (redlisten.com): the reader's own free key, 1,000 requests a month. Every post.
 *
 * Every subreddit starts on Open RSS. One that posts faster than Open RSS brings them is marked busy and is read through Redlisten
 * once there is a key ("Read through: Automatic"); the feed's own sheet can choose by hand. A feed keeps its
 * `https://www.reddit.com/r/name/.rss` address whichever service reads it, so its folder, history, stars and OPML stay.
 *
 * This file decides who is asked and when, and remembers. [OpenRss] and [Redlisten] do the asking, [RedditPosts] reads the answers.
 */
object RedditRoutes {
    enum class Service(val label: String) { OpenRss("Open RSS"), Redlisten("Redlisten") }
    enum class Choice(val label: String) { Automatic("Automatic"), OpenRss("Open RSS"), Redlisten("Redlisten") }

    /** What Lede remembers about one Reddit address it reads. Times are in ms. */
    internal data class Place(
        val choice: Choice = Choice.Automatic,
        /** It posts faster than Open RSS brings them. */
        val busy: Boolean = false,
        /** Goes up with every look of Open RSS that missed posts, and down with every one that didn't. */
        val holes: Int = 0,
        /** Open RSS: when it made its last copy, the time of the newest post in it, and when it may be asked again. */
        val openMade: Long = 0, val openNewest: Long = 0, val openNext: Long = 0,
        /** Redlisten: when it was asked last, its newest post's time then, and how many requests that took. */
        val redAt: Long = 0, val redNewest: Long = 0, val redPages: Int = 1,
        /** Who brought the last posts, and when. */
        val by: Service? = null, val byAt: Long = 0,
        /** When it was last wanted (a refresh, a look), and since when it is wanted without a break of days. */
        val wanted: Long = 0, val since: Long = 0,
        /** Open RSS has no such page, or it came back empty: it isn't asked for it again until then. [down]: it has trouble with it. */
        val goneUntil: Long = 0, val down: Boolean = false,
        /** Open RSS was asked so many times in a row and still had the same copy, more than a day old. */
        val stuck: Int = 0,
        /** How many times running each service had nothing for it (misspelt, private, closed): it is asked for less and less. */
        val openEmpty: Int = 0, val redEmpty: Int = 0,
        /** "Keep as it is" was tapped: the note about missed posts stays away. */
        val kept: Boolean = false,
        /** Even Redlisten can't bring all of it: its newest page is read at each look, and no more. */
        val flood: Boolean = false,
    ) {
        fun json(): String = JSONObject().put("c", choice.name).put("busy", busy).put("holes", holes)
            .put("om", openMade).put("ot", openNewest).put("on", openNext)
            .put("ra", redAt).put("rn", redNewest).put("rp", redPages).put("by", by?.name.orEmpty()).put("ba", byAt)
            .put("w", wanted).put("s", since).put("g", goneUntil).put("d", down).put("st", stuck).put("k", kept).put("f", flood).put("oe", openEmpty).put("re", redEmpty).toString()

        companion object {
            fun of(text: String): Place? = runCatching {
                val o = JSONObject(text)
                Place(
                    Choice.entries.firstOrNull { it.name == o.optString("c") } ?: Choice.Automatic, o.optBoolean("busy"), o.optInt("holes"),
                    o.optLong("om"), o.optLong("ot"), o.optLong("on"),
                    o.optLong("ra"), o.optLong("rn"), o.optInt("rp", 1),
                    Service.entries.firstOrNull { it.name == o.optString("by") }, o.optLong("ba"), o.optLong("w"), o.optLong("s"),
                    o.optLong("g"), o.optBoolean("d"), o.optInt("st"), o.optInt("oe"), o.optInt("re"), o.optBoolean("k"), o.optBoolean("f"),
                )
            }.getOrNull()
        }
    }

    private const val FILE = "lede_reddit_routes"
    private const val OPEN_WAIT = "openWait"
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR
    /** Open RSS sees only so many of a subreddit's posts, the newest, at each of its looks. */
    private const val AT_ONCE = 3
    /** So many looks that missed posts make a subreddit busy, and as many that didn't make it quiet again. No more than [HOLES] are counted. */
    private const val BUSY = 2
    private const val HOLES = 4
    /** What Open RSS can bring in a day: a handful of looks, three posts at each. */
    private const val A_DAY = 12
    /** So many asks in a row with the same old copy: Open RSS isn't making a newer one. */
    private const val STUCK = 2
    private const val FORGET = 60 * DAY

    // What the tests put their own in place of.
    internal var clock: () -> Long = System::currentTimeMillis
    internal var askOpenRss: suspend (String) -> OpenRss.Answer = OpenRss::ask
    internal var askRedlisten: suspend (String) -> Redlisten.Answer = Redlisten::ask
    internal var rest: suspend (Long) -> Unit = { delay(it) }

    @Volatile private var app: Context? = null
    private val places = ConcurrentHashMap<String, Place>()
    private val turns = ConcurrentHashMap<String, Mutex>()
    /** Open RSS asked for a rest until then (a 429, or a fault of its own). */
    @Volatile private var openWait = 0L
    /** Goes up with every change, so what is on screen follows. */
    var version by mutableIntStateOf(0); private set

    fun init(context: Context) {
        if (app != null) return
        synchronized(this) {
            if (app != null) return
            val p = context.applicationContext.ledePrefs(FILE)
            p.all.forEach { (k, v) -> if (k.startsWith("p ") && v is String) Place.of(v)?.let { places[k.drop(2)] = it } }
            openWait = p.getLong(OPEN_WAIT, 0)
            app = context.applicationContext
        }
    }

    internal fun readAgain(context: Context) { app = null; places.clear(); init(context) }

    private fun prefs() = app?.ledePrefs(FILE)

    internal fun placeOf(key: String): Place = places[key] ?: Place()

    @Synchronized
    private fun change(key: String, how: (Place) -> Place): Place {
        val now = how(placeOf(key))
        places[key] = now
        prefs()?.edit { putString("p $key", now.json()) }
        version++
        return now
    }

    // ---- For the screens ----

    /** What is wrong with reading a subreddit through Open RSS, which a key would put right. */
    enum class Trouble {
        /** It posts faster than Open RSS brings them. */
        Misses,
        /** Open RSS has no newer copy than one of days ago, however often it is asked (r/india, on 26 Dec 2026: one of 8 November). */
        Stuck,
        /** Open RSS can't read it at the moment (r/cricket and r/medicine, on the same day). */
        Down,
    }

    /** How [url] is read, in the words its sheet and the Reddit page use. */
    class Reading internal constructor(
        val name: String, val choice: Choice, val busy: Boolean, val by: Service?, val at: Long, val next: Long, val offers: List<Choice>, val kept: Boolean, val flood: Boolean,
        /** What it lacks as it is read now, if anything. */
        val trouble: Trouble?,
        /** When Open RSS made the copy that is shown; 0 when the posts aren't Open RSS's. */
        val made: Long,
    ) {
        /** The copy that is shown is more than a day old, as Open RSS has of a subreddit that nobody asks for. */
        fun old(now: Long) = made > 0 && now - made > DAY
    }

    /** Whether [url]'s last posts are only some of those there were (Open RSS's), so that nothing can be counted from them. */
    fun onlySome(context: Context, url: String): Boolean = reading(context, url)?.by == Service.OpenRss

    /** Whether either service reads [url]: subreddits and people, not searches or comments. */
    fun covers(url: String): Boolean = RedditAddress.of(url)?.let { it.openRss != null || it.redlisten != null } == true

    /** How [url] is read now; null for an address neither service reads. */
    fun reading(context: Context, url: String): Reading? {
        init(context)
        val address = RedditAddress.of(url) ?: return null
        if (address.openRss == null && address.redlisten == null) return null
        val p = placeOf(address.key)
        val now = clock()
        val down = p.down && (p.by != Service.Redlisten || now - p.byAt > DAY)
        val next = when {
            down -> maxOf(p.goneUntil, openWait)
            p.by == null -> maxOf(if (p.openEmpty > 0) p.goneUntil else 0L, openWait).takeIf { it > now } ?: 0L
            // Redlisten may have stood in for an old copy only (inPlaceOfAnOldCopy).
            p.by == Service.Redlisten && (p.choice == Choice.Redlisten || (p.choice == Choice.Automatic && p.busy) || address.openRss == null) -> p.redAt + gap(now)
            else -> p.openNext
        }
        val trouble = when {
            down -> Trouble.Down
            p.by == Service.OpenRss && p.stuck >= STUCK -> Trouble.Stuck
            p.busy && p.by != Service.Redlisten -> Trouble.Misses
            else -> null
        }
        val offers = buildList { add(Choice.Automatic); if (address.openRss != null) add(Choice.OpenRss); if (address.redlisten != null) add(Choice.Redlisten) }
        return Reading(address.name, p.choice, p.busy, p.by, p.byAt, next, offers, p.kept, p.flood, trouble, if (p.by == Service.OpenRss) p.openMade else 0L)
    }

    /**
     * There are no posts of it for now, and the reason passes by itself: Open RSS is still fetching them, or wants a pause. [until]:
     * when it can be asked again.
     */
    class NotYet(val until: Long, message: String) : IOException(message)

    /**
     * The subreddit at [url] as a feed without posts, when Lede's own list of 6,600 has it: it can be followed before Open RSS has
     * fetched it (which is what happens with most that nobody asked it for lately), and its posts come with a refresh. Null for a name
     * the list doesn't have: that one may be misspelt.
     */
    suspend fun withoutPosts(context: Context, url: String): SyndFeed? {
        val address = RedditAddress.of(url) ?: return null
        val known = NewsBlurCatalogue.all(context).firstOrNull { it.kind == FeedCatalogue.Kind.Reddit && it.title.equals(address.name, ignoreCase = true) } ?: return null
        return SyndFeedImpl().apply { feedType = "atom_1.0"; title = known.title; link = address.site; description = ""; entries = emptyList() }
    }

    /** When the first posts of [url] can come, "in about 20 minutes", while there are none; null when there is nothing to wait for. */
    fun postsCome(context: Context, url: String): String? = reading(context, url)?.takeIf { it.by == null && it.next > clock() }?.let { inAbout(it.next - clock()) }

    /** [ms] from now in words, never less than it is. */
    internal fun inAbout(ms: Long): String {
        val minutes = ((ms + MINUTE - 1) / MINUTE).coerceAtLeast(2)
        return when {
            minutes <= 10 -> "in about $minutes minutes"
            minutes <= 50 -> "in about ${(minutes + 4) / 5 * 5} minutes"
            minutes <= 60 -> "in about an hour"
            else -> "in about ${(minutes + 59) / 60} hours"
        }
    }

    fun choose(context: Context, url: String, choice: Choice) {
        init(context)
        val address = RedditAddress.of(url) ?: return
        change(address.key) { it.copy(choice = choice) }
    }

    /** "Keep as it is": no more word about the posts it misses. */
    fun keepAsItIs(context: Context, url: String) {
        init(context)
        RedditAddress.of(url)?.let { a -> change(a.key) { it.copy(kept = true) } }
    }

    /** How long Lede waits between two looks through Redlisten, so the month's requests last. */
    fun gap(now: Long): Long = RedlistenBudget.gap(now, Redlisten.use, sharing(now))

    /**
     * What shares the key's requests now, counted by how many requests each look takes. A subreddit that was only looked at in
     * Add feeds doesn't count: one that is followed is wanted again and again, for hours.
     */
    private fun sharing(now: Long): Int = places.values.filter {
        now - it.wanted < 3 * DAY && it.wanted - it.since > 2 * HOUR &&
            (it.choice == Choice.Redlisten || (it.choice == Choice.Automatic && it.busy) || (it.by == Service.Redlisten && now - it.byAt < DAY))
    }.sumOf { it.redPages }.coerceAtLeast(1)

    // ---- Reading ----

    /** The posts at [url], newest first: asked for now, or the last answer while its service wants no new question yet. */
    suspend fun read(url: String): SyndFeed = withContext(Dispatchers.IO) {
        val address = RedditAddress.of(url) ?: throw IOException("Not a Reddit address Lede can read")
        turns.getOrPut(address.key) { Mutex() }.withLock {
            val now = clock()
            tidy(now)
            val place = change(address.key) { it.copy(wanted = now, since = if (it.since == 0L || now - it.wanted > 3 * DAY) now else it.since) }
            val plan = plan(place.choice, place.busy, address.openRss != null, address.redlisten != null && Redlisten.ready(now))
            if (plan.isEmpty()) throw IOException(if (address.search) "Reddit's search can only be followed with a Reddit app key" else "Neither Open RSS nor Redlisten has this Reddit page as a feed")
            var why: Exception? = null
            for (service in plan) {
                try {
                    if (service == Service.Redlisten) return@withLock throughRedlisten(address, now)
                    val feed = throughOpenRss(address, now)
                    return@withLock (if (plan.last() == Service.Redlisten) inPlaceOfAnOldCopy(address, now) else null) ?: feed
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (why == null) why = e
                }
            }
            // Nobody answered. A service that is down for some hours is not a feed that has failed: the last posts stay.
            plan.mapNotNull { s -> kept(address.key, s)?.takeIf { it.exists() && now - it.lastModified() < DAY } }.sortedByDescending { it.lastModified() }
                .firstNotNullOfOrNull { f -> runCatching { keptPosts(address, f) }.getOrNull()?.takeIf { it.entries.isNotEmpty() } }
                ?: throw why ?: IOException("Reddit's posts can't be read just now")
        }
    }

    /**
     * Who is asked, in order. A choice made by hand is kept: "Open RSS" never spends the key's requests; "Redlisten" still has
     * Open RSS behind it, which costs nothing, for when the key can't be used.
     */
    internal fun plan(choice: Choice, busy: Boolean, openRss: Boolean, redlisten: Boolean): List<Service> {
        val first = choice == Choice.Redlisten || (choice == Choice.Automatic && busy)
        return listOfNotNull(
            Service.Redlisten.takeIf { redlisten && (first || !openRss) && choice != Choice.OpenRss },
            Service.OpenRss.takeIf { openRss },
            Service.Redlisten.takeIf { redlisten && openRss && !first && choice != Choice.OpenRss },
        )
    }

    private suspend fun throughOpenRss(address: RedditAddress, now: Long): SyndFeed {
        val place = placeOf(address.key)
        val file = kept(address.key, Service.OpenRss)
        // Its rules: an answer is good for as long as it says (max-age), and after "too many" it is left alone.
        if (now < maxOf(place.openNext, openWait) && file != null && file.exists()) return keptPosts(address, file)
        if (now < openWait) throw resting(now)
        if (now < place.goneUntil) throw if (place.down) IOException(cannotRead(address)) else if (place.openEmpty > 0) nothingYet(address, now) else IOException("Open RSS has no ${address.name}. Is the name right?")
        var answer = openRssSays(address, now)
        var feed = RedditPosts.feed(address, answer.bytes)
        // An address nobody asked it for before comes back empty, with "ask again in 3 seconds": it is being fetched.
        var tries = 0
        while (feed.entries.isEmpty() && answer.goodForMs <= MINUTE && ++tries <= 3) {
            rest(4_000)
            answer = openRssSays(address, now)
            feed = RedditPosts.feed(address, answer.bytes)
        }
        // A copy that is past its own time is the one from the ask before; the newer one is there a moment later. Without this
        // second ask a subreddit would always be two looks behind.
        if (feed.entries.isNotEmpty() && answer.old) {
            rest(3_000)
            try {
                val newer = openRssSays(address, now)
                RedditPosts.feed(address, newer.bytes).takeIf { it.entries.isNotEmpty() }?.let { feed = it; answer = newer }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The first answer is good enough.
            }
        }
        if (feed.entries.isEmpty()) {
            change(address.key) { it.copy(openEmpty = it.openEmpty + 1, goneUntil = now + again(it.openEmpty), down = false) }
            throw nothingYet(address, now)
        }
        val times = feed.entries.mapNotNull { it.publishedDate?.time }
        val made = minOf(feed.publishedDate?.time ?: now, now) // when it looked at Reddit
        val missed = if (address.newestFirst) missed(place.openNewest, place.openMade, times, made) else null
        val rushes = address.newestFirst && place.openMade == 0L && rushes(times, made)
        change(address.key) {
            val holes = when {
                rushes -> BUSY
                missed == true -> (it.holes + 1).coerceAtMost(HOLES)
                missed == false -> (it.holes - 1).coerceAtLeast(0)
                else -> it.holes
            }
            it.copy(
                holes = holes, busy = if (it.busy) holes > 0 else holes >= BUSY, openMade = made, openNewest = times.maxOrNull() ?: 0L, goneUntil = 0, down = false, openEmpty = 0,
                stuck = if (made == it.openMade && now - made > DAY) it.stuck + 1 else 0,
                openNext = now + answer.goodForMs.coerceIn(10 * MINUTE, DAY), by = Service.OpenRss, byAt = now,
            )
        }
        keep(file, answer.bytes)
        return feed
    }

    /** Asks Open RSS once, and remembers it when it wants a rest, hasn't got the page or can't read it. */
    private suspend fun openRssSays(address: RedditAddress, now: Long): OpenRss.Answer = try {
        askOpenRss(address.openRss!!)
    } catch (e: OpenRss.Rest) {
        restOpenRss(now + e.ms)
        throw resting(now)
    } catch (e: OpenRss.Slow) {
        change(address.key) { it.copy(openEmpty = it.openEmpty + 1, goneUntil = now + maxOf(e.ms, again(it.openEmpty)), down = false) }
        throw nothingYet(address, now)
    } catch (e: OpenRss.Gone) {
        change(address.key) { it.copy(goneUntil = now + 6 * HOUR, down = false) }
        throw IOException("Open RSS has no ${address.name}. Is the name right?")
    } catch (e: OpenRss.Down) {
        change(address.key) { it.copy(openEmpty = it.openEmpty + 1, goneUntil = now + again(it.openEmpty), down = true) }
        throw IOException(cannotRead(address))
    } catch (e: SocketTimeoutException) {
        restOpenRss(now + 5 * MINUTE) // it hangs: the subreddits behind this one needn't each wait for the same
        throw IOException("Open RSS isn't answering just now")
    }

    private fun restOpenRss(until: Long) {
        openWait = until
        prefs()?.edit { putLong(OPEN_WAIT, until) }
    }

    private fun cannotRead(address: RedditAddress) = "Open RSS can't read ${address.name} just now"

    /** It answers the same for a name that doesn't exist and for a subreddit it is still fetching (some minutes for r/medicine, twenty for r/astronomy, 26 Dec). */
    private fun nothingYet(address: RedditAddress, now: Long) =
        placeOf(address.key).goneUntil.let { NotYet(it, "Open RSS has no posts of ${address.name} yet. If the name is right, try again ${inAbout(it - now)}") }

    private fun resting(now: Long) = NotYet(openWait, "Open RSS can't be asked just now. Try again ${inAbout(openWait - now)}")

    /** How long a page that had nothing is left alone after [times] tries: 2 minutes, 8, half an hour, two hours, six. */
    private fun again(times: Int): Long = ((2 * MINUTE) shl (2 * times.coerceAtMost(4))).coerceAtMost(6 * HOUR)

    /**
     * Whether posts were missed between two looks of Open RSS. At each look it sees only the three newest posts of a subreddit
     * and puts them before the ones it had. On 26 Dec 2026 r/worldnews came as 23:01 22:56 22:40, 17:57 17:56 17:56, 11:56 11:12
     * 11:10 and so on: ten of the fifty posts there were. So the posts of the answer before are in the next one whatever was
     * missed, and say nothing. What tells is a look that brought three new posts or more ([times], ms, made at [made]) with a
     * longer break behind them, back to the [newest] of the answer before, than the three newest took to come. Null when it can't
     * be told: the first answer, the same copy again ([before] is when the one before was made), or more than a day between them
     * (the phone was off).
     */
    internal fun missed(newest: Long, before: Long, times: List<Long>, made: Long): Boolean? {
        if (before == 0L || made <= before || made - before > 26 * HOUR) return null
        val fresh = times.filter { it > newest }.sortedDescending()
        return fresh.size >= AT_ONCE && fresh.last() - newest > fresh[0] - fresh[AT_ONCE - 1]
    }

    /** Whether three posts ([times], ms) came in the hour before Open RSS looked for the first time: most of the next hours' are missed at that pace. */
    internal fun rushes(times: List<Long>, made: Long): Boolean = times.size >= AT_ONCE && made - times.sortedDescending()[AT_ONCE - 1] < HOUR

    /**
     * Redlisten's posts in place of a copy that Open RSS made days ago: nobody had asked it for this subreddit, and its next look
     * is some time away. Asked for once a day at most, as the subreddit may just be that quiet; until then the last answer stands
     * in. One that turns out to post more than Open RSS brings is Redlisten's from then on, like any busy one. Null when the copy
     * is a fresh one, or Redlisten can't help.
     */
    private suspend fun inPlaceOfAnOldCopy(address: RedditAddress, now: Long): SyndFeed? {
        val place = placeOf(address.key)
        if (now - place.openMade <= DAY) return null
        return try {
            if (now - place.redAt > DAY) throughRedlisten(address, now).also { feed ->
                val day = feed.entries.count { now - (it.publishedDate?.time ?: 0L) < DAY }
                if (day > A_DAY) change(address.key) { it.copy(busy = true, holes = BUSY) }
            }
            else kept(address.key, Service.Redlisten)?.takeIf { it.exists() && place.redAt > place.openMade }?.let { keptPosts(address, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun throughRedlisten(address: RedditAddress, now: Long): SyndFeed {
        val place = placeOf(address.key)
        val file = kept(address.key, Service.Redlisten)
        fun nothing(): Nothing = throw IOException("Redlisten has no posts of ${address.name}. Is the name right?")
        if (now < place.redAt + (gap(now) shl place.redEmpty.coerceAtMost(5))) {
            if (place.redEmpty > 0) nothing()
            if (file != null && file.exists()) return keptPosts(address, file)
        }
        val answer = try {
            askRedlisten(address.redlisten!! + "?limit=$PAGE")
        } catch (e: Redlisten.Refused) {
            if (e.unknown) change(address.key) { it.copy(redAt = now, redEmpty = it.redEmpty + 1) }
            throw e
        }
        val feed = RedditPosts.feed(address, answer.bytes)
        if (feed.entries.isEmpty()) { change(address.key) { it.copy(redAt = now, redEmpty = it.redEmpty + 1) }; nothing() } // it answers 200 and nothing for a name it doesn't know
        keep(file, answer.bytes)
        file?.let(::further)?.forEach { it.delete() }
        var pages = 1
        val first = feed.entries.mapNotNull { it.publishedDate?.time }
        // A subreddit that fills three pages between two looks has more posts than anyone reads: its newest page is enough,
        // and the checks go to the others.
        val flood = floods(first, gap(now))
        // More new posts than one page holds: up to two more pages, back to the newest one Lede had.
        val more = if (flood) 0 else morePages(first, place.redNewest).coerceAtMost(2)
        while (pages <= more && Redlisten.ready(now)) {
            val last = feed.entries.last()
            if ((last.publishedDate?.time ?: 0L) <= place.redNewest) break
            val id = RedditPosts.id(last.link) ?: break
            val next = runCatching { askRedlisten(address.redlisten + "?limit=$PAGE&after=t3_$id").bytes }.getOrElse { if (it is CancellationException) throw it else null } ?: break
            pages++
            val known = feed.entries.mapTo(HashSet()) { it.link }
            val older = RedditPosts.feed(address, next).entries.filter { it.link !in known }
            if (older.isEmpty()) break
            feed.entries = feed.entries + older
            keep(file?.let { further(it)[pages - 2] }, next)
        }
        val times = feed.entries.mapNotNull { it.publishedDate?.time }
        // It has gone quiet: Open RSS is enough again, and the key's requests go to the others.
        val quiet = times.isNotEmpty() && times.count { now - it < 2 * DAY } <= 8
        change(address.key) {
            it.copy(
                redAt = now, redEmpty = 0, redNewest = times.maxOrNull() ?: it.redNewest, redPages = pages, flood = flood, by = Service.Redlisten, byAt = now,
                busy = it.busy && !quiet, holes = if (quiet) 0 else it.holes, openMade = if (quiet && it.busy) 0 else it.openMade,
            )
        }
        return feed
    }

    /**
     * How many more pages reach from the oldest post of this one ([times], ms) back to [newest], the newest post Lede had: none
     * when it is on the page already or when nothing was read before. As many as this page's own pace says.
     */
    internal fun morePages(times: List<Long>, newest: Long): Int {
        if (newest <= 0 || times.size < 10) return 0
        val oldest = times.min()
        if (oldest <= newest) return 0
        return ((oldest - newest) / (times.max() - oldest).coerceAtLeast(1)).coerceAtMost(1_000).toInt() + 1
    }

    /** Whether a page of posts ([times], ms) goes by so fast that three of them don't reach from one look to the next, [gap] later. */
    internal fun floods(times: List<Long>, gap: Long): Boolean = times.size >= 10 && gap > 3 * (times.max() - times.min())

    private const val PAGE = 50

    private fun kept(key: String, service: Service): File? =
        app?.let { File(it.cacheDir, "reddit/" + key.replace(Regex("[^a-z0-9]+"), "-").take(60) + "-" + Integer.toHexString(key.hashCode()) + "-" + service.name + ".xml") }

    /** Where the second and third page of an answer are kept, beside the first. */
    private fun further(file: File) = listOf(File(file.path + ".2"), File(file.path + ".3"))

    /** The posts of an answer that was kept, all its pages: what was only looked at is still there for the next refresh. */
    private fun keptPosts(address: RedditAddress, file: File): SyndFeed {
        val feed = RedditPosts.feed(address, file.readBytes())
        val more = further(file).filter { it.exists() }.flatMap { f -> runCatching { RedditPosts.feed(address, f.readBytes()).entries }.getOrDefault(emptyList()) }
        if (more.isNotEmpty()) feed.entries = (feed.entries + more).distinctBy { it.link }
        return feed
    }

    private fun drop(key: String) = Service.entries.forEach { s -> kept(key, s)?.let { f -> (further(f) + f).forEach { it.delete() } } }

    private fun keep(file: File?, bytes: ByteArray) {
        file ?: return
        runCatching { file.parentFile?.mkdirs(); file.writeBytes(bytes); file.setLastModified(clock()) }
    }

    /** What nobody has read for two months is forgotten. */
    private fun tidy(now: Long) {
        val old = places.filterValues { it.wanted > 0 && now - it.wanted > FORGET }.keys
        if (old.isEmpty()) return
        old.forEach { key -> places.remove(key); drop(key) }
        prefs()?.edit { old.forEach { remove("p $it") } }
    }
}

/** A followed Reddit address, and where each service has it (null: that service doesn't). */
internal class RedditAddress private constructor(path: String, query: List<String>) {
    /** What is remembered about it is kept under this. */
    val key: String = (path + if (query.isEmpty()) "" else "?" + query.joinToString("&")).lowercase()
    private val parts = path.split('/')
    /** "r/space", "u/name". */
    val name: String = parts.take(2).joinToString("/").replaceFirst("user/", "u/")
    val site: String = "https://www.reddit.com/" + parts.take(2).joinToString("/")
    val search: Boolean = path.endsWith("search", ignoreCase = true)

    private val sub = parts[0].equals("r", ignoreCase = true) && parts.size in 2..3
    private val front = sub && parts.size == 2

    /** Tried with real requests on 25 and 26 Dec 2026: a subreddit, several joined with +, its top posts, a user. */
    val openRss: String? = when {
        search -> null
        front -> "https://openrss.org/feed/www.reddit.com/$path/new/"
        sub && parts[2].lowercase() in setOf("new", "top", "hot", "rising") -> "https://openrss.org/feed/www.reddit.com/$path/" + if (query.isEmpty()) "" else "?" + query.joinToString("&")
        parts[0].equals("user", ignoreCase = true) && parts.size == 2 -> "https://openrss.org/feed/www.reddit.com/$path/"
        else -> null
    }

    /** Redlisten has the new posts of a subreddit (or several) as a ready feed. */
    val redlisten: String? = if (front || (sub && parts.size == 3 && parts[2].equals("new", ignoreCase = true))) "https://api.redlisten.com/r/${parts[1]}/new.rss" else null

    /** Its page has the newest posts first, so a break between them says that others were missed. Not so for "top" and "hot". */
    val newestFirst: Boolean get() = redlisten != null || !sub

    companion object {
        private val FORM = Regex("^https?://(?:www\\.|old\\.|new\\.)?reddit\\.com/(.+?)/?\\.rss(?:\\?(.*))?$", RegexOption.IGNORE_CASE)
        private val SAFE = Regex("^[\\w+\\-/.]+$")

        fun of(url: String): RedditAddress? {
            val m = FORM.matchEntire(url.trim()) ?: return null
            val path = m.groupValues[1].trim('/')
            if (!SAFE.matches(path) || path.split('/').size < 2 && !path.endsWith("search")) return null
            return RedditAddress(path, m.groupValues[2].split('&').filter { it.isNotBlank() && !it.startsWith("limit=") && !it.startsWith("raw_json=") })
        }
    }
}
