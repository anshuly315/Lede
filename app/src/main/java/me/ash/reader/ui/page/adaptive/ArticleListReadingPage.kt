package me.ash.reader.ui.page.adaptive

import androidx.compose.foundation.layout.height
import me.ash.reader.brief.reading.BriefReadingPage // Brief You
import me.ash.reader.brief.reading.briefEnterTransition // Brief You
import me.ash.reader.brief.reading.briefExitTransition // Brief You
import android.os.Parcelable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight // Lede
import androidx.compose.foundation.background // Lede
import androidx.compose.foundation.text.LocalBackgroundTextMeasurementExecutor
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.PaneExpansionAnchor
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import java.util.concurrent.Executors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import me.ash.reader.ui.component.reader.ExpandedContentWidth
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.MediumContentWidth
import me.ash.reader.ui.page.home.flow.FlowPage
import me.ash.reader.ui.page.home.reading.ReadingPage
import timber.log.Timber
import me.ash.reader.brief.backup.ledePrefs
import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import me.ash.reader.brief.app.LedeOverlay
import me.ash.reader.brief.motion.PictureFlight
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.reading.ArticleOrigin
import me.ash.reader.brief.ui.adaptive.DeskReaderPage
import me.ash.reader.brief.ui.adaptive.GoneStoryEffect
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LedeWideList
import me.ash.reader.brief.ui.adaptive.LocalDeskOpenId
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.adaptive.ProvidePaneWidth
import me.ash.reader.brief.ui.adaptive.TabletLayout

