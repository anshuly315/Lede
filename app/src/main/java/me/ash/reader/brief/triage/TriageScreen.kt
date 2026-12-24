@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package me.ash.reader.brief.triage

import androidx.compose.material.icons.automirrored.outlined.ViewList // Lede (12 Dec)
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import me.ash.reader.brief.ui.glassEdge
import me.ash.reader.brief.ui.glassGlow
import me.ash.reader.brief.motion.holdHint
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.foundation.lazy.itemsIndexed
import me.ash.reader.brief.tour.rememberHasModel
import me.ash.reader.brief.tour.hintText
import me.ash.reader.brief.tour.HintPlacement
import me.ash.reader.brief.tour.BriefHints
import androidx.compose.material3.LoadingIndicator
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import me.ash.reader.brief.stats.ReadingStats
import me.ash.reader.brief.list.CelebrationBurst
import me.ash.reader.brief.reading.estimateReadingMinutes

import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import me.ash.reader.brief.reading.FeedContent
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.togetherWith
import androidx.compose.ui.zIndex
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import me.ash.reader.brief.ui.onFingerDown
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.edit
import coil3.size.Precision
import coil3.size.Scale
import dagger.hilt.android.EntryPointAccessors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.LocalBackStack
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.SIZE_1000
import me.ash.reader.ui.component.menu.AnimatedDropdownMenu
import me.ash.reader.brief.feeds.rememberFeedAccent
import me.ash.reader.brief.ui.GoogleSansWideFontFamily // Brief You
import me.ash.reader.brief.ui.TonalCircleButton
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import me.ash.reader.brief.ui.TopBarButtonGroup
import me.ash.reader.brief.ui.TopBarAction
import me.ash.reader.infrastructure.preference.LocalSharedContent
import androidx.compose.foundation.Canvas
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import me.ash.reader.brief.ui.FilledTonalButton // Brief You
import me.ash.reader.brief.ui.rowTitle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.adaptive.LedeContentWidth
import me.ash.reader.brief.ui.adaptive.LedeWidth
/** How long a finger must stay still on a card before the long-press glow starts. */
internal const val CHARGE_DELAY_MS = 180L

/** What a card can be swiped to. */
internal enum class TriageAction {
    /** Mark as read and move on. */
    Read,
    /** Star it and mark it as read. */
    Save,
    /** Leave it unread and move on. */
    Skip,
    /** Close triage and open the article. */
    Open,
}

/** Accepting a card (read, save) feels firmer than moving it along (skip, open). */
internal fun HapticFeedback.commit(action: TriageAction) =
    performHapticFeedback(
        when (action) {
            TriageAction.Read,
            TriageAction.Save -> HapticFeedbackType.Confirm
            TriageAction.Skip,
            TriageAction.Open -> HapticFeedbackType.ContextClick
        }
    )

private const val LOAD_SIZE = 200 // Brief You: the cards one load brings (see BriefListViewModel.loadTriage)

/** How long cards loaded ahead (a place pressed in the sheet) are used before being loaded again. */
internal const val AHEAD_FRESH_MS = 5_000L

/**
 * One load of a group's (or feed's) cards: [cards] still unread, and [rows], how many articles the
 * database gave from where the load started (read ones included), so the next load carries on
 * from there.
 */
class TriageLoad(val cards: List<ArticleWithFeed>, val rows: Int) {
    companion object {
        val EMPTY = TriageLoad(emptyList(), 0)
    }
}

internal data class TriageStep(
    val article: ArticleWithFeed,
    val action: TriageAction,
    /** Lede (12 Dec): the Headlines page it was decided on (Undo takes back the whole page); -1 for a card. */
    val page: Int = -1,
)

/** What triage can continue with once the current group or feed is done. */
data class TriageNext(
    val id: String,
    val name: String,
    val unread: Int,
    /** True for a feed (when triage was started from a feed), false for a group. */
    val isFeed: Boolean = false,
    /** The feed's icon, shown instead of a generic one (feeds only). */
    val icon: String? = null,
)

/** The unread articles left elsewhere once a group or feed is done, and in how many places. */
data class TriageLeft(val unread: Int, val places: Int, val isFeeds: Boolean)

