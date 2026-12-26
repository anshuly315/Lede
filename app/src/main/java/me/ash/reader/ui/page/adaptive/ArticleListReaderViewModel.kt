package me.ash.reader.ui.page.adaptive

import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import me.ash.reader.brief.documents.documentShown
import me.ash.reader.brief.reading.FeedContent // Brief You
import android.net.Uri
import androidx.compose.ui.util.fastFirstOrNull
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Date
import javax.inject.Inject
import kotlin.collections.any
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged // Lede
import kotlinx.coroutines.flow.filter // Brief You
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.readlater.BrowserSites
import kotlinx.coroutines.async // Brief You
import kotlinx.coroutines.Deferred // Brief You
import me.ash.reader.domain.data.ArticlePagingListUseCase
import me.ash.reader.domain.data.DiffMapHolder
import me.ash.reader.domain.data.FilterState
import me.ash.reader.domain.data.FilterStateUseCase
import me.ash.reader.domain.data.GroupWithFeedsListUseCase
import me.ash.reader.domain.data.PagerData
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.MarkAsReadConditions
import me.ash.reader.domain.service.LocalRssService
import me.ash.reader.domain.service.RssService
import me.ash.reader.domain.service.SyncWorker
import me.ash.reader.infrastructure.android.AndroidImageDownloader
import me.ash.reader.brief.readaloud.TextToSpeechManager // Brief You
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.preference.PullToLoadNextFeedPreference
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.infrastructure.rss.ReaderCacheHelper
import timber.log.Timber
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.motion.LedeToast
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.reading.EmailContent
import me.ash.reader.brief.reading.FullArticleChoice
import me.ash.reader.brief.reading.Notice
import me.ash.reader.R
import me.ash.reader.brief.app.hasInternet
import me.ash.reader.brief.documents.documentProblem
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.readlater.SavedReload
import me.ash.reader.domain.service.GoogleReaderRssService

private const val TAG = "FlowViewModel"

