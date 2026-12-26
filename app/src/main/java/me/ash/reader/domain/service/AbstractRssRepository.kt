package me.ash.reader.domain.service

import me.ash.reader.brief.feeds.ListedStories
import me.ash.reader.brief.media.ArticleMedia
import android.util.Log
import androidx.paging.PagingSource
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.rometools.rome.feed.synd.SyndFeed
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.article.ArchivedArticle
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.brief.notifications.NotificationHelper // Brief You
import me.ash.reader.infrastructure.preference.KeepArchivedPreference
import me.ash.reader.infrastructure.preference.SyncIntervalPreference
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.ui.ext.decodeHTML
import me.ash.reader.ui.ext.spacerDollar
import me.ash.reader.domain.model.account.AccountType

abstract class AbstractRssRepository(
    private val articleDao: ArticleDao,
    private val groupDao: GroupDao,
    private val feedDao: FeedDao,
    private val workManager: WorkManager,
    private val rssHelper: RssHelper,
    private val notificationHelper: NotificationHelper,
    private val dispatcherIO: CoroutineDispatcher,
    private val dispatcherDefault: CoroutineDispatcher,
    private val accountService: AccountService,
) {

    open val importSubscription: Boolean = true
    open val addSubscription: Boolean = true
    open val moveSubscription: Boolean = true
    open val deleteSubscription: Boolean = true
    open val updateSubscription: Boolean = true

    open suspend fun validCredentials(account: Account): Boolean = true

    open suspend fun clearAuthorization() {}

    open suspend fun subscribe(
        feedLink: String,
        searchedFeed: SyndFeed,
        groupId: String,
        isNotification: Boolean,
        isFullContent: Boolean,
        isBrowser: Boolean,
    ) {
        val accountId = accountService.getCurrentAccountId()
        val feed =
            Feed(
                id = accountId.spacerDollar(UUID.randomUUID().toString()),
                name = searchedFeed.title.decodeHTML()!!,
                url = feedLink,
                groupId = groupId,
                accountId = accountId,
                icon = searchedFeed.icon?.link,
                isBrowser = isBrowser,
                isNotification = isNotification,
                isFullContent = isFullContent,
            )
        val articles =
            searchedFeed.entries.map { rssHelper.buildArticleFromSyndEntry(feed, accountId, it) }
        feedDao.insert(feed)
        articleDao.insertList(articles.map { it.copy(feedId = feed.id) })
        runCatching { ArticleMedia.saveNow() } // Lede (audit, 26 Dec, F28): their sound and pictures, before anything else happens
    }

    open suspend fun addGroup(destFeed: Feed?, newGroupName: String): String {
        accountService.getCurrentAccountId().let { accountId ->
            return accountId.spacerDollar(UUID.randomUUID().toString()).also {
                groupDao.insert(Group(id = it, name = newGroupName, accountId = accountId))
            }
        }
    }

    abstract suspend fun sync(
        accountId: Int,
        feedId: String?,
        groupId: String?,
    ): ListenableWorker.Result

    /** Lede (12 Dec, from Brief You): only these feeds again (the ones that failed); an account that can't do that syncs everything. */
    open suspend fun syncFeeds(accountId: Int, feedIds: Set<String>): ListenableWorker.Result =
        sync(accountId = accountId, feedId = null, groupId = null)

    open suspend fun markAsRead(
        groupId: String?,
        feedId: String?,
        articleId: String?,
        before: Date?,
        isUnread: Boolean,
    ) {
        val accountId = accountService.getCurrentAccountId()
        when {
            groupId != null -> {
                articleDao.markAllAsReadByGroupId(
                    accountId = accountId,
                    groupId = groupId,
                    isUnread = isUnread,
                    before = before ?: Date(Long.MAX_VALUE),
                )
            }

            feedId != null -> {
                articleDao.markAllAsReadByFeedId(
                    accountId = accountId,
                    feedId = feedId,
                    isUnread = isUnread,
                    before = before ?: Date(Long.MAX_VALUE),
                )
            }

            articleId != null -> {
                articleDao.markAsReadByArticleId(accountId, articleId, isUnread)
            }

            else -> {
                articleDao.markAllAsRead(accountId, isUnread, before ?: Date(Long.MAX_VALUE))
            }
        }
    }

    /** Lede (13 Dec): ids of the unread stories that [markAsRead] with the same arguments would mark read. */
    suspend fun unreadIdsBefore(groupId: String?, feedId: String?, before: Date?): List<String> =
        articleDao.queryUnreadIdsBefore(
            accountId = accountService.getCurrentAccountId(),
            groupId = groupId,
            feedId = if (groupId == null) feedId else null,
            before = before ?: Date(Long.MAX_VALUE),
        )

    open suspend fun batchMarkAsRead(articleIds: Set<String>, isUnread: Boolean) {
        val accountId = accountService.getCurrentAccountId()
        articleIds
            .takeIf { it.isNotEmpty() }
            ?.chunked(500)
            ?.forEachIndexed { index, it ->
                articleDao.markAsReadByIdSet(accountId, it.toSet(), isUnread)
            }
    }

    open suspend fun syncReadStatus(articleIds: Set<String>, isUnread: Boolean): Set<String> {
        /* no-op */
        return emptySet()
    }

    /**
     * Lede (audit, 26 Dec, F15 and F111): these stories read or unread, here and on the account's server, in a few writes.
     * What marks stories without the reader's own swipe (muted words, the alert's button, a gist, an episode played out, a
     * widget, Undo) only wrote here ([batchMarkAsRead]): on an account on a server the next refresh took it back.
     */
    suspend fun markStories(articleIds: Set<String>, isUnread: Boolean) {
        val own = accountService.getCurrentAccountId().toString() + "$"
        val ids = articleIds.filterTo(HashSet()) { it.startsWith(own) } // an alert can name another account's stories
        if (ids.isEmpty()) return
        batchMarkAsRead(ids, isUnread)
        runCatching { syncReadStatus(ids, isUnread) }
    }

    open suspend fun markAsStarred(articleId: String, isStarred: Boolean) {
        val accountId = accountService.getCurrentAccountId()
        articleDao.markAsStarredByArticleId(accountId, articleId, isStarred)
    }

    suspend fun clearKeepArchivedArticles(): List<Article> {
        val accountId = accountService.getCurrentAccountId()
        val currentAccount = accountService.getCurrentAccount()
        val keepArchived = currentAccount.keepArchived
        if (keepArchived != KeepArchivedPreference.Always) {
            val archivedArticles =
                articleDao.queryArchivedArticleBefore(
                    accountId,
                    Date(System.currentTimeMillis() - keepArchived.value),
                )
            // Lede (audit, 26 Dec, F06): noted first, then deleted: stopped in between, a story stays instead of coming back unread.
            if (currentAccount.type.id == AccountType.Local.id) { // Brief You: only local feeds read these notes
                feedDao.insertArchivedArticles(
                    archivedArticles.groupBy { it.feedId }.flatMap { (feedId, gone) ->
                        // How many of the feed's stories on the phone have each address (those going now are still there).
                        val alike = gone.map { it.link }.distinct().chunked(900)
                            .flatMap { articleDao.knownStories(accountId, feedId, it) }.groupingBy { it.link }.eachCount()
                        gone.flatMap { a -> ListedStories.notes(a, shared = (alike[a.link] ?: 1) > 1).map { ArchivedArticle(feedId = feedId, link = it) } }
                    }.distinct()
                )
            }
            articleDao.delete(*archivedArticles.toTypedArray())
            return archivedArticles
        }
        return emptyList()
    }

    fun cancelSync() {
        SyncWorker.cancelPeriodicWork(workManager)
        SyncWorker.cancelOneTimeWork(workManager)
    }

    open fun doSyncOneTime(
        accountId: Int = accountService.getCurrentAccountId(),
        feedId: String? = null,
        groupId: String? = null,
    ) {
        SyncWorker.enqueueOneTimeWork(
            workManager,
            workDataOf("accountId" to accountId, "feedId" to feedId, "groupId" to groupId),
        )
    }

    /** Lede (12 Dec, from Brief You): only these feeds, once (Try again on feeds that failed). */
    fun doSyncFeedsOneTime(
        feedIds: Set<String>,
        accountId: Int = accountService.getCurrentAccountId(),
    ) {
        SyncWorker.enqueueOneTimeWork(
            workManager,
            workDataOf("accountId" to accountId, "feedIds" to feedIds.toTypedArray()),
        )
    }

    fun initSync() {
        accountService.getCurrentAccount().let {
            val syncOnStart = it.syncOnStart.value
            if (syncOnStart) {
                doSyncOneTime(it.id!!)
            }
            scheduleSync(it)
        }
    }

    /**
     * Sets up the background refresh at [account]'s own times, or stops it when it only refreshes by hand. Lede (audit,
     * 25 Dec): also when another account is opened; the times of the one before stayed until the app was started again.
     */
    fun scheduleSync(account: Account) {
        account.let {
            if (it.syncInterval.value != SyncIntervalPreference.Manually.value) {
                SyncWorker.enqueuePeriodicWork(account = it, workManager = workManager)
                WidgetUpdateWorker.enqueuePeriodicWork(
                    workManager = workManager,
                    syncInterval = it.syncInterval,
                    syncOnlyWhenCharging = it.syncOnlyWhenCharging,
                    syncOnlyOnWiFi = it.syncOnlyOnWiFi,
                )
            } else {
                SyncWorker.cancelPeriodicWork(workManager)
                WidgetUpdateWorker.cancelPeriodicWork(workManager)
            }
        }
    }

    fun pullGroups(): Flow<MutableList<Group>> =
        groupDao.queryAllGroup(accountService.getCurrentAccountId()).flowOn(dispatcherIO)

    fun pullFeeds(): Flow<MutableList<GroupWithFeed>> =
        groupDao
            .queryAllGroupWithFeedAsFlow(accountService.getCurrentAccountId())
            .flowOn(dispatcherIO)

    fun pullArticles(
        groupId: String?,
        feedId: String?,
        isStarred: Boolean,
        isUnread: Boolean,
        sortAscending: Boolean = false,
    ): PagingSource<Int, ArticleWithFeed> {
        val accountId = accountService.getCurrentAccountId()
        Log.i(
            "RLog",
            "pullArticles: accountId: ${accountId}, groupId: ${groupId}, feedId: ${feedId}, isStarred: ${isStarred}, isUnread: ${isUnread}",
        )
        return when {
            groupId != null ->
                when {
                    isStarred ->
                        if (sortAscending) articleDao.queryArticleWithFeedByGroupIdWhenIsStarredAscending(accountId, groupId, true) // Brief You (Lede): oldest first
                        else articleDao.queryArticleWithFeedByGroupIdWhenIsStarred(
                            accountId,
                            groupId,
                            true,
                        )

                    isUnread ->
                        if (sortAscending) // Brief You: a fixed order per query, so an index can be used
                            articleDao.queryArticleWithFeedByGroupIdWhenIsUnreadAscending(
                                accountId,
                                groupId,
                                true,
                            )
                        else
                            articleDao.queryArticleWithFeedByGroupIdWhenIsUnread(
                                accountId,
                                groupId,
                                true,
                            )

                    else -> if (sortAscending) articleDao.queryArticleWithFeedByGroupIdWhenIsAllAscending(accountId, groupId) else articleDao.queryArticleWithFeedByGroupIdWhenIsAll(accountId, groupId) // Brief You (Lede)
                }

            feedId != null ->
                when {
                    isStarred ->
                        if (sortAscending) articleDao.queryArticleWithFeedByFeedIdWhenIsStarredAscending(accountId, feedId, true) // Brief You (Lede): oldest first
                        else articleDao.queryArticleWithFeedByFeedIdWhenIsStarred(
                            accountId,
                            feedId,
                            true,
                        )

                    isUnread ->
                        if (sortAscending) // Brief You: a fixed order per query, so an index can be used
                            articleDao.queryArticleWithFeedByFeedIdWhenIsUnreadAscending(
                                accountId,
                                feedId,
                                true,
                            )
                        else
                            articleDao.queryArticleWithFeedByFeedIdWhenIsUnread(
                                accountId,
                                feedId,
                                true,
                            )

                    else -> if (sortAscending) articleDao.queryArticleWithFeedByFeedIdWhenIsAllAscending(accountId, feedId) else articleDao.queryArticleWithFeedByFeedIdWhenIsAll(accountId, feedId) // Brief You (Lede)
                }

            else ->
                when {
                    isStarred -> if (sortAscending) articleDao.queryArticleWithFeedWhenIsStarredAscending(accountId, true) else articleDao.queryArticleWithFeedWhenIsStarred(accountId, true) // Brief You (Lede)
                    isUnread ->
                        if (sortAscending) // Brief You
                            articleDao.queryArticleWithFeedWhenIsUnreadAscending(accountId, true)
                        else articleDao.queryArticleWithFeedWhenIsUnread(accountId, true)

                    else -> if (sortAscending) articleDao.queryArticleWithFeedWhenIsAllAscending(accountId) else articleDao.queryArticleWithFeedWhenIsAll(accountId) // Brief You (Lede)
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun pullImportant(isStarred: Boolean, isUnread: Boolean): Flow<Map<String, Int>> {
        val accountId = accountService.getCurrentAccountId()
        Log.i(
            "RLog",
            "pullImportant: accountId: ${accountId}, isStarred: ${isStarred}, isUnread: ${isUnread}",
        )
        return when {
            isStarred -> articleDao.queryImportantCountWhenIsStarred(accountId, true)
            isUnread -> articleDao.queryImportantCountWhenIsUnread(accountId, true)
            else -> articleDao.queryImportantCountWhenIsAll(accountId)
        }
    }

    suspend fun findFeedById(id: String): Feed? = feedDao.queryById(id)

    suspend fun findGroupById(id: String): Group? = groupDao.queryById(id)

    suspend fun findArticleById(id: String): ArticleWithFeed? = articleDao.queryById(id)

    suspend fun isFeedExist(url: String): Boolean =
        feedDao.queryByLink(accountService.getCurrentAccountId(), url).isNotEmpty()

    suspend fun queryAllGroupWithFeeds(): List<GroupWithFeed> =
        groupDao.queryAllGroupWithFeed(accountService.getCurrentAccountId())

    open suspend fun renameGroup(group: Group) {
        groupDao.update(group)
    }

    open suspend fun renameFeed(feed: Feed) {
        updateFeed(feed)
    }

    open suspend fun moveFeed(originGroupId: String, feed: Feed) {
        updateFeed(feed)
    }

    open suspend fun changeFeedUrl(feed: Feed) {
        updateFeed(feed)
    }

    internal suspend fun updateFeed(feed: Feed) {
        feedDao.update(feed)
    }

    open suspend fun deleteGroup(group: Group, onlyDeleteNoStarred: Boolean? = false) {
        val accountId = group.accountId // Lede (audit, 25 Dec): its own account, whichever is open by now
        if (
            onlyDeleteNoStarred == true &&
                articleDao.countByGroupIdWhenIsStarred(accountId, group.id, true) > 0
        ) {
            return
        }
        deleteArticles(group = group, includeStarred = true)
        feedDao.deleteByGroupId(accountId, group.id)
        groupDao.delete(group)
    }

    open suspend fun deleteFeed(feed: Feed, onlyDeleteNoStarred: Boolean? = false) {
        if (
            onlyDeleteNoStarred == true &&
                articleDao.countByFeedIdWhenIsStarred(
                    feed.accountId,
                    feed.id,
                    true,
                ) > 0
        ) {
            return
        }
        deleteArticles(feed = feed, includeStarred = true)
        feedDao.delete(feed)
    }

    suspend fun deleteArticles(
        group: Group? = null,
        feed: Feed? = null,
        includeStarred: Boolean = false,
    ) {
        when {
            group != null ->
                articleDao.deleteByGroupId(
                    group.accountId,
                    group.id,
                    includeStarred,
                )

            feed != null ->
                articleDao.deleteByFeedId(
                    feed.accountId,
                    feed.id,
                    includeStarred,
                )
        }
    }

    suspend fun deleteAccountArticles(accountId: Int) {
        articleDao.deleteByAccountId(accountId)
    }

    suspend fun groupParseFullContent(group: Group, isFullContent: Boolean) {
        feedDao.updateIsFullContentByGroupId(
            accountService.getCurrentAccountId(),
            group.id,
            isFullContent,
        )
    }

    suspend fun groupOpenInBrowser(group: Group, isBrowser: Boolean) {
        feedDao.updateIsBrowserByGroupId(accountService.getCurrentAccountId(), group.id, isBrowser)
    }

    suspend fun groupAllowNotification(group: Group, isNotification: Boolean) {
        feedDao.updateIsNotificationByGroupId(
            accountService.getCurrentAccountId(),
            group.id,
            isNotification,
        )
    }

    suspend fun groupMoveToTargetGroup(group: Group, targetGroup: Group) {
        feedDao.updateTargetGroupIdByGroupId(
            accountService.getCurrentAccountId(),
            group.id,
            targetGroup.id,
        )
    }

    fun searchArticles(
        content: String,
        groupId: String?,
        feedId: String?,
        isStarred: Boolean,
        isUnread: Boolean,
        sortAscending: Boolean = false,
    ): PagingSource<Int, ArticleWithFeed> {
        val accountId = accountService.getCurrentAccountId()
        Log.i(
            "RLog",
            "searchArticles: content: ${content}, accountId: ${accountId}, groupId: ${groupId}, feedId: ${feedId}, isStarred: ${isStarred}, isUnread: ${isUnread}",
        )
        return when {
            groupId != null ->
                when {
                    isStarred ->
                        articleDao.searchArticleByGroupIdWhenIsStarred(
                            accountId,
                            content,
                            groupId,
                            true,
                        )

                    isUnread ->
                        articleDao.searchArticleByGroupIdWhenIsUnread(
                            accountId,
                            content,
                            groupId,
                            true,
                            sortAscending,
                        )

                    else -> articleDao.searchArticleByGroupIdWhenAll(accountId, content, groupId)
                }

            feedId != null ->
                when {
                    isStarred ->
                        articleDao.searchArticleByFeedIdWhenIsStarred(
                            accountId,
                            content,
                            feedId,
                            true,
                        )

                    isUnread ->
                        articleDao.searchArticleByFeedIdWhenIsUnread(
                            accountId,
                            content,
                            feedId,
                            true,
                            sortAscending,
                        )

                    else -> articleDao.searchArticleByFeedIdWhenAll(accountId, content, feedId)
                }

            else ->
                when {
                    isStarred -> articleDao.searchArticleWhenIsStarred(accountId, content, true)
                    isUnread ->
                        articleDao.searchArticleWhenIsUnread(
                            accountId,
                            content,
                            true,
                            sortAscending,
                        )

                    else -> articleDao.searchArticleWhenAll(accountId, content)
                }
        }
    }

    suspend fun queryUnreadFullContentArticles() =
        articleDao.queryUnreadFullContentArticles(accountService.getCurrentAccountId())
}
