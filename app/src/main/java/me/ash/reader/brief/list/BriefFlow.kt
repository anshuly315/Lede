package me.ash.reader.brief.list

import me.ash.reader.domain.data.DiffMapHolder
import me.ash.reader.brief.app.BriefShortcuts
import me.ash.reader.brief.stats.ReadingStats
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer // Lede (15 Dec)
import androidx.paging.compose.LazyPagingItems
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.R
import me.ash.reader.brief.ai.SummaryRequest
import me.ash.reader.brief.ai.SummarySheet
import me.ash.reader.brief.triage.TriageScreen
import me.ash.reader.brief.triage.TriageSession
import me.ash.reader.brief.ui.ScreenOverlay
import me.ash.reader.domain.data.FilterState
import me.ash.reader.domain.model.article.ArticleFlowItem
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.ui.unit.Dp
import me.ash.reader.infrastructure.preference.FlowFilterBarStylePreference
import me.ash.reader.brief.ui.FloatingBarGap
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.TransformOrigin
import me.ash.reader.brief.filters.WatchedWords
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.reading.OpenMode
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.adaptive.LocalDeskLines
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.domain.model.article.ArticleWithFeed

/*
 * Brief You's additions to Read You's article list (FlowPage), kept here so Read You's file only
 * needs a few one-line calls: the AI gist / Triage button, Triage, the gist sheet and the inbox
 * zero celebration.
 */

/** Brief You's state on the article list. */
@Stable
class BriefFlowState internal constructor(private val triage: MutableState<Boolean>) {
    /** The AI gist sheet is open. */
    var showGist by mutableStateOf(false)

    /** Triage is open (kept across configuration changes). */
    var showTriage: Boolean
        get() = triage.value
        set(value) {
            triage.value = value
        }

    /**
     * The AI gist / Triage button is hidden by your finger. Like the reading page's bar, only two
     * things move it, so it can never pop in and out: dragging towards the end of the list hides
     * it, dragging back shows it; and a new list (another feed, group or filter) shows it, once.
     * It doesn't look at the list's scroll position: while one feed slides into the next, the two
     * lists briefly share it, which made the button show, hide and show again.
     */
    internal var fabHiddenByFinger by mutableStateOf(false)

    /** Lede (12 Dec): the gist card is open at the top of the Unread list (the top bar's spark). */
    var gistCardOpen by mutableStateOf(false)

    /** The inbox zero celebration is showing. */
    internal var celebrate by mutableStateOf(false)

    /** Put on the list (Modifier.nestedScroll) so dragging it can hide and show the button. */
    val listScroll: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (kotlin.math.abs(available.y) > 1f) gistCardOpen = false // Lede: scrolling folds the gist card back into the spark
                    if (available.y < -1f) fabHiddenByFinger = true
                    else if (available.y > 1f) fabHiddenByFinger = false
                }
                return Offset.Zero
            }
        }

    /**
     * "Mark all as read" from swiping up on the Unread list, then the inbox zero celebration, but
     * only when something on the list was still unread: an empty list is already at inbox zero.
     */
    fun markAllAsRead(items: List<ArticleFlowItem>, diff: DiffMapHolder, markAllAsRead: () -> Unit) {
        val anyUnread =
            items.any { it is ArticleFlowItem.Article && diff.checkIfUnread(it.articleWithFeed) }
        markAllAsRead()
        if (anyUnread && !showTriage) celebrate = true
    }
}

@Composable
fun rememberBriefFlowState(filterUiState: FilterState): BriefFlowState {
    val triage = rememberSaveable { mutableStateOf(false) }
    val state = remember { BriefFlowState(triage) }
    LaunchedEffect(filterUiState.copy(searchContent = null)) {
        state.fabHiddenByFinger = false
        // Lede (14 Dec): a new list folds the gist card, unless the Feeds top card has just asked for it.
        state.gistCardOpen = SystemClock.uptimeMillis() - BriefShortcuts.gistCardAskedAt < 3000L && filterUiState.filter.isUnread()
    }
    return state
}

/** Lede (12 Dec): starts a new Triage run on this list (the gist card's Triage button, as the old pill did). */
fun BriefFlowState.startTriage(briefViewModel: BriefListViewModel) {
    briefViewModel.triageSession = null
    briefViewModel.triageResume = false
    gistCardOpen = false
    showTriage = true
}

/**
 * Lede (12 Dec): the gist card at the top of the Unread list, for FlowPage (above the list, so the
 * list's rows keep their indices).
 */