@OptIn(FlowPreview::class)
@HiltViewModel()
class ArticleListReaderViewModel
@Inject
constructor(
    private val rssService: RssService,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @ApplicationScope private val applicationScope: CoroutineScope,
    val diffMapHolder: DiffMapHolder,
    private val filterStateUseCase: FilterStateUseCase,
    private val groupWithFeedsListUseCase: GroupWithFeedsListUseCase,
    private val settingsProvider: SettingsProvider,
    private val readerCacheHelper: ReaderCacheHelper,
    val textToSpeechManager: TextToSpeechManager,
    private val imageDownloader: AndroidImageDownloader,
    private val articleListUseCase: ArticlePagingListUseCase,
    workManager: WorkManager,
    @param:dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context, // Lede: words for a failed load
) : ViewModel() {

    // Brief You: the list made for the filter shown now, never the one before it. The list for a
    // new feed is made in the background, so for a moment the old one can still be there; the
    // screen then slid in with the previous feed's list and animated over to the new one, building
    // two lists at once.
    private fun isCurrent(pagerData: PagerData) =
        pagerData.filterState == filterStateUseCase.filterStateFlow.value

    val flowUiState: StateFlow<FlowUiState?> =
        articleListUseCase.pagerFlow
            .filter { isCurrent(it) } // Brief You
            .combine(groupWithFeedsListUseCase.groupWithFeedListFlow) {
                pagerData,
                groupWithFeedsList ->
                val filterState = pagerData.filterState
                var nextFilterState: FilterState? = null
                if (filterState.group != null) {
                    val groupList = groupWithFeedsList.map { it.group }
                    val index = groupList.indexOfFirst { it.id == filterState.group.id }
                    if (index != -1) {
                        val nextGroup = groupList.getOrNull(index + 1)
                        if (nextGroup != null) {
                            nextFilterState = filterState.copy(group = nextGroup)
                        }
                    } else {
                        val allGroupList =
                            rssService.get().queryAllGroupWithFeeds().map { it.group }
                        val index = allGroupList.indexOfFirst { it.id == filterState.group.id }
                        if (index != -1) {
                            val nextGroup =
                                allGroupList.subList(index, allGroupList.size).fastFirstOrNull {
                                    groupList.map { it.id }.contains(it.id)
                                }
                            if (nextGroup != null) {
                                nextFilterState = filterState.copy(group = nextGroup)
                            }
                        }
                    }
                } else if (filterState.feed != null) {
                    val feedList = groupWithFeedsList.flatMap { it.feeds }
                    val index = feedList.indexOfFirst { it.id == filterState.feed.id }
                    if (index != -1) {
                        val nextFeed = feedList.getOrNull(index + 1)
                        if (nextFeed != null) {
                            nextFilterState = filterState.copy(feed = nextFeed)
                        }
                    } else {
                        val allFeedList =
                            rssService.get().queryAllGroupWithFeeds().flatMap { it.feeds }
                        val index = allFeedList.indexOfFirst { it.id == filterState.feed.id }
                        if (index != -1) {
                            val nextFeed =
                                allFeedList.subList(index, allFeedList.size).fastFirstOrNull {
                                    feedList.map { it.id }.contains(it.id)
                                }
                            if (nextFeed != null) {
                                nextFilterState = filterState.copy(feed = nextFeed)
                            }
                        }
                    }
                }
                FlowUiState(nextFilterState = nextFilterState, pagerData = pagerData)
            }
            // Brief You: ready from the screen's first frame when its list is already made (the
            // next feed or group is filled in a moment later when it needs the database). It used
            // to start empty, so the first frame was blank and the whole page was built mid-slide.
            .stateIn(viewModelScope, SharingStarted.Eagerly, firstFlowUiState())

    /** Brief You: the list screen's state at once, from what is in memory (see [flowUiState]). */
    private fun firstFlowUiState(): FlowUiState? {
        val pagerData = articleListUseCase.pagerFlow.value
        if (!isCurrent(pagerData)) return null
        val filterState = pagerData.filterState
        val groups = groupWithFeedsListUseCase.groupWithFeedListFlow.value
        val next =
            when {
                filterState.group != null ->
                    groups.map { it.group }.let { list ->
                        list.indexOfFirst { it.id == filterState.group.id }.takeIf { it != -1 }
                            ?.let { list.getOrNull(it + 1) }?.let { filterState.copy(group = it) }
                    }
                filterState.feed != null ->
                    groups.flatMap { it.feeds }.let { list ->
                        list.indexOfFirst { it.id == filterState.feed.id }.takeIf { it != -1 }
                            ?.let { list.getOrNull(it + 1) }?.let { filterState.copy(feed = it) }
                    }
                else -> null
            }
        return FlowUiState(nextFilterState = next, pagerData = pagerData)
    }

    private val syncWorkerStatusFlow =
        workManager
            .getWorkInfosByTagFlow(SyncWorker.SYNC_TAG)
            .map { it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _isSyncingFlow = MutableStateFlow(false)
    val isSyncingFlow = _isSyncingFlow.asStateFlow()

    init {
        viewModelScope.launch {
            syncWorkerStatusFlow.debounce(500L).collect { _isSyncingFlow.value = it }
        }
    }

    fun updateReadStatus(
        groupId: String?,
        feedId: String?,
        articleId: String?,
        conditions: MarkAsReadConditions,
        isUnread: Boolean,
    ) {
        applicationScope.launch(ioDispatcher) {
            val repo = rssService.get()
            val before = conditions.toDate()
            // Lede (13 Dec): the toolbar's Mark all as read gets the same Undo bar as swiping up on the list.
            val wereUnread =
                if (articleId == null && !isUnread)
                    runCatching { repo.unreadIdsBefore(groupId, feedId, before) }.getOrDefault(emptyList())
                else emptyList()
            repo.markAsRead(
                groupId = groupId,
                feedId = feedId,
                articleId = articleId,
                before = before,
                isUnread = isUnread,
            )
            if (wereUnread.isNotEmpty()) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    LedeToast.showWithAction(
                        if (wereUnread.size == 1) "1 story marked as read" else "${wereUnread.size} stories marked as read", "Undo",
                    ) {
                        // Lede (audit, 26 Dec, F111): a few writes. One for each story took minutes for a long list,
                        // and what was left when Lede was closed meanwhile stayed read.
                        applicationScope.launch(ioDispatcher) { runCatching { repo.markStories(wereUnread.toSet(), isUnread = true) } }
                    }
                }
            }
        }
    }

    fun updateStarredStatus(articleId: String?, isStarred: Boolean) {
        applicationScope.launch(ioDispatcher) {
            if (articleId != null) {
                rssService.get().markAsStarred(articleId = articleId, isStarred = isStarred)
            }
        }
    }

    fun markAsReadFromListByDate(date: Date, isBefore: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            val items =
                articleListUseCase.itemSnapshotList
                    .filterIsInstance<ArticleFlowItem.Article>()
                    .map { it.articleWithFeed }
                    .filter {
                        if (isBefore) {
                            date > it.article.date && it.article.isUnread
                        } else {
                            date < it.article.date && it.article.isUnread
                        }
                    }
                    .distinctBy { it.article.id }

            diffMapHolder.updateDiff(articleWithFeed = items.toTypedArray(), isUnread = false)
        }
    }

    fun loadNextFeedOrGroup() {
        viewModelScope.launch {
            if (
                settingsProvider.settings.pullToSwitchFeed ==
                    PullToLoadNextFeedPreference.MarkAsReadAndLoadNextFeed
            ) {
                markAllAsRead()
            }
            flowUiState.value?.nextFilterState?.let { filterStateUseCase.updateFilterState(it) }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            val items =
                articleListUseCase.itemSnapshotList.items
                    .filterIsInstance<ArticleFlowItem.Article>()
                    .map { it.articleWithFeed }

            // Lede (round 8): the stories that were still unread, so Undo can bring them back.
            val wereUnread = items.filter { diffMapHolder.checkIfUnread(it) }
            diffMapHolder.updateDiff(articleWithFeed = items.toTypedArray(), isUnread = false)
            if (wereUnread.isNotEmpty()) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    LedeToast.showWithAction(
                        if (wereUnread.size == 1) "1 story marked as read" else "${wereUnread.size} stories marked as read", "Undo",
                    ) { diffMapHolder.updateDiff(articleWithFeed = wereUnread.toTypedArray(), isUnread = true) }
                }
            }
        }
    }

    fun sync() {
        me.ash.reader.brief.app.SyncStatus.ask() // Lede (audit, 25 Dec): says so when it fails
        diffMapHolder.commitDiffsToDb()
        viewModelScope.launch {
            _isSyncingFlow.value = true
            val isSyncing = syncWorkerStatusFlow.value
            if (!isSyncing) {
                delay(1000L)
                if (syncWorkerStatusFlow.value == false) {
                    _isSyncingFlow.value = false
                }
            }
        }
        applicationScope.launch(ioDispatcher) {
            val filterState = filterStateUseCase.filterStateFlow.value
            val service = rssService.get()
            when (service) {
                is LocalRssService ->
                    service.doSyncOneTime(
                        feedId = filterState.feed?.id,
                        groupId = filterState.group?.id,
                    )

                is GoogleReaderRssService ->
                    service.doSyncOneTime(
                        feedId = filterState.feed?.id,
                        groupId = filterState.group?.id,
                    )

                else -> service.doSyncOneTime()
            }
        }
    }

    fun resetFilter() =
        filterStateUseCase.updateFilterState(feed = null, group = null, searchContent = null)

    fun changeFilter(filterState: FilterState) {
        filterStateUseCase.updateFilterState(
            filterState.feed,
            filterState.group,
            filterState.filter,
        )
    }

    fun inputSearchContent(content: String? = null) {
        if (content != filterStateUseCase.filterStateFlow.value.searchContent)
            filterStateUseCase.updateFilterState(searchContent = content)
    }

    private val _readingUiState = MutableStateFlow(ReadingUiState())
    val readingUiState: StateFlow<ReadingUiState> = _readingUiState.asStateFlow()

    private val _readerState: MutableStateFlow<ReaderState> = MutableStateFlow(ReaderState())
    val readerStateStateFlow = _readerState.asStateFlow()

    private val currentArticle: Article?
        get() = readingUiState.value.articleWithFeed?.article

    private val currentFeed: Feed?
        get() = readingUiState.value.articleWithFeed?.feed

    /** Brief You: the article already started by [openNow] (the pane asks again when it opens). */
    private var openedEarly: String? = null
    private var openNowAt = 0L // Brief You: Nightly stutter log

    /**
     * Brief You: starts the article as it is tapped, before its page is made, so with a prepared
     * article the page has it in its first frame (it was started a few frames later, once the
     * page was there, from the page itself).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun openNow(articleId: String, listIndex: Int?) {
        openNowAt = SystemClock.uptimeMillis() // Nightly stutter log
        // Prepared on the press and ready: shown right here, so the page has it when it is made.
        val ready =
            preparedArticle?.takeIf { it.first == articleId }?.second
                ?.takeIf { it.isCompleted && !it.isCancelled }
                ?.let { runCatching { it.getCompleted() }.getOrNull() }
        val readyContent = ready?.second
        if (ready != null && readyContent != null) {
            preparedArticle = null
            showPrepared(ready.first, readyContent)
            PerfLog.note("open: prepared article shown on the tap") // Nightly stutter log
        } else {
            load(articleId, listIndex)
        }
        // The page asks again when it is made; that is skipped (see initData).
        openedEarly = articleId
    }

    /** The prepared article on the page (what [load] does with it, without waiting). */
    private fun showPrepared(item: ArticleWithFeed, content: ReaderState.ContentState) {
        markOpened(item) // Brief You: not an episode or video (see markOpened)
        _readingUiState.update {
            it.copy(articleWithFeed = item, isStarred = item.article.isStarred, isUnread = false)
        }
        _readerState.update {
            it.copy(
                    articleId = item.article.id,
                    feedName = item.feed.name,
                    title = item.article.title,
                    author = EmailContent.readableAuthor(item.article.author),
                    link = item.article.link,
                    publishedDate = item.article.date,
                )
                .prefetchArticleId()
                .copy(content = content)
        }
    }

    /**
     * Lede (audit, 26 Dec, F82): the id of a story that was asked for but is not on the phone any more: tapped in an older
     * alert, in a widget, or in the list of caught words, after it was cleaned up or its feed was unfollowed. That closed
     * Lede; the page says so now and goes back to the list.
     */
    private val goneStories = Channel<String>(Channel.CONFLATED)
    val goneStory = goneStories.receiveAsFlow()

    fun initData(articleId: String, listIndex: Int? = null) {
        if (openedEarly != null) { // Brief You
            val early = openedEarly // Brief You
            openedEarly = null // Brief You
            if (early == articleId) return // Brief You: already started on the tap (openNow)
        } // Brief You
        load(articleId, listIndex) // Brief You
    }

    // Brief You: what initData did, also started by openNow.
    private fun load(articleId: String, listIndex: Int?) {
        viewModelScope.launch {
            val snapshotList = articleListUseCase.itemSnapshotList

            val itemByIndex =
                listIndex?.let { snapshotList.getOrNull(it) as? ArticleFlowItem.Article }

            val itemFromList =
                if (itemByIndex != null && itemByIndex.articleWithFeed.article.id != articleId) {
                    itemByIndex
                } else {
                    snapshotList.find { item ->
                        item is ArticleFlowItem.Article &&
                            item.articleWithFeed.article.id == articleId
                    } as? ArticleFlowItem.Article
                }

            // Brief You: list rows leave out the article's text (so lists load quickly), so the
            // article is read here in full, by its id.
            val listItem = itemByIndex?.articleWithFeed ?: itemFromList?.articleWithFeed
            // Brief You: read already when the row was pressed (see prepareArticle), else now.
            val targetId = listItem?.article?.id ?: articleId // Brief You
            val ready = preparedArticle?.takeIf { it.first == targetId }?.second // Brief You
            preparedArticle = null // Brief You
            val waitFrom = SystemClock.uptimeMillis() // Brief You: Nightly stutter log
            if (openNowAt > 0) PerfLog.note("open: started ${waitFrom - openNowAt} ms after the tap") // Brief You: Nightly stutter log
            openNowAt = 0L // Brief You
            val wasReady = ready?.isCompleted == true // Brief You
            // Lede (25 Dec): a page turned to while its text was still being fetched left the old story standing until it had
            // come (up to 15 seconds). It opens with its headline now, and the text follows.
            val readyArticle = ready?.let { withTimeoutOrNull(PREPARED_MS) { runCatching { it.await() }.getOrNull() } } // Brief You
            PerfLog.note( // Brief You: Nightly stutter log
                when { // Brief You
                    ready == null -> "open: not prepared, reading it now" // Brief You
                    wasReady -> "open: prepared article ready" // Brief You
                    else -> "open: waited ${android.os.SystemClock.uptimeMillis() - waitFrom} ms for the prepared article" // Brief You
                } // Brief You
            ) // Brief You
            val item =
                readyArticle?.first // Brief You
                    ?: rssService.get().findArticleById(targetId) ?: listItem // Brief You
            if (item == null) { // Lede (audit, 26 Dec, F82): see goneStory
                goneStories.trySend(articleId)
                return@launch
            }

            markOpened(item) // Brief You: not an episode or video (see markOpened)
            item.run {
                _readingUiState.update {
                    it.copy(articleWithFeed = this, isStarred = article.isStarred, isUnread = false)
                }
                _readerState.update {
                    it.copy(
                            articleId = article.id,
                            feedName = feed.name,
                            title = article.title,
                            author = EmailContent.readableAuthor(article.author), // Brief You: no "delivery_…@bounce" senders
                            link = article.link,
                            publishedDate = article.date,
                        )
                        .prefetchArticleId()
                        .let { state -> // Brief You: the text tidied on the press when it was
                            readyArticle?.second?.let { state.copy(content = it) } ?: state.renderContent(this)
                        }
                        .also { PerfLog.note("open: article on the page (${if (it.content is ReaderState.Loading) "text still loading" else "with its text"})") } // Brief You: Nightly stutter log
                }
            }
        }
    }

    /**
     * Brief You: an article row is pressed. The article is read and its text tidied now, while the
     * finger is still down (a tap lasts about 0.1 s), so when it opens the page has its title and
     * text from its first frame and is seen sliding in (it slid in empty, and everything popped in
     * as the slide ended). [initData] takes it when the same article is opened.
     */
    private var preparedArticle: Pair<String, Deferred<Pair<ArticleWithFeed, ReaderState.ContentState?>>>? = null

    fun prepareArticle(listItem: ArticleWithFeed) {
        val id = listItem.article.id
        if (preparedArticle?.first == id) return
        preparedArticle?.second?.cancel()
        preparedArticle =
            id to
                viewModelScope.async {
                    val started = SystemClock.uptimeMillis()
                    val item = rssService.get().findArticleById(id) ?: listItem
                    val read = SystemClock.uptimeMillis()
                    val content =
                        if (FullArticleChoice.opensInFull(item)) { // Brief You (Lede): or opened in full before; not a saved page (21 Dec)
                            // Only a full text already kept; one still to fetch is fetched on opening.
                            readerCacheHelper.readFullContent(id).getOrNull()?.let {
                                ReaderState.FullContent(FeedContent.forReaderInBackground(it, item.article.link, item.article.title))
                            }
                        } else {
                            ReaderState.Description(FeedContent.forReaderInBackground(item.article.rawDescription, item.article.link, item.article.title))
                        }
                    PerfLog.note(
                        "prepared: read in ${read - started} ms, text tidied in ${android.os.SystemClock.uptimeMillis() - read} ms" +
                            if (content == null) " (full text still to fetch)" else ""
                    ) // Nightly stutter log
                    item to content
                }
    }

    /**
     * Lede: the articles either side of the open one, fully loaded (the full text fetched when the
     * feed uses it) for the page turn, which draws them beside the page. The one turned to is
     * handed to [initData] as the prepared article, so it opens with the very same text.
     */
    private val neighbours = LinkedHashMap<String, Deferred<Pair<ArticleWithFeed, ReaderState.ContentState?>>>()

    fun neighbour(id: String): Deferred<Pair<ArticleWithFeed, ReaderState.ContentState?>>? {
        neighbours[id]?.takeIf { !it.isCancelled }?.let { return it }
        val job =
            viewModelScope.async {
                val item = rssService.get().findArticleById(id) ?: throw IllegalStateException("article $id not found")
                val content =
                    if (FullArticleChoice.opensInFull(item)) { // Brief You (Lede)
                        readerCacheHelper.readOrFetchFullContent(item.article, ahead = true).getOrNull()?.let {
                            ReaderState.FullContent(FeedContent.forReaderInBackground(it, item.article.link, item.article.title))
                        }
                    } else {
                        ReaderState.Description(FeedContent.forReaderInBackground(item.article.rawDescription, item.article.link, item.article.title))
                    }
                item to content
            }
        neighbours[id] = job
        while (neighbours.size > 12) neighbours.remove(neighbours.keys.first())
        return job
    }

    /** Lede (25 Dec): the article [id] without its full text, for the page beside while that is still being fetched. */
    suspend fun headlineOf(id: String): Pair<ArticleWithFeed, ReaderState.ContentState?>? = rssService.get().findArticleById(id)?.let { it to null }

    /**
     * Lede: loads one more article past [index] in the list ([step] +1 ahead, -1 back), so after a
     * page turn the new page beside is ready too and swipes can follow one another.
     */
    fun preloadBeyond(index: Int, step: Int, count: Int = 1) {
        val items = articleListUseCase.itemSnapshotList
        var i = index + step
        var left = count
        while (i in 0 until items.size && left > 0) {
            val item = items[i]
            if (item is ArticleFlowItem.Article) {
                // Lede (25 Dec): where each page takes a whole hidden browser, only the ones right beside are got ready.
                if (!BrowserSites.needs(item.articleWithFeed.article.link)) neighbour(item.articleWithFeed.article.id)
                left--
            }
            i += step
        }
    }

    /** Lede: the page turn's article opens with the text already drawn beside the page. */
    fun useNeighbour(id: String) {
        val job = neighbours[id] ?: return
        preparedArticle?.takeIf { it.first != id }?.second?.cancel()
        preparedArticle = id to job
    }

    /**
     * Lede: the open article's < previous and next > (and so sideways page turns) come from the list
     * it was opened from, looked up once as the article opened. When the list had not loaded yet (the
     * app restarted on the article, "Reopen the last article") or the article was past the rows loaded
     * so far, it got none: the bar's arrows stayed dim and swiping did nothing for that article. Look
     * again whenever the list changes, and ask the list for its next rows while the open article is
     * near or past the end of what is loaded (at most [NEIGHBOUR_SEARCH_LIMIT] rows).
     */
    init {
        viewModelScope.launch {
            androidx.compose.runtime.snapshotFlow { articleListUseCase.itemSnapshotList }
                .combine(_readerState.map { it.articleId }.distinctUntilChanged()) { _, id -> id }
                .collect { id -> if (id != null) refreshNeighbours(id) }
        }
    }

    private fun refreshNeighbours(id: String) {
        if (currentArticle?.id != id) return // the article is still being opened
        val items = articleListUseCase.itemSnapshotList
        val index = items.indexOfFirst { it is ArticleFlowItem.Article && it.articleWithFeed.article.id == id }
        val found = if (index == -1) null else _readerState.value.prefetchArticleId()
        // Not found yet, or found with nothing after it: the list may have more rows to load.
        if ((found == null || found.nextArticle == null) && items.size in 1 until NEIGHBOUR_SEARCH_LIMIT) {
            runCatching { articleListUseCase.pagingDataPresenter[items.size - 1] } // a read near the end loads the next rows
        }
        if (found == null) return // keep what it has (the article may have just left the list)
        _readerState.update {
            if (it.articleId != id ||
                (it.nextArticle == found.nextArticle && it.previousArticle == found.previousArticle)) it
            else it.copy(nextArticle = found.nextArticle, previousArticle = found.previousArticle, listIndex = found.listIndex)
        }
    }

    fun clearReadingData() {
        _readingUiState.update { ReadingUiState() }
        _readerState.update { ReaderState() }
    }

    suspend fun ReaderState.renderContent(articleWithFeed: ArticleWithFeed): ReaderState {
        val contentState =
            if (FullArticleChoice.opensInFull(articleWithFeed)) { // Brief You (Lede): opened in full before
                val fullContent =
                    readerCacheHelper.readFullContent(articleWithFeed.article.id).getOrNull()
                if (fullContent != null) ReaderState.FullContent(FeedContent.forReaderInBackground(fullContent, articleWithFeed.article.link, articleWithFeed.article.title)) // Brief You: tidied, off the main thread
                else {
                    renderFullContent()
                    ReaderState.Loading
                }
            } else ReaderState.Description(FeedContent.forReaderInBackground(articleWithFeed.article.rawDescription, articleWithFeed.article.link, articleWithFeed.article.title)) // Brief You: off the main thread

        return copy(content = contentState)
    }

    fun renderDescriptionContent() {
        FullArticleChoice.set(currentArticle?.id, false) // Brief You (Lede)
        // Brief You: tidied off the main thread (it was done where the button was tapped)
        viewModelScope.launch {
            val tidied = FeedContent.forReaderInBackground(currentArticle?.rawDescription ?: "", currentArticle?.link, currentArticle?.title)
            _readerState.update { it.copy(content = ReaderState.Description(content = tidied)) }
        }
    }

    /**
     * Lede (owner, 25 Dec): [use] gets the open story's words, as read aloud and translation need them. A PDF is showing its
     * pages, which are pictures: it turns to its words first.
     */
    fun withWords(use: (String) -> Unit) {
        val now = _readerState.value
        val article = currentArticle
        when {
            article == null || documentShown(now.link, now.content) == null -> now.content.text?.let(use)
            PageStories.isPaper(article.link) || PageStories.ENTRY in article.link -> renderFullContent(use)
            else -> {
                // A notice's own page with one document: its words take the place of its pages.
                val before = now.content
                val reading = viewModelScope.launch {
                    val words = readerCacheHelper.withDocumentWords(article, before.text.orEmpty()).map { FeedContent.forReaderInBackground(it, article.link, article.title) }
                    if (_readerState.value.articleId != article.id) return@launch
                    _readerState.update { it.copy(content = words.fold({ w -> ReaderState.FullContent(content = w) }, { before })) }
                    words.onSuccess(use).onFailure { ledeToast(context, documentProblem(context, it), long = true) }
                }
                viewModelScope.launch { delay(100L); if (reading.isActive && _readerState.value.articleId == article.id) setLoading() }
            }
        }
    }

    /** [then]: once the full article is on the page, with its text. */
    fun renderFullContent(then: (String) -> Unit = {}) {
        // Lede (owner, 21 Dec, the NYT story): a saved page's full article is the saved text itself. The old plain fetch
        // gave an empty page for sites that only show the story to a browser, and that empty copy then opened every
        // time. The button now loads the page again through the hidden browser (as Smart RSS's "Scrape Web" does).
        _readingUiState.value.articleWithFeed?.takeIf { it.article.id == currentArticle?.id && ReadLater.isSavedFeed(it.feed) && !PageStories.isPaper(it.article.link) }?.let {
            FullArticleChoice.set(it.article.id, false)
            SavedReload.ask(it.article.id)
            return
        }
        // Lede (audit, 25 Dec): the story asked about, kept: an answer that comes after another story was opened no longer
        // lands on that one.
        val article = currentArticle ?: return
        val inFullBefore = FullArticleChoice.has(article.id)
        FullArticleChoice.set(article.id, true) // Brief You (Lede): opens in full next time too
        val fetchJob =
            viewModelScope.launch {
                readerCacheHelper
                    .readOrFetchFullContent(article)
                    .onSuccess { content ->
                        val tidied = FeedContent.forReaderInBackground(content, article.link, article.title) // Brief You: off the main thread
                        _readerState.update { if (it.articleId == article.id) it.copy(content = ReaderState.FullContent(content = tidied)) else it }
                        if (_readerState.value.articleId == article.id) then(tidied)
                    }
                    .onFailure {
                        // Lede (audit, 25 Dec, the phone with its network off): the feed's own text stays on the page and a
                        // short line says what happened; the page used to become one line of error text.
                        if (!inFullBefore) FullArticleChoice.set(article.id, false)
                        val online = context.hasInternet()
                        val kept = article.rawDescription.takeIf { raw -> FeedContent.hasSomething(raw) }
                            ?.let { raw -> FeedContent.forReaderInBackground(raw, article.link, article.title) }
                        var here = false
                        _readerState.update { now ->
                            here = now.articleId == article.id
                            if (!here) now else now.copy(content = kept?.let { ReaderState.Description(it) }
                                ?: ReaderState.Error(context.getString(if (online) R.string.lede_t_couldn_t_load_full_article_empty else R.string.lede_t_no_internet_full_article_empty)))
                        }
                        val said = when {
                            Notice.documentOf(article.link, article.rawDescription) != null -> documentProblem(context, it) // Lede (25 Dec): a scan has no words to show, for one
                            online -> R.string.lede_t_couldn_t_load_full_article
                            else -> R.string.lede_t_no_internet_saved_text
                        }
                        if (here && kept != null) ledeToast(context, said, long = true)
                    }
            }
        viewModelScope.launch {
            delay(100L)
            if (fetchJob.isActive) {
                setLoading()
            }
        }
    }

    /**
     * Brief You: opening an article marks it as read, except one with an episode or video: the
     * player marks those once they are played far enough, so a partly heard episode isn't cleared
     * away with the old read articles.
     */
    private fun markOpened(item: ArticleWithFeed) {
        viewModelScope.launch {
            if (ArticleMedia.keepsUnread(item.article.id, item.article.img)) {
                _readingUiState.update {
                    if (it.articleWithFeed?.article?.id == item.article.id) it.copy(isUnread = diffMapHolder.checkIfUnread(item)) else it
                }
            } else if (diffMapHolder.checkIfUnread(item)) {
                diffMapHolder.updateDiff(item, isUnread = false)
            }
        }
    }

    fun updateReadStatus(isUnread: Boolean) {
        readingUiState.value.articleWithFeed?.let {
            diffMapHolder.updateDiff(it, isUnread = isUnread)
        }
        _readingUiState.update { state -> // Lede (audit, 26 Dec, F82): no story open, nothing to say about it
            state.articleWithFeed?.let { state.copy(isUnread = diffMapHolder.checkIfUnread(it)) } ?: state
        }
    }

    fun updateStarredStatus(isStarred: Boolean) {
        applicationScope.launch(ioDispatcher) {
            _readingUiState.update { it.copy(isStarred = isStarred) }
            currentArticle?.let {
                rssService.get().markAsStarred(articleId = it.id, isStarred = isStarred)
            }
        }
    }

    private fun setLoading() {
        _readerState.update { it.copy(content = ReaderState.Loading) }
    }

    fun ReaderState.prefetchArticleId(): ReaderState {
        val items = articleListUseCase.itemSnapshotList
        val currentId = currentArticle?.id
        val index =
            items.indexOfFirst { item ->
                item is ArticleFlowItem.Article && item.articleWithFeed.article.id == currentId
            }
        var previousArticle: ReaderState.PrefetchResult? = null
        var nextArticle: ReaderState.PrefetchResult? = null

        if (index != -1 || currentId == null) {
            val prevIterator = items.listIterator(index)
            while (prevIterator.hasPrevious()) {
                val previousIndex = prevIterator.previousIndex()
                val prev = prevIterator.previous()
                if (prev is ArticleFlowItem.Article) {
                    previousArticle =
                        ReaderState.PrefetchResult(
                            articleId = prev.articleWithFeed.article.id,
                            index = previousIndex,
                        )
                    break
                }
            }
            val nextIterator = items.listIterator(index + 1)
            while (nextIterator.hasNext()) {
                val nextIndex = nextIterator.nextIndex()
                val next = nextIterator.next()
                if (
                    next is ArticleFlowItem.Article && next.articleWithFeed.article.id != currentId
                ) {
                    nextArticle =
                        ReaderState.PrefetchResult(
                            articleId = next.articleWithFeed.article.id,
                            index = nextIndex,
                        )
                    break
                }
            }
        }

        Timber.d("$previousArticle, $nextArticle, $listIndex")
        return copy(nextArticle = nextArticle, previousArticle = previousArticle, listIndex = index)
    }

    fun downloadImage(
        url: String,
        onSuccess: (Uri) -> Unit = {},
        onFailure: (Throwable) -> Unit = {},
    ) {
        viewModelScope.launch {
            imageDownloader.downloadImage(url).onSuccess(onSuccess).onFailure(onFailure)
        }
    }
}

