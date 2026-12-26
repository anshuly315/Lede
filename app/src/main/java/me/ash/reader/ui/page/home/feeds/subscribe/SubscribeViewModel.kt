package me.ash.reader.ui.page.home.feeds.subscribe

import me.ash.reader.brief.app.orSayWhy
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import me.ash.reader.brief.ui.plainMessage
import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rometools.rome.feed.synd.SyndFeed
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.OpmlService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.android.AndroidStringsHelper
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.ui.ext.formatUrl
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.sync.Mutex
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.feeds.add.FollowKey

@HiltViewModel
class SubscribeViewModel
@Inject
constructor(
    private val opmlService: OpmlService,
    val rssService: RssService,
    private val rssHelper: RssHelper,
    private val androidStringsHelper: AndroidStringsHelper,
    @ApplicationScope private val applicationScope: CoroutineScope,
    accountService: AccountService,
    @param:ApplicationContext private val context: Context, // Lede (audit, 26 Dec, F07): for orSayWhy
) : ViewModel() {

    private val _subscribeUiState = MutableStateFlow(SubscribeUiState())
    val subscribeUiState: StateFlow<SubscribeUiState> = _subscribeUiState.asStateFlow()

    private val _subscribeState: MutableStateFlow<SubscribeState> =
        MutableStateFlow(SubscribeState.Hidden)
    val subscribeState = _subscribeState.asStateFlow()

    val groupsFlow = MutableStateFlow<List<Group>>(emptyList())

    /** Lede: the addresses of the feeds already followed, so the Add Feed list can say "Following". */
    val followedKeys: StateFlow<Set<String>> =
        rssService.get().pullFeeds()
            .map { groups -> groups.flatMap { it.feeds }.map { FollowKey.of(it.url) }.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Lede (6 Dec): the followed feeds' addresses and names, to match catalogue entries whose address differs (YouTube @handles). */
    val followedFeeds: StateFlow<List<Pair<String, String>>> =
        rssService.get().pullFeeds()
            .map { groups -> groups.flatMap { it.feeds }.map { it.url to it.name } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            accountService.currentAccountFlow.collectLatest {
                rssService.get().pullGroups().collect { groupsFlow.value = it }
            }
        }
        viewModelScope.launch {
            groupsFlow.collect { groups ->
                _subscribeState.update {
                    when (it) {
                        is SubscribeState.Configure -> it.copy(groups = groups)
                        else -> it
                    }
                }
            }
        }
    }

    fun reset() {
        cancelSearch()
    }

    fun importFromInputStream(inputStream: InputStream, onFailed: (() -> Unit)? = null) {
        applicationScope.launch {
            // Lede (21 Dec): a file that isn't a feed list (a Lede backup ZIP, say) crashed the app; now it is said.
            val ok = try {
                opmlService.saveToDatabase(inputStream)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Lede", "Import feeds: not a feed list", e)
                false
            }
            if (ok) rssService.get().doSyncOneTime()
            else kotlinx.coroutines.withContext(Dispatchers.Main) { onFailed?.invoke() }
        }
    }

    fun selectedGroup(groupId: String) {
        _subscribeState.update {
            when (it) {
                is SubscribeState.Configure -> it.copy(selectedGroupId = groupId)
                else -> it
            }
        }
    }

    fun addNewGroup() {
        if (_subscribeUiState.value.newGroupContent.isNotBlank()) {
            applicationScope.launch {
                // TODO: How to add a single group without no feeds via Google Reader API?
                val done = context.orSayWhy {
                    selectedGroup(
                        rssService.get().addGroup(null, _subscribeUiState.value.newGroupContent)
                    )
                }
                if (!done) return@launch
                hideNewGroupDialog()
                _subscribeUiState.update { it.copy(newGroupContent = "") }
            }
        }
    }

    fun toggleParseFullContentPreset() {
        _subscribeState.update { state ->
            when (state) {
                is SubscribeState.Configure ->
                    state.copy(fullContent = !state.fullContent, browser = false)

                else -> state
            }
        }
    }

    fun toggleOpenInBrowserPreset() {
        _subscribeState.update { state ->
            when (state) {
                is SubscribeState.Configure ->
                    state.copy(browser = !state.browser, fullContent = false)

                else -> state
            }
        }
    }

    fun toggleAllowNotificationPreset() {
        _subscribeState.update { state ->
            when (state) {
                is SubscribeState.Configure -> state.copy(notification = !state.notification)
                else -> state
            }
        }
    }

    fun searchFeed() {
        val currentState = _subscribeState.value
        if (currentState !is SubscribeState.Idle) return
        viewModelScope.launch {
            val feedLink = currentState.linkState.text.trim().toString().formatUrl()
            currentState.linkState.edit { this.replace(0, length, feedLink) }

            if (rssService.get().isFeedExist(feedLink)) {
                _subscribeState.value =
                    currentState.copy(
                        errorMessage = androidStringsHelper.getString(R.string.already_subscribed)
                    )
                return@launch
            }
            val groups = groupsFlow.value
            val firstGroupId = groups.firstOrNull()?.id ?: return@launch

            val job =
                viewModelScope.launch {
                    runCatching { rssHelper.searchFeed(feedLink) }
                        .onSuccess {
                            if (rssService.get().isFeedExist(it.feedLink)) {
                                _subscribeState.value =
                                    currentState.copy(
                                        errorMessage =
                                            androidStringsHelper.getString(
                                                R.string.already_subscribed
                                            )
                                    )
                                return@onSuccess
                            }
                            val groups = groupsFlow.value
                            _subscribeState.value =
                                SubscribeState.Configure(
                                    searchedFeed = it.feed,
                                    feedLink = it.feedLink,
                                    groups = groups,
                                    selectedGroupId = firstGroupId,
                                )
                        }
                        .onFailure {
                            _subscribeState.value = currentState.copy(errorMessage = it.plainMessage())
                        }
                }

            _subscribeState.value =
                SubscribeState.Fetching(linkState = currentState.linkState, job = job)
        }
    }

    /**
     * Lede: follows [link] straight into [groupId] with the usual settings, without the options
     * dialog (that one opens on a long press). [onDone] gets null when it worked, or what went wrong.
     */
    fun quickFollow(link: String, groupId: String?, fullContent: Boolean = false, notify: Boolean = false, folderName: String? = null, onDone: (problem: String?, feedLink: String?) -> Unit) {
        applicationScope.launch {
            val result = runCatching {
                // Lede (8 Dec): [folderName] names the folder to follow into; it is found or made only once a feed is really going there.
                val group = groupId ?: if (folderName != null) "" else groupsFlow.value.firstOrNull()?.id ?: error("Make a group first")
                val feedLink = link.trim().formatUrl()
                if (rssService.get().isFeedExist(feedLink)) error(androidStringsHelper.getString(R.string.already_subscribed))
                val found = rssHelper.searchFeed(feedLink)
                if (rssService.get().isFeedExist(found.feedLink)) error(androidStringsHelper.getString(R.string.already_subscribed))
                // Brief You (Lede, owner 6 Dec): YouTube channels and podcasts always go into their own folders.
                val mediaKind = MediaFolders.kindOf(found.feedLink, found.feed) // Brief You
                val target = mediaKind?.let { MediaFolders.folderId(rssService.get(), it) } // Brief You
                    ?: if (groupId == null && folderName != null) folderNamed(folderName) else group
                rssService.get().subscribe(
                    searchedFeed = found.feed,
                    feedLink = found.feedLink,
                    groupId = target, // Brief You
                    isNotification = notify, // Lede (6 Dec): from the Options sheet on a site page
                    isFullContent = fullContent,
                    isBrowser = false,
                )
                found.feedLink
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onDone(result.exceptionOrNull()?.let { it.plainMessage("Couldn't follow this") }, result.getOrNull())
            }
        }
    }

    private val folderLock = Mutex()

    /** Lede (8 Dec): the folder called [name], made if there is none; one at a time, so two feeds do not make it twice. */
    private suspend fun folderNamed(name: String): String =
        folderLock.withLock {
            rssService.get().pullGroups().first().firstOrNull { it.name.equals(name, ignoreCase = true) }?.id
                ?: rssService.get().addGroup(null, name)
        }

    /** Lede: Undo on the Add feeds page — removes the feeds just followed (by their feed address). */
    fun unfollow(feedLinks: List<String>) {
        if (feedLinks.isEmpty()) return
        applicationScope.launch {
            val service = rssService.get()
            val links = feedLinks.toSet()
            context.orSayWhy {
                service.pullFeeds().first().flatMap { it.feeds }.filter { it.url in links }.forEach { service.deleteFeed(it) }
            }
        }
    }

    /** Lede: unfollows a catalogue site after the user confirmed it: every feed with that address (or on that site). */
    fun unfollowEntry(url: String) { // Brief You (Lede)
        applicationScope.launch {
            val service = rssService.get()
            val key = FollowKey.of(url)
            context.orSayWhy {
                service.pullFeeds().first().flatMap { it.feeds }
                    .filter { FollowKey.isFollowed(url, setOf(FollowKey.of(it.url))) || FollowKey.of(it.url) == key }
                    .forEach { service.deleteFeed(it) }
            }
        }
    }

    fun cancelSearch() {
        _subscribeState.value.let {
            if (it is SubscribeState.Fetching && it.job.isActive) {
                it.job.cancel()
            }
        }
    }

    fun subscribe() {
        val state = _subscribeState.value
        if (state !is SubscribeState.Configure) return

        applicationScope.launch {
            val searchedFeed = state.searchedFeed
            val mediaKind = MediaFolders.kindOf(state.feedLink, searchedFeed) // Brief You (Lede): own folders
            val target = mediaKind?.let { MediaFolders.folderId(rssService.get(), it) } ?: state.selectedGroupId // Brief You
            val done = context.orSayWhy {
                rssService
                    .get()
                    .subscribe(
                        searchedFeed = searchedFeed,
                        feedLink = state.feedLink,
                        groupId = target, // Brief You
                        isNotification = state.notification,
                        isFullContent = state.fullContent,
                        isBrowser = state.browser,
                    )
            }
            if (done) hideDrawer()
        }
    }

    fun inputNewGroup(content: String) {
        _subscribeUiState.update { it.copy(newGroupContent = content) }
    }

    fun handleSharedUrlFromIntent(url: String) {
        viewModelScope
            .launch {
                _subscribeState.update { SubscribeState.Idle(linkState = TextFieldState(url)) }
                delay(50)
            }
            .invokeOnCompletion { searchFeed() }
    }

    /**
     * For What's new's "Try it" (Lede): [page] opens on "Follow any website" with this page read already, [community] on
     * Communities with this typed there.
     */
    fun showDrawer(page: String? = null, community: String? = null) {
        _subscribeState.value =
            SubscribeState.Idle(importFromOpmlEnabled = rssService.get().importSubscription, page = page, community = community)
    }

    fun hideDrawer() {
        cancelSearch()
        _subscribeState.value = SubscribeState.Hidden
    }

    /**
     * Lede (audit, 24 Dec, LIFE-02): Add Feed as it was before Android closed the app in the background, with
     * what was typed in its search box. Does nothing when the page is already showing something.
     */
    fun restoreDrawer(typed: String) {
        if (_subscribeState.value !is SubscribeState.Hidden) return
        _subscribeState.value =
            SubscribeState.Idle(linkState = TextFieldState(typed), importFromOpmlEnabled = rssService.get().importSubscription)
    }

    fun showNewGroupDialog() {
        _subscribeUiState.update { it.copy(newGroupDialogVisible = true) }
    }

    fun hideNewGroupDialog() {
        _subscribeUiState.update { it.copy(newGroupDialogVisible = false) }
    }

    fun showRenameDialog() {
        _subscribeUiState.update { it.copy(renameDialogVisible = true) }
        _subscribeUiState.update { uiState ->
            (_subscribeState.value as? SubscribeState.Configure)?.searchedFeed?.title?.let { title
                ->
                uiState.copy(newName = title)
            } ?: uiState
        }
    }

    fun hideRenameDialog() {
        _subscribeUiState.update { it.copy(renameDialogVisible = false, newName = "") }
    }

    fun inputNewName(content: String) {
        _subscribeUiState.update { it.copy(newName = content) }
    }

    fun renameFeed() {
        _subscribeState.update { state ->
            when (state) {
                is SubscribeState.Configure ->
                    state.copy(
                        searchedFeed =
                            state.searchedFeed.apply { title = _subscribeUiState.value.newName }
                    )

                else -> state
            }
        }
    }
}

