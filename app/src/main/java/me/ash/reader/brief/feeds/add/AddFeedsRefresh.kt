package me.ash.reader.brief.feeds.add

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.TimeUnit

/**
 * Lede (owner, 6 Dec): keeps Add feeds fast without a server. Once a day, on Wi-Fi while the phone
 * charges, the app fetches the newest stories of the sites Add feeds shows first (the topics on its
 * start page, Explore topics and Trending's sites) and remembers them, so those pages open at once with
 * recent stories. Everything else still starts from the snapshot packed into the app.
 */
object AddFeedsRefresh {
    private const val WORK = "lede_add_feeds_refresh"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<AddFeedsRefreshWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .setRequiresCharging(true)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** The sites to refresh: the first cards of each start-page and Explore topic, and Trending's pool. */
    fun sites(context: Context): List<String> {
        val topics = startTiles(context, emptySet()) + listOf(
            FeedCatalogue.Category.World, FeedCatalogue.Category.Medicine, FeedCatalogue.Category.Science,
            FeedCatalogue.Category.Tech, FeedCatalogue.Category.Museums, FeedCatalogue.Category.Languages,
        )
        val fromTopics = topics.distinct().flatMap { FeedCatalogue.inCategory(context, it).take(8) }
        return (FeedCatalogue.popular(context) + fromTopics).map { it.url }.distinct().take(200)
    }

    suspend fun run(context: Context) = coroutineScope {
        sites(context).map { url -> async { FeedPreview.load(context, url) } }.awaitAll()
        FeedPreview.saveNow(context)
    }
}

@HiltWorker
class AddFeedsRefreshWorker
@AssistedInject
constructor(@Assisted context: Context, @Assisted params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { AddFeedsRefresh.run(applicationContext) }
        return Result.success()
    }
}
