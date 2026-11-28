@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package me.ash.reader.brief.feeds

import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.merge
import me.ash.reader.domain.data.FilterState
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.FeedsViewModel

/*
 * Brief You's additions to Read You's Feeds screen (FeedsPage), kept here so Read You's file only
 * needs a few calls: Starred, Unread and All as pages you can swipe between, and the sort sheet.
 */

/** The Feeds pages: one per filter (in the order of the bar at the bottom), each with its own scroll position. */
@Stable
class BriefFeedsPager internal constructor(
    internal val pagerState: PagerState,
    internal val listStates: List<LazyListState>,
) {
    /** The list on the page you're looking at. */
    val listState: LazyListState
        get() = listStates[pagerState.currentPage.coerceIn(0, listStates.lastIndex)]
}

@Composable
fun rememberBriefFeedsPager(filterState: FilterState, feedsViewModel: FeedsViewModel): BriefFeedsPager {
    val hapticFeedback = LocalHapticFeedback.current
    val filters = Filter.values
    val currentPage = filters.indexOf(filterState.filter).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = currentPage) { filters.size }
    val listStates = List(filters.size) { rememberLazyListState() }
    val pager = remember(pagerState) { BriefFeedsPager(pagerState, listStates) }

    // Tapping the bar (or a filter changed on another screen): slide to that page. While it
    // slides past the pages in between, those must not become the filter.
    val latestFilterState by rememberUpdatedState(filterState)
    var slidingToPage by remember { mutableStateOf(false) }
    val pageSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(currentPage) {
        // A swipe changes the filter itself, half way; the pager is then already on that page and
        // finishes the swipe on its own. Animating here too would fight your finger (and the fling)
        // and make swiping feel laggy, so only a filter the pager isn't on yet slides it.
        me.ash.reader.brief.perf.PerfLog.action("Feeds pager: filter now page $currentPage, pager on ${pagerState.currentPage}")
        if (pagerState.currentPage != currentPage) {
            slidingToPage = true
            try {
                pagerState.animateScrollToPage(currentPage, animationSpec = pageSpec)
            } finally {
                slidingToPage = false
            }
        }
    }
    // Brief You: safety net. If the bar says one filter and the pager rests on another page (a
    // swipe that was cut short, a filter changed elsewhere), a tap on the bar's selected tab changes
    // nothing and the screen looked stuck. Whenever the pager comes to rest, put it on the filter's page.
    val latestPage by rememberUpdatedState(currentPage)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .collect { moving ->
                if (!moving && !slidingToPage && pagerState.currentPage != latestPage) {
                    slidingToPage = true
                    try {
                        pagerState.animateScrollToPage(latestPage, animationSpec = pageSpec)
                    } finally {
                        slidingToPage = false
                    }
                }
            }
    }
    // Swiping: the filter follows the page as soon as you pass the middle, so the new page has its
    // own data by the time it settles. A tick marks the change, like a segmented control.
    LaunchedEffect(pagerState) {
        merge(snapshotFlow { pagerState.currentPage }, snapshotFlow { pagerState.settledPage })
            .collect { page ->
                val current = latestFilterState
                if (!slidingToPage && filters.getOrNull(page) != null &&
                    filters[page] != current.filter
                ) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    me.ash.reader.brief.perf.PerfLog.action("Feeds: switch filter (swipe)") // Nightly stutter log
                    feedsViewModel.changeFilter(current.copy(filter = filters[page]))
                }
            }
    }
    return pager
}

/**
 * Takes the place of Read You's PullToRefreshBox on the Feeds screen: the same pull to refresh
 * (with the Expressive indicator) around swipeable Starred / Unread / All pages. [content] is Read
 * You's list, given each page's filter state, groups, count line and list state under the names
 * Read You's code already uses, so that code stays as it is.
 */