@Composable
fun BriefGistCard(
    state: BriefFlowState,
    filterUiState: FilterState,
    onAiSettings: () -> Unit,
    /** Lede (12 Dec fixes): the list Triage starts from and its unread check, so the card's "Triage N" is the run's real size. */
    pagingItems: LazyPagingItems<ArticleFlowItem>? = null,
    viewModel: ArticleListReaderViewModel? = null,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    val triageCount = if (state.gistCardOpen && pagingItems != null && viewModel != null) triageCards(pagingItems, viewModel).size else 0
    GistCard(
        visible = state.gistCardOpen && filterUiState.filter.isUnread(),
        filter = filterUiState.copy(searchContent = null),
        triageCount = triageCount,
        onReadGist = { state.gistCardOpen = false; state.showGist = true },
        onTriage = { state.startTriage(briefViewModel) },
        onAiSettings = { state.gistCardOpen = false; onAiSettings() },
    )
}

/** The AI gist / Triage button, for the scaffold's floating action button slot (Lede, 12 Dec: no longer on the Unread list). */
@Composable
fun BriefFlowFab(
    state: BriefFlowState,
    viewModel: ArticleListReaderViewModel,
    filterUiState: FilterState,
    searching: Boolean,
    empty: Boolean = false,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    FlowActionsFab(
        // [FloatingBarGap] above the bottom bar instead of the standard 16 dp above its 8 dp top
        // padding.
        modifier = Modifier.offset(y = 16.dp - FloatingBarGap), // Lede (owner, 7 Dec): a clear gap above the bar while not scrolling
        // Only in Unread, and not while searching.
        visible = filterUiState.filter.isUnread() && !searching && !empty && !LocalLedeWindow.current.isShort && !LocalDeskLines.current && (!state.fabHiddenByFinger || HoldMenu.enabled), // Lede (phone test, 10 Dec): not on a phone on its side, where it sat over the stories // Lede: nothing to gist or triage on an empty list
        docked = state.fabHiddenByFinger || LocalLedeWindow.current.isShort, // Lede (owner, 10 Dec): a phone on its side keeps it docked, off the first story // Lede (Batch E): docks onto the bar while scrolling down (hides instead when motion is off)
        onGist = { state.gistCardOpen = true }, // Lede (owner, 14 Dec): the card first, so the AI waits for Write the gist
        onTriage = {
            // A new run each time the button is pressed.
            briefViewModel.triageSession = null
            briefViewModel.triageResume = false
            state.showTriage = true
        },
    )
}

/**
 * Brief You's overlays on the article list: inbox zero, Triage (full screen, over the list) and
 * the AI gist sheet. Put last inside the list's outer Box.
 */
