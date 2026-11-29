package me.ash.reader.brief.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.launch
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Lede: the sliding tab pill, after SimpMusic's liquid-glass tab bar (LiquidGlassTabBar.android.kt,
 * GPL-3.0, itself a port of Kyant's LiquidBottomTabs). The selected tab's pill slides to the tab picked,
 * stretching in the direction it moves and squashing a little, then settles on a spring; it can also be
 * dragged with a finger and lands on the nearest tab. On glass it is a small lens that bends the page
 * behind it (more while it moves); without glass it is the ordinary coloured pill, still sliding.
 *
 * Use: put [tabPillOrigin] (and [tabPillDrag]) on the box that holds the tabs, [tabPillSlot] on each
 * tab's highlight, and draw [SlidingTabPill] first inside that box, under the tabs.
 */

@Stable
class TabPillState {
    /** Each tab's highlight, in root coordinates. */
    val bounds = mutableStateMapOf<Int, Rect>()
    var origin by mutableStateOf(Offset.Zero)
    /** Lede: the height of the box holding the tabs, so the pill never reaches past the bar. */
    var boxHeight by mutableStateOf(0f)
    /** While a finger drags the pill: the pill's centre, in the holding box's coordinates. */
    var dragCenter by mutableStateOf<Float?>(null)
    /** Lede: the tab the pill is over right now (so a tab can light up as the pill reaches it). */
    var over by mutableStateOf(-1)
    /** Lede (SolCube-style): a finger is down on the bar. */
    var pressed by mutableStateOf(false)
    /** Lede (SolCube-style): the pill's centre while it travels (null at rest), for the nearby tabs to grow. */
    var travelCenter by mutableStateOf<Float?>(null)

    /** Lede: 0..1, how close the travelling pill is to tab [i] (1 = right on it). 0 while the pill rests. */
    fun nearness(i: Int): Float {
        val c = travelCenter ?: return 0f
        val r = local(i) ?: return 0f
        val reach = maxOf(r.width, 1f) * 1.1f
        return (1f - abs(r.center.x - c) / reach).coerceIn(0f, 1f)
    }

    fun local(i: Int): Rect? = bounds[i]?.translate(-origin)

    fun nearest(x: Float): Int? = bounds.keys.minByOrNull { i -> local(i)?.let { abs(it.center.x - x) } ?: Float.MAX_VALUE }
}

@Composable
fun rememberTabPillState() = remember { TabPillState() }

fun Modifier.tabPillOrigin(state: TabPillState): Modifier = onGloballyPositioned {
    state.origin = it.positionInRoot()
    state.boxHeight = it.size.height.toFloat()
}

fun Modifier.tabPillSlot(state: TabPillState, index: Int, insetX: Float = 0f, insetY: Float = 0f): Modifier =
    onGloballyPositioned {
        val r = Rect(it.positionInRoot(), it.size.toSize())
        state.bounds[index] = Rect(r.left + insetX, r.top + insetY, r.right - insetX, r.bottom - insetY)
    }

/**
 * Lede (SolCube-style): the tab under the travelling pill grows a little and eases back as it passes,
 * read in the draw phase so the bar does not recompose every frame.
 */
fun Modifier.tabPillNear(state: TabPillState, index: Int): Modifier = graphicsLayer {
    val n = if (me.ash.reader.brief.ui.style.BriefStyle.barMotion == me.ash.reader.brief.ui.style.BarMotion.SolCube) state.nearness(index) else 0f
    val k = 1f + 0.14f * n * n * (3f - 2f * n) // smoothstep, so the growth starts and ends softly
    scaleX = k; scaleY = k
}

