package me.ash.reader.domain.data

import android.util.Log
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.di.IODispatcher
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex

private const val TAG = "DiffMapHolder"

@OptIn(FlowPreview::class)
class DiffMapHolder @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    private val accountService: AccountService,
    private val rssService: RssService,
) {
    val diffMap = mutableStateMapOf<String, Diff>()

    private val pendingSyncDiffs = mutableStateMapOf<String, Diff>()
    private val syncedDiffs = mutableMapOf<String, Diff>()

    val diffMapSnapshotFlow = snapshotFlow { diffMap.toMap() }.stateIn(
        applicationScope, SharingStarted.Eagerly, emptyMap()
    )

    private val pendingSyncDiffsSnapshotFlow = snapshotFlow { pendingSyncDiffs.toMap() }.stateIn(
        applicationScope, SharingStarted.Eagerly, emptyMap()
    )

    val shouldSyncWithRemote get() = currentAccount?.type != AccountType.Local

    private val fileLock = Mutex()

    private val cacheDir = context.cacheDir.resolve("diff")
    private var userCacheDir = cacheDir

    private var currentAccount: Account? = null

    private val cacheFile: File get() = userCacheDir.resolve("diff_map.json")

    /** Lede (12 Dec, from Brief You): the changes a save is writing to the database at this moment. */
    @Volatile
    private var inFlight: Map<String, Diff> = emptyMap()
    private val commitLock = Mutex()

    var dbJob: Job? = null
    var remoteJob: Job? = null

    init {
        applicationScope.launch {
            accountService.currentAccountFlow.mapNotNull { it }.collect { account ->
                val previousAccount = currentAccount
                if (previousAccount != null && previousAccount != account) {
                    cleanup(previousAccount)
                }
                currentAccount = account
                init(account)
            }
        }
    }

    private fun init(account: Account) {
        userCacheDir = cacheDir.resolve(account.id.toString())
        commitDiffsFromCache()
        commitOnChange()
        if (account.type != AccountType.Local) {
            syncOnChange()
        }
    }

    /** The marks not saved yet go into the file of the account that is left, before the next one's are read. */
    private suspend fun cleanup(account: Account) {
        dbJob?.cancel()
        remoteJob?.cancel()
        val leaving = diffMap.toMap()
        val file = cacheFile
        diffMap.clear()
        pendingSyncDiffs.clear()
        syncedDiffs.clear()
        if (leaving.isNotEmpty()) withContext(ioDispatcher) { fileLock.withLock { DiffFile.write(file, leaving) } }
    }

    private fun commitOnChange() {
        dbJob = applicationScope.launch(ioDispatcher) {
            diffMapSnapshotFlow.debounce(2_000).collect {
                if (it.isNotEmpty()) {
                    writeDiffsToCache()
                }
            }
        }
    }

    private fun syncOnChange() {
        remoteJob = applicationScope.launch(ioDispatcher) {
            pendingSyncDiffsSnapshotFlow.debounce(2_000).collect {
                withContext(ioDispatcher) {
                    syncDiffsWithRemote(it)
                }
            }
        }
    }

    fun checkIfUnread(articleWithFeed: ArticleWithFeed): Boolean {
        return diffMap[articleWithFeed.article.id]?.isUnread ?: articleWithFeed.article.isUnread
    }

    /**
     * Updates the diff map with changes to an article's read/unread status.
     *
     * This function manages a map (`diffMap`) that tracks pending changes (diffs) to the
     * read/unread status of articles. These changes are not immediately applied to the
     * underlying data store but are held in `diffMap` until a later commit operation.
     *
     * The function supports three modes of updating:
     *
     * 1. **Toggle:** If `isUnread` is `null`, the function toggles the current read/unread
     *    status of the article.  If the article is currently unread, it will be marked as read,
     *    and vice-versa.
     * 2. **Mark as Unread:** If `isUnread` is `true`, the article will be marked as unread,
     *    regardless of its current status.
     * 3. **Mark as Read:** If `isUnread` is `false`, the article will be marked as read,
     *    regardless of its current status.
     *
     * The function determines if a change needs to be tracked based on the current status and desired status:
     *  - If the requested change matches the article's current status, the diff is removed from the map, if it exists. (No change is needed.)
     *  - Otherwise, the diff is added to or updated in the map.
     *
     * @param articleWithFeed The article and its associated feed data. This is used to identify the article
     *                        and access its current read/unread state.
     * @param isUnread An optional boolean indicating the desired read/unread status of the article.
     *                 - `null`: Toggles the current read/unread status.
     *                 - `true`: Marks the article as unread.
     *                 - `false`: Marks the article as read.
     *
     * @return A [Diff] object representing the changes made to the article.
     *
     * @see Diff
     */
    private fun updateDiffInternal(
        articleWithFeed: ArticleWithFeed, isUnread: Boolean? = null
    ): Diff? {
        val articleId = articleWithFeed.article.id

        val diff = diffMap[articleId]

        if (diff == null) {
            val isUnread = isUnread ?: !articleWithFeed.article.isUnread
            val diff = Diff(
                isUnread = isUnread, articleWithFeed = articleWithFeed
            )
            diffMap[articleId] = diff
            return diff
        } else {
            if (isUnread == null || diff.isUnread != isUnread) {
                val flipped = diff.copy(isUnread = !diff.isUnread)
                if (inFlight[articleId] == diff) {
                    // Lede (12 Dec, from Brief You): this change is being written to the database right
                    // now, so taking it back is a change of its own (dropping it would leave the article
                    // as the write puts it: read, after an Undo).
                    diffMap[articleId] = flipped
                } else {
                    diffMap.remove(articleId)
                }
                return flipped
            }
        }
        return null
    }

    fun updateDiff(
        vararg articleWithFeed: ArticleWithFeed, isUnread: Boolean? = null
    ) {
        val appliedDiffs = articleWithFeed.mapNotNull {
            updateDiffInternal(it, isUnread)
        }
        if (shouldSyncWithRemote) {
            appliedDiffs.forEach {
                appendDiffToSync(it)
            }
        }
    }

    private fun appendDiffToSync(diff: Diff) {
        val syncedDiff = syncedDiffs[diff.articleId]
        if (syncedDiff == null || syncedDiff.isUnread != diff.isUnread) {
            pendingSyncDiffs[diff.articleId] = diff
        }
    }

    fun commitDiffsToDb() {
        applicationScope.launch(ioDispatcher) {
            // Brief You: write first, then forget only the changes that were written. Read You
            // cleared every change (in a separate coroutine) before writing, so anything marked
            // read or unread in between was dropped, and lists briefly showed the old state:
            // articles "went back" to unread (Read You #1254, #1285).
            // Lede (12 Dec, from Brief You): one save at a time, so two saves can't write the same
            // change twice or in the wrong order.
            commitLock.withLock {
                val committed = diffMap.toMap()
                if (committed.isEmpty()) return@withLock
                inFlight = committed
                val markAsReadArticles = committed.filter { !it.value.isUnread }.map { it.key }.toSet()
                val markAsUnreadArticles = committed.filter { it.value.isUnread }.map { it.key }.toSet()
                try {
                    rssService.get().batchMarkAsRead(articleIds = markAsReadArticles, isUnread = false)
                    rssService.get().batchMarkAsRead(articleIds = markAsUnreadArticles, isUnread = true)
                } catch (e: Exception) {
                    inFlight = emptyMap()
                    throw e
                }
                committed.forEach { (id, diff) -> if (diffMap[id] == diff) diffMap.remove(id) }
                inFlight = emptyMap()
                writeDiffsToCache() // Lede (audit, 26 Dec, F12): takes the file away when nothing is left
            }
        }
    }

    /**
     * Lede (audit, 26 Dec, F12): the marks are written beside the file and moved into its place, one save at a time. They
     * were written straight into it, by several saves at once: a phone that stopped in that moment left half a file, and
     * Lede closed at every start from then on, until its cache was cleared by hand.
     */
    private fun writeDiffsToCache() {
        val file = cacheFile
        applicationScope.launch(ioDispatcher) {
            fileLock.withLock { if (file == cacheFile) DiffFile.write(file, diffMap.toMap()) } // not when another account is open by now
        }
    }

    private suspend fun syncDiffsWithRemote(diffs: Map<String, Diff>) {
        if (!shouldSyncWithRemote) return
        if (diffs.isEmpty()) return
        val toBeSync = diffs
        val markAsReadArticles =
            toBeSync.filter { !it.value.isUnread }.map { it.key }.toSet()
        val markAsUnreadArticles =
            toBeSync.filter { it.value.isUnread }.map { it.key }.toSet()

        val rssService = rssService.get()

        val synced = supervisorScope {
            val read = async {
                rssService.syncReadStatus(
                    articleIds = markAsReadArticles,
                    isUnread = false
                )
            }
            val unread = async {
                rssService.syncReadStatus(
                    articleIds = markAsUnreadArticles,
                    isUnread = true
                )
            }
            runCatching { read.await() }.getOrElse { emptySet() } +
                    runCatching { unread.await() }.getOrElse { emptySet() }
        }

        pendingSyncDiffs -= synced
        syncedDiffs += diffs.filter { synced.contains(it.key) }
    }

    private fun commitDiffsFromCache() {
        val file = cacheFile
        applicationScope.launch(ioDispatcher) {
            val kept = fileLock.withLock { DiffFile.read(file) }
            // A story marked since this start keeps its newer mark.
            kept.forEach { (id, diff) -> if (id !in diffMap) diffMap[id] = diff }
        }.invokeOnCompletion {
            commitDiffsToDb()
        }
    }

}