@Composable
fun BriefFlowOverlays(
    state: BriefFlowState,
    viewModel: ArticleListReaderViewModel,
    filterUiState: FilterState,
    titleText: String,
    isTwoPane: Boolean,
    openArticleId: String?,
    pagingItems: LazyPagingItems<ArticleFlowItem>?,
    navigateToArticle: (String, Int) -> Unit,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    // Opens links the way chosen in the settings ("open links in").
    val uriHandler = LocalUriHandler.current

    // Inbox zero, in the exact middle of the screen, over everything (Triage has its own, at the
    // end of the cards).
    // App shortcuts: Triage or the gist, once the Unread list of everything is showing.
    val pendingShortcut = BriefShortcuts.pending
    LaunchedEffect(pendingShortcut, filterUiState) {
        val ready =
            filterUiState.filter.isUnread() && filterUiState.feed == null && filterUiState.group == null
        if (pendingShortcut == null || !ready) return@LaunchedEffect
        BriefShortcuts.pending = null
        when (pendingShortcut) {
            BriefShortcuts.Action.Triage -> {
                briefViewModel.triageSession = null
                briefViewModel.triageResume = false
                state.showTriage = true
            }
            // Lede (owner, 14 Dec): every way into the gist opens the gist card; the AI waits for Write the gist.
            BriefShortcuts.Action.Gist -> {
                BriefShortcuts.gistAsCard = false
                state.gistCardOpen = true
            }
            else -> {}
        }
    }

    // An empty list says so (Starred with nothing starred, a caught-up Unread list…).
    EmptyListState(pagingItems, filterUiState.filter, searching = !filterUiState.searchContent.isNullOrBlank())

    // Lede (9 Dec, owner: "confetti is not opening up"): inbox zero used to come only from "mark all
    // as read". It now also comes when you read the last unread story on the Unread list one by one.
    if (pagingItems != null) {
        val listKey = filterUiState.copy(searchContent = null)
        val unreadLeft by remember(listKey) {
            androidx.compose.runtime.derivedStateOf {
                if (!filterUiState.filter.isUnread() || !filterUiState.searchContent.isNullOrBlank()) -1
                else if (!pagingItems.loadState.append.endOfPaginationReached) -1
                else pagingItems.itemSnapshotList.items.count { it is ArticleFlowItem.Article && viewModel.diffMapHolder.checkIfUnread(it.articleWithFeed) }
            }
        }
        var lastUnread by remember(listKey) { androidx.compose.runtime.mutableIntStateOf(-1) }
        LaunchedEffect(unreadLeft) {
            if (lastUnread > 0 && unreadLeft == 0 && !state.showTriage) state.celebrate = true
            if (unreadLeft >= 0) lastUnread = unreadLeft
        }
    }

    if (state.celebrate) {
        // Only when nothing is unread anywhere: marking one feed or group as read while others
        // still have unread articles is not inbox zero.
        val elsewhere =
            remember { briefViewModel.unreadOutside(filterUiState.feed?.id, filterUiState.group?.id) }
        if (elsewhere > 0) {
            LaunchedEffect(Unit) { state.celebrate = false }
        } else {
            LaunchedEffect(Unit) { ReadingStats.inboxZero(context) } // Reading stats
            ScreenOverlay {
                InboxZeroCelebration(visible = true, onFinished = { state.celebrate = false })
            }
        }
    }

    // Triage comes back when you close an article that was opened from one of its cards.
    LaunchedEffect(openArticleId) {
        if (briefViewModel.triageResume && openArticleId == null) {
            briefViewModel.triageResume = false
            state.showTriage = true
        }
    }

    // Triage is a full-screen overlay (not a dialog), so the predictive back gesture can animate it.
    if (state.showTriage) {
        // Lede (owner, 15 Dec): Triage arrives the style's way when it starts (not when it comes back from an
        // article): Expressive grows it out of the gist card with a small bounce, Classic glides it up, E-ink
        // (or motion off) shows it at once.
        val fresh = remember { briefViewModel.triageSession == null }
        val motion = LedeMotion
        val moves = fresh && motion.factor > 0f
        val arrive = remember { Animatable(if (moves) 0f else 1f) }
        LaunchedEffect(Unit) {
            if (moves) arrive.animateTo(
                1f,
                if (motion.bouncy) androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                else androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing),
            )
        }
        val bouncyArrive = motion.bouncy
        // The unread articles at the moment triage was opened. The session itself is kept in the
        // view model, so it survives reading an article and coming back.
        val session = remember {
            briefViewModel.triageSession
                ?: TriageSession(
                        articles = pagingItems?.let { triageCards(it, viewModel) } ?: emptyList(),
                        // A feed wins over its group: after a feed comes the next feed.
                        groupId = if (filterUiState.feed == null) filterUiState.group?.id else null,
                        feedId = filterUiState.feed?.id,
                        title = filterUiState.feed?.name ?: filterUiState.group?.name,
                    )
                    .also { it.scopeLabel = triageScopeLabel(filterUiState) }
                    .also {
                        // The place it starts in begins with the list's cards; on an Unread list
                        // they are its first articles, so its next load carries on after them.
                        val place = it.feedId ?: it.groupId
                        it.listPlace = place
                        if (place != null && filterUiState.filter.isUnread()) {
                            val listRows = pagingItems?.itemSnapshotList?.count { item -> item is ArticleFlowItem.Article } ?: 0
                            it.rowsUsed = mapOf(place to listRows)
                        }
                        // How much is unread everywhere as it starts, for the progress ring.
                        if (it.groupId != null || it.feedId != null) {
                            val (unread, places) = briefViewModel.triageTotals(feeds = it.feedId != null)
                            it.setStart(unread, places)
                        }
                        briefViewModel.triageSession = it
                    }
        }
        Box(
            Modifier.graphicsLayer {
                val t = arrive.value
                alpha = t.coerceIn(0f, 1f)
                if (bouncyArrive) {
                    transformOrigin = TransformOrigin(0.5f, 0.12f) // the gist card sits at the top
                    scaleX = 0.88f + 0.12f * t; scaleY = 0.88f + 0.12f * t
                } else {
                    translationY = (1f - t) * 48.dp.toPx()
                }
            }
        ) {
        TriageScreen(
            session = session,
            onRead = { viewModel.diffMapHolder.updateDiff(it, isUnread = false) },
            onUnread = { viewModel.diffMapHolder.updateDiff(it, isUnread = true) },
            onStar = { article, starred ->
                viewModel.updateStarredStatus(articleId = article.article.id, isStarred = starred)
            },
            onOpen = { articleWithFeed ->
                if (OpenMode.of(articleWithFeed.feed) == OpenMode.Mode.Browser) { // Lede (21 Dec): the app's or the feed's open mode
                    // Triage stays open underneath; you return to it from the browser.
                    viewModel.diffMapHolder.updateDiff(articleWithFeed, isUnread = false)
                    uriHandler.openUri(articleWithFeed.article.link)
                } else {
                    // Hide triage while the article is open; it returns when you go back.
                    briefViewModel.triageResume = !isTwoPane
                    state.showTriage = false
                    val index =
                        pagingItems
                            ?.itemSnapshotList
                            ?.indexOfFirst {
                                it is ArticleFlowItem.Article &&
                                    it.articleWithFeed.article.id == articleWithFeed.article.id
                            }
                            ?.coerceAtLeast(0) ?: 0
                    navigateToArticle(articleWithFeed.article.id, index)
                }
            },
            onClose = {
                state.showTriage = false
                briefViewModel.triageSession = null
                briefViewModel.triageResume = false
            },
            findNext = { groupId, feedId, visited -> briefViewModel.nextTriage(groupId, feedId, visited) },
            findLeft = { groupId, feedId, visited -> briefViewModel.triageLeft(groupId, feedId, visited) },
            loadNext = { next, from -> briefViewModel.loadTriage(next, from) },
            listPlaces = { feeds, visited -> briefViewModel.triagePlaces(feeds, visited) },
            feedsOf = { group, visited -> briefViewModel.triageFeedsOf(group, visited) }, // Brief You
        )
        } // Lede (15 Dec): Triage's arrival
    }

    if (state.showGist) {
        val gistFilter = filterUiState.copy(searchContent = null)
        SummarySheet(
            requestKey = gistFilter,
            request = SummaryRequest.Gist(gistFilter),
            heading = stringResource(R.string.ai_gist_of, titleText),
            onDismissRequest = { state.showGist = false },
            fullPage = true, // Lede (owner, 5 Dec): a whole page, with Short / Detailed
            onOpenArticle = { id -> // Lede (12 Dec): The Lede's stories open their articles
                state.showGist = false
                val index = pagingItems?.itemSnapshotList?.indexOfFirst { it is ArticleFlowItem.Article && it.articleWithFeed.article.id == id }?.coerceAtLeast(0) ?: 0
                navigateToArticle(id, index)
            },
        )
    }
}

