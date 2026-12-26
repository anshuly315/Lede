package me.ash.reader.ui.page.home.feeds.drawer.feed

import me.ash.reader.brief.app.orSayWhy
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.compose.material.ExperimentalMaterialApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.brief.feeds.FeedIconOverrides // Brief You
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.di.MainDispatcher
import me.ash.reader.infrastructure.rss.RssHelper
import android.net.Uri
import me.ash.reader.brief.feeds.AiFolderSorter

@OptIn(ExperimentalMaterialApi::class)
@HiltViewModel
class FeedOptionViewModel
@Inject
constructor(
    val rssService: RssService,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @ApplicationScope private val applicationScope: CoroutineScope,
    private val rssHelper: RssHelper,
    private val feedDao: FeedDao,
    private val iconOverrides: FeedIconOverrides, // Brief You
    private val folderSorter: AiFolderSorter, // Lede (14 Dec): AI-made folders go once empty
    @param:ApplicationContext private val context: Context, // Lede (audit, 26 Dec, F07): for orSayWhy
) : ViewModel() {

    private val _feedOptionUiState = MutableStateFlow(FeedOptionUiState())
    val feedOptionUiState: StateFlow<FeedOptionUiState> = _feedOptionUiState.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            rssService.flow().collectLatest {
                it.pullGroups().collectLatest { groups ->
                    _feedOptionUiState.update { it.copy(groups = groups) }
                }
            }
        }
    }

    suspend fun fetchFeed(feedId: String) {
        val feed = rssService.get().findFeedById(feedId)
        _feedOptionUiState.update { it.copy(feed = feed, selectedGroupId = feed?.groupId ?: "") }
    }

    fun showNewGroupDialog() {
        _feedOptionUiState.update { it.copy(newGroupDialogVisible = true, newGroupContent = "") }
    }

    fun hideNewGroupDialog() {
        _feedOptionUiState.update { it.copy(newGroupDialogVisible = false, newGroupContent = "") }
    }

    fun inputNewGroup(content: String) {
        _feedOptionUiState.update { it.copy(newGroupContent = content) }
    }

    fun addNewGroup() {
        if (_feedOptionUiState.value.newGroupContent.isNotBlank()) {
            applicationScope.launch {
                val done = context.orSayWhy {
                    selectedGroup(
                        rssService
                            .get()
                            .addGroup(
                                destFeed = _feedOptionUiState.value.feed,
                                newGroupName = _feedOptionUiState.value.newGroupContent,
                            )
                    )
                }
                if (done) hideNewGroupDialog()
            }
        }
    }

    fun selectedGroup(groupId: String) {
        applicationScope.launch(ioDispatcher) {
            _feedOptionUiState.value.feed?.let {
                context.orSayWhy {
                    rssService
                        .get()
                        .moveFeed(originGroupId = it.groupId, feed = it.copy(groupId = groupId))
                }
                fetchFeed(it.id)
                folderSorter.tidyMadeFolders()
            }
        }
    }

    fun changeParseFullContentPreset() {
        viewModelScope.launch(ioDispatcher) {
            _feedOptionUiState.value.feed?.let {
                val isFullContent = !it.isFullContent
                val isBrowser = if (isFullContent) false else it.isBrowser
                rssService
                    .get()
                    .updateFeed(it.copy(isFullContent = isFullContent, isBrowser = isBrowser))
                fetchFeed(it.id)
            }
        }
    }

    fun changeOpenInBrowserPreset() {
        viewModelScope.launch(ioDispatcher) {
            _feedOptionUiState.value.feed?.let {
                val isBrowser = !it.isBrowser
                val isFullContent = if (isBrowser) false else it.isFullContent
                rssService
                    .get()
                    .updateFeed(it.copy(isBrowser = isBrowser, isFullContent = isFullContent))
                fetchFeed(it.id)
            }
        }
    }

    fun changeAllowNotificationPreset() {
        viewModelScope.launch(ioDispatcher) {
            _feedOptionUiState.value.feed?.let {
                rssService.get().updateFeed(it.copy(isNotification = !it.isNotification))
                fetchFeed(it.id)
            }
        }
    }

    fun delete(callback: () -> Unit = {}) {
        _feedOptionUiState.value.feed?.let {
            applicationScope.launch(ioDispatcher) {
                if (!context.orSayWhy { rssService.get().deleteFeed(it) }) return@launch
                runCatching { iconOverrides.feedDeleted(it.id, it.url) } // Brief You: its custom icon and noted picture go too
                folderSorter.tidyMadeFolders()
                withContext(mainDispatcher) { callback() }
            }
        }
    }

    fun hideDeleteDialog() {
        _feedOptionUiState.update { it.copy(deleteDialogVisible = false) }
    }

    fun showDeleteDialog() {
        _feedOptionUiState.update { it.copy(deleteDialogVisible = true) }
    }

    fun showClearDialog() {
        _feedOptionUiState.update { it.copy(clearDialogVisible = true) }
    }

    fun hideClearDialog() {
        _feedOptionUiState.update { it.copy(clearDialogVisible = false) }
    }

    fun clearFeed(callback: () -> Unit = {}) {
        _feedOptionUiState.value.feed?.let {
            viewModelScope.launch(ioDispatcher) {
                rssService.get().deleteArticles(feed = it)
                withContext(mainDispatcher) { callback() }
            }
        }
    }

    /** [callback]: once it is done (the server may refuse, or not be reached). */
    fun renameFeed(callback: () -> Unit = {}) {
        _feedOptionUiState.value.feed?.let {
            applicationScope.launch {
                if (!context.orSayWhy { rssService.get().renameFeed(it.copy(name = _feedOptionUiState.value.newName)) }) return@launch
                _feedOptionUiState.update { it.copy(renameDialogVisible = false) }
                withContext(mainDispatcher) { callback() }
            }
        }
    }

    fun showRenameDialog() {
        _feedOptionUiState.update {
            it.copy(renameDialogVisible = true, newName = _feedOptionUiState.value.feed?.name ?: "")
        }
    }

    fun hideRenameDialog() {
        _feedOptionUiState.update { it.copy(renameDialogVisible = false, newName = "") }
    }

    fun inputNewName(content: String) {
        _feedOptionUiState.update { it.copy(newName = content) }
    }

    fun showFeedUrlDialog() {
        _feedOptionUiState.update {
            it.copy(
                changeUrlDialogVisible = true,
                newUrl = _feedOptionUiState.value.feed?.url ?: "",
            )
        }
    }

    fun hideFeedUrlDialog() {
        _feedOptionUiState.update { it.copy(changeUrlDialogVisible = false, newUrl = "") }
    }

    fun inputNewUrl(content: String) {
        _feedOptionUiState.update { it.copy(newUrl = content) }
    }

    fun changeFeedUrl(callback: () -> Unit = {}) {
        _feedOptionUiState.value.feed?.let {
            applicationScope.launch {
                if (!context.orSayWhy { rssService.get().changeFeedUrl(it.copy(url = _feedOptionUiState.value.newUrl)) }) return@launch
                _feedOptionUiState.update { it.copy(changeUrlDialogVisible = false) }
                withContext(mainDispatcher) { callback() }
            }
        }
    }

    // --- Brief You: custom feed icons ---

    fun setSymbolIcon(name: String) { // Brief You: a Material icon
        _feedOptionUiState.value.feed?.let { feed -> // Brief You
            viewModelScope.launch(ioDispatcher) { // Brief You
                iconOverrides.setSymbol(feed.id, name) // Brief You
                fetchFeed(feed.id) // Brief You
            } // Brief You
        } // Brief You
    } // Brief You

    fun setEmojiIcon(emoji: String) {
        _feedOptionUiState.value.feed?.let { feed ->
            viewModelScope.launch(ioDispatcher) {
                iconOverrides.setEmoji(feed.id, emoji)
                fetchFeed(feed.id)
            }
        }
    }

    fun setImageIcon(uri: Uri, onError: (String) -> Unit) {
        _feedOptionUiState.value.feed?.let { feed ->
            viewModelScope.launch(ioDispatcher) {
                runCatching { iconOverrides.setImage(feed.id, uri) }
                    .onFailure { e ->
                        withContext(mainDispatcher) { onError(e.message ?: "Could not use that image") }
                    }
                fetchFeed(feed.id)
            }
        }
    }

    /** Drops any custom icon and fetches the website's icon again. */
    fun setFeedPicture(picture: String) { // Brief You: the feed's own picture (see FeedPictures)
        _feedOptionUiState.value.feed?.let { feed -> // Brief You
            viewModelScope.launch(ioDispatcher) { // Brief You
                iconOverrides.setPicture(feed.id, picture) // Brief You: kept through syncs
                fetchFeed(feed.id) // Brief You
            } // Brief You
        } // Brief You
    } // Brief You

    fun reloadIcon() {
        _feedOptionUiState.value.feed?.let { feed ->
            viewModelScope.launch(ioDispatcher) {
                iconOverrides.clear(feed.id)
                val icon = rssHelper.queryRssIconLink(feed.url, force = true) ?: return@launch // Brief You: by hand, always
                feedDao.update(feed.copy(icon = icon))
                fetchFeed(feed.id)
            }
        }
    }
}

data class FeedOptionUiState(
    val feed: Feed? = null,
    val selectedGroupId: String = "",
    val newGroupContent: String = "",
    val newGroupDialogVisible: Boolean = false,
    val groups: List<Group> = emptyList(),
    val deleteDialogVisible: Boolean = false,
    val clearDialogVisible: Boolean = false,
    val newName: String = "",
    val renameDialogVisible: Boolean = false,
    val newUrl: String = "",
    val changeUrlDialogVisible: Boolean = false,
)
