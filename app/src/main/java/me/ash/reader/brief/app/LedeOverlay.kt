package me.ash.reader.brief.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.draggable
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * Lede: Discover and the Front page as pages laid over Feeds, like Google Discover: they follow the
 * finger while you drag (left past All for Discover, up past the end of the list for the Front
 * page, right past the first tab for Settings), and on letting go either settle open or slide back. Feeds stays underneath, shrinking a
 * little and dimming as the page comes over it. Back (or a tap on the page's own back arrow) slides
 * the page out the way it came. The page is drawn only while Feeds is the top screen, so an article
 * opened from it covers it and Back returns to it.
 */
object LedeOverlay {
    enum class Page { Discover, Front, Settings } // Lede (owner, 8 Dec): Settings comes in from the left, past the first tab

    /** The page being shown or dragged in, or null. */
    var page by mutableStateOf<Page?>(null)
        private set

    /** 0 closed … 1 fully over Feeds. */
    var progress by mutableFloatStateOf(0f)
        internal set

    /** While a finger drags the page. */
    var dragging by mutableStateOf(false)
        private set

    internal var target by mutableFloatStateOf(0f)
        private set
    internal var settleId by mutableIntStateOf(0)
        private set

    val isOpen: Boolean get() = page != null && target == 1f && !dragging

    /**
     * Lede: an article opened from Discover or the Front page. Back (and the article's close
     * button) then returns straight to that page instead of to a feed's list.
     */
    var articleFromPage by mutableStateOf(false)

    /** Lede: the start page (Gestures → Start page) has been shown in this run of the app. */
    var startShown = false

    /** The finger moves: [fraction] of the screen dragged so far. */
    fun drag(p: Page, fraction: Float) {
        if (page != null && page != p && progress > 0f) return
        page = p
        dragging = true
        progress = fraction.coerceIn(0f, 1f)
    }

    /** The finger lifts: open if it came far enough, otherwise slide back. */
    fun release() {
        if (!dragging) return
        dragging = false
        settle(if (progress > 0.28f) 1f else 0f)
    }

    /** Opens [p] from a button (Show me, the top bar). */
    fun open(p: Page) {
        page = p
        dragging = false
        settle(1f)
    }

    /**
     * Lede: the page being pushed back the way it came (Discover to the right, the Front page down
     * from its top) while open; [delta] is the share of the screen moved, positive towards closed.
     */
    fun dragClosing(delta: Float) {
        if (page == null) return
        dragging = true
        progress = (progress - delta).coerceIn(0f, 1f)
    }

    /** The finger lifts after [dragClosing]: closes if pushed far enough or flicked, else settles open. */
    fun releaseClosing(flungClosed: Boolean, flungOpen: Boolean = false) {
        if (!dragging) return
        dragging = false
        settle(if (flungOpen) 1f else if (flungClosed || progress < 0.72f) 0f else 1f)
    }

    /** The back gesture in progress: the page follows it. */
    fun backProgress(p: Float) {
        progress = p.coerceIn(0f, 1f)
    }

    fun close() {
        dragging = false
        settle(0f)
    }

    private fun settle(to: Float) {
        target = to
        settleId++
    }

    internal fun closed() {
        if (target == 0f && !dragging) page = null
    }

    /**
     * Lede (audit, 24 Dec, LIFE-01): [p] is put back fully open, without sliding in, after Android closed the app
     * in the background. See [LedeOverlayHost].
     */
    internal fun restore(p: Page) {
        if (page != null) return
        page = p
        dragging = false
        target = 1f
        progress = 1f
    }
}

/**
 * Draws [content] (the app's screens) and, over it while Feeds is on top, the page of [LedeOverlay].
 * [isFeedsOnTop] says whether Feeds is the screen showing; [discover] and [front] draw the pages.
 */
@Composable
fun LedeOverlayHost(
    isFeedsOnTop: Boolean,
    discover: @Composable (onClose: () -> Unit) -> Unit,
    front: @Composable (onClose: () -> Unit) -> Unit,
    settings: @Composable (onClose: () -> Unit) -> Unit,
    content: @Composable () -> Unit,
) {
    val o = LedeOverlay
    // Lede (audit, 24 Dec, LIFE-01): which page is open lived only in memory. When Android closed the app in the
    // background, a settings page came back on reopening (the history is saved) but the Settings page under it did
    // not, so Back went straight to Feeds. The open page is saved with the screen now and put back first.
    var savedPage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        savedPage?.let { name -> LedeOverlay.Page.entries.firstOrNull { it.name == name }?.let { o.restore(it) } }
        androidx.compose.runtime.snapshotFlow { if (o.target == 1f) o.page?.name else null }.collect { savedPage = it }
    }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(o.settleId) {
        if (o.settleId == 0) return@LaunchedEffect
        anim.snapTo(o.progress)
        anim.animateTo(o.target, spring(dampingRatio = 1f, stiffness = 420f)) { o.progress = value }
        o.closed()
    }
    val page = o.page
    val shown = page != null && isFeedsOnTop
    // Lede (owner, 23 Dec): Discover keeps what it remembers (its place in the list, the section chosen) while an
    // article opened from it covers it. The page leaves the screen then, and without this it came back at the top.
    // Closing the page drops what was kept, so the next opening starts at the top.
    val keptPages = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    LaunchedEffect(page) { if (page != LedeOverlay.Page.Discover) keptPages.removeState(LedeOverlay.Page.Discover.name) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val p = if (shown) o.progress else 0f
                val s = 1f - 0.05f * p
                scaleX = s; scaleY = s
            }
        ) { content() }
        if (shown) {
            // Composed after the screens, so this Back is asked first (before Feeds' own). Android's
            // back gesture moves the page with the finger, then slides it out (or back in if cancelled).
            androidx.activity.compose.PredictiveBackHandler(enabled = o.target == 1f || o.progress > 0f) { events ->
                try {
                    events.collect { e -> o.backProgress(1f - e.progress * 0.85f) }
                    o.close()
                } catch (c: kotlin.coroutines.cancellation.CancellationException) {
                    o.open(page)
                    throw c
                }
            }
            // Feeds dims behind the page.
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.45f * o.progress }.background(Color.Black))
            val close = { o.close() }
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        val p = o.progress
                        when (page) {
                            LedeOverlay.Page.Discover -> translationX = w * (1f - p)
                            LedeOverlay.Page.Settings -> translationX = -w * (1f - p) // from the left
                            else -> translationY = h * (1f - p)
                        }
                        shadowElevation = 24.dp.toPx() * p
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(((1f - p) * 28f).dp)
                        clip = true
                    }
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                // Lede: closed by the opposite of the gesture that opened it: Discover by dragging it to
                // the right, the Front page by pulling down from its top.
                val closeDrag = if (page == LedeOverlay.Page.Discover) {
                    Modifier.draggable(
                        state = androidx.compose.foundation.gestures.rememberDraggableState { dx -> o.dragClosing(dx / w) },
                        orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        onDragStopped = { v -> o.releaseClosing(flungClosed = v > 1500f, flungOpen = v < -1500f) },
                    )
                } else if (page == LedeOverlay.Page.Settings) {
                    // Settings came from the left, so it is pushed back to the left.
                    Modifier.draggable(
                        state = androidx.compose.foundation.gestures.rememberDraggableState { dx -> o.dragClosing(-dx / w) },
                        orientation = androidx.compose.foundation.gestures.Orientation.Horizontal,
                        onDragStopped = { v -> o.releaseClosing(flungClosed = v < -1500f, flungOpen = v > 1500f) },
                    )
                } else {
                    Modifier.nestedScroll(remember(h) { frontCloseConnection(h) })
                }
                Box(Modifier.fillMaxSize().then(closeDrag)) {
                    when (page) {
                        LedeOverlay.Page.Discover -> keptPages.SaveableStateProvider(LedeOverlay.Page.Discover.name) { discover(close) }
                        LedeOverlay.Page.Settings -> settings(close)
                        else -> front(close)
                    }
                }
            }
        }
    }
}


/**
 * Lede: pulling down at the top of the Front page pushes the page down and away; moving back up
 * brings it back before the list scrolls again. Letting go closes it past a quarter or a flick.
 */
private fun frontCloseConnection(h: Float) = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
        val o = LedeOverlay
        if (o.dragging && o.progress < 1f && available.y < 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
            val room = (1f - o.progress) * h
            val take = minOf(-available.y, room)
            o.dragClosing(-take / h)
            return androidx.compose.ui.geometry.Offset(0f, -take)
        }
        return androidx.compose.ui.geometry.Offset.Zero
    }

    override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
        if (available.y > 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
            LedeOverlay.dragClosing(available.y / h)
            return androidx.compose.ui.geometry.Offset(0f, available.y)
        }
        return androidx.compose.ui.geometry.Offset.Zero
    }

    override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
        if (LedeOverlay.dragging) {
            LedeOverlay.releaseClosing(flungClosed = available.y > 1500f, flungOpen = available.y < -1500f)
            return available
        }
        return androidx.compose.ui.unit.Velocity.Zero
    }
}