/** Drag the pill sideways; on release it lands on the nearest tab, which is then picked. */
fun Modifier.tabPillDrag(state: TabPillState, onPick: (Int) -> Unit): Modifier = pointerInput(state) {
    // Lede: SolCube-style lift while a finger is down (watched on the Initial pass, nothing consumed).
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val wasPressed = state.pressed
            state.pressed = e.changes.any { it.pressed }
            // Lede: the pill sets off the moment a finger touches a tab, not when it lifts (a tap's
            // click only fires on release, which left the pill a beat behind the finger).
            if (!wasPressed && state.pressed) {
                e.changes.firstOrNull { it.pressed }?.position?.x?.let { x -> state.nearest(x)?.let(onPick) }
            }
        }
    }
}.pointerInput(state) {
    detectHorizontalDragGestures(
        onDragStart = { o -> state.dragCenter = o.x },
        onHorizontalDrag = { change, dx ->
            change.consume()
            val first = state.local(state.bounds.keys.minOrNull() ?: return@detectHorizontalDragGestures)?.center?.x ?: 0f
            val last = state.local(state.bounds.keys.maxOrNull() ?: return@detectHorizontalDragGestures)?.center?.x ?: 0f
            state.dragCenter = ((state.dragCenter ?: 0f) + dx).coerceIn(minOf(first, last), maxOf(first, last))
        },
        onDragEnd = {
            val c = state.dragCenter
            state.dragCenter = null
            c?.let { state.nearest(it) }?.let(onPick)
        },
        onDragCancel = { state.dragCenter = null },
    )
}