/** The file the read marks wait in until they are in the database (see [DiffMapHolder.writeDiffsToCache]). */
internal object DiffFile {
    private val gson = Gson()

    /** [marks] into [file], whole or not at all; no marks, no file. */
    fun write(file: File, marks: Map<String, Diff>) {
        runCatching {
            if (marks.isEmpty()) { file.delete(); return }
            val beside = File(file.path + ".new")
            file.parentFile?.mkdirs()
            beside.writeText(gson.toJson(marks))
            if (!beside.renameTo(file)) { file.delete(); beside.renameTo(file) }
        }.onFailure { Log.w("RLog", "read marks not kept: $it") }
    }

    /** The marks in [file]. One that can't be read is taken away: a few marks are lost, not the app. */
    fun read(file: File): Map<String, Diff> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            gson.fromJson<Map<String, Diff?>>(file.readText(), object : TypeToken<Map<String, Diff>>() {}.type).orEmpty()
                .mapNotNull { (id, diff) -> diff?.let { id to it } }.toMap()
        }.getOrElse {
            Log.w("RLog", "read marks could not be read, file dropped: $it")
            file.delete()
            emptyMap()
        }
    }
}

data class Diff(
    val isUnread: Boolean, val articleId: String, val feedId: String
) {
    constructor(isUnread: Boolean, articleWithFeed: ArticleWithFeed) : this(
        isUnread = isUnread,
        articleId = articleWithFeed.article.id,
        feedId = articleWithFeed.feed.id,
    )
}