data class FlowUiState(val pagerData: PagerData, val nextFilterState: FilterState? = null)

data class ReadingUiState(
    val articleWithFeed: ArticleWithFeed? = null,
    val isUnread: Boolean = false,
    val isStarred: Boolean = false,
)

data class ReaderState(
    val articleId: String? = null,
    val feedName: String = "",
    val title: String? = null,
    val author: String? = null,
    val link: String? = null,
    val publishedDate: Date = Date(0L),
    val content: ContentState = Loading,
    val listIndex: Int? = null,
    val nextArticle: PrefetchResult? = null,
    val previousArticle: PrefetchResult? = null,
) {
    data class PrefetchResult(val articleId: String, val index: Int)

    sealed interface ContentState {
        val text: String?
            get() {
                return when (this) {
                    is Description -> content
                    is Error -> message
                    is FullContent -> content
                    Loading -> null
                }
            }
    }

    data class FullContent(val content: String) : ContentState

    data class Description(val content: String) : ContentState

    data class Error(val message: String) : ContentState

    data object Loading : ContentState
}

/** Lede: how long an opening story waits for its text got ready ahead, before it shows its headline alone. */
private const val PREPARED_MS = 600L

/** Lede: how far down the list the open article's neighbours are searched for (rows). */
private const val NEIGHBOUR_SEARCH_LIMIT = 1000