/**
 * The pull-to-load hint's distance from the bottom: at the same height as the AI gist / Triage
 * button, [FloatingBarGap] above the filter bar.
 */
fun briefPullToLoadPadding(filterBarStyle: Int): Dp =
    (if (filterBarStyle == FlowFilterBarStylePreference.Icon.value) 76.dp else 88.dp) +
        FloatingBarGap

/** The pull-to-load hint stays above the navigation bar. */
val briefPullToLoadInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)

/**
 * Lede (12 Dec fixes): the cards a new Triage run starts with: the list's unread articles, once each,
 * watched words first. The gist card's "Triage N" counts the same list, so the two always agree.
 */
internal fun triageCards(pagingItems: LazyPagingItems<ArticleFlowItem>, viewModel: ArticleListReaderViewModel): List<ArticleWithFeed> =
    pagingItems.itemSnapshotList
        .filterIsInstance<ArticleFlowItem.Article>()
        .map { it.articleWithFeed }
        .filter { viewModel.diffMapHolder.checkIfUnread(it) }
        .distinctBy { it.article.id }
        // Watched words first.
        .let { list -> WatchedWords.watchedFirst(list) { it.article.title } }

/** Lede (12 Dec fixes): the header's place name when a run covers everything: the list's filter (Unread, All, Starred). */
internal fun triageScopeLabel(filterUiState: FilterState): String = when {
    filterUiState.filter.isUnread() -> "Unread"
    filterUiState.filter.isStarred() -> "Starred"
    else -> "All"
}