/** The end screen's ring: how much of everything unread is cleared, and how many places are clear. */
internal data class TriageProgress(
    val fraction: Float,
    val clear: Int,
    val total: Int,
    val remaining: Int,
    val isFeeds: Boolean,
)

/**
 * One triage run: the cards, where you are, and what you did (for Undo). It lives outside the
 * screen, so opening an article from triage and coming back continues exactly where you were. When
 * a group or feed is finished, [startNext] carries on with the next one in the same session.
 */
class TriageSession(
    articles: List<ArticleWithFeed>,
    groupId: String? = null,
    feedId: String? = null,
    title: String? = null,
) {
    var articles by mutableStateOf(articles)
        private set

    /** The group being triaged, or null when it is a single feed or everything. */
    var groupId by mutableStateOf(groupId)
        private set

    /** The feed being triaged, or null when it is a group or everything. */
    var feedId by mutableStateOf(feedId)
        private set

    /** The name of the group or feed, shown in the header. */
    var title by mutableStateOf(title)
        private set

    /** Lede (12 Dec fixes): the header's place when the run covers a whole list (Unread, All, Starred), not a group or feed. */
    var scopeLabel: String? = null

    /** Groups and feeds already triaged in this session, so "next" never goes round in circles. */
    var visited by mutableStateOf(setOfNotNull(groupId, feedId))
        private set

    /** How many cards each group (or feed) of the run had when it was started, for the run's bar. */
    var placeSizes by mutableStateOf(listOfNotNull(feedId ?: groupId).associateWith { articles.size })
        private set

    /**
     * Every group (or feed) this run has included, in the Feeds page order. The Feeds page drops a
     * group once nothing in it is unread, so without this the groups you finish would vanish from
     * the run bar and the groups sheet.
     */
    internal var knownPlaces: List<TriageNext> = emptyList()

    /** [live] (the Feeds page's groups with unread now) merged into [knownPlaces], order kept. */
    internal fun mergePlaces(live: List<TriageNext>): List<TriageNext> {
        val byId = live.associateBy { it.id }
        val known = knownPlaces.map { byId[it.id] ?: it.copy(unread = 0) }
        val added = live.filter { l -> knownPlaces.none { it.id == l.id } }
        knownPlaces = known + added
        return knownPlaces
    }

    /**
     * Groups (or feeds) whose cards were all loaded (a load that comes back with fewer than a full
     * page has nothing more behind it), so they aren't loaded again at their first card and near
     * their end just to look for more. Brief You.
     */
    internal var fullyLoaded: Set<String> = emptySet()

    /**
     * How many of each place's unread articles (in the database's order) its loads have gone
     * through, so its next load carries on after them. Without it every load started again at the
     * top, so a group with more than [LOAD_SIZE] unread could end early.
     */
    internal var rowsUsed: Map<String, Int> = emptyMap()

    /** The place whose first cards came from the list (only it loads more at its first card). */
    internal var listPlace: String? = null

    /** A load of [id] went through [rows] more articles ([fromStart]: a load from the top). */
    internal fun noteRows(id: String, rows: Int, fromStart: Boolean) {
        rowsUsed = rowsUsed + (id to (if (fromStart) 0 else rowsUsed[id] ?: 0) + rows)
        fullyLoaded = if (rows < LOAD_SIZE) fullyLoaded + id else fullyLoaded - id
    }

    var index by mutableIntStateOf(0)
    internal val history = mutableStateListOf<TriageStep>()

    /** Lede (12 Dec): Headlines mode: the page number, and the headlines kept or opened on this page. */
    internal var headlinesPage = 0
    internal val pageKept = mutableStateListOf<String>()
    internal val pageOpened = mutableStateListOf<String>()

    /** Lede (12 Dec): when the run started, for the end page's "N cards in M minutes". */
    internal val startedAt = System.currentTimeMillis()

    /** Auto-advance is running: cards are skipped on their own after a few seconds. */
    var autoRunning by mutableStateOf(false)

    /** Everything unread when the run started (all groups, or all feeds), and in how many. */
    var startUnread = 0
        private set
    var startPlaces = 0
        private set

    /** Cards skipped in the groups (or feeds) done before this one, and in how many of them. */
    var skippedBefore = 0
        private set

    /** Cards read (or opened) and saved in the groups (or feeds) done before this one. */
    var readBefore = 0
        private set
    var savedBefore = 0
        private set
    var placesWithSkips = 0
        private set

    /**
     * Cards skipped with a swipe in the groups before this one, for the totals. Cards not reached
     * because you jumped to another group aren't skipped, just not reached. It counts what you did,
     * so it isn't taken back when you return to a group and read the cards you skipped there.
     */
    var swipedSkipsBefore = 0
        private set

    /** Cards not reached in each group you jumped away from (its bar piece fills only as far as you got). */
    var notReachedIn by mutableStateOf(mapOf<String, Int>())
        private set

    /** Cards already dealt with in a group you came back to, so its bar piece starts from there. */
    var doneBeforeIn by mutableStateOf(mapOf<String, Int>())
        private set

    fun setStart(unread: Int, places: Int) {
        startUnread = unread
        startPlaces = places
    }

    /**
     * Cards left unread in each group (or feed) you moved on from: skipped, or not reached yet when
     * you jumped away from the header. Those groups can be opened again from the header's sheet.
     */
    var leftIn by mutableStateOf(mapOf<String, Int>())
        private set

    /** Everything about the group (or feed) you just left, so Undo can step back into it. */
    private class Saved(
        val articles: List<ArticleWithFeed>,
        val groupId: String?,
        val feedId: String?,
        val title: String?,
        val visited: Set<String>,
        val placeSizes: Map<String, Int>,
        val index: Int,
        val history: List<TriageStep>,
        val skippedBefore: Int,
        val readBefore: Int,
        val savedBefore: Int,
        val placesWithSkips: Int,
        val leftIn: Map<String, Int>,
        val swipedSkipsBefore: Int,
        val notReachedIn: Map<String, Int>,
        val doneBeforeIn: Map<String, Int>,
        val knownPlaces: List<TriageNext>, // Brief You: a run of groups can turn into a run of feeds
        val startUnread: Int,
        val startPlaces: Int,
    )

    private val previous = ArrayDeque<Saved>()

    /** Kept as state, so Undo greys out as soon as there's no group left to step back into. */
    private var previousCount by mutableIntStateOf(0)

    /** Undo on the first card of a group (or feed) can go back into the one before it. */
    val canGoBack: Boolean
        get() = previousCount > 0

    /**
     * Steps back into the group (or feed) you were in before this one, exactly as you left it, so
     * Undo can then take back its last card. Only when nothing was done here yet.
     */
    fun goBack(): Boolean {
        if (history.isNotEmpty()) return false
        val saved = previous.removeLastOrNull() ?: return false
        articles = saved.articles
        groupId = saved.groupId
        feedId = saved.feedId
        title = saved.title
        visited = saved.visited
        placeSizes = saved.placeSizes
        index = saved.index
        history.clear()
        history.addAll(saved.history)
        skippedBefore = saved.skippedBefore
        readBefore = saved.readBefore
        savedBefore = saved.savedBefore
        placesWithSkips = saved.placesWithSkips
        leftIn = saved.leftIn
        swipedSkipsBefore = saved.swipedSkipsBefore
        notReachedIn = saved.notReachedIn
        doneBeforeIn = saved.doneBeforeIn
        knownPlaces = saved.knownPlaces
        startUnread = saved.startUnread
        startPlaces = saved.startPlaces
        previousCount = previous.size
        return true
    }

    /**
     * More cards of the group (or feed) you're in, added behind the ones left: the first group
     * starts from what the list had loaded, and a group loads at most 200 cards at a time.
     */
    fun appendCards(more: List<ArticleWithFeed>) {
        if (more.isEmpty()) return
        articles = articles + more
        (feedId ?: groupId)?.let { here -> placeSizes = placeSizes + (here to ((placeSizes[here] ?: 0) + more.size)) }
    }

    /**
     * From a run of groups to one feed's Triage (picked in the groups sheet), or from a run of
     * feeds back to a group: a new run of that kind starts here, carrying on with the next one when
     * this is done. What you came from is kept for Undo on its first card, and its unread cards
     * stay unread.
     */
    fun startFeedRun(feed: TriageNext, cards: List<ArticleWithFeed>, unread: Int, places: Int) { // Brief You
        previous.addLast(
            Saved(
                articles, groupId, feedId, title, visited, placeSizes, index, history.toList(),
                skippedBefore, readBefore, savedBefore, placesWithSkips, leftIn,
                swipedSkipsBefore, notReachedIn, doneBeforeIn,
                knownPlaces, startUnread, startPlaces,
            )
        )
        previousCount = previous.size
        skippedBefore = 0
        readBefore = 0
        savedBefore = 0
        placesWithSkips = 0
        swipedSkipsBefore = 0
        leftIn = emptyMap()
        notReachedIn = emptyMap()
        doneBeforeIn = emptyMap()
        knownPlaces = emptyList()
        setStart(unread, places)
        visited = setOf(feed.id)
        placeSizes = mapOf(feed.id to cards.size)
        groupId = if (feed.isFeed) null else feed.id // Brief You
        feedId = if (feed.isFeed) feed.id else null // Brief You
        title = feed.name
        articles = cards
        index = 0
        history.clear()
    }

    fun startNext(next: TriageNext, cards: List<ArticleWithFeed>) {
        previous.addLast(
            Saved(
                articles, groupId, feedId, title, visited, placeSizes, index, history.toList(),
                skippedBefore, readBefore, savedBefore, placesWithSkips, leftIn,
                swipedSkipsBefore, notReachedIn, doneBeforeIn,
                knownPlaces, startUnread, startPlaces,
            )
        )
        previousCount = previous.size
        // Skipped cards stay unread: they still count as left when the ring is worked out. So do
        // the cards not reached yet when you jump to another group (or feed) from the header.
        val swiped = history.count { it.action == TriageAction.Skip }
        val notReached = (articles.size - index).coerceAtLeast(0)
        val skipped = swiped + notReached
        skippedBefore += skipped
        if (skipped > 0) placesWithSkips++
        swipedSkipsBefore += swiped
        (feedId ?: groupId)?.let { here ->
            leftIn = leftIn + (here to skipped)
            notReachedIn = if (notReached > 0) notReachedIn + (here to notReached) else notReachedIn - here
            // Leaving again: what's left is counted from this visit (notReachedIn) from now on.
            doneBeforeIn = doneBeforeIn - here
        }
        // Going back to a group left with cards unread: they're dealt with again here, so they no
        // longer count as skipped before.
        leftIn[next.id]?.let { before ->
            skippedBefore -= before
            if (before > 0) placesWithSkips--
            leftIn = leftIn - next.id
        }
        // Back in a group you jumped away from: its piece starts from what you'd already done
        // there and fills on as you go.
        notReachedIn[next.id]?.let { notReached ->
            val size = placeSizes[next.id] ?: 0
            doneBeforeIn = doneBeforeIn + (next.id to (size - notReached).coerceAtLeast(0))
        }
        notReachedIn = notReachedIn - next.id
        readBefore += history.count { it.action == TriageAction.Read || it.action == TriageAction.Open }
        savedBefore += history.count { it.action == TriageAction.Save }
        visited = visited + next.id
        if (next.id !in placeSizes) placeSizes = placeSizes + (next.id to cards.size)
        groupId = if (next.isFeed) null else next.id
        feedId = if (next.isFeed) next.id else null
        title = next.name
        articles = cards
        index = 0
        history.clear()
    }
}