data class SubscribeUiState(
    val newGroupDialogVisible: Boolean = false,
    val newGroupContent: String = "",
    val newName: String = "",
    val renameDialogVisible: Boolean = false,
)

sealed interface SubscribeState {
    object Hidden : SubscribeState

    sealed interface Visible

    sealed interface Input : SubscribeState, Visible {
        val linkState: TextFieldState
    }

    data class Idle(
        override val linkState: TextFieldState = TextFieldState(),
        val importFromOpmlEnabled: Boolean = false,
        val errorMessage: String? = null,
        val page: String? = null, // Lede (25 Dec)
        val community: String? = null, // Lede (26 Dec)
    ) : SubscribeState, Input

    data class Fetching(override val linkState: TextFieldState, val job: Job) :
        SubscribeState, Input

    data class Configure(
        val searchedFeed: SyndFeed,
        val feedLink: String,
        val groups: List<Group> = emptyList(),
        val notification: Boolean = false,
        val fullContent: Boolean = false,
        val browser: Boolean = false,
        val selectedGroupId: String,
    ) : SubscribeState, Visible {
        // Brief You: the feed by identity. Rome's SyndFeed compares itself by reflection over every
        // entry, and this state is compared on each tap of a setting (state flow, Compose), which
        // made the found-feed dialog lag.
        override fun equals(other: Any?): Boolean = // Brief You
            other is Configure && other.searchedFeed === searchedFeed && other.feedLink == feedLink && // Brief You
                other.groups == groups && other.notification == notification && other.fullContent == fullContent && // Brief You
                other.browser == browser && other.selectedGroupId == selectedGroupId // Brief You

        override fun hashCode(): Int = // Brief You
            listOf(System.identityHashCode(searchedFeed), feedLink, groups, notification, fullContent, browser, selectedGroupId).hashCode() // Brief You
    } // Brief You
}
