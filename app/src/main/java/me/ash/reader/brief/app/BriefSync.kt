package me.ash.reader.brief.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import javax.inject.Inject
import javax.inject.Singleton
import me.ash.reader.brief.feeds.FeedIconOverrides
import me.ash.reader.brief.filters.BriefFilters
import me.ash.reader.brief.notifications.NotificationHelper
import me.ash.reader.domain.model.article.Article
import android.annotation.SuppressLint
import android.content.Context
import androidx.work.ListenableWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.feeds.NewSinceRefresh
import me.ash.reader.brief.intel.FeaturedPicks
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.PictureFinder
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.player.BriefPlayer
import me.ash.reader.domain.service.RssService

/**
 * Brief You's additions to Read You's SyncWorker, kept here so Read You's file only needs two
 * calls: one new-articles notification per sync, mute keywords and duplicate stories, and custom
 * feed icons kept through syncs.
 */
@Singleton
class BriefSync
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    private val briefFilters: BriefFilters,
    private val feedIconOverrides: FeedIconOverrides,
    private val notificationHelper: NotificationHelper,
    private val cleanup: BriefCleanup,
    private val picks: FeaturedPicks, // Lede
    private val articleDao: BriefArticleDao, // Lede
    private val rssService: RssService, // Lede: Watch & listen folders
) {
    /** Runs a sync; the new-articles notification is posted once, when it's all done. */
    suspend fun <T> duringSync(accountId: Int = -1, block: suspend () -> T): T {
        notificationHelper.syncStarted()
        // Lede (owner, 14 Dec): how many articles there are before the refresh (see countNew).
        heldBefore = if (accountId != -1) runCatching { articleDao.countAll(accountId) }.getOrNull() else null
        // Lede: the pull-to-sync signal greys out when a sync fails (offline, or the sync gave up).
        val online = context.hasInternet()
        SyncStatus.failed = !online
        // Lede (audit, 25 Dec): a refresh the reader asked for says in words that it did not work (it only turned grey).
        // Offline it says so at once, not after every feed has been tried.
        val asked = SyncStatus.takeAsked()
        if (!online) say(refreshWords(asked, online, failed = true))
        try {
            return block().also { r ->
                @SuppressLint("RestrictedApi") // the class is public; only its constructor is meant for the library
                if (r is ListenableWorker.Result && r !is ListenableWorker.Result.Success) SyncStatus.failed = true
            }
        } catch (e: Throwable) {
            if (e !is CancellationException) SyncStatus.failed = true
            throw e
        } finally {
            // Also when the sync was cancelled: otherwise the digest would wait for it forever.
            withContext(NonCancellable) {
                notificationHelper.syncFinished()
                if (online) say(refreshWords(asked, online, SyncStatus.failed))
            }
        }
    }

    private suspend fun say(words: Int?) {
        if (words != null) withContext(Dispatchers.Main) { ledeToast(context, words, long = true) }
    }

    private var heldBefore: Int? = null

    /**
     * Lede (owner, 14 Dec): right after the refresh and before old articles are cleared, how many more articles
     * there are than before it: the Feeds top card's "N new since last refresh".
     */
    suspend fun countNew(accountId: Int) {
        val before = heldBefore ?: return
        heldBefore = null
        runCatching {
            val n = (articleDao.countAll(accountId) - before).coerceAtLeast(0)
            NewSinceRefresh.set(context, accountId, n)
        }
    }

    /**
     * After a sync and Read You's clean-up of old articles ([removed]): the filters forget those,
     * mute keywords and duplicate stories are applied, and custom feed icons put back.
     */
    suspend fun afterSync(accountId: Int, removed: List<Article>) {
        runCatching { briefFilters.forget(removed.map { it.id }) }
        runCatching { briefFilters.apply(accountId) { notificationHelper.leaveOut(it) } } // Lede (audit, 26 Dec, F88)
        runCatching { feedIconOverrides.reapply() }
        runCatching { ArticleMedia.saveNow() } // Lede (audit, 26 Dec, F28)
        // The player's notes for articles that are gone: attachments, places and video shapes.
        runCatching {
            val ids = removed.map { it.id }
            ArticleMedia.forget(ids)
            BriefPlayer.forget(context, ids)
        }
        // The rest of Brief You's notes about things that are gone, now and then (see BriefCleanup).
        runCatching { cleanup.sweepIfDue() }
        // Lede: pictures for articles whose feed sends none (Feeder's thumbnails from the article page).
        PictureFinder.afterRefresh(context, articleDao, accountId)
        // Lede: the AI's picks from today (only when switched on).
        picks.afterRefresh(accountId)
        // Lede (owner, 6 Dec): YouTube channels and podcasts followed before move into their folders, once.
        runCatching { MediaFolders.moveOnce(context, rssService.get()) { id -> articleDao.latestOfFeed(id, 6) } }
    }
}

/** Lede: whether the last sync failed; the pull-to-sync signal reads it to show grey. */
object SyncStatus {
    var failed by androidx.compose.runtime.mutableStateOf(false)

    /** Lede (audit, 25 Dec): the next refresh was asked for by hand (a pull, the shortcut, Refresh now), not by the clock. */
    @Volatile private var asked = false

    fun ask() { asked = true }

    /** Whether the refresh now starting was asked for; answered once, so the automatic ones after it stay silent. */
    fun takeAsked(): Boolean = asked.also { asked = false }
}

/** Lede (audit, 25 Dec): what a refresh says when it ends; null = nothing (it worked, or nobody asked for it). */
internal fun refreshWords(asked: Boolean, online: Boolean, failed: Boolean): Int? = when {
    !asked || !failed -> null
    !online -> R.string.lede_t_no_internet_showing_stories
    else -> R.string.lede_t_couldn_t_refresh
}