/**
 * Triage mode: a full-screen stack of cards for clearing a backlog quickly. Swipe right to mark
 * as read, left to save (star), up to open, down to skip; the buttons do the same thing.
 */
@Composable
fun TriageScreen(
    session: TriageSession,
    onRead: (ArticleWithFeed) -> Unit,
    onUnread: (ArticleWithFeed) -> Unit,
    onStar: (ArticleWithFeed, Boolean) -> Unit,
    onOpen: (ArticleWithFeed) -> Unit,
    onClose: () -> Unit,
    findNext: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageNext?,
    findLeft: (groupId: String?, feedId: String?, visited: Set<String>) -> TriageLeft?,
    /** Loads a place's cards from the given row (see [TriageLoad]). */
    loadNext: suspend (next: TriageNext, from: Int) -> TriageLoad,
    listPlaces: (feeds: Boolean, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() },
    /** The feeds of a group with unread articles, for the groups sheet to open a group to its feeds. */
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext> = { _, _ -> emptyList() }, // Brief You
) {
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var exit by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    // Which way the screen is thrown while closing: towards the edge the back gesture started from.
    // Closing with a button (or the back key) has no edge, so it stays 0 and the screen just shrinks
    // and fades towards its center.
    var slideDirection by remember { mutableFloatStateOf(0f) }
    // During a back gesture the screen follows your finger up and down, like one of its cards.
    var touchDy by remember { mutableFloatStateOf(0f) }
    var touchStartY by remember { mutableFloatStateOf(Float.NaN) }
    val maxFollowY = with(LocalDensity.current) { 72.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    // Material 3 Expressive springs: a lively one for the way back, a softer one for throwing away.
    val settleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val tossSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        PerfLog.action("Triage: open") // Nightly stutter log
        enter.animateTo(1f, tween(LedeDuration.Standard))
    }

    // Finishes the exit and only then removes Triage, so it never vanishes in a single frame.
    suspend fun playExit() {
        if (closing) return
        closing = true
        PerfLog.action(
            if (slideDirection != 0f) "Triage: close (back gesture)" else "Triage: close (button)"
        ) // Nightly stutter log
        // Always tells the list Triage is gone, even if the animation is cut short: otherwise
        // Triage would stay open but invisible, hiding the bottom bar and swallowing back gestures.
        try {
        if (slideDirection != 0f) {
            // A back gesture: throw the whole screen off to the side, springing like the cards do.
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            coroutineScope {
                launch { animate(backProgress, 1f, animationSpec = tossSpec) { v, _ -> backProgress = v } }
                launch { animate(0f, 1f, animationSpec = tossSpec) { v, _ -> exit = v } }
            }
        } else {
            val spec = tween<Float>(durationMillis = 240, easing = FastOutLinearInEasing)
            coroutineScope {
                launch { animate(backProgress, 1f, animationSpec = spec) { v, _ -> backProgress = v } }
                launch { animate(0f, 1f, animationSpec = spec) { v, _ -> exit = v } }
            }
        }
        } finally {
            PerfLog.note("Triage: exit animation done") // Nightly stutter log
            onClose()
        }
    }

    // Predictive back: while you swipe, the screen shrinks and its corners morph into a rounded
    // card, it tilts a little and follows your finger. Let go to throw it away; drag back to cancel
    // and it springs back.
    // Off once Triage is closing: a second quick back gesture then goes to the list instead of
    // cutting Triage's exit short.
    PredictiveBackHandler(enabled = !closing) { progress ->
        try {
            progress.collect { event ->
                if (touchStartY.isNaN()) touchStartY = event.touchY
                backProgress = event.progress
                slideDirection = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                touchDy = ((event.touchY - touchStartY) * 0.4f).coerceIn(-maxFollowY, maxFollowY)
            }
            // Its own coroutine: a new gesture can't cancel the exit halfway.
            scope.launch { playExit() }
        } catch (e: CancellationException) {
            if (!closing) {
                scope.launch {
                    coroutineScope {
                        launch { animate(backProgress, 0f, animationSpec = settleSpec) { v, _ -> backProgress = v } }
                        launch { animate(touchDy, 0f, animationSpec = settleSpec) { v, _ -> touchDy = v } }
                    }
                    touchStartY = Float.NaN
                    slideDirection = 0f
                }
            }
        }
    }

    // The card is drawn on two layers. The outer one moves (scale, slide, tilt, fade) and draws a
    // soft shadow around the card; the surface inside is clipped to the rounded shape. Without the
    // shadow the card melts into the list behind it, as both have the same color.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Box(
        modifier =
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val e = enter.value
                    val p = backProgress.coerceIn(0f, 1f)
                    if (slideDirection != 0f) {
                        // The screen becomes a rounded card (the corners morph in quickly), shrinks,
                        // tilts and follows your finger; once released it is thrown off the side it
                        // came from (`exit` runs from 0 to 1 on a spring).
                        val s = (0.94f + 0.06f * e) * (1f - 0.14f * p)
                        scaleX = s
                        scaleY = s
                        translationX = slideDirection * (p * 28.dp.toPx() + exit * size.width)
                        translationY = touchDy
                        rotationZ = slideDirection * (p * 3f + exit * 8f)
                        alpha = e * (1f - exit.coerceIn(0f, 1f))
                    } else {
                        // A button (or the back key): shrink and fade towards the center.
                        val scale =
                            (0.94f + 0.06f * e) * (1f - 0.12f * backProgress) * (1f - 0.06f * exit) *
                                (1f - 0.1f * exit)
                        scaleX = scale
                        scaleY = scale
                        alpha = e * (1f - 0.3f * backProgress) * (1f - exit)
                    }
                }
                .drawBehind {
                    val p = backProgress.coerceIn(0f, 1f)
                    drawSoftShadow(
                        // Fades in quickly as the pull starts, so the card is set apart from the list.
                        strength = (p * 3f).coerceIn(0f, 1f),
                        corner = closingCorner(slideDirection != 0f, p, backProgress),
                        alpha = if (darkTheme) 0.55f else 0.30f,
                    )
                }
    ) {
    Surface(
        modifier =
            Modifier.fillMaxSize().graphicsLayer {
                val p = backProgress.coerceIn(0f, 1f)
                shape = RoundedCornerShape(closingCorner(slideDirection != 0f, p, backProgress))
                clip = backProgress > 0f
            },
        color = MaterialTheme.colorScheme.surface,
    ) {
        LedeContentWidth(LedeWidth.List) { // Lede (adaptive UI, phase 3): the card stack centred on wider windows
        TriageContent(
            session,
            onRead,
            onUnread,
            onStar,
            onOpen,
            onClose = { scope.launch { playExit() } },
            findNext,
            findLeft,
            loadNext,
            listPlaces,
            feedsOf, // Brief You
        )
        } // Lede (adaptive UI): LedeContentWidth
    }
    }
}