@Composable
fun BriefFeedsPages(
    pager: BriefFeedsPager,
    @Suppress("UNUSED_PARAMETER") feedsViewModel: FeedsViewModel,
    filterState: FilterState,
    state: PullToRefreshState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    /** Called when you pull the first page (Starred) further right than it goes: opens Settings. */
    onSwipePastStart: () -> Unit = {},
    /** Lede: swipe up past the end of the list (or the small button there) opens Briefing. */
    onOpenBriefing: () -> Unit = {},
    /** Lede: dragging left past the last page (All) opens For you. */
    onOpenForYou: () -> Unit = {},
    content:
        @Composable
        (
            filterState: FilterState,
            groupWithFeedList: List<GroupWithFeed>,
            importantSum: String,
            listState: LazyListState,
        ) -> Unit,
) {
    val lists = hiltViewModel<BriefFeedsViewModel>().lists
    val filters = Filter.values
    val pagerState = pager.pagerState
    // At first only the page you see is built, so coming to the Feeds screen (from an article
    // list, Triage or the back gesture) builds one list in its first frames, not three. The other
    // two follow once the screen has settled, ready before you can swipe to them.
    var neighboursReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(NEIGHBOURS_AFTER_MS)
        neighboursReady = true
    }
    PullToRefreshBox(
        state = state,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        // Lede: the RSS "signal" (dot, inner and outer curve light up with the pull, then in turn while syncing).
        indicator = {
            // Lede: with the logo in the top bar, the logo itself shows the pull and the sync (no disc).
            if (!me.ash.reader.brief.ui.style.BriefStyle.showLogo) {
            val threshold = PullToRefreshDefaults.PositionalThreshold
            me.ash.reader.brief.brand.LedeWordmark( // Lede: the sync indicator is always the logo and its curves
                height = 30.dp,
                swish = false,
                showTag = false,
               
                pull = { state.distanceFraction },
                syncing = isRefreshing,
                failed = me.ash.reader.brief.app.SyncStatus.failed,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val f = state.distanceFraction
                        translationY = f * threshold.toPx() - size.height
                        alpha = (f * 2f).coerceIn(0f, 1f)
                        val grow = 0.6f + 0.4f * f.coerceIn(0f, 1f)
                        scaleX = grow
                        scaleY = grow
                    },
            )
            } // Lede: no disc with the logo
        },
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val haptics = LocalHapticFeedback.current
        val latestSwipePast by rememberUpdatedState(onSwipePastStart)
        // Lede: Briefing from the end of the list (roadmap item 6).
        me.ash.reader.brief.ui.LedeGestures.init(androidx.compose.ui.platform.LocalContext.current)
        val briefingMode by rememberUpdatedState(me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds)
        val latestOpenBriefing by rememberUpdatedState(onOpenBriefing)
        val latestOpenForYou by rememberUpdatedState(onOpenForYou)
        var upPull by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        // Lede: how far you have dragged left past All, so For you gets a hint like Briefing's.
        var endPull by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val upThreshold = with(density) { 96.dp.toPx() }
        fun forYouSwipe() = !me.ash.reader.brief.ui.LedeGestures.hideForYou &&
            me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds == me.ash.reader.brief.ui.ForYouFromFeeds.Swipe
        // Dragging right on the first page (Starred) has nowhere to go; a long enough pull there
        // opens Settings when you let go.
        val pastStart = remember(pagerState) {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                var pulled = 0f
                var pulledEnd = 0f // Lede: dragging left on the last page (All)
                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (pagerState.currentPage == 0 && available.x > 0f &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        pulled += available.x
                    } else if (available.x < 0f || pagerState.currentPage != 0) {
                        pulled = 0f
                    }
                    // Lede: dragging left past All opens For you.
                    if (pagerState.currentPage == filters.lastIndex && available.x < 0f &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        val before = pulledEnd
                        pulledEnd += -available.x
                        endPull = pulledEnd
                        val armAt = with(density) { 72.dp.toPx() }
                        if (before < armAt && pulledEnd >= armAt && forYouSwipe()) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    } else if (available.x > 0f || pagerState.currentPage != filters.lastIndex) {
                        pulledEnd = 0f
                        endPull = 0f
                    }
                    // Lede: dragging up with the list already at its end pulls Briefing up.
                    if (!me.ash.reader.brief.ui.LedeGestures.hideBriefing &&
                        briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Swipe &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        if (available.y < 0f) {
                            val before = upPull
                            upPull += -available.y
                            if (before < upThreshold && upPull >= upThreshold) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        } else if (consumed.y > 0f || available.y > 0f) {
                            upPull = 0f
                        }
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                    val enough = pulled > with(density) { 72.dp.toPx() }
                    pulled = 0f
                    val forYou = pulledEnd > with(density) { 72.dp.toPx() }
                    pulledEnd = 0f
                    endPull = 0f
                    if (forYou && !me.ash.reader.brief.ui.LedeGestures.hideForYou &&
                        me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds == me.ash.reader.brief.ui.ForYouFromFeeds.Swipe
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        latestOpenForYou()
                    }
                    val briefing = upPull >= upThreshold // Lede
                    upPull = 0f
                    if (briefing) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        latestOpenBriefing()
                    }
                    if (enough && pagerState.currentPage == 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        latestSwipePast()
                    }
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().nestedScroll(pastStart),
            key = { filters[it].index },
            // All three pages stay ready (once the screen has settled), so the one you swipe to
            // is already filled in.
            beyondViewportPageCount = if (neighboursReady) filters.size - 1 else 0,
        ) { page ->
            val pageFilter = filters[page]
            // Each page has its own list and count line, so a page never shows another filter's
            // groups, even for a moment while swiping.
            val pageGroups by lists.groups(pageFilter).collectAsState()
            val pageSum by lists.importantSum(pageFilter).collectAsState()
            Box(
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        // The page you swipe away from shrinks and dims a little, the one coming
                        // in grows into place.
                        val offset =
                            ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                .absoluteValue
                                .coerceIn(0f, 1f)
                        val scale = 1f - 0.06f * offset
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.4f * offset
                    }
            ) {
                content(
                    filterState.copy(filter = pageFilter),
                    pageGroups,
                    pageSum,
                    pager.listStates[page],
                )
            }
        }
        // Lede: the Briefing hint at the bottom: rises with the pull (Swipe), or a small button at
        // the end of the list (Button).
        val list = pager.listStates[pagerState.currentPage]
        val atEnd by remember(list) {
            androidx.compose.runtime.derivedStateOf { !list.canScrollForward && list.layoutInfo.totalItemsCount > 0 }
        }
        // Lede: read through derived states, so the screen only recomposes when the hint appears or
        // arms, not on every pixel of the pull (that made the Briefing hint lag behind the finger).
        val pulling by remember { androidx.compose.runtime.derivedStateOf { upPull > 0f } }
        val upArmed by remember { androidx.compose.runtime.derivedStateOf { upPull >= upThreshold } }
        val showHint = !me.ash.reader.brief.ui.LedeGestures.hideBriefing && when (briefingMode) {
            me.ash.reader.brief.ui.BriefingFromFeeds.Swipe -> pulling
            me.ash.reader.brief.ui.BriefingFromFeeds.Button -> atEnd
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = showHint,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 },
        ) {
            val armed = briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Button || upArmed
            val colours = androidx.compose.material3.MaterialTheme.colorScheme
            androidx.compose.material3.Surface(
                onClick = { latestOpenBriefing() },
                enabled = briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Button,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                color = if (armed) colours.primary else colours.surfaceContainerHighest,
                contentColor = if (armed) colours.onPrimary else colours.onSurface,
                shadowElevation = 4.dp,
                modifier = Modifier.graphicsLayer {
                    if (briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Swipe) {
                        translationY = -(upPull.coerceAtMost(upThreshold * 1.4f)) * 0.4f
                    }
                },
            ) {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Text(
                        when {
                            briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Button -> "Open Front page"
                            armed -> "Release for Front page"
                            else -> "Pull up for Front page"
                        },
                        style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        // Lede: For you's hint at the right edge: it slides in with the pull past All and turns
        // solid once letting go will open the page.
        val endShown by remember { androidx.compose.runtime.derivedStateOf { endPull > 0f } }
        val endArmed by remember { androidx.compose.runtime.derivedStateOf { endPull >= with(density) { 72.dp.toPx() } } }
        androidx.compose.animation.AnimatedVisibility(
            visible = endShown && forYouSwipe() && pagerState.currentPage == filters.lastIndex,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInHorizontally { it / 2 },
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutHorizontally { it / 2 },
        ) {
            val colours = androidx.compose.material3.MaterialTheme.colorScheme
            val bg by androidx.compose.animation.animateColorAsState(if (endArmed) colours.primary else colours.surfaceContainerHighest, label = "forYouHint")
            val fg by androidx.compose.animation.animateColorAsState(if (endArmed) colours.onPrimary else colours.onSurface, label = "forYouHintText")
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                color = bg,
                contentColor = fg,
                shadowElevation = 4.dp,
                modifier = Modifier.graphicsLayer {
                    translationX = -(endPull.coerceAtMost(72.dp.toPx() * 1.6f)) * 0.35f
                    val grow = if (endArmed) 1.06f else 1f
                    scaleX = grow; scaleY = grow
                },
            ) {
                androidx.compose.foundation.layout.Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Outlined.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Text(
                        if (endArmed) "Release for Discover" else "Discover",
                        style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** How long after the Feeds screen appears its other two pages are built. */
private const val NEIGHBOURS_AFTER_MS = 600L

/** The sheet to sort groups and feeds (opened from the sort button on the Feeds screen). */
@Composable
fun BriefFeedSortSheet(visible: Boolean, onDismiss: () -> Unit) {
    val sortViewModel: FeedSortViewModel = hiltViewModel()
    val settings = sortViewModel.settings.collectAsStateValue()
    FeedSortSheet(
        visible = visible,
        settings = settings,
        onDismiss = onDismiss,
        onGroupMode = sortViewModel::setGroupMode,
        onFeedMode = sortViewModel::setFeedMode,
    )
}