@Parcelize data class ArticleData(val articleId: String, val listIndex: Int? = null) : Parcelable

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ArticleListReaderPage(
    modifier: Modifier = Modifier,
    scaffoldDirective: PaneScaffoldDirective,
    navigator: ThreePaneScaffoldNavigator<ArticleData>,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: ArticleListReaderViewModel,
    onBack: () -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {}, // Brief You
) {

    val scope = rememberCoroutineScope()
    // Brief You: one text-measuring thread for the list, made once. Made inside the provider below,
    // a new one was handed down each time the list pane recomposed (each tap, slide and back step),
    // which rebuilt every visible row (a new value for the whole list) and left a thread behind.
    val textMeasureExecutor = remember { Executors.newSingleThreadExecutor() } // Brief You
    DisposableEffect(textMeasureExecutor) { onDispose { textMeasureExecutor.shutdown() } } // Brief You
    // Lede (adaptive UI, owner 9 Dec): Sidebar + cards and List above, story below, on tablets (see LedeDesk).
    val ledeDesk = me.ash.reader.brief.ui.adaptive.ledeDeskLayout() // Lede
    if (ledeDesk == TabletLayout.SidebarCards || ledeDesk == TabletLayout.ListAbove) { // Lede
        DeskReaderPage(ledeDesk, navigator, sharedTransitionScope, animatedVisibilityScope, viewModel, textMeasureExecutor, onBack, onNavigateToStylePage, onNavigateToAiSettings) // Lede
        return // Lede
    } // Lede

    // Lede (adaptive UI): on Expanded windows Back from a story goes to the list (shown on its own, see AppEntry),
    // not past it to Feeds; phones and Medium windows as before.
    val ledeExpanded = LocalLedeWindow.current.isExpanded // Lede
    val backBehavior = if (ledeExpanded) BackNavigationBehavior.PopUntilCurrentDestinationChange else BackNavigationBehavior.PopUntilScaffoldValueChange // Lede
    // Lede (adaptive UI): the lists whose first story was already opened by itself (one per feed and filter).
    var ledeAutoOpened by rememberSaveable { androidx.compose.runtime.mutableStateOf("") } // Lede

    val hiddenAnchor = remember(scaffoldDirective.defaultPanePreferredWidth) { PaneExpansionAnchor.Offset.fromStart(0.dp) } // Lede (adaptive UI): not remade when the list-alone directive changes

    val expandedAnchor =
        remember(scaffoldDirective.defaultPanePreferredWidth) { // Lede (adaptive UI): as above
            PaneExpansionAnchor.Offset.fromStart(scaffoldDirective.defaultPanePreferredWidth)
        }

    // Lede (owner, 21 Dec): the divider is dragged to resize the panes: stops at the list's usual width, 40, 50 and
    // 60 per cent, and at either edge (the story, or the list, full width). The chosen split is remembered.
    val ledeAnchors = remember(expandedAnchor) {
        listOf(
            hiddenAnchor, expandedAnchor,
            PaneExpansionAnchor.Proportion(0.4f), PaneExpansionAnchor.Proportion(0.5f), PaneExpansionAnchor.Proportion(0.6f),
            PaneExpansionAnchor.Offset.fromEnd(0.dp),
        )
    }
    val ledeCtx = LocalContext.current
    val ledeSplitPrefs = remember { ledeCtx.ledePrefs("lede_panes") }
    // Lede (owner, 21 Dec): the split is remembered apart for the tablet upright and on its side.
    val ledeSplitKey = if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) "split_land" else "split_port"
    val paneExpansionState =
        androidx.compose.runtime.key(scaffoldDirective.maxHorizontalPartitions) { // Lede (emulator test, 9 Dec): made afresh when the list-alone pane becomes two panes, so the list opens out instead of staying hidden
        rememberPaneExpansionState(
            initialAnchoredIndex = ledeSplitPrefs.getInt(ledeSplitKey, 1).coerceIn(1, 4), // Lede: the remembered split (not an edge)
            anchors = ledeAnchors,
            anchoringAnimationSpec =
                spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = 1f),
        )
        } // Lede

    val isTwoPane =
        navigator.scaffoldValue.run {
            get(ListDetailPaneScaffoldRole.List) == PaneAdaptedValue.Expanded &&
                get(ListDetailPaneScaffoldRole.Detail) == PaneAdaptedValue.Expanded
        }

    val navigationAction =
        if (isTwoPane) {
            val currentAnchor = paneExpansionState.currentAnchor
            if (currentAnchor != hiddenAnchor) { // Lede (owner, 21 Dec): any split but the story full width
                NavigationAction.HideList
            } else {
                NavigationAction.ExpandList
            }
        } else {
            NavigationAction.Close
        }

    var listAlpha by rememberSaveable { mutableFloatStateOf(1f) }

    fun closeStory() { // Lede (audit, 26 Dec, F82): a function of its own, also for a story that is gone
        if (!LedeOverlay.articleFromPage && navigator.canNavigateBack(backBehavior)) { // Brief You (Lede)
            scope
                .launch { navigator.navigateBack(backBehavior) }
                .invokeOnCompletion { viewModel.clearReadingData() }
        } else {
            onBack()
        }
    }
    GoneStoryEffect(viewModel, ::closeStory) // Lede (audit, 26 Dec, F82)

    LaunchedEffect(isTwoPane) {
        Timber.d("isTwoPane: $isTwoPane")
        val ledeSplit = ledeAnchors[ledeSplitPrefs.getInt(ledeSplitKey, 1).coerceIn(1, 4)] // Lede (owner, 21 Dec): the remembered split
        if (!isTwoPane) {
            listAlpha = 1f
            paneExpansionState.animateTo(ledeSplit)
        } else if (listAlpha == 1f) { // Lede (emulator test, 9 Dec): the list shown alone, then a story opens beside it: the list pane opens out
            paneExpansionState.animateTo(ledeSplit) // Lede
        } // Lede
    }

    val contentWidth =
        when (navigationAction) {
            NavigationAction.HideList,
            NavigationAction.Close -> MediumContentWidth
            NavigationAction.ExpandList -> ExpandedContentWidth
        }

    val animatedContentWidth by animateDpAsState(contentWidth)
    // Lede (owner, 21 Dec): the split you leave the divider at is kept for next time (the two edges are not).
    LaunchedEffect(paneExpansionState.currentAnchor) {
        val i = ledeAnchors.indexOf(paneExpansionState.currentAnchor)
        if (i in 1..4) ledeSplitPrefs.edit().putInt(ledeSplitKey, i).apply()
    }
    val ledeListHidden = isTwoPane && listAlpha == 0f // Lede (owner, 13 Dec): the story widened over the list
    SideEffect { LedeListAlone.listHidden = ledeListHidden } // Lede: its filter bar hides with it
    DisposableEffect(Unit) { onDispose { LedeListAlone.listHidden = false } } // Lede
    val animatedListAlpha by animateFloatAsState(listAlpha)

    CompositionLocalProvider(LocalDeskOpenId provides navigator.currentDestination?.takeIf { it.pane == ListDetailPaneScaffoldRole.Detail && isTwoPane }?.contentKey?.articleId) { // Lede (owner, 10 Dec): the open story's row is marked in the list beside it
    NavigableListDetailPaneScaffold(
        navigator = navigator,
        modifier = modifier,
        defaultBackBehavior = backBehavior,
        // Lede (owner, 21 Dec): the hairline between the panes is a handle now: drag it to resize, to either edge for one pane full width.
        paneExpansionDragHandle = { state ->
            val ledeDrag = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxHeight().width(24.dp)
                    .paneExpansionDraggable(state, LocalMinimumInteractiveComponentSize.current, ledeDrag),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                Box(
                    Modifier.width(4.dp).height(40.dp)
                        .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
                )
            }
        },
        paneExpansionState = paneExpansionState,
        listPane = {
            if (navigationAction == NavigationAction.ExpandList) {
                BackHandler {
                    listAlpha = 1f
                    scope.launch { paneExpansionState.animateTo(expandedAnchor) }
                }
            }
            val ledeDensity = LocalDensity.current
            AnimatedPane(
                // Brief You: no dark flash between the list and an article (see PaneTransitions)
                enterTransition = motionDataProvider.briefEnterTransition(paneRole, !isTwoPane),
                exitTransition = motionDataProvider.briefExitTransition(paneRole, !isTwoPane),
                // Lede (emulator, 21 Dec): the list's bar takes the pane's width after a drag of the divider.
                modifier = Modifier.onSizeChanged { LedeListAlone.listWidth = with(ledeDensity) { it.width.toDp() } },
            ) {
                CompositionLocalProvider(
                    LocalBackgroundTextMeasurementExecutor provides textMeasureExecutor // Brief You: made once (above)
                ) {
                    Box(modifier = Modifier.alpha(animatedListAlpha)) {
                        // Lede (adaptive UI, phase 3): beside an article, the list sees its own pane's width (one
                        // call either way, so the list keeps its place when the window changes between them).
                        val ledeWideAlone = !isTwoPane && LocalLedeWindow.current.widthDp >= 600.dp // Lede
                        SideEffect { if (LedeWideList.alone != ledeWideAlone) LedeWideList.alone = ledeWideAlone } // Lede: Cards by default there
                        ProvidePaneWidth( // Lede
                            if (isTwoPane) scaffoldDirective.defaultPanePreferredWidth else LocalLedeWindow.current.widthDp, // Lede
                        ) { // Lede
                        FlowPage(
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            viewModel = viewModel,
                            onNavigateUp = onBack,
                            onNavigateToAiSettings = onNavigateToAiSettings, // Lede (12 Dec)
                            isTwoPane = isTwoPane,
                            showFilterBar = // Brief You
                                navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                    PaneAdaptedValue.Expanded,
                            navigateToArticle = { id, index ->
                                viewModel.openNow(id, index) // Brief You: started on the tap
                                scope.launch {
                                    LedeListAlone.leave() // Lede (emulator test, 9 Dec): two panes first, then the story
                                    navigator.navigateTo(
                                        pane = ListDetailPaneScaffoldRole.Detail,
                                        contentKey = ArticleData(articleId = id, listIndex = index),
                                    )
                                }
                            },
                            ledeAutoOpenFirst = { listKey -> // Lede (adaptive UI): Expanded only, no story open, once per list
                                // Lede (owner, 21 Dec): a story opens only when tapped; the list is no longer opened with its first story.
                                val open = false && ledeExpanded && listKey != ledeAutoOpened && // Lede
                                    navigator.currentDestination?.pane != ListDetailPaneScaffoldRole.Detail && // Lede
                                    !LedeOverlay.articleFromPage // Lede
                                ledeAutoOpened = listKey // Lede
                                open // Lede
                            }, // Lede
                        )
                        } // Lede: ProvidePaneWidth
                    }
                }
            }
        },
        detailPane = {
            AnimatedPane(
                // Brief You: no dark flash between the list and an article (see PaneTransitions)
                enterTransition = motionDataProvider.briefEnterTransition(paneRole, !isTwoPane, quickFade = true), // Brief You: see quickFade
                exitTransition = motionDataProvider.briefExitTransition(paneRole, !isTwoPane),
            ) {
                if (PerfLog.enabled) { // Brief You: Nightly stutter log
                    val paneMoving = transition.currentState != transition.targetState // Brief You
                    LaunchedEffect(paneMoving) { PerfLog.note(if (paneMoving) "article pane: slide" else "article pane: slide done") } // Brief You
                } // Brief You
                val contentKey = navigator.currentDestination?.contentKey
                // Lede (round 8, owner): closing a story sends its top picture back into its row (phones; not beside the list).
                val ledeLastOpen = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
                LaunchedEffect(contentKey) {
                    val closed = ledeLastOpen.value
                    ledeLastOpen.value = contentKey?.articleId
                    if (contentKey == null && closed != null && !isTwoPane) PictureFlight.launchBack(closed)
                    if (contentKey == null) {
                        delay(100L)
                        viewModel.clearReadingData()
                    } else {
                        viewModel.initData(
                            articleId = contentKey.articleId,
                            listIndex = contentKey.listIndex,
                        )
                    }
                }

                // Brief You (Lede): opened from Discover or the Front page, Back goes straight back there.
                if (LedeOverlay.articleFromPage) BackHandler { onBack() } // Brief You
                CompositionLocalProvider(LocalTextContentWidth provides animatedContentWidth) {
                    BriefReadingPage( // Brief You: in the picture's colours
                        viewModel = viewModel,
                        navigationAction = navigationAction,
                        onLoadArticle = { id, index ->
                            ArticleOrigin.y = null // Brief You (Lede): not from a row
                            scope.launch {
                                navigator.navigateTo(
                                    pane = ListDetailPaneScaffoldRole.Detail,
                                    contentKey = ArticleData(articleId = id, listIndex = index),
                                )
                            }
                        },
                        onNavAction = {
                            when (it) {
                                NavigationAction.Close -> closeStory()
                                NavigationAction.HideList -> {
                                    scope.launch {
                                        listAlpha = 0f
                                        paneExpansionState.animateTo(hiddenAnchor)
                                    }
                                }
                                NavigationAction.ExpandList -> {
                                    listAlpha = 1f
                                    scope.launch { paneExpansionState.animateTo(expandedAnchor) }
                                }
                            }
                        },
                        onNavigateToStylePage = onNavigateToStylePage,
                        onNavigateToAiSettings = onNavigateToAiSettings, // Brief You
                    )
                }
            }
        },
    )
    } // Lede: LocalDeskOpenId
}