/** The corner radius of the screen while it is being closed: it morphs from square to a card. */
private fun androidx.compose.ui.unit.Density.closingCorner(
    gesture: Boolean,
    p: Float,
    backProgress: Float,
): Float =
    if (gesture) 44.dp.toPx() * (p * 2.5f).coerceIn(0f, 1f) else backProgress * 40.dp.toPx()

/**
 * A soft shadow around the whole shape, a little lower than the shape itself: a few filled rounded
 * rectangles, each a little bigger and fainter, stacked so the darkness builds up towards the
 * shape's edge (a smooth curve from [alpha] at the edge down to nothing). Filled shapes are drawn
 * by the GPU at once; the 56 outlined rings used before had to be worked out by the phone on every
 * frame while the size changed, which made the first frame of the throw-away take ~300 ms.
 */
private fun DrawScope.drawSoftShadow(strength: Float, corner: Float, alpha: Float) {
    if (strength <= 0.01f) return
    val rings = 16
    val spread = 44.dp.toPx() * strength
    val drop = 10.dp.toPx() * strength
    // From the outermost (and faintest) inwards; each adds its share of the curve (1 - t)².
    for (i in rings downTo 1) {
        val t = i / rings.toFloat()
        val inner = (i - 1) / rings.toFloat()
        val share = (1f - inner) * (1f - inner) - (1f - t) * (1f - t)
        val distance = spread * t
        drawRoundRect(
            color = Color.Black.copy(alpha = (alpha * strength * share).coerceIn(0f, 1f)),
            topLeft = Offset(-distance, drop - distance),
            size = Size(size.width + 2 * distance, size.height + 2 * distance),
            cornerRadius = CornerRadius(corner + distance),
        )
    }
}
