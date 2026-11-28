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

/**
 * Lede: Discover and the Front page as pages laid over Feeds, like Google Discover: they follow the
 * finger while you drag (left past All for Discover, up past the end of the list for the Front
 * page), and on letting go either settle open or slide back. Feeds stays underneath, shrinking a
 * little and dimming as the page comes over it. Back (or a tap on the page's own back arrow) slides
 * the page out the way it came. The page is drawn only while Feeds is the top screen, so an article
 * opened from it covers it and Back returns to it.
 */
object LedeOverlay {
    enum class Page { Discover, Front }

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
    content: @Composable () -> Unit,
) {
    val o = LedeOverlay
    val anim = remember { Animatable(0f) }
    LaunchedEffect(o.settleId) {
        if (o.settleId == 0) return@LaunchedEffect
        anim.snapTo(o.progress)
        anim.animateTo(o.target, spring(dampingRatio = 1f, stiffness = 420f)) { o.progress = value }
        o.closed()
    }
    val page = o.page
    val shown = page != null && isFeedsOnTop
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
                        if (page == LedeOverlay.Page.Discover) translationX = w * (1f - p) else translationY = h * (1f - p)
                        shadowElevation = 24.dp.toPx() * p
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(((1f - p) * 28f).dp)
                        clip = true
                    }
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (page == LedeOverlay.Page.Discover) discover(close) else front(close)
            }
        }
    }
}
