package me.ash.reader.ui.page.home.feeds

// Brief You
import androidx.compose.foundation.interaction.collectIsPressedAsState
import me.ash.reader.brief.ui.adaptive.ledeWideCap
import me.ash.reader.brief.ui.barScrolled
import androidx.compose.foundation.border
import me.ash.reader.brief.ui.selectedLookClip
import me.ash.reader.brief.ui.pinchToStep
import me.ash.reader.brief.ui.PinchStepPill
import me.ash.reader.brief.motion.holdHint
import androidx.compose.material.icons.outlined.Add
import me.ash.reader.brief.ui.CollapsedTitle // Brief You
import me.ash.reader.brief.feeds.compactFeedsList // Brief You (Lede)
import me.ash.reader.brief.feeds.folderTiles // Brief You (Lede)
import me.ash.reader.brief.feeds.folderChips // Brief You (Lede)
import me.ash.reader.brief.feeds.FeedsHoldItems // Brief You (Lede)
import me.ash.reader.brief.feeds.FolderHoldCard // Lede (14 Dec)
import me.ash.reader.brief.motion.holdCapture // Brief You (Lede)
import android.os.Build
import androidx.compose.material.icons.outlined.FilterAlt
import me.ash.reader.brief.feeds.BriefFeedsPages
import me.ash.reader.brief.feeds.rememberBriefFeedsPager
import me.ash.reader.brief.ui.SharedFilterBarSlot
import me.ash.reader.brief.ui.reportsCollapsingTitle // Lede
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.brief.ui.TopBarAction
import me.ash.reader.brief.ui.TopBarButtonGroup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width // Lede
import androidx.compose.foundation.layout.fillMaxHeight // Lede
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import me.ash.reader.brief.ui.onFingerDown // Brief You
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.eventFlow
import androidx.work.WorkInfo
import kotlin.collections.set
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.feeds.watchAndListen // Brief You (Lede)
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarPadding
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarStyle
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListTonalElevation
import me.ash.reader.infrastructure.preference.LocalFeedsTopBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalNewVersionNumber
import me.ash.reader.infrastructure.preference.LocalSkipVersionNumber
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.scrollbar.drawVerticalScrollIndicator
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.currentAccountId
import me.ash.reader.ui.ext.findActivity
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.surfaceColorAtElevation
import me.ash.reader.ui.page.common.RouteName
import me.ash.reader.ui.page.home.feeds.accounts.AccountsTab
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionDrawer
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionDrawer
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeDialog
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun FeedsPage(
    //    navController: NavHostController,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    accountViewModel: AccountViewModel = hiltViewModel(),
    feedsViewModel: FeedsViewModel = hiltViewModel(),
    subscribeViewModel: SubscribeViewModel = hiltViewModel(),
    navigateToSettings: () -> Unit,
    navigationToFlow: () -> Unit,
    navigateToAccountList: () -> Unit,
    navigateToAccountDetail: (Int) -> Unit,
    navigateToFilters: () -> Unit = {}, // Brief You
    navigateToForYou: () -> Unit = {}, // Brief You
    navigateToBriefing: () -> Unit = {}, // Lede
    navigateToArticle: (String) -> Unit = {}, // Brief You (Lede): a story from the Saved card
) {
    var accountTabVisible by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    me.ash.reader.brief.ui.LedeGestures.init(context) // Lede: which pages the top bar offers
    val hapticFeedback = LocalHapticFeedback.current
    val topBarTonalElevation = LocalFeedsTopBarTonalElevation.current
    val groupListTonalElevation = LocalFeedsGroupListTonalElevation.current
    val groupListExpand = LocalFeedsGroupListExpand.current
    val filterBarStyle = LocalFeedsFilterBarStyle.current
    val filterBarPadding = LocalFeedsFilterBarPadding.current
    val filterBarTonalElevation = LocalFeedsFilterBarTonalElevation.current

    val accounts = accountViewModel.accounts.collectAsStateValue(initial = emptyList())

    val feedsUiState = feedsViewModel.feedsUiState.collectAsStateValue()
    val filterState = feedsViewModel.filterStateFlow.collectAsStateValue()
    val importantSum = feedsUiState.importantSum
    val groupWithFeedList = feedsViewModel.groupWithFeedsListFlow.collectAsStateValue()
    val groupsVisible: SnapshotStateMap<String, Boolean> = feedsUiState.groupsVisible
    val hasGroupVisible by
        remember(groupWithFeedList) {
            derivedStateOf { groupWithFeedList.fastAny { groupsVisible[it.group.id] == true } }
        }

    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion = remember { context.getCurrentVersion() }
    // Brief You: Starred, Unread and All are pages you swipe between, each with its own list.
    val feedsPager = rememberBriefFeedsPager(filterState, feedsViewModel)
    val listState = feedsPager.listState
    me.ash.reader.brief.ui.glass.GlassScrollReport(listState) // Lede (owner, 14 Dec): the glass bar frosts more once scrolled

    val owner = LocalLifecycleOwner.current

    var isSyncing by remember { mutableStateOf(false) }
    val syncingState = rememberPullToRefreshState()
    val syncingScope = rememberCoroutineScope()
    val doSync: () -> Unit = {
        isSyncing = true
        syncingScope.launch { feedsViewModel.sync() }
    }

    DisposableEffect(owner) {
        scope.launch {
            owner.lifecycle.eventFlow.collect {
                when (it) {
                    Lifecycle.Event.ON_RESUME -> { // Brief You: after the screen's animation
                        scope.launch { kotlinx.coroutines.delay(700); feedsViewModel.commitDiffs() } // Brief You
                    } // Brief You
                    Lifecycle.Event.ON_PAUSE -> {
                        feedsViewModel.commitDiffs()
                    }

                    else -> {
                        /* no-op */
                    }
                }
            }
        }
        feedsViewModel.syncWorkLiveData.observe(owner) { workInfoList ->
            workInfoList.let {
                isSyncing = it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }
            }
        }
        onDispose { feedsViewModel.syncWorkLiveData.removeObservers(owner) }
    }

    fun expandAllGroups() {
        groupWithFeedList.forEach { groupWithFeed -> groupsVisible[groupWithFeed.group.id] = true }
    }

    fun collapseAllGroups() {
        groupWithFeedList.forEach { groupWithFeed -> groupsVisible[groupWithFeed.group.id] = false }
    }

    val groupDrawerState = me.ash.reader.brief.ui.rememberSheetSwitch() // Brief You: Material 3 option sheets
    val ledeGroupOptions: me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionViewModel = hiltViewModel() // Brief You (Lede): long press in the other Feeds layouts
    val ledeFeedOptions: me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel = hiltViewModel() // Brief You (Lede)
    me.ash.reader.brief.feeds.FeedsLayoutPrefs.init(LocalContext.current) // Brief You (Lede)
    val ledeSavedFolder = me.ash.reader.brief.feeds.rememberSavedGroup(feedsUiState.account?.id) // Brief You (Lede): the Saved card
    val feedDrawerState = me.ash.reader.brief.ui.rememberSheetSwitch() // Brief You

    // Brief You: on Android 12+ the system already sends a root activity to the background on
    // Back, and leaving Back unhandled lets the predictive "back to home" animation play.
    BackHandler(Build.VERSION.SDK_INT < Build.VERSION_CODES.S) { context.findActivity()?.moveTaskToBack(false) }

    var ledeSideHas by remember { mutableStateOf(false) } // Lede (adaptive UI): the side column has something to show
    RYScaffold(
        softWhere = me.ash.reader.brief.ui.SoftWhere.App, // Lede (owner, 10 Dec): Whole app only
        contentMaxWidth = if (me.ash.reader.brief.feeds.feedsSideColumn()) me.ash.reader.brief.ui.adaptive.LedeWidth.FeedsWithSide else me.ash.reader.brief.ui.adaptive.LedeWidth.List, // Lede (owner, 21 Dec, tablet): no longer waits on ledeSideHas, which stayed false after Back from a list and squeezed both columns into 640 dp // Lede (adaptive UI, phase 3; owner 9 Dec: the side column)
        topBarTonalElevation = topBarTonalElevation.value.dp,
        //        containerTonalElevation = groupListTonalElevation.value.dp,
        topBar = {
            TopAppBar(
                modifier =
                    Modifier.clickable(
                        onClick = {
                            scope.launch {
                                if (listState.firstVisibleItemIndex != 0) {
                                    listState.animateScrollToItem(0)
                                }
                            }
                        },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
                // Lede: the buttons are packed closer (below) to leave room; a name that still doesn't
                // fit whole is not shown, rather than cut short ("Lede Ni…").
                title = {
                    if (me.ash.reader.brief.ui.style.BriefStyle.showLogo) {
                        // Lede: the small logo with its swish stays in the bar, always, instead of
                        // fading in and out with the pages. Tap it for accounts, like the big logo did.
                        me.ash.reader.brief.brand.LedeWordmark(
                            height = 34.dp,
                            swish = true,
                            showTag = false,
                            // Lede: the logo is the sync indicator: its waves light with the pull, then flash while syncing.
                            pull = { syncingState.distanceFraction },
                            syncing = isSyncing,
                            failed = me.ash.reader.brief.app.SyncStatus.failed,
                            // Lede: the opening animation lands on this logo; it stays hidden until then.
                            modifier = Modifier
                                .onGloballyPositioned { me.ash.reader.brief.brand.LogoAnchor.bounds = it.boundsInWindow() }
                                .graphicsLayer { alpha = if (me.ash.reader.brief.brand.LogoAnchor.splashShowing) 0f else 1f }
                                .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                accountTabVisible = true
                            },
                        )
                    } else {
                        CollapsedTitle() // Brief You: the account name moves up here as you scroll
                    }
                },
                // Brief You: Material 3 Expressive tonal buttons, the actions connected into one
                // pill, with Filters added (Lede, 9 Dec: Sort lives in the page, under "Feeds").
                navigationIcon = {
                    androidx.compose.foundation.layout.Box {
                    TonalCircleButton(
                        icon = Icons.Outlined.Settings,
                        description = stringResource(R.string.settings),
                        showBadge = newVersion.whetherNeedUpdate(currentVersion, skipVersion),
                    ) {
                        navigateToSettings()
                    }
                    }
                },
                actions = {
                    TopBarButtonGroup( // Brief You
                        buttonWidth = 46.dp, // Lede: packed closer, so the title has room; 46 since 24 Dec (owner), which makes each touch area 48 dp wide (was 44)
                        actions = buildList {
                            if (!me.ash.reader.brief.ui.LedeGestures.hideForYou && me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds == me.ash.reader.brief.ui.ForYouFromFeeds.Button) add(TopBarAction(Icons.Outlined.Explore, stringResource(R.string.for_you)) { navigateToForYou() }) // Lede: Hidden settings can hide it
                            if (!me.ash.reader.brief.ui.LedeGestures.hideBriefing && me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds != me.ash.reader.brief.ui.BriefingFromFeeds.Swipe) add(TopBarAction(Icons.Outlined.AutoAwesome, "Front page") { navigateToBriefing() }) // Lede
                            add(TopBarAction(Icons.Outlined.FilterAlt, stringResource(R.string.filters_settings)) { navigateToFilters() })
                            if (subscribeViewModel.rssService.get().addSubscription) {
                                add(TopBarAction(Icons.Outlined.Add, stringResource(R.string.subscribe)) { subscribeViewModel.showDrawer() })
                            }
                        }
                    )
                },
                colors =
                    me.ash.reader.brief.ui.LocalSoftBar.current?.let { soft -> // Lede (owner, 10 Dec): the bar sits in the soft background
                        TopAppBarDefaults.topAppBarColors(containerColor = me.ash.reader.brief.ui.softBarRest, scrolledContainerColor = soft.barScrolled())
                    } ?: TopAppBarDefaults.topAppBarColors(
                        containerColor =
                            if (MaterialTheme.colorScheme.surface == androidx.compose.ui.graphics.Color.Black) androidx.compose.ui.graphics.Color.Black // Lede: AMOLED
                            else MaterialTheme.colorScheme.surfaceColorAtElevation(
                                topBarTonalElevation.value.dp
                            )
                    ),
            )
        },
        content = {
            // Brief You: swipeable Starred / Unread / All pages; each runs Read You's list below
            // with its own filter state, groups, count line and list state.
            BriefFeedsPages(feedsPager, feedsViewModel, filterState, state = syncingState, isRefreshing = isSyncing, onRefresh = doSync, onSwipePastStart = navigateToSettings, onOpenBriefing = navigateToBriefing, onOpenForYou = navigateToForYou) { filterState, allGroupsWithFeeds, importantSum, listState ->
                // Brief You (Lede): the Saved folder is its own card above the folders (owner's pick SV1).
                val savedGroup = allGroupsWithFeeds.firstOrNull { me.ash.reader.brief.feeds.isSavedGroup(it.group) }
                val savedFolder = savedGroup?.group ?: ledeSavedFolder // Lede: shown even when the filter hides an all-read Saved folder
                val allButSaved = if (savedGroup == null) allGroupsWithFeeds else allGroupsWithFeeds.filter { it !== savedGroup } // Brief You (Lede)
                me.ash.reader.brief.feeds.MediaFolders.init(context) // Brief You (Lede): the YouTube and Podcasts folders sit apart, in Watch & listen
                val mediaGroups = allButSaved.filter { me.ash.reader.brief.feeds.MediaFolders.kindOf(it.group) != null } // Brief You (Lede)
                val groupWithFeedList = allButSaved.filter { me.ash.reader.brief.feeds.MediaFolders.kindOf(it.group) == null } // Brief You (Lede)
                me.ash.reader.brief.ui.ScrollEdgeTicks(listState) // Lede (9 Dec): a light tick at the list's ends
                val ledeTileColumns = me.ash.reader.brief.ui.adaptive.ledeColumns(minOf(me.ash.reader.brief.ui.adaptive.ledeWindow.widthDp, me.ash.reader.brief.ui.adaptive.LedeWidth.List) - 32.dp, phone = 2, minTile = 180.dp, max = 4) // Lede (adaptive UI, phase 3): folder tiles, two across on a phone
                me.ash.reader.brief.ui.FeedDensity.init(context) // Lede (owner, 9 Dec): pinch the page for Compact, Standard or Roomy
                // Lede (owner, 14 Dec): a held folder lifts and ONE card opens beside it: Open, Mark read, Clear, More, and
                // its colour, icon and the colour switches (brief/feeds/FolderHoldCard.kt). Feeds keep their short menu.
                val ledeFolderCard: (me.ash.reader.domain.model.group.Group, List<me.ash.reader.domain.model.feed.Feed>, me.ash.reader.brief.motion.HoldCapture) -> Unit = { group, feeds, cap ->
                    ledeGroupOptions.fetchGroup(groupId = group.id)
                    val openIt = { feedsViewModel.changeFilter(filterState.copy(group = group, feed = null)); navigationToFlow() }
                    me.ash.reader.brief.motion.openHoldMenu(cap, onTap = openIt, wide = true) { close ->
                        FolderHoldCard(
                            group = group,
                            unread = feeds.sumOf { it.important },
                            feedCount = feeds.size,
                            canRename = ledeGroupOptions.rssService.get().updateSubscription,
                            onOpen = openIt,
                            onMarkRead = { feedsViewModel.markAllRead(group.id, null) },
                            onClear = { ledeGroupOptions.showClearDialog() },
                            onRename = { ledeGroupOptions.showRenameDialog() },
                            onMore = { scope.launch { groupDrawerState.show() } },
                            close = close,
                        )
                    }
                }
                // Brief You (Lede): the Feeds page layout chosen in Advanced settings; Standard is Read You's list below.
                val feedsActions = me.ash.reader.brief.feeds.FeedsActions(
                    openGroup = { group -> me.ash.reader.brief.tour.BriefHints.firstUse(context, me.ash.reader.brief.tour.BriefHints.HOME_FOLDER, "hold a folder or feed to rename it, move it or change its options."); feedsViewModel.changeFilter(filterState.copy(group = group, feed = null)); navigationToFlow() },
                    openFeed = { feed -> feedsViewModel.changeFilter(filterState.copy(feed = feed, group = null)); navigationToFlow() },
                    groupOptions = { group -> ledeGroupOptions.fetchGroup(groupId = group.id); scope.launch { groupDrawerState.show() } },
                    feedOptions = { feed -> scope.launch { ledeFeedOptions.fetchFeed(feedId = feed.id) }; scope.launch { feedDrawerState.show() } },
                    groupHold = { gwf, cap -> ledeFolderCard(gwf.group, gwf.feeds, cap) }, // Lede (owner, 14 Dec): tiles and headings get the same card
                )
                val ledeOpenMedia: (me.ash.reader.domain.model.group.Group, String) -> Unit = { g, id -> feedsViewModel.changeFilter(filterState.copy(group = g, feed = null)); navigateToArticle(id) } // Brief You (Lede)
                val ledeSideItems = mediaGroups.isNotEmpty() || (savedFolder != null && filterState.filter.isStarred()) // Lede: an empty side column would only leave the right half blank
                androidx.compose.runtime.SideEffect { if (ledeSideHas != ledeSideItems) ledeSideHas = ledeSideItems } // Lede
                val ledeSide = ledeSideItems && me.ash.reader.brief.feeds.feedsSideColumn() // Lede (adaptive UI, owner 9 Dec): Saved, Watch & listen and the recap on the right
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) { // Lede (owner, 12 Dec): holds the pinch pill
                androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) { // Lede
                LazyColumn(modifier = (if (ledeSide) Modifier.weight(1f).fillMaxHeight() else if (me.ash.reader.brief.feeds.feedsSideColumn()) Modifier.fillMaxSize().ledeWideCap(me.ash.reader.brief.ui.adaptive.LedeWidth.List) else Modifier.fillMaxSize()).pinchToStep { d -> me.ash.reader.brief.feeds.FeedsPinch.step(context, d)?.let { me.ash.reader.brief.ui.PinchStep.show("Feeds ${it + 1} of ${me.ash.reader.brief.feeds.FeedsPinch.STEPS}") } } /* Lede (owner, 12 Dec): one ladder (six steps since 14 Dec) over layout and density, in every layout */.drawVerticalScrollIndicator(listState), state = listState) { // Brief You (Lede): the glass source is the pager around the three pages (BriefFeedsPages)
                    item {
                        if (me.ash.reader.brief.ui.style.BriefStyle.showLogo) {
                            // Lede: the logo lives in the top bar now (always visible); just a little air here.
                            Spacer(Modifier.height(12.dp))
                        } else {
                            DisplayText(text = feedsUiState.account?.name ?: "", desc = "") {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                accountTabVisible = true
                            }
                        }
                    }
                    item(key = "lede-update-card") { me.ash.reader.brief.update.UpdateCard(newVersion, currentVersion, skipVersion) } // Brief You (Lede): "Lede … is out", after GlassCast
                    item(key = "lede-broken-feeds") { me.ash.reader.brief.feeds.BrokenFeedsNote() } // Lede (owner, 8 Dec)
                    item {
                        // Lede (owner, 19 Dec): the "Brief You" top card look is Brief You's own animated hero card (HomeHero.kt).
                        me.ash.reader.brief.feeds.TopCard.init(context)
                        if (me.ash.reader.brief.feeds.TopCard.look == me.ash.reader.brief.feeds.TopCardLook.Greeting) {
                            val heroCount = groupWithFeedList.sumOf { g -> g.feeds.sumOf { it.important } }
                            val heroTop = groupWithFeedList.maxByOrNull { g -> g.feeds.sumOf { it.important } }
                                ?.takeIf { g -> g.feeds.any { it.important > 0 } }?.group?.name
                            val heroFeeds = groupWithFeedList.sumOf { it.feeds.size }
                            me.ash.reader.brief.feeds.HomeHero(
                                filter = filterState.filter,
                                count = heroCount,
                                groupCount = groupWithFeedList.count { g -> g.feeds.any { it.important > 0 } },
                                feedCount = heroFeeds,
                                topGroup = heroTop,
                                topShare = if (heroCount > 0) (groupWithFeedList.maxOfOrNull { g -> g.feeds.sumOf { it.important } } ?: 0) / heroCount.toFloat() else 1f,
                                updatedAt = feedsUiState.account?.updateAt,
                                hasFeeds = heroFeeds > 0,
                                loading = importantSum.isEmpty() && heroFeeds > 0,
                                cameOutToday = -1, // not counted in Lede
                                oldestDays = null,
                                topFeed = groupWithFeedList.flatMap { it.feeds }.maxByOrNull { it.important }?.takeIf { it.important > 0 }?.name,
                                syncing = isSyncing,
                                online = true, // Lede doesn't watch the connection (no network-state permission)
                                onRetry = doSync,
                                accountSignsIn = false,
                                onSignIn = {},
                                onGist = {
                                    me.ash.reader.brief.app.BriefShortcuts.gistAsCard = true
                                    me.ash.reader.brief.app.BriefShortcuts.gistCardAskedAt = android.os.SystemClock.uptimeMillis()
                                    me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Gist
                                    feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                    navigationToFlow()
                                },
                                onTriage = {
                                    me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Triage
                                    feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                    navigationToFlow()
                                },
                                onClick = {
                                    feedsViewModel.changeFilter(filterState.copy(group = null, feed = null))
                                    navigationToFlow()
                                },
                                onAddFeed = { subscribeViewModel.showDrawer() },
                            )
                        } else if (me.ash.reader.brief.feeds.TopCard.look == me.ash.reader.brief.feeds.TopCardLook.Numbers) {
                            // Lede (owner, 20 Dec, docs/DESIGN-ADDITIONS.md item 1): the count and the busiest folder, no artwork.
                            // Lede (owner, 21 Dec): the folders and Saved count; Watch & listen (YouTube, Podcasts) does not.
                            val counted = allGroupsWithFeeds.filter { me.ash.reader.brief.feeds.MediaFolders.kindOf(it.group) == null }
                            val top = counted.maxByOrNull { g -> g.feeds.sumOf { it.important } }
                            me.ash.reader.brief.feeds.NumbersCard(
                                count = counted.sumOf { g -> g.feeds.sumOf { it.important } },
                                what = when {
                                    filterState.filter.isStarred() -> "starred"
                                    filterState.filter == me.ash.reader.domain.model.general.Filter.Unread -> "unread"
                                    else -> "stories"
                                },
                                busiest = top?.group?.name,
                                busiestCount = top?.feeds?.sumOf { it.important } ?: 0,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                // Lede (owner, 23 Dec): the same holds as the art card: the count for what is new, the arrow for the gist and Triage.
                                extra = run {
                                    me.ash.reader.brief.feeds.NewSinceRefresh.init(context)
                                    me.ash.reader.brief.feeds.NewSinceRefresh.of(feedsUiState.account?.id)?.let { n -> if (n == 0) "Nothing new since last refresh" else "$n new since last refresh" }
                                },
                                onGist = {
                                    me.ash.reader.brief.app.BriefShortcuts.gistAsCard = true
                                    me.ash.reader.brief.app.BriefShortcuts.gistCardAskedAt = android.os.SystemClock.uptimeMillis()
                                    me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Gist
                                    feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                    navigationToFlow()
                                },
                                onTriage = {
                                    me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Triage
                                    feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                    navigationToFlow()
                                },
                            ) {
                                feedsViewModel.changeFilter(filterState.copy(group = null, feed = null))
                                navigationToFlow()
                            }
                        } else
                        FeedsBanner(
                            filter = filterState.filter,
                            // Lede (owner, 21 Dec): the folders and Saved, not Watch & listen (it has its own count by its heading).
                            desc = if (importantSum.isEmpty()) stringResource(R.string.loading) else run {
                                val n = allGroupsWithFeeds.filter { me.ash.reader.brief.feeds.MediaFolders.kindOf(it.group) == null }.sumOf { g -> g.feeds.sumOf { it.important } }
                                androidx.compose.ui.res.pluralStringResource(
                                    when { filterState.filter.isStarred() -> R.plurals.starred_desc; filterState.filter.isUnread() -> R.plurals.unread_desc; else -> R.plurals.all_desc },
                                    n, n,
                                )
                            },
                            syncing = isSyncing, // Lede (owner, 19 Dec): the card animates while syncing
                            // Lede (owner, 14 Dec): hold the count for the folder with the most waiting.
                            extra = run {
                                me.ash.reader.brief.feeds.NewSinceRefresh.init(context)
                                val fresh = me.ash.reader.brief.feeds.NewSinceRefresh.of(feedsUiState.account?.id)?.let { n -> if (n == 0) "Nothing new since last refresh" else "$n new since last refresh" }
                                val busiest = groupWithFeedList.maxByOrNull { g -> g.feeds.sumOf { it.important } }?.takeIf { g -> g.feeds.sumOf { it.important } > 0 }?.let { g -> "Busiest: ${g.group.name} (${g.feeds.sumOf { it.important }})" }
                                listOfNotNull(fresh, busiest).joinToString("\n").ifEmpty { null } // Lede (owner, 21 Dec): each on its own line, in full
                            },
                            // Lede (owner, 14 Dec): hold the arrow for the gist and Triage. Both live in the list page, so
                            // they open the way the app shortcuts do: the Unread list of everything, then the one asked for.
                            onGist = {
                                me.ash.reader.brief.app.BriefShortcuts.gistAsCard = true
                                me.ash.reader.brief.app.BriefShortcuts.gistCardAskedAt = android.os.SystemClock.uptimeMillis()
                                me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Gist
                                feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                navigationToFlow()
                            },
                            onTriage = {
                                me.ash.reader.brief.app.BriefShortcuts.pending = me.ash.reader.brief.app.BriefShortcuts.Action.Triage
                                feedsViewModel.changeFilter(filterState.copy(filter = me.ash.reader.domain.model.general.Filter.Unread, group = null, feed = null))
                                navigationToFlow()
                            },
                        ) {
                            feedsViewModel.changeFilter(filterState.copy(group = null, feed = null))
                            navigationToFlow()
                        }
                    }
                    // Lede (owner, 23 Dec): the tip as one line in the page under the top card (it was a floating bubble).
                    item(key = "lede-hint-top") {
                        me.ash.reader.brief.tour.HintLine(
                            me.ash.reader.brief.tour.BriefHints.HOME_TOP,
                            if (me.ash.reader.brief.feeds.TopCard.look == me.ash.reader.brief.feeds.TopCardLook.Greeting) me.ash.reader.brief.tour.hintText("Hold the card", "for the gist and Triage.")
                            else me.ash.reader.brief.tour.hintText("Hold the count", "for your busiest feeds. Hold the arrow for the gist and Triage."),
                            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            enabled = !me.ash.reader.brief.tour.LedeTour.holdsTips, // Lede (owner, 24 Dec, pick 4): after the tour, not under it
                        )
                    }
                    item(key = "lede-safety-net") {
                        // Lede (owner, 24 Dec, pick 4): one at a time. The backup card waits for the tour, and for the tip
                        // above it to be closed; after two days it no longer waits for a tip nobody closed.
                        val fresh = remember { runCatching { System.currentTimeMillis() - context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime < 2 * 24 * 3600_000L }.getOrDefault(false) }
                        val tipUp = fresh && !me.ash.reader.brief.tour.BriefHints.seen(context, me.ash.reader.brief.tour.BriefHints.HOME_TOP)
                        me.ash.reader.brief.backup.SafetyNetCard(feedsUiState.account?.id, groupWithFeedList.sumOf { it.feeds.size }, wait = me.ash.reader.brief.tour.LedeTour.holdsTips || tipUp)
                    } // Lede (owner, 20 Dec; design round 2: under the top card)
                    if (!ledeSide) item { me.ash.reader.brief.stats.HomeRecapTeaser() } // Brief You: last month's recap (first week)
                    me.ash.reader.brief.feeds.SavedPrefs.init(context) // Brief You (Lede): Saved's look
                    if (!ledeSide && savedFolder != null && filterState.filter.isStarred() && me.ash.reader.brief.feeds.SavedPrefs.style == me.ash.reader.brief.feeds.SavedStyle.Slim) item(key = "lede-saved-slim") { // Lede: !ledeSide // Lede (owner, 6 Dec): Starred tab only // Brief You (Lede)
                        me.ash.reader.brief.feeds.SavedSlimRow(
                            group = savedFolder,
                            unread = savedGroup?.feeds?.sumOf { it.important } ?: 0,
                            onOpen = { feedsViewModel.changeFilter(filterState.copy(group = savedFolder, feed = null)); navigationToFlow() },
                            onOpenArticle = { id -> feedsViewModel.changeFilter(filterState.copy(group = savedFolder, feed = null)); navigateToArticle(id) },
                            onLongClick = { ledeGroupOptions.fetchGroup(groupId = savedFolder.id); scope.launch { groupDrawerState.show() } },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }

                    // Lede (owner, 8 Dec 23:09): arranging by hand happens here, on the page, in place of the list.
                    if (me.ash.reader.brief.feeds.FeedArrange.target != null) item(key = "lede-arrange") {
                        me.ash.reader.brief.feeds.FeedArrangeSection(groupWithFeedList)
                    } else {
                    item {
                        // Lede (owner, 8 Dec 23:57): holding the button on the right opens the sort settings here, in the
                        // page, under this heading (FeedSortPanel); it was a drop-down.
                        var sortOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.feeds),
                                color = MaterialTheme.colorScheme.primary, // Lede (owner, 21 Dec): back to the main colour; in ink it no longer stood out
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            val sortHold = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() } // Brief You (Lede, 9 Dec): for the hold ring
                            if (sortOpen) Text(
                                "Done", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 6.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { sortOpen = false }.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                            if (me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout != me.ash.reader.brief.feeds.FeedsLayout.Standard) androidx.compose.foundation.layout.Box(
                                Modifier.padding(end = 8.dp).size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { sortOpen = !sortOpen },
                                contentAlignment = Alignment.Center,
                            ) { Icon(me.ash.reader.brief.feeds.SortFolderIcon, contentDescription = stringResource(R.string.sort_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
                            // Lede (owner, 9 Dec): the top bar's Sort button is gone. Holding expand-all turns it into a
                            // sort icon and opens the sort settings below; a tap on it (or Done) closes them again.
                            if (me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout == me.ash.reader.brief.feeds.FeedsLayout.Standard) androidx.compose.foundation.layout.Box( // Brief You (Lede): only folders that open and close need this
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(30.dp) // Lede (owner, 21 Dec): the size of the ring by each folder
                                    // Lede (owner, 9 Dec, option C): a soft tonal circle, no dotted ring; a ring fills only while held.
                                    // While Sort is open: the shared selected look. E-ink: an ink outline.
                                    .then(
                                        if (sortOpen) Modifier.then(Modifier.selectedLookClip(true, androidx.compose.foundation.shape.CircleShape))
                                        else if (me.ash.reader.brief.ui.style.BriefStyle.paper) Modifier.clip(androidx.compose.foundation.shape.CircleShape).border(1.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape)
                                        // Lede (owner, 21 Dec: "don't highlight it"): the same quiet circle as the ring by each folder, a thin outline in Classic.
                                        else if (me.ash.reader.brief.ui.style.ClassicCalm.active) Modifier.clip(androidx.compose.foundation.shape.CircleShape) // Lede (22 Dec): calm Classic, no ring
                                        else if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) Modifier.clip(androidx.compose.foundation.shape.CircleShape).border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                                        else Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    )
                                    .holdHint(true, sortHold, dotted = false).combinedClickable(interactionSource = sortHold, indication = androidx.compose.material3.ripple(), // Brief You (Lede, 9 Dec): dotted ring, fills while held
                                        hapticFeedbackEnabled = false, // Lede: its own buzz below
                                        onClick = {
                                            if (sortOpen) sortOpen = false
                                            else if (hasGroupVisible) collapseAllGroups() else expandAllGroups()
                                        },
                                        onLongClick = {
                                            if (sortOpen) me.ash.reader.brief.ui.LedeHaptics.hold() else me.ash.reader.brief.ui.LedeHaptics.reveal()
                                            sortOpen = !sortOpen
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.animation.Crossfade(targetState = sortOpen to hasGroupVisible, label = "expandOrSort") { (sorting, open) ->
                                    Icon(
                                        imageVector = when {
                                            sorting -> me.ash.reader.brief.feeds.SortFolderIcon // Lede (owner, 10 Dec): folder with arrows for Sort
                                            // Lede (owner, 10 Dec): folder icons. Open folder = folders are open, a tap folds them;
                                            // closed folder = folded, a tap opens them all.
                                            open -> me.ash.reader.brief.feeds.FolderOpenIcon
                                            else -> me.ash.reader.brief.feeds.FolderClosedIcon
                                        },
                                        contentDescription = if (sorting) stringResource(R.string.sort_title) else if (open) "Fold all folders" else "Open all folders",
                                        tint = if (sorting) me.ash.reader.brief.ui.SelectedLook.content(true) else MaterialTheme.colorScheme.onSurface, // Lede (owner, 21 Dec): ink like the folder arrows
                                        modifier = Modifier, // Lede: Sort and the folders share one size, so the fade reads as the folder gaining arrows
                                    )
                                }
                            }
                            }
                        }
                        me.ash.reader.brief.feeds.FeedSortPanel(visible = sortOpen, groups = groupWithFeedList, onClose = { sortOpen = false })
                        // Lede (owner, 21 Dec): folders without an icon of their own get one picked for their name.
                        val ledeIconCtx = androidx.compose.ui.platform.LocalContext.current
                        LaunchedEffect(groupWithFeedList.map { it.group.id to it.group.name }) {
                            me.ash.reader.brief.feeds.FolderAutoIcons.fill(ledeIconCtx, groupWithFeedList.filter { me.ash.reader.brief.feeds.MediaFolders.kindOf(it.group) == null && !me.ash.reader.brief.feeds.isSavedGroup(it.group) }.map { it.group.id to it.group.name })
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (!ledeSide && me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Top) watchAndListen(mediaGroups, feedsActions, ledeOpenMedia) // Brief You (Lede)
                    when (me.ash.reader.brief.feeds.FeedsLayoutPrefs.layout) { // Brief You (Lede)
                    me.ash.reader.brief.feeds.FeedsLayout.CompactList -> compactFeedsList(groupWithFeedList, feedsActions) // Brief You (Lede)
                    me.ash.reader.brief.feeds.FeedsLayout.FolderTiles -> folderTiles(groupWithFeedList, feedsActions, ledeTileColumns) // Brief You (Lede); Lede (adaptive UI): columns
                    me.ash.reader.brief.feeds.FeedsLayout.FolderChips -> folderChips(groupWithFeedList, feedsActions) // Brief You (Lede)
                    me.ash.reader.brief.feeds.FeedsLayout.Standard -> { // Brief You (Lede)
                    itemsIndexed(groupWithFeedList) { index, (group, feeds) -> // Brief You: index, for the joined list
                        GroupWithFeedsContainer(shape = me.ash.reader.brief.ui.groupShape(index, groupWithFeedList.size), top = me.ash.reader.brief.ui.Group.Gap, groupId = group.id) { // Brief You: the groups as one joined list
                            val groupCap = me.ash.reader.brief.motion.rememberHoldCapture() // Brief You (Lede): Batch E hold menu
                            androidx.compose.foundation.layout.Box(
                                Modifier.onFingerDown(group.id) { // Brief You: its list starts loading on the press
                                    feedsViewModel.warmList(filterState.copy(group = group, feed = null))
                                }.holdCapture(groupCap) // Brief You (Lede)
                            ) {
                            GroupItem(
                                isExpanded = {
                                    groupsVisible.getOrPut(group.id, groupListExpand::value)
                                },
                                group = group,
                                count = feeds.sumOf { it.important }, // Brief You
                                feeds = feeds, // Lede (owner, 14 Dec): Roomy shows how many, and the icons step their icons
                                onExpanded = {
                                    me.ash.reader.brief.tour.BriefHints.firstUse(context, me.ash.reader.brief.tour.BriefHints.HOME_FOLDER, "hold a folder or feed to rename it, move it or change its options.")
                                    groupsVisible[group.id] =
                                        groupsVisible
                                            .getOrPut(group.id, groupListExpand::value)
                                            .not()
                                    if (groupsVisible[group.id] == true) me.ash.reader.brief.motion.GestureHaptics.swell() // Brief You (Lede, #36): a swell as the folder opens
                                },
                                onLongClick = {
                                    if (me.ash.reader.brief.motion.HoldMenu.enabled) { // Brief You (Lede): the folder lifts; its menu grows from it
                                        ledeFolderCard(group, feeds, groupCap) // Lede (owner, 14 Dec): one card instead of the short list
                                    } else scope.launch { groupDrawerState.show() }
                                },
                            ) {
                                me.ash.reader.brief.perf.PerfLog.action("Open a group's list") // Brief You: Nightly stutter log
                                me.ash.reader.brief.tour.BriefHints.firstUse(context, me.ash.reader.brief.tour.BriefHints.HOME_FOLDER, "hold a folder or feed to rename it, move it or change its options.") // Lede (owner, 23 Dec): said on the first tap, not on arrival
                                feedsViewModel.changeFilter(
                                    filterState.copy(group = group, feed = null)
                                )
                                navigationToFlow()
                            }
                            } // Brief You

                            feeds.forEachIndexed { index, feed ->
                                val feedCap = me.ash.reader.brief.motion.rememberHoldCapture() // Brief You (Lede)
                                androidx.compose.foundation.layout.Box(
                                    Modifier.onFingerDown(feed.id) { // Brief You: its list starts loading on the press
                                        feedsViewModel.warmList(filterState.copy(feed = feed, group = null))
                                    }.holdCapture(feedCap) // Brief You (Lede)
                                ) {
                                FeedItem(
                                    feed = feed,
                                    isLastItem = { index == feeds.lastIndex },
                                    isExpanded = {
                                        groupsVisible.getOrPut(feed.groupId, groupListExpand::value)
                                    },
                                    onClick = {
                                        me.ash.reader.brief.perf.PerfLog.action("Open a feed's list") // Brief You: Nightly stutter log
                                        feedsViewModel.changeFilter(
                                            filterState.copy(feed = feed, group = null)
                                        )
                                        navigationToFlow()
                                    },
                                    onLongClick = {
                                        if (me.ash.reader.brief.motion.HoldMenu.enabled) { // Brief You (Lede)
                                            val openIt = { feedsViewModel.changeFilter(filterState.copy(feed = feed, group = null)); navigationToFlow() }
                                            me.ash.reader.brief.motion.openHoldMenu(feedCap, onTap = openIt) { close ->
                                                FeedsHoldItems(onOpen = openIt, onMarkRead = { feedsViewModel.markAllRead(null, feed.id) }, onOptions = { scope.launch { feedDrawerState.show() } }, close = close)
                                            }
                                        } else scope.launch { feedDrawerState.show() }
                                    },
                                )
                                } // Brief You
                            }
                        }
                    }

                    } // Brief You (Lede)
                    } // Brief You (Lede)

                    if (!ledeSide && me.ash.reader.brief.feeds.MediaFolders.place == me.ash.reader.brief.feeds.WatchListenPlace.Bottom) watchAndListen(mediaGroups, feedsActions, ledeOpenMedia) // Brief You (Lede)
                    if (!ledeSide && savedFolder != null && filterState.filter.isStarred() && me.ash.reader.brief.feeds.SavedPrefs.style == me.ash.reader.brief.feeds.SavedStyle.Bookmark) item(key = "lede-saved-bookmark") { // Lede: !ledeSide // Lede (owner, 6 Dec): Starred tab only // Brief You (Lede)
                        me.ash.reader.brief.feeds.SavedBookmarkCard(
                            group = savedFolder,
                            parts = savedGroup?.feeds.orEmpty(),
                            onOpen = { feedsViewModel.changeFilter(filterState.copy(group = savedFolder, feed = null)); navigationToFlow() },
                            onOpenPart = { feed -> feedsViewModel.changeFilter(filterState.copy(feed = feed, group = null)); navigationToFlow() },
                            onLongClick = { ledeGroupOptions.fetchGroup(groupId = savedFolder.id); scope.launch { groupDrawerState.show() } },
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }

                    } // Lede: end of "not arranging"

                    item {
                        Spacer(modifier = Modifier.height(128.dp))
                        Spacer(
                            modifier =
                                Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
                        )
                    }
                }
                // Lede (adaptive UI, owner 9 Dec): the side column on wide screens: the recap, Saved and Watch & listen.
                if (ledeSide) LazyColumn(Modifier.width(me.ash.reader.brief.ui.adaptive.LedeWidth.FeedsSide).fillMaxHeight()) { // Lede
                    item { Spacer(Modifier.height(12.dp)) } // Lede
                    item { me.ash.reader.brief.stats.HomeRecapTeaser() } // Lede
                    if (savedFolder != null && filterState.filter.isStarred()) item(key = "lede-saved-side") { // Lede: Starred tab only, as on a phone
                        me.ash.reader.brief.feeds.SavedBookmarkCard( // Lede
                            group = savedFolder,
                            parts = savedGroup?.feeds.orEmpty(),
                            onOpen = { feedsViewModel.changeFilter(filterState.copy(group = savedFolder, feed = null)); navigationToFlow() },
                            onOpenPart = { feed -> feedsViewModel.changeFilter(filterState.copy(feed = feed, group = null)); navigationToFlow() },
                            onLongClick = { ledeGroupOptions.fetchGroup(groupId = savedFolder.id); scope.launch { groupDrawerState.show() } },
                            modifier = Modifier.padding(top = 14.dp),
                        ) // Lede
                    } // Lede
                    watchAndListen(mediaGroups, feedsActions, ledeOpenMedia) // Lede
                    item { Spacer(Modifier.height(128.dp)) } // Lede
                } // Lede
                } // Lede: Row
                PinchStepPill(bottom = 120.dp) // Lede (owner, 12 Dec): "Feeds N of 5" while pinching
                } // Lede: Box
            }
        },
        bottomBar = {
            // Brief You: one bar for the whole app; it steps aside for the option drawers.
            SharedFilterBarSlot(
                enabled = !groupDrawerState.isVisible && !feedDrawerState.isVisible,
                modifier =
                    with(sharedTransitionScope) {
                        Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState("filterBar"),
                            animatedVisibilityScope = animatedVisibilityScope,
                        )
                    },
                filter = filterState.filter,
                filterBarStyle = filterBarStyle.value,
                filterBarFilled = true,
                filterBarPadding = filterBarPadding.dp,
                filterBarTonalElevation = filterBarTonalElevation.value.dp,
            ) {
                me.ash.reader.brief.perf.PerfLog.action("Feeds: switch filter (tap)") // Brief You: Nightly stutter log
                feedsViewModel.changeFilter(filterState.copy(filter = it))
            }
        },
    )

    SubscribeDialog(subscribeViewModel = subscribeViewModel)


    GroupOptionDrawer(drawerState = groupDrawerState)
    FeedOptionDrawer(drawerState = feedDrawerState)

    val currentAccountId = feedsUiState.account?.id

    AccountsTab(
        visible = accountTabVisible,
        accounts = accounts,
        currentAccountId = currentAccountId,
        onAccountSwitch = { accountViewModel.switchAccount(it) { accountTabVisible = false } },
        onClickSettings = {
            accountTabVisible = false
            navigateToAccountDetail(currentAccountId!!)
        },
        onClickManage = {
            accountTabVisible = false
            navigateToAccountList()
        },
        onDismissRequest = { accountTabVisible = false },
    )
}
