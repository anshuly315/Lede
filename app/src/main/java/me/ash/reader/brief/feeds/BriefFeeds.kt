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
        // Lede: one glass source for the three pages together. Each page had its own, and the one built
        // last (often All) won, so the bar frosted an off-screen page and looked flat over Starred and
        // Unread, especially after switching quickly.
        modifier = Modifier.then(me.ash.reader.brief.ui.glass.rememberGlassSource()),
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
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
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
                val screenW = with(density) { configuration.screenWidthDp.dp.toPx() }
                val screenH = with(density) { configuration.screenHeightDp.dp.toPx() }
                fun frontSwipe() = !me.ash.reader.brief.ui.LedeGestures.hideBriefing &&
                    briefingMode == me.ash.reader.brief.ui.BriefingFromFeeds.Swipe

                // Lede: while Discover or the Front page is being dragged in, moving the finger back
                // takes it back out (before the pager or the list can use that movement).
                override fun onPreScroll(
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) return androidx.compose.ui.geometry.Offset.Zero
                    if (pulled > 0f && available.x < 0f) { // Lede (8 Dec): Settings being dragged in from the left goes back out
                        val take = minOf(-available.x, pulled)
                        pulled -= take
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Settings, pulled / screenW)
                        return androidx.compose.ui.geometry.Offset(-take, 0f)
                    }
                    if (pulledEnd > 0f && available.x > 0f) {
                        val take = minOf(available.x, pulledEnd)
                        pulledEnd -= take
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Discover, pulledEnd / screenW)
                        return androidx.compose.ui.geometry.Offset(take, 0f)
                    }
                    if (upPull > 0f && available.y > 0f) {
                        val take = minOf(available.y, upPull)
                        upPull -= take
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Front, upPull / screenH)
                        return androidx.compose.ui.geometry.Offset(0f, take)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (pagerState.currentPage == 0 && available.x > 0f &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        // Lede (owner, 8 Dec): Settings follows the finger in from the left, as Discover does from the right.
                        pulled += available.x
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Settings, pulled / screenW)
                    }
                    // Lede: dragging left past All brings Discover in over Feeds, following the finger.
                    if (forYouSwipe() && pagerState.currentPage == filters.lastIndex && available.x < 0f &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        pulledEnd += -available.x
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Discover, pulledEnd / screenW)
                    }
                    // Lede: dragging up with the list already at its end brings the Front page up.
                    if (frontSwipe() && available.y < 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                        upPull += -available.y
                        me.ash.reader.brief.app.LedeOverlay.drag(me.ash.reader.brief.app.LedeOverlay.Page.Front, upPull / screenH)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                    // Lede: letting go: the page settles open (far enough, or flung its way) or slides back.
                    val dragged = pulledEnd > 0f || upPull > 0f || pulled > 0f
                    val flungOpen = (pulledEnd > 0f && available.x < -1500f) || (upPull > 0f && available.y < -1500f) || (pulled > 0f && available.x > 1500f)
                    pulled = 0f
                    pulledEnd = 0f
                    upPull = 0f
                    if (dragged) {
                        if (flungOpen) me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.page ?: me.ash.reader.brief.app.LedeOverlay.Page.Discover)
                        else me.ash.reader.brief.app.LedeOverlay.release()
                        if (me.ash.reader.brief.app.LedeOverlay.target == 1f) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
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
            me.ash.reader.brief.ui.BriefingFromFeeds.Swipe -> false // Lede: the page itself follows the finger now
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
    }
}

/** How long after the Feeds screen appears its other two pages are built. */
private const val NEIGHBOURS_AFTER_MS = 600L

/** The sheet to sort groups and feeds (opened from the sort button on the Feeds screen). */
@Composable
fun BriefFeedSortSheet(visible: Boolean, onDismiss: () -> Unit) {
    val sortViewModel: FeedSortViewModel = hiltViewModel()
    val settings = sortViewModel.settings.collectAsStateValue()
    // Lede: arranging a custom order: null, the groups ("" ), or one group's feeds (its id).
    var arranging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val groups = sortViewModel.groups.collectAsStateValue()
    FeedSortSheet(
        visible = visible && arranging == null && FeedArrange.groupId == null,
        settings = settings,
        onDismiss = onDismiss,
        onGroupMode = sortViewModel::setGroupMode,
        onFeedMode = sortViewModel::setFeedMode,
        onArrangeGroups = { arranging = "" },
        onArrangeFeeds = { arranging = groups.firstOrNull()?.group?.id },
    )
    // Lede (owner, 8 Dec): holding a folder's arrow on the Feeds page comes straight here, for that folder's feeds.
    val asked = FeedArrange.groupId
    if (arranging == null && asked != null) {
        val group = groups.firstOrNull { it.group.id == asked }
        ArrangeSheet(
            title = group?.group?.name ?: androidx.compose.ui.res.stringResource(me.ash.reader.R.string.sort_feeds),
            names = group?.feeds?.map { it.name }.orEmpty(),
            onMove = { from, to -> group?.let { sortViewModel.moveFeed(it.group.id, from, to) } },
            onDismiss = { FeedArrange.groupId = null },
        )
        return
    }
    val a = arranging ?: return
    if (a.isEmpty()) {
        ArrangeSheet(
            title = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.sort_groups),
            names = groups.map { it.group.name },
            onMove = sortViewModel::moveGroup,
            onDismiss = { arranging = null },
        )
    } else {
        val group = groups.firstOrNull { it.group.id == a } ?: groups.firstOrNull()
        ArrangeSheet(
            title = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.sort_feeds),
            names = group?.feeds?.map { it.name }.orEmpty(),
            onMove = { from, to -> group?.let { sortViewModel.moveFeed(it.group.id, from, to) } },
            onDismiss = { arranging = null },
            header = {
                // Which group's feeds: one chip per group.
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    modifier = androidx.compose.ui.Modifier.padding(bottom = 8.dp),
                ) {
                    items(groups.size) { i ->
                        val g = groups[i]
                        androidx.compose.material3.FilterChip(
                            selected = g.group.id == group?.group?.id,
                            onClick = { arranging = g.group.id },
                            label = { androidx.compose.material3.Text(g.group.name, maxLines = 1) },
                        )
                    }
                }
            },
        )
    }
}
