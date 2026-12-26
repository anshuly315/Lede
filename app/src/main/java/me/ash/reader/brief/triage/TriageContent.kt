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
import me.ash.reader.brief.backup.ledePrefs
import android.os.SystemClock
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.DropdownMenu
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.style.BriefStyle

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from TriageScreen.kt, which had grown to 3387 lines.

@Composable
internal fun TriageContent(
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
    listPlaces: (feeds: Boolean, visited: Set<String>) -> List<TriageNext>,
    feedsOf: (groupId: String, visited: Set<String>) -> List<TriageNext>, // Brief You
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var loadingNext by remember { mutableStateOf(false) }
    // Going to the next group or feed: the "All caught up" screen floats up and away, then the new
    // stack of cards swipes up from the bottom of the screen (on a lively Material 3 Expressive spring).
    val doneExit = remember { Animatable(0f) }
    val stackRise = remember { Animatable(0f) }
    val riseSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    // Auto-advance: the delay is remembered between sessions; changing it is a long-press on the
    // play button.
    val context = LocalContext.current
    val prefs = remember { context.ledePrefs("triage") }
    var autoSeconds by remember { mutableIntStateOf(prefs.getInt("auto_seconds", 5)) }
    // What auto-advance does when the time is up (Usage settings): skip, mark as read or save.
    val autoAction = remember { TriageAuto.action(context) }
    val autoProgress = remember { mutableFloatStateOf(0f) }
    // A finger on the card pauses auto-advance; the button at the top shows it.
    var autoHeld by remember { mutableStateOf(false) }
    val articles = session.articles
    val history = session.history
    val index = session.index
    val total = articles.size
    val current = articles.getOrNull(index)

    // When this group or feed is finished: the next one (in the Feeds page order) with unread
    // articles. After a group it is the next group; after a feed, the next feed.
    val done = current == null
    val nextNew =
        remember(session.groupId, session.feedId, session.visited, done) {
            if (done) findNext(session.groupId, session.feedId, session.visited) else null
        }
    val left =
        remember(session.groupId, session.feedId, session.visited, done) {
            if (done) findLeft(session.groupId, session.feedId, session.visited) else null
        }
    // Lede (12 Dec): each card's reading time, for "about X min" (worked out away from the main thread).
    val cardMinutes by androidx.compose.runtime.produceState<List<Int?>?>(null, articles) {
        value = kotlinx.coroutines.withContext(Dispatchers.Default) {
            // Lede (12 Dec fixes): only real word counts. List rows carry no article text, so a card without
            // one is unknown (null) instead of a made-up minute each.
            articles.map { a -> me.ash.reader.brief.reading.readingMinutes(a.article.rawDescription) }
        }
    }
    remember { TriageModes.init(context); true }
    val mode = TriageModes.current
    val skippedCount = history.count { it.action == TriageAction.Skip }
    // "All caught up" (and an inbox zero in Reading stats) only when nothing is unread anywhere:
    // nothing left in other groups or feeds, and no card skipped here.
    // Also nothing left behind in the groups of this run: cards skipped by swiping and cards not
    // reached when you jumped to another group are still unread.
    val allRead =
        // (A group you came back to may turn out empty, read in the list meanwhile: that's still
        // the end of the run, not "nothing to do".)
        done && (total > 0 || session.canGoBack) && nextNew == null && (left?.unread ?: 0) == 0 &&
            skippedCount == 0 && session.skippedBefore == 0
    // The last card's countdown doesn't stay in the ring on the end screen.
    LaunchedEffect(done) { if (done) autoProgress.floatValue = 0f }
    // The ring: how much of everything unread at the start is cleared now (what's left: the
    // unread in groups not done yet, and the cards skipped along the way), and how many groups
    // (or feeds) are clear. Null when it isn't known (Triage on everything).
    val progress =
        if (done && left != null && session.startUnread > 0) {
            val remaining = left.unread + session.skippedBefore + skippedCount
            TriageProgress(
                fraction = (1f - remaining.toFloat() / session.startUnread).coerceIn(0f, 1f),
                clear =
                    (session.startPlaces - left.places - session.placesWithSkips -
                            (if (skippedCount > 0) 1 else 0))
                        .coerceIn(0, session.startPlaces),
                total = session.startPlaces,
                remaining = remaining,
                isFeeds = left.isFeeds,
            )
        } else null

    val tipHasModel = rememberHasModel() // Lede (owner, 23 Dec): the hold tip, said after the first card instead of on arrival
    fun decide(action: TriageAction) {
        val article = current ?: return
        if (tipHasModel) BriefHints.firstUse(context, BriefHints.TRIAGE_HOLD, "hold a card for a 3-point summary from the AI.")
        if (action != TriageAction.Skip) ReadingStats.triaged(context, 1) // Reading stats
        when (action) {
            TriageAction.Read -> onRead(article)
            TriageAction.Save -> {
                onStar(article, true)
                onRead(article)
            }
            TriageAction.Skip -> {}
            // Opening marks it read. The step is recorded first, so the session is already
            // up to date if the screen is hidden while you read the article.
            TriageAction.Open -> {
                history += TriageStep(article, action)
                session.index++
                onOpen(article)
                return
            }
        }
        history += TriageStep(article, action)
        session.index++
    }

    // Undo: the card comes back from where it went (see TriageStack), so this remembers which card
    // and which way it left.
    var returning by remember { mutableStateOf<TriageStep?>(null) }

    // Takes back the last card. [flyBack]: it comes back from where it went (not when the whole
    // group is coming back, which swipes up as one).
    fun undoCard(flyBack: Boolean) {
        val step = history.removeLastOrNull() ?: return
        if (step.action != TriageAction.Skip) ReadingStats.triaged(context, -1) // Reading stats
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (flyBack) returning = step
        // Lede (audit, 26 Dec, F66): back as it was. A story starred before Triage lost its star here.
        val was = step.article.article
        if (takesStarBack(step.action, was.isStarred)) onStar(step.article, false)
        if (makesUnreadAgain(step.action, was.isUnread)) onUnread(step.article)
        session.index = (session.index - 1).coerceAtLeast(0)
    }

    fun undo() {
        // Lede (12 Dec): a Headlines page comes back whole, with its kept headlines still kept.
        val lastPage = history.lastOrNull()?.page ?: -1
        if (lastPage >= 0) {
            val kept = history.filter { it.page == lastPage && it.action == TriageAction.Save }.map { it.article.article.id }
            while (history.lastOrNull()?.page == lastPage) undoCard(flyBack = false)
            session.pageKept.clear(); session.pageKept.addAll(kept)
            session.pageOpened.clear()
            return
        }
        if (history.isNotEmpty()) {
            undoCard(flyBack = true)
            return
        }
        // On the first card of a group (or feed): back into the one before, then take back its last
        // card as usual. The group you came from swipes up from the bottom, as going to a group does.
        if (!session.canGoBack || loadingNext) return
        loadingNext = true
        scope.launch {
            if (done) doneExit.animateTo(1f, tween(LedeDuration.Quick))
            else stackRise.animateTo(1f, tween(LedeDuration.Quick, easing = FastOutLinearInEasing))
            session.goBack()
            undoCard(flyBack = false)
            doneExit.snapTo(0f)
            stackRise.snapTo(1f)
            stackRise.animateTo(0f, riseSpec)
            loadingNext = false
        }
    }

    // The run's groups (or feeds), for the header's sheet and the end screen's choices. Only for a
    // run started from a group or a feed (Triage on everything has nowhere else to go).
    val isFeeds = session.feedId != null
    val hasPlaces = session.groupId != null || session.feedId != null
    var sheetOpen by remember { mutableStateOf(false) }
    val hereId = session.feedId ?: session.groupId
    val runPlaces =
        remember(session.visited, hereId, done) {
            if (hasPlaces) session.mergePlaces(listPlaces(isFeeds, session.visited)) else emptyList()
        }
    // Where this group (or feed) is in the run, in the Feeds page order: "2 of 5".
    val position = runPlaces.indexOfFirst { it.id == hereId } + 1
    // As a group starts, and a few cards before its end, check it for more unread cards than the
    // stack holds
    // (the first group starts from what the list had loaded; a group loads at most 200 at a time)
    // and add them behind, so a big group is never taken as finished early. Cards already in the
    // stack (read, skipped or still to come) are left out.
    // Brief You: only the place that started from the list's cards loads more at its first card;
    // a place switched to has just loaded a full batch, so it looks for more near its end.
    val wantMore = current != null && ((index == 0 && hereId == session.listPlace) || total - index <= 3)
    LaunchedEffect(hereId, wantMore, total) {
        val here = hereId
        if (!wantMore || !hasPlaces || here == null || here in session.fullyLoaded) return@LaunchedEffect // Brief You: nothing more to load
        val seen = session.articles.mapTo(HashSet()) { it.article.id }
        // Carries on after the rows already gone through; a batch of only cards already in the stack
        // (or already read) moves on to the one after it.
        repeat(5) {
            val load =
                runCatching { loadNext(TriageNext(here, session.title.orEmpty(), 0, isFeed = isFeeds), session.rowsUsed[here] ?: 0) }
                    .getOrNull() ?: return@LaunchedEffect
            // Still in the same group (not moved on while loading).
            if ((session.feedId ?: session.groupId) != here) return@LaunchedEffect
            session.noteRows(here, load.rows, fromStart = false)
            val more = load.cards.filter { it.article.id !in seen }
            if (more.isNotEmpty() || here in session.fullyLoaded) {
                session.appendCards(more)
                return@LaunchedEffect
            }
        }
    }
    // When no group of the run is still untouched: back to one you left cards in (jumped away
    // from, or skipped some), in the Feeds order, with how many are left there.
    val backTo =
        if (done && nextNew == null && hasPlaces)
            runPlaces
                .firstOrNull { it.id != hereId && (session.leftIn[it.id] ?: 0) > 0 }
                ?.let { it.copy(unread = session.leftIn.getValue(it.id)) }
        else null
    val next = nextNew ?: backTo
    // Cards loaded ahead: a place pressed in the sheet starts loading as the finger goes down, so
    // they are usually there by the time the sheet has closed. Used only while fresh.
    val ahead = remember { mutableMapOf<String, Pair<Long, Deferred<TriageLoad>>>() }
    fun loadAhead(target: TriageNext) {
        val now = SystemClock.uptimeMillis()
        ahead[target.id]?.let { (at, _) -> if (now - at < AHEAD_FRESH_MS) return }
        ahead[target.id] = now to scope.async { runCatching { loadNext(target, 0) }.getOrDefault(TriageLoad.EMPTY) }
    }
    fun takeAhead(target: TriageNext): Deferred<TriageLoad>? =
        ahead.remove(target.id)?.takeIf { SystemClock.uptimeMillis() - it.first < AHEAD_FRESH_MS }?.second
    // Carries on with [target]: the end screen floats away (or the cards drop out of the way when
    // jumping from the middle of a group), then the new stack swipes up from the bottom.
    fun goTo(target: TriageNext) {
        if (loadingNext) return
        loadingNext = true
        PerfLog.action("Triage: go to another place") // Nightly stutter log
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        scope.launch {
            // Load the cards while the current screen moves out of the way (already started when the
            // place was pressed in the sheet).
            val loading = takeAhead(target) ?: async { runCatching { loadNext(target, 0) }.getOrDefault(TriageLoad.EMPTY) }
            if (done) doneExit.animateTo(1f, tween(LedeDuration.Quick))
            else stackRise.animateTo(1f, tween(LedeDuration.Quick, easing = FastOutLinearInEasing))
            val load = loading.await()
            val cards = load.cards
            session.noteRows(target.id, load.rows, fromStart = true)
            stackRise.snapTo(1f)
            if (hasPlaces && target.isFeed != isFeeds) {
                // Brief You: a feed picked in a group's run (or a group picked in a feed's run): the run turns into the other kind.
                val all = listPlaces(target.isFeed, setOf(target.id))
                session.startFeedRun(target, cards, all.sumOf { it.unread }, all.count { it.unread > 0 })
            } else {
                session.startNext(target, cards)
            }
            doneExit.snapTo(0f)
            stackRise.animateTo(0f, riseSpec)
            loadingNext = false
        }
    }

    // The cards left in this group (or feed) are marked as read, then on to the next one. Each is a
    // step in the history, so Undo takes them back one by one.
    fun markRestRead() {
        val rest = articles.drop(index)
        if (rest.isEmpty()) return
        ReadingStats.triaged(context, rest.size)
        rest.forEach {
            onRead(it)
            history += TriageStep(it, TriageAction.Read)
        }
        session.index = total
        findNext(session.groupId, session.feedId, session.visited)?.let { goTo(it) }
    }

    // Lede (12 Dec): Headlines mode: "Done, mark the rest read": kept ones are saved, opened ones count
    // as opened, the rest are marked read; one step each, all on one page, so Undo takes the page back.
    fun finishPage() {
        val page = articles.drop(index).take(HEADLINES_PER_PAGE)
        if (page.isEmpty()) return
        val p = session.headlinesPage++
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        ReadingStats.triaged(context, page.size)
        page.forEach { a ->
            val id = a.article.id
            val action = when {
                id in session.pageKept -> TriageAction.Save
                id in session.pageOpened -> TriageAction.Open
                else -> TriageAction.Read
            }
            if (action == TriageAction.Save) onStar(a, true)
            onRead(a)
            history += TriageStep(a, action, p)
        }
        session.pageKept.clear()
        session.pageOpened.clear()
        session.index = index + page.size
    }

    // A confirming tap when the last card is dealt with.
    LaunchedEffect(current == null) {
        if (current == null && history.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            if (allRead) ReadingStats.inboxZero(context) // Reading stats
        }
    }

    Column(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp)) {
        // Top bar: close, title and counter, the buttons. 12dp wider on each side than the cards,
        // so the buttons sit exactly where the other screens' top-bar buttons do (12dp from the
        // screen edges, like a top app bar's 4dp inset plus the buttons' own 8dp).
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val extra = 24.dp.roundToPx()
                        val placeable =
                            measurable.measure(
                                constraints.copy(
                                    minWidth = constraints.minWidth + extra,
                                    maxWidth = constraints.maxWidth + extra,
                                )
                            )
                        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
                    }
                    .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The same tonal circle as the article list's back button.
            TonalCircleButton(
                icon = Icons.Outlined.Close,
                description = stringResource(R.string.close),
                onClick = onClose,
            )
            // "Triage", and under it the group (or feed) you're in as a small tonal button, then the
            // cards left. Tap the button to see the run's groups and jump or skip. The count comes
            // after it, so the button only changes when the group does.
            val canJump = hasPlaces && position > 0
            val title = session.title?.takeIf { it.isNotBlank() }
            // Lede (owner, 12 Dec): one line "FOLDER · n OF m" (tap it for the run's groups), then
            // "<count> left · about X min".
            Column(modifier = Modifier.weight(1f).padding(start = 8.dp, end = 12.dp)) {
                // Lede (12 Dec fixes): the run's real place (its folder or feed, or the whole list), then the card's place in it.
                val placeLine = listOfNotNull(
                    (title ?: session.scopeLabel ?: stringResource(R.string.triage)).uppercase(),
                    if (current != null && total > 0) "${(index + 1).coerceAtMost(total)} OF $total" else null,
                ).joinToString(" · ")
                val accent = if (BriefStyle.paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).then(
                        if (canJump && title != null && !loadingNext) Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            sheetOpen = true
                        } else Modifier
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = placeLine,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (canJump && title != null) Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                }
                val leftCount = (total - index).coerceAtLeast(0)
                val minutesLeft = cardMinutes?.let { m -> estimateMinutes(m.drop(index)) }
                Text(
                    text = if (current == null) stringResource(R.string.triage)
                        else listOfNotNull(
                            pluralStringResource(R.plurals.triage_left, leftCount, leftCount),
                            minutesLeft?.let { "about $it min" },
                        ).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // The same quiet joined pill as the other screens: Auto-advance, Share, Undo. While
            // auto-advance runs it leaves the pill as its own circle with the countdown ring, and
            // goes back in when it's turned off. Long press it (either way) to choose the delay.
            val toggleAuto = {
                session.autoRunning = !session.autoRunning
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
            var delayMenuOpen by remember { mutableStateOf(false) }
            var modeMenuOpen by remember { mutableStateOf(false) }
            Box {
                TriageTopButtons(
                    running = session.autoRunning,
                    // The same pause for a finger on the card, a card showing its summary, and
                    // the groups sheet open.
                    // Also on an end screen offering "Back to", which never starts by itself.
                    paused = (autoHeld && current != null) || sheetOpen || (done && backTo != null),
                    // On a card: the countdown to the next card. On the end screen: the countdown
                    // to the next group (none on "All caught up").
                    progress = { autoProgress.floatValue },
                    onToggle = toggleAuto,
                    onLongPress = { delayMenuOpen = true },
                    // Share is on the card itself, so the top keeps just Play and Undo.
                    // Lede (12 Dec): Undo moved into the dock under the cards; here, the look (Cards, Deck, Headlines).
                    others =
                        listOf(
                            TopBarAction(
                                when (mode) {
                                    TriageMode.Headlines -> Icons.AutoMirrored.Outlined.ViewList
                                    TriageMode.Deck -> Icons.Outlined.Layers
                                    TriageMode.Cards -> Icons.Outlined.Style
                                },
                                "Triage look",
                                selected = modeMenuOpen,
                            ) { modeMenuOpen = true },
                        ),
                )
                DropdownMenu(expanded = modeMenuOpen, onDismissRequest = { modeMenuOpen = false }) {
                    TriageMode.entries.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.label, fontWeight = if (m == mode) FontWeight.SemiBold else FontWeight.Normal) },
                            trailingIcon = { if (m == mode) Icon(Icons.Outlined.Check, contentDescription = null) },
                            onClick = { modeMenuOpen = false; TriageModes.set(context, m) },
                        )
                    }
                }
                AutoDelayMenu(
                    expanded = delayMenuOpen,
                    action = autoAction,
                    seconds = autoSeconds,
                    onSeconds = {
                        autoSeconds = it
                        prefs.edit { putInt("auto_seconds", it) }
                    },
                    onDismiss = { delayMenuOpen = false },
                )
            }
        }

        // This group's cards; slides to the next step instead of jumping.
        val targetProgress = if (total == 0) 1f else index.toFloat() / total
        // A new group starts from where it is (empty), it doesn't slide down from the last one.
        val progressAnim = remember(hereId) { Animatable(targetProgress) }
        LaunchedEffect(progressAnim, targetProgress) {
            progressAnim.animateTo(targetProgress, tween(durationMillis = LedeDuration.Emphasized))
        }
        // While swiping: this group's wavy bar. Once it's done: the whole run, one piece per
        // group, and the bar turns into one into the other (see TriageBar).
        if (!done) TriageSegments( // Lede (owner, 12 Dec): a thin bar, one piece per place in the run
            groupProgress = { progressAnim.value },
            runPlaces = runPlaces,
            visited = session.visited,
            hereId = hereId,
        ) else TriageBar(
            groupProgress = { progressAnim.value },
            showRun = done && runPlaces.size > 1,
            runPlaces = runPlaces,
            sizes = session.placeSizes,
            visited = session.visited,
            notReached = session.notReachedIn,
            doneBefore = session.doneBeforeIn,
            hereId = hereId,
        )

        if (current == null) {
            TriageDone(
                modifier =
                    Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                        alpha = 1f - doneExit.value
                        translationY = -doneExit.value * 56.dp.toPx()
                    },
                // All caught up: the whole run, every group (or feed) of it; otherwise this one.
                read =
                    history.count { it.action == TriageAction.Read || it.action == TriageAction.Open } +
                        (if (allRead) session.readBefore else 0),
                saved =
                    history.count { it.action == TriageAction.Save } +
                        (if (allRead) session.savedBefore else 0),
                // Only cards skipped with a swipe: those left behind by jumping to another group
                // aren't skipped, just not reached.
                skipped = skippedCount + (if (allRead) session.swipedSkipsBefore else 0),
                // Only a run that started empty; a group you came back to that turned out empty
                // shows the run's end screen instead.
                nothingToDo = total == 0 && !session.canGoBack,
                returning = backTo != null,
                allRead = allRead,
                progress = progress,
                // With auto-advance running, the next group starts by itself after the delay; the
                // countdown shows in the play button's ring at the top, as on the cards.
                // Paused while the groups sheet is open.
                // "Back to" a group you left cards in never starts by itself: auto-advance would
                // skip the same cards again and go round in circles.
                autoSeconds = if (session.autoRunning && backTo == null) autoSeconds else 0,
                paused = sheetOpen,
                onCountdown = { autoProgress.floatValue = it },
                title = session.title,
                left = left,
                next = next,
                loadingNext = loadingNext,
                onNext = { next?.let { goTo(it) } },
                onClose = onClose,
                // Lede (12 Dec): "N cards in M minutes", and the next place's time estimate.
                minutesSpent = ((System.currentTimeMillis() - session.startedAt) / 60_000L).toInt().coerceAtLeast(1),
                nextMinutes = next?.let { n -> cardMinutes?.filterNotNull()?.takeIf { it.isNotEmpty() && it.size * 2 >= (cardMinutes?.size ?: 0) }?.let { m -> (m.average() * n.unread).roundToInt().coerceAtLeast(1) } },
            )
        } else if (mode == TriageMode.Headlines) {
            TriageHeadlines(
                modifier = Modifier.weight(1f).fillMaxWidth().graphicsLayer { translationY = stackRise.value * size.height },
                page = articles.drop(index).take(HEADLINES_PER_PAGE),
                kept = session.pageKept,
                opened = session.pageOpened,
                onToggleKeep = { id -> if (id in session.pageKept) session.pageKept.remove(id) else session.pageKept.add(id) },
                onOpen = { a ->
                    if (a.article.id !in session.pageOpened) session.pageOpened.add(a.article.id)
                    onOpen(a)
                },
                onDone = { finishPage() },
                undoEnabled = history.isNotEmpty() || session.canGoBack,
                onUndo = { undo() },
            )
        } else {
            TriageStack(
                onUndo = { undo() }, // Lede (12 Dec): Undo in the dock
                undoEnabled = history.isNotEmpty() || session.canGoBack,
                modifier =
                    Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                        translationY = stackRise.value * size.height
                    },
                current = current,
                next = articles.getOrNull(index + 1),
                autoSeconds = if (session.autoRunning && !loadingNext) autoSeconds else 0,
                autoAction = autoAction,
                paused = sheetOpen,
                onAutoProgress = { autoProgress.floatValue = it },
                onDecide = { decide(it) },
                onHeldChange = { autoHeld = it },
                returnFrom = returning?.takeIf { it.article.article.id == current.article.id }?.action,
                onReturned = { returning = null },
            )
        }
    }

    // Brief You: the groups with unread articles, listed in a run of feeds so you can go back to a group.
    val sheetGroups = remember(sheetOpen, isFeeds) { if (sheetOpen && isFeeds) listPlaces(false, session.visited) else emptyList() }
    if (sheetOpen) {
        TriagePlacesSheet(
            // The run's groups, finished ones included (ticked "Done").
            // Brief You: in a run of feeds the sheet lists the groups too, with this feed open in its group.
            places = if (isFeeds) sheetGroups else runPlaces,
            currentId = if (isFeeds) null else session.feedId ?: session.groupId,
            currentFeedId = if (isFeeds) session.feedId else null,
            currentLeft = (total - index).coerceAtLeast(0),
            visited = session.visited,
            inFeedRun = isFeeds, // Brief You
            leftIn = if (isFeeds) emptyMap() else session.leftIn,
            isFeeds = false,
            title = session.title,
            skipTarget = remember(session.visited) { findNext(session.groupId, session.feedId, session.visited) },
            onPick = {
                sheetOpen = false
                goTo(it)
            },
            onPressStart = { loadAhead(it) },
            onMarkRead = if (total - index > 0) ({ sheetOpen = false; markRestRead() }) else null, // Brief You
            feedsOf = feedsOf, // Brief You
            onPickFeed = { // Brief You: one feed of a group, from the sheet
                sheetOpen = false
                goTo(it)
            },
            onDismiss = { sheetOpen = false },
        )
    }
}

/** Taking a card back: the star goes only when this card gave it. */
internal fun takesStarBack(action: TriageAction, wasStarred: Boolean): Boolean = action == TriageAction.Save && !wasStarred

/** Taking a card back: unread again only when it was unread before the card. */
internal fun makesUnreadAgain(action: TriageAction, wasUnread: Boolean): Boolean =
    wasUnread && (action == TriageAction.Read || action == TriageAction.Open || action == TriageAction.Save)
