package me.ash.reader.brief.notifications

import me.ash.reader.infrastructure.android.MainActivity // Brief You

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.ash.reader.R
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.feed.FeedWithArticle
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.ui.page.common.ExtraName
import me.ash.reader.ui.page.common.NotificationGroupName
import timber.log.Timber
import me.ash.reader.brief.backup.ledePrefs
import androidx.work.ExistingWorkPolicy
import me.ash.reader.brief.app.BriefShortcuts
import me.ash.reader.brief.filters.WatchedWords

/**
 * Posts ONE digest notification for all new articles, instead of one notification per article
 * grouped by feed.
 *
 * Every sync calls [notify] once per feed. Each call merges its articles into a running digest
 * (persisted in SharedPreferences so it survives process death) and re-posts the same
 * notification id. Posting is debounced ([POST_DELAY_MS]) so a whole sync shows up as ONE complete
 * notification instead of a growing series of updates (Android also drops updates posted too
 * quickly). The digest shows one line per feed so no feed gets pushed out by busier ones. It resets
 * when the user dismisses it or opens the app ([clearDigest]).
 */
@Singleton
class NotificationHelper
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val coroutineScope: CoroutineScope,
) {

    private val notificationManager: NotificationManagerCompat =
        NotificationManagerCompat.from(context).apply {
            createNotificationChannel(
                NotificationChannel(
                    NotificationGroupName.ARTICLE_UPDATE,
                    context.getString(R.string.notification_channel_new_articles),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        }

    private val prefs = context.ledePrefs(PREFS)
    private val mutex = Mutex()
    private var postJob: Job? = null

    /** Syncs running now; while any runs, new articles are collected but nothing is posted. */
    private var runningSyncs = 0

    /** Articles were collected during a sync and are waiting for it to finish. */
    private var pendingPost = false

    /** Lede (audit, 26 Dec, F88): stories the filters put away lately; a feed reported after the filters leaves them out too. */
    private val leftOut = LinkedHashSet<String>()

    init {
        // Lede (12 Dec): keeps the next digest time scheduled (Digest mode), without moving one already set.
        runCatching { LedeAlerts.schedule(context, ExistingWorkPolicy.KEEP) }
    }

    fun notify(feed: Feed, incoming: List<Article>) {
        if (!notificationManager.areNotificationsEnabled()) return
        if (!feed.isNotification) return
        // Lede (12 Dec): Notifications → When: only articles with a watched word, or kept for the digest.
        val mode = LedeAlerts.mode(context)
        val wanted = if (mode == AlertWhen.Watched) {
            WatchedWords.load(context)
            incoming.filter { WatchedWords.match(it.title) != null }
        } else incoming
        if (wanted.isEmpty()) return
        coroutineScope.launch {
            mutex.withLock {
                val articles = wanted.filterNot { it.id in leftOut }
                if (articles.isEmpty()) return@withLock
                Timber.d("digest: +${articles.size} from ${feed.name}")
                if (mode == AlertWhen.Digest) {
                    // Lede: collected for the next set time; what was already posted starts a new digest.
                    if (prefs.getBoolean(KEY_POSTED, false)) resetStoredDigest()
                } else
                // Start fresh only if the user swiped the digest away AND no post is pending.
                if (postJob?.isActive != true && !pendingPost && !isDigestShowing()) {
                    resetStoredDigest()
                }

                val total = prefs.getInt(KEY_COUNT, 0) + articles.size
                val newLines =
                    articles.map {
                        listOf(feed.name, it.title, it.id, it.date.time, feed.id, feed.accountId).joinToString(FIELD_SEP)
                    }
                val lines =
                    (newLines + prefs.getString(KEY_LINES, null).splitLines()).take(MAX_STORED)

                // Every article's id, not only the lines kept for showing, so Mark all read covers
                // a big first sync too.
                val ids =
                    (articles.map { it.id } + prefs.getString(KEY_IDS, null).splitLines()).distinct().take(MAX_IDS)
                prefs.edit {
                    putInt(KEY_COUNT, total)
                    putString(KEY_LINES, lines.joinToString(LINE_SEP))
                    putString(KEY_IDS, ids.joinToString(LINE_SEP))
                }

                if (mode == AlertWhen.Digest) {
                    // Lede: posted by DigestWorker at the next set time.
                } else if (runningSyncs > 0) {
                    // Brief You: during a sync, post only once it has finished (syncFinished).
                    pendingPost = true
                } else {
                    // Outside a sync: wait for any other feeds, then post once.
                    postJob?.cancel()
                    postJob =
                        coroutineScope.launch {
                            delay(POST_DELAY_MS)
                            mutex.withLock { postStored() }
                        }
                }
            }
        }
    }

    /**
     * Lede (audit, 26 Dec, F88): stories the filters have just put away (a muted word, a copy of another story) aren't
     * announced. They were collected before the filters ran, so the alert named what the reader had asked not to see.
     */
    suspend fun leaveOut(articleIds: Set<String>) {
        if (articleIds.isEmpty()) return
        mutex.withLock {
            leftOut += articleIds
            while (leftOut.size > MAX_LEFT_OUT) leftOut.remove(leftOut.first())
            val ids = prefs.getString(KEY_IDS, null).splitLines()
            val gone = ids.count { it in articleIds }
            if (gone == 0) return@withLock
            val total = prefs.getInt(KEY_COUNT, 0) - gone
            if (total <= 0) return@withLock resetStoredDigest()
            val lines = prefs.getString(KEY_LINES, null).splitLines().filterNot { it.split(FIELD_SEP).getOrNull(2) in articleIds }
            prefs.edit {
                putInt(KEY_COUNT, total)
                putString(KEY_LINES, lines.joinToString(LINE_SEP))
                putString(KEY_IDS, ids.filterNot { it in articleIds }.joinToString(LINE_SEP))
            }
        }
    }

    /** A sync is starting: hold any notification until it has finished. */
    suspend fun syncStarted() {
        mutex.withLock {
            runningSyncs++
            postJob?.cancel()
        }
    }

    /**
     * A sync (and everything after it, like the filters) has finished: post what it found, once.
     * Articles reported a moment later still get posted, shortly after.
     */
    suspend fun syncFinished() {
        mutex.withLock {
            runningSyncs = (runningSyncs - 1).coerceAtLeast(0)
            if (runningSyncs == 0 && pendingPost && LedeAlerts.mode(context) != AlertWhen.Digest) {
                pendingPost = false
                postStored()
            }
        }
    }

    fun notify(feedWithArticle: FeedWithArticle) {
        notify(feedWithArticle.feed, feedWithArticle.articles)
    }

    /** Called when the app comes to the foreground: the user is now reading, so drop the digest. */
    fun clearDigest() {
        coroutineScope.launch {
            mutex.withLock {
                postJob?.cancel()
                notificationManager.cancel(DIGEST_ID)
                resetStoredDigest()
            }
        }
    }

    /** Lede (12 Dec): Digest mode: posts what arrived since the last digest (DigestWorker, at a set time). */
    suspend fun postScheduledDigest() {
        mutex.withLock {
            if (!notificationManager.areNotificationsEnabled()) return
            if (prefs.getBoolean(KEY_POSTED, false)) return // nothing new since the last one
            postStored()
            if (prefs.getInt(KEY_COUNT, 0) > 0) prefs.edit { putBoolean(KEY_POSTED, true) }
        }
    }

    /**
     * Lede (12 Dec): the Notifications page's preview and test: the title and lines the digest would show
     * for [items] (feed name, title), the same way [post] lays them out.
     */
    fun previewOf(items: List<Pair<String, String>>): Pair<String, List<String>> {
        items.map { it.first }.distinct().singleOrNull()?.let { feed -> return feed to titleLines(items.map { it.second }, ::moreTitles) } // Lede (25 Dec): as [post] does
        val title = context.resources.getQuantityString(R.plurals.digest_title, items.size, items.size)
        WatchedWords.load(context)
        val watched = items.filter { WatchedWords.match(it.second) != null }.take(MAX_WATCHED_LINES)
        val lines = watched.map { it.first + " · " + it.second } +
            items.groupBy { it.first }.entries.take(MAX_LINES - watched.size).map { (feed, list) ->
                if (list.size == 1) feed + " · " + list.first().second else "$feed · ${list.size} new · ${list.first().second}"
            }
        return title to lines
    }

    /** Lede (12 Dec): a test notification (its own id; no actions), from [previewOf]'s title and lines. */
    fun postTest(title: String, lines: List<String>) {
        if (!notificationManager.areNotificationsEnabled()) return
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
        lines.forEach { inbox.addLine(it) }
        val style = lines.singleOrNull()?.let { NotificationCompat.BigTextStyle().bigText(it) } ?: inbox
        val n = NotificationCompat.Builder(context, NotificationGroupName.ARTICLE_UPDATE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "A test from Lede's Notifications page")
            .setStyle(style)
            .setAutoCancel(true)
            .build()
        runCatching { notificationManager.notify(TEST_ID, n) }
    }

    internal class Entry(val feed: String, val title: String, val id: String, val date: Long, val feedId: String? = null, val accountId: Int? = null)

    /** The ids of the articles in the digest (for Mark all read). */
    suspend fun digestArticleIds(): Set<String> =
        mutex.withLock {
            (prefs.getString(KEY_IDS, null).splitLines() +
                    prefs.getString(KEY_LINES, null).splitLines().mapNotNull { line ->
                        line.split(FIELD_SEP).getOrNull(2)
                    })
                .toSet()
        }

    private fun postStored() {
        val total = prefs.getInt(KEY_COUNT, 0)
        val entries =
            prefs.getString(KEY_LINES, null).splitLines().mapNotNull { line ->
                val f = line.split(FIELD_SEP)
                if (f.size < 4) null else Entry(f[0], f[1], f[2], f[3].toLongOrNull() ?: 0L, f.getOrNull(4), f.getOrNull(5)?.toIntOrNull())
            }
        if (total == 0 || entries.isEmpty()) return
        post(total, entries)
    }

    private fun post(total: Int, entries: List<Entry>) {
        // One line per feed, most recently updated feed first.
        val groups =
            entries.groupBy { it.feed }.values.sortedByDescending { g -> g.maxOf { it.date } }
        val feedNames = groups.map { it.first().feed }
        // Lede (owner, 25 Dec, "people who are following notices"): one new article says who it is from and what it is,
        // not "1 new article"; its whole headline can be read there.
        val only = entries.singleOrNull()?.takeIf { total == 1 }
        // Several, all from one feed: the feed's name again, how many, and each headline on a line of its own.
        val from = feedNames.singleOrNull()?.takeIf { total == entries.size }
        val title = from ?: context.resources.getQuantityString(R.plurals.digest_title, total, total)
        // Articles with a watched word: named first ("2 about Pixel, Gemma") and listed first.
        WatchedWords.load(context)
        val watched = entries.mapNotNull { e -> WatchedWords.match(e.title)?.let { e to it } }
        val watchedLine =
            watched.takeIf { it.isNotEmpty() }?.let { w ->
                context.resources.getQuantityString(
                    R.plurals.digest_watched,
                    w.size,
                    w.size,
                    w.map { it.second }.distinctBy { it.lowercase() }.joinToString(", "),
                )
            }
        val howMany = context.getString(R.string.lede_t_alert_n_new, total)
        // Collapsed: which feeds, not just how many.
        val collapsed =
            only?.title ?: listOfNotNull(
                    watchedLine ?: howMany.takeIf { from != null },
                    if (from != null) (watched.firstOrNull()?.first ?: groups.single().maxBy { it.date }).title
                    else feedNames.take(COLLAPSED_FEEDS).joinToString(", ") +
                        if (feedNames.size > COLLAPSED_FEEDS) " +${feedNames.size - COLLAPSED_FEEDS}" else "",
                )
                .joinToString(" · ")

        val style =
            if (only != null) NotificationCompat.BigTextStyle().bigText(only.title).setSummaryText(watchedLine)
            else if (from != null) NotificationCompat.InboxStyle().setBigContentTitle(title).setSummaryText(watchedLine ?: howMany).also { list ->
                val newest = watched.map { it.first } + groups.single().sortedByDescending { it.date }
                titleLines(newest.distinctBy { it.id }.map { it.title }, ::moreTitles).forEach(list::addLine)
            }
            else listStyle(title, groups, watched.map { it.first }, watchedLine)

        // A single new article opens directly, several from one feed open its list; otherwise the app as it was left.
        val feed = entries.takeIf { from != null }?.distinctBy { it.feedId }?.singleOrNull()
        val openIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                if (total == 1) putExtra(ExtraName.ARTICLE_ID, entries.first().id)
                else if (feed?.feedId != null && feed.accountId != null) putExtra(ExtraName.FEED_ID, feed.feedId).putExtra(ExtraName.ACCOUNT_ID, feed.accountId)
            }

        // Lede (owner, 26 Dec): with the app lock on and "Hide headlines in alerts", only how many are new: no headline
        // and no feed's name on a phone lying on the table.
        val quiet = me.ash.reader.brief.lock.AppLock.hidesHeadlines(context)
        val notification =
            NotificationCompat.Builder(context, NotificationGroupName.ARTICLE_UPDATE)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(if (quiet) context.resources.getQuantityString(R.plurals.digest_title, total, total) else title)
                .setContentText(if (quiet) context.getString(R.string.lede_t_alert_locked) else collapsed)
                .setNumber(total)
                .setStyle(if (quiet) null else style)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .addAction(
                    R.drawable.ic_notification,
                    context.getString(if (total == 1) R.string.mark_as_read else R.string.digest_mark_all_read),
                    PendingIntent.getBroadcast(
                        context,
                        DIGEST_ID,
                        Intent(context, DigestActionReceiver::class.java)
                            .setAction(DigestActionReceiver.ACTION_MARK_ALL_READ),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .apply {
                    if (total > 1) addAction( // Lede (25 Dec): one article has nothing to go through
                        R.drawable.ic_shortcut_triage,
                        context.getString(R.string.shortcut_triage),
                        PendingIntent.getActivity(
                            context,
                            DIGEST_ID + 1,
                            BriefShortcuts.intent(
                                context,
                                BriefShortcuts.Action.Triage,
                            ),
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                        ),
                    )
                }
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        DIGEST_ID,
                        openIntent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                )
                .build()

        try {
            notificationManager.notify(DIGEST_ID, notification)
        } catch (e: SecurityException) {
            Timber.w(e, "POST_NOTIFICATIONS not granted")
        }
    }

    /**
     * The list: one line per feed, "Variety (5) · newest title". Android 16 shows at most 6 lines
     * here (and draws them all in the same weight, so names can't be bold), so with more than 6
     * feeds it's 5 feeds and a 6th line naming the rest; no feed is silently left out.
     */
    private fun listStyle(
        title: String,
        groups: List<List<Entry>>,
        watched: List<Entry> = emptyList(),
        watchedLine: String? = null,
    ): NotificationCompat.Style {
        val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
        watchedLine?.let { inbox.setSummaryText(it) }
        digestLines(groups, watched) { rest -> context.getString(R.string.digest_more_feeds, rest.size, rest.joinToString(", ")) }
            .forEach { inbox.addLine(it) }
        return inbox
    }

    private fun moreTitles(rest: Int): String = context.getString(R.string.lede_t_alert_n_more, rest)

    private fun isDigestShowing(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.activeNotifications.any { it.id == DIGEST_ID }
    }

    private fun resetStoredDigest() {
        prefs.edit { clear() }
    }

    private fun String?.splitLines(): List<String> =
        if (isNullOrEmpty()) emptyList() else split(LINE_SEP)

    internal companion object {
        /** The headlines of one feed, a line each. When there are more than fit, the last line says how many ([more]). */
        fun titleLines(titles: List<String>, more: (Int) -> String): List<String> =
            if (titles.size <= MAX_LINES) titles else titles.take(MAX_LINES - 1) + more(titles.size - MAX_LINES + 1)

        /**
         * The lines of the list: articles with a watched word first (two at most), each with its feed; the feeds take
         * the rest. An article already named is not counted or shown again under its feed (it was, found 25 Dec: an
         * alert for one article listed it twice). [more] words the last line when some feeds don't fit.
         */
        fun digestLines(groups: List<List<Entry>>, watched: List<Entry>, more: (List<String>) -> String): List<String> {
            val named = watched.take(MAX_WATCHED_LINES)
            val left = groups.map { g -> g.filterNot { e -> named.any { it.id == e.id } } }.filter { it.isNotEmpty() }
            val room = MAX_LINES - named.size
            val shown = if (left.size > room) left.take(room - 1) else left
            return named.map { it.feed + " · " + it.title } +
                shown.map { g ->
                    val latest = g.maxBy { it.date }
                    (if (g.size > 1) "${latest.feed} (${g.size})" else latest.feed) + " · " + latest.title
                } +
                listOfNotNull(left.drop(shown.size).map { it.first().feed }.takeIf { it.isNotEmpty() }?.let(more))
        }

        const val DIGEST_ID = 0x5EAD
        const val TEST_ID = 0x5EAE // Lede (12 Dec)
        const val KEY_POSTED = "posted" // Lede (12 Dec): Digest mode: the stored digest was posted
        const val PREFS = "notification_digest"
        const val KEY_COUNT = "count"
        const val MAX_LEFT_OUT = 2000
        const val KEY_LINES = "lines"
        const val KEY_IDS = "ids"
        /** Article ids kept for Mark all read (a few thousand: a big first sync). */
        const val MAX_IDS = 5000
        /** Lines in the expanded digest: Android 16 shows 6 at most (feeds, or 5 and "+N more"). */
        const val MAX_LINES = 6
        /** Watched articles listed by name at the top of the digest. */
        const val MAX_WATCHED_LINES = 2
        /** Feeds named in the collapsed digest. */
        const val COLLAPSED_FEEDS = 4
        const val MAX_STORED = 300
        const val POST_DELAY_MS = 2_000L
        const val LINE_SEP = "\u001E"
        const val FIELD_SEP = "\u001F"
    }
}
