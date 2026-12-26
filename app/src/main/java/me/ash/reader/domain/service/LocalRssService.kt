package me.ash.reader.domain.service

import me.ash.reader.infrastructure.preference.KeepArchivedPreference
import me.ash.reader.brief.feeds.ListedStories
import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.domain.data.SyncLogger
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.feed.FeedWithArticle
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.brief.notifications.NotificationHelper // Brief You
import me.ash.reader.infrastructure.di.DefaultDispatcher
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.rss.RssHelper
import timber.log.Timber
import me.ash.reader.brief.feeds.FeedHealth
import me.ash.reader.brief.feeds.Paused
import me.ash.reader.brief.media.ArchivedLinks
import me.ash.reader.brief.readlater.ReadLater

private const val TAG = "LocalRssService"

class LocalRssService
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val articleDao: ArticleDao,
    private val feedDao: FeedDao,
    private val rssHelper: RssHelper,
    private val notificationHelper: NotificationHelper,
    private val groupDao: GroupDao,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val workManager: WorkManager,
    private val accountService: AccountService,
    private val syncLogger: SyncLogger,
) :
    AbstractRssRepository(
        articleDao,
        groupDao,
        feedDao,
        workManager,
        rssHelper,
        notificationHelper,
        ioDispatcher,
        defaultDispatcher,
        accountService,
    ) {

    override suspend fun sync(
        accountId: Int,
        feedId: String?,
        groupId: String?
    ): ListenableWorker.Result =
        syncWith(accountId, touchAccount = true) {
            when {
                feedId != null -> listOfNotNull(feedDao.queryById(feedId))
                groupId != null -> feedDao.queryByGroupId(accountId, groupId)
                else -> feedDao.queryAll(accountId)
            }
        }

    /** Lede (12 Dec, from Brief You): only the feeds that failed, again. The account's "last synced" time stays as it was. */
    override suspend fun syncFeeds(accountId: Int, feedIds: Set<String>): ListenableWorker.Result =
        syncWith(accountId, touchAccount = false) { feedIds.mapNotNull { feedDao.queryById(it) } }

    private suspend fun syncWith(
        accountId: Int,
        touchAccount: Boolean,
        pick: suspend () -> List<Feed>,
    ): ListenableWorker.Result = supervisorScope {
        return@supervisorScope runCatching {
            val preTime = System.currentTimeMillis()
            val preDate = Date(preTime)
            val currentAccount = accountService.getAccountById(accountId)!!
            require(currentAccount.type.id == AccountType.Local.id) {
                "Account type is invalid"
            }
            val clearedBefore = currentAccount.keepArchived.takeIf { it != KeepArchivedPreference.Always }?.let { Date(preTime - it.value) }
            val semaphore = Semaphore(16)

            val feedsToSync =
                pick().filterNot { ReadLater.isSavedFeed(it) } // Brief You: saved pages aren't fetched
                    .filterNot { Paused.isPaused(it.id) } // Lede (owner, 19 Dec: "build pause too"): paused feeds aren't fetched
                    .sortedBy { RedditRoutes.covers(it.url) } // Lede (26 Dec): subreddits wait in one line for Open RSS: they go last, so no other feed waits behind them

            feedsToSync
                .mapIndexed { _, currentFeed ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val archivedArticles =
                                feedDao
                                    .queryArchivedArticles(currentFeed.id)
                                    .map { it.link }
                                    .toSet()
                            val fetchedFeed = syncFeed(currentFeed, preDate)
                            val listed = ListedStories(fetchedFeed.articles) // Lede (audit, 26 Dec, F01): addresses alone don't tell
                            ArchivedLinks.tidy(currentFeed.id, archivedArticles, listed.notes) // Brief You: forgets links the feed no longer lists
                            val newArticles =
                                articleDao.insertNew(
                                    listed = listed,
                                    articles = listed.without(archivedArticles, clearedBefore),
                                    feed = currentFeed,
                                )
                            if (currentFeed.isNotification && newArticles.isNotEmpty()) {
                                notificationHelper.notify(
                                    fetchedFeed.copy(articles = newArticles, feed = currentFeed)
                                )
                            }
                        }
                    }
                }
                .awaitAll()

            Timber.tag("RlOG").i("onCompletion: ${System.currentTimeMillis() - preTime}")
            // Lede (audit, 25 Dec): "Last refresh worked" moved on when every feed had failed (no internet).
            val failing = FeedHealth.failing(context)
            val answered = feedsToSync.isEmpty() || feedsToSync.any { it.id !in failing }
            if (touchAccount && answered) accountService.update(currentAccount.copy(updateAt = Date()))
            ListenableWorker.Result.success()
        }
            .onFailure { syncLogger.log(it) }
            .getOrNull() ?: ListenableWorker.Result.retry()
    }

    private suspend fun syncFeed(feed: Feed, preDate: Date = Date()): FeedWithArticle {
        val articles = rssHelper.queryRssXml(feed, null, preDate) // Lede (audit, 26 Dec, F01): "" stopped at the first entry with an empty address
        if (feed.icon == null) {
            val iconLink = rssHelper.queryRssIconLink(feed.url)
            if (iconLink != null) {
                rssHelper.saveRssIcon(feedDao, feed, iconLink)
            }
        }
        return FeedWithArticle(
            feed = feed.copy(isNotification = feed.isNotification && articles.isNotEmpty()),
            articles = articles,
        )
    }
}