@Composable
fun SlidingTabPill(
    state: TabPillState,
    selected: Int,
    backdrop: LayerBackdrop?,
    shape: Shape,
    color: Color,
) {
    val target = state.local(selected) ?: return
    val drag = state.dragCenter
    val targetLeft = if (drag != null) drag - target.width / 2f else target.left
    // Lede: both edges move on ONE spring with no bounce, so the pill arrives at its full size in one glide
    // (two springs let the width land before the position and left a blob between tabs). Once it has arrived,
    // it follows its tab exactly: a compact tab keeps resizing while its label opens.
    val x = remember { Animatable(Float.NaN) }
    val w = remember { Animatable(Float.NaN) }
    var arrivedAt by remember { mutableStateOf(-1) }
    // Lede: the old tab highlight's wiggle, on the pill: a small turn and swell when it lands, settling like a spring.
    val wiggle = remember { Animatable(0f) }
    val wiggleScope = androidx.compose.runtime.rememberCoroutineScope() // so a tab still resizing cannot cut it off
    // Lede: the bar-motion setting. Current glides in ~0.2 s with no bounce; SolCube-style settles slower with a
    // slight give at the end, and its wiggle is left out, so the pill reads as following the finger and then
    // easing into its tab (an approximation of SolCube's motion, not its code).
    val solCube = me.ash.reader.brief.ui.style.BriefStyle.barMotion == me.ash.reader.brief.ui.style.BarMotion.SolCube
    // Lede: Spring is quicker than it was (stiffness 260 took about half a second to arrive, so it read as lag).
    val glide = if (solCube) spring<Float>(dampingRatio = 0.9f, stiffness = 1200f) else spring<Float>(dampingRatio = 1f, stiffness = 1400f) // Lede
    LaunchedEffect(targetLeft, target.width, drag != null) {
        if (solCube && drag != null && !x.value.isNaN()) {
            // Lede: SolCube-style: the pill trails the finger on a quick, critically damped spring
            // (exponential smoothing) instead of being glued to it.
            kotlinx.coroutines.coroutineScope {
                launch { x.animateTo(targetLeft, spring(dampingRatio = 1f, stiffness = 1600f)) }
                launch { w.animateTo(target.width, spring(dampingRatio = 1f, stiffness = 1600f)) }
            }
        } else if (x.value.isNaN() || drag != null || arrivedAt == selected) {
            x.snapTo(targetLeft); w.snapTo(target.width)
            if (drag == null) arrivedAt = selected
        } else {
            // Lede: the target moves while the picked tab's label opens; animateTo keeps the current
            // velocity when it is restarted, so the pill bends its path instead of stopping and starting.
            kotlinx.coroutines.coroutineScope {
                launch { x.animateTo(targetLeft, glide, initialVelocity = x.velocity) }
                launch { w.animateTo(target.width, glide, initialVelocity = w.velocity) }
            }
            arrivedAt = selected
            // Lede: no landing wiggle any more (it tilted the pill and read as a stutter).
        }
    }
    if (x.value.isNaN() || w.value.isNaN()) return
    val overNow = state.nearest(x.value + w.value / 2f) ?: selected
    androidx.compose.runtime.SideEffect { state.over = overNow }
    // Lede (SolCube-style): lift while held or dragged, and tell the tabs where the pill is while it travels.
    val lifted = solCube && (state.pressed || drag != null)
    val lift by androidx.compose.animation.core.animateFloatAsState(
        if (lifted) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 520f), label = "pillLift")
    val travelling = solCube && (drag != null || abs(x.velocity) > 40f || abs(x.value - targetLeft) > 1f)
    val centerNow = x.value + w.value / 2f
    androidx.compose.runtime.SideEffect { state.travelCenter = if (travelling) centerNow else null }
    val speed = abs(x.velocity)
    val moving = (speed / 1500f).coerceIn(0f, 1f) // 0 at rest, 1 when flying across
    val dragging = drag != null
    val widthPx = w.value.roundToInt().coerceAtLeast(1)
    // Lede: kept inside the bar with a small margin, so neither its swell nor the bar's rounded
    // edge cuts it off (it reached past the bar's top and bottom).
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
    val topTarget = if (state.boxHeight > 0f) target.top.coerceAtLeast(margin) else target.top
    val bottomTarget = if (state.boxHeight > 0f) target.bottom.coerceAtMost(state.boxHeight - margin) else target.bottom
    // Lede: with labels, a tab grows taller as its name opens; the pill used to jump to the icon-only
    // height and then stretch, which looked broken. Its top and bottom now glide like its sides.
    val topA = remember { Animatable(Float.NaN) }
    val bottomA = remember { Animatable(Float.NaN) }
    LaunchedEffect(topTarget, bottomTarget) {
        if (topA.value.isNaN()) { topA.snapTo(topTarget); bottomA.snapTo(bottomTarget); return@LaunchedEffect }
        kotlinx.coroutines.coroutineScope {
            launch { topA.animateTo(topTarget, spring(dampingRatio = 1f, stiffness = 900f)) }
            launch { bottomA.animateTo(bottomTarget, spring(dampingRatio = 1f, stiffness = 900f)) }
        }
    }
    val top = if (topA.value.isNaN()) topTarget else minOf(topA.value, topTarget)
    val bottom = if (bottomA.value.isNaN()) bottomTarget else maxOf(bottomA.value, bottomTarget)
    val heightPx = (bottom - top).roundToInt().coerceAtLeast(1)
    Box(
        Modifier
            .offset { IntOffset(x.value.roundToInt(), top.roundToInt()) }
            .layout { m, _ ->
                val p = m.measure(Constraints.fixed(widthPx, heightPx))
                layout(widthPx, heightPx) { p.place(0, 0) }
            }
            .graphicsLayer {
                // Stretch along the way it moves, squash a little across (SimpMusic's damped drag); a held pill swells.
                val swell = if (dragging && !solCube) 1.08f else 1f
                // Lede: kept small (it was up to 35%) so the pill glides instead of wobbling. SolCube-style: the
                // bar itself expands (BriefFilterBar), and the pill only widens a little inside it, so it is never cut off.
                scaleX = swell * (1f + 0.06f * lift) * (1f + (speed / 6000f).coerceIn(0f, 0.10f)) * (1f + 0.08f * wiggle.value)
                scaleY = (1f - (speed / 12000f).coerceIn(0f, 0.05f)) * (1f + 0.03f * wiggle.value) // Lede: no vertical swell, it has no room
                // A wide pill (one wrapping icon and name) turns less, so its ends do not swing far.
                rotationZ = wiggle.value * (if (size.width > 90.dp.toPx()) 2.5f else 5f)
            }
            .then(
                if (backdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        highlight = { Highlight(width = 1.dp, alpha = 0.55f + 0.45f * moving) },
                        effects = {
                            vibrancy()
                            // Lede: at rest the pill is frosted like the bar's own glass (so the text under
                            // it reads as blur, not as a clear window); it turns into a clear lens only
                            // while it slides or is dragged, then frosts again.
                            val live = if (dragging) 1f else moving
                            val restBlur = maxOf(BriefGlass.blurDp(), 8f)
                            blur((restBlur * (1f - 0.75f * live)).coerceAtLeast(2f).dp.toPx())
                            val p = 0.2f + 0.8f * live
                            lens(8.dp.toPx() * p, 14.dp.toPx() * p, chromaticAberration = true)
                        },
                        onDrawSurface = { drawRect(color) },
                    )
                } else {
                    Modifier.clip(shape).background(color)
                }
            )
    )
}
