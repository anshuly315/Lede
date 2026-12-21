package me.ash.reader.brief.ui.glass

import me.ash.reader.brief.ui.glassEdge
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    /** Lede (owner, 9 Dec): where the pill is drawn (holding box's coordinates), its corner and lift, so the bar can draw its glow outside its own clip. */
    var pillRect by mutableStateOf<Rect?>(null)
    var pillRadius by mutableStateOf(0f)
    var pillLift by mutableStateOf(0f)

    /** Lede: 0..1, how close the travelling pill is to tab [i] (1 = right on it). 0 while the pill rests. */
    fun nearness(i: Int): Float {
        val c = travelCenter ?: return 0f
        val r = local(i) ?: return 0f
        val reach = maxOf(r.width, 1f) * 1.1f
        return (1f - abs(r.center.x - c) / reach).coerceIn(0f, 1f)
    }

    fun local(i: Int): Rect? = bounds[i]?.translate(-origin)

    /** Lede (19 Dec): whether [x] (the holding box's coordinates) is on the row of tabs, give or take [slack]. */
    fun onTabs(x: Float, slack: Float): Boolean {
        val rects = bounds.keys.mapNotNull { local(it) }
        if (rects.isEmpty()) return false
        return x >= rects.minOf { it.left } - slack && x <= rects.maxOf { it.right } + slack
    }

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
    val n = if (me.ash.reader.brief.ui.style.BriefStyle.barFeel() == me.ash.reader.brief.ui.style.BarFeel.Spring) state.nearness(index) else 0f // Lede (12 Dec): Spring only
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
                // Lede (19 Dec): only a touch on the tabs themselves picks one. A touch beside them (the AI button
                // "By the bar" in Classic's strip sits in this same box) used to pick the nearest tab, so tapping
                // the AI button switched to All instead of opening the gist.
                e.changes.firstOrNull { it.pressed }?.position?.x?.let { x -> if (state.onTabs(x, 8.dp.toPx())) state.nearest(x)?.let(onPick) }
            }
        }
    }
}.pointerInput(state) {
    var near = -1
    detectHorizontalDragGestures(
        onDragStart = { o -> state.dragCenter = o.x; near = state.nearest(o.x) ?: -1 },
        onHorizontalDrag = { change, dx ->
            change.consume()
            val first = state.local(state.bounds.keys.minOrNull() ?: return@detectHorizontalDragGestures)?.center?.x ?: 0f
            val last = state.local(state.bounds.keys.maxOrNull() ?: return@detectHorizontalDragGestures)?.center?.x ?: 0f
            state.dragCenter = ((state.dragCenter ?: 0f) + dx).coerceIn(minOf(first, last), maxOf(first, last))
            // Lede (9 Dec, #40): a light tick each time the pill slides onto another tab
            state.dragCenter?.let { state.nearest(it) }?.let { n -> if (n != near) { me.ash.reader.brief.ui.LedeHaptics.tick(); near = n } }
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
    if (state.local(selected) == null) return
    val ring = me.ash.reader.brief.ui.SelectedLook.ring(true)
    val drag = state.dragCenter
    val dragging = drag != null
    // Lede: SolCube's motion (HerrKaizer/SolCube, BottomNavPill): the pill's place is a position in tab
    // units that eases toward the picked tab every frame (exponential smoothing, no spring and no restart
    // when the target moves), and its edges are read from the two tabs it sits between, so its width and
    // height follow the tabs as their labels open. While a finger drags, it sits under the finger.
    // Lede (owner, 12 Dec): the motion follows the style (BriefStyle.barFeel): Spring springs past the
    // tab and settles, stretching while it flies; Glide eases in with no overshoot; Still (E-ink, motion
    // Off) jumps straight to the tab, and while a finger drags it hops from tab to tab.
    val feel = me.ash.reader.brief.ui.style.BriefStyle.barFeel()
    val solCube = feel == me.ash.reader.brief.ui.style.BarFeel.Spring
    val still = feel == me.ash.reader.brief.ui.style.BarFeel.Still || me.ash.reader.brief.ui.style.LedeMotion.factor <= 0f // Lede (polish 11): its physics stop with Motion off
    val timeScale = me.ash.reader.brief.ui.style.LedeMotion.factor.coerceAtLeast(0.05f) // Fast halves the time
    val springDamping = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.62f)
    val keys = state.bounds.keys.sorted()
    val pos = remember { androidx.compose.runtime.mutableFloatStateOf(selected.toFloat()) }
    val lift = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val speedState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val velocity = remember { androidx.compose.runtime.mutableFloatStateOf(0f) } // Lede (12 Dec): Spring's speed, tabs per second
    fun dragPos(c: Float): Float {
        // the fractional tab position under the finger: between the centres of the two nearest tabs
        val centres = keys.mapNotNull { i -> state.local(i)?.center?.x?.let { i to it } }
        if (centres.isEmpty()) return selected.toFloat()
        if (c <= centres.first().second) return centres.first().first.toFloat()
        if (c >= centres.last().second) return centres.last().first.toFloat()
        for (k in 0 until centres.size - 1) {
            val (i0, x0) = centres[k]; val (i1, x1) = centres[k + 1]
            if (c in x0..x1) return i0 + (i1 - i0) * ((c - x0) / (x1 - x0).coerceAtLeast(1f))
        }
        return selected.toFloat()
    }
    val pressed = state.pressed
    // Lede (owner, 12 Dec): E-ink and motion Off: no frames at all, the pill is simply drawn on its tab.
    val stillAt = if (still) (drag?.let { kotlin.math.round(dragPos(it)) } ?: selected.toFloat()) else null
    if (stillAt != null) androidx.compose.runtime.SideEffect { pos.floatValue = stillAt; lift.floatValue = 0f; speedState.floatValue = 0f; velocity.floatValue = 0f }
    LaunchedEffect(selected, drag, pressed, solCube, still) {
        if (still) return@LaunchedEffect
        var last = 0L
        while (true) {
            val more = androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0.001f, 0.05f)
                last = now
                var going = false
                val before = pos.floatValue
                if (drag != null) {
                    pos.floatValue = dragPos(drag); velocity.floatValue = 0f
                } else {
                    val t = selected.toFloat()
                    val d = t - pos.floatValue
                    val st = dt / timeScale
                    if (solCube) {
                        // Lede (12 Dec): a real spring (it overshoots and settles in Expressive motion).
                        val w = 15f
                        val v = velocity.floatValue + (w * w * d - 2f * springDamping * w * velocity.floatValue) * st
                        velocity.floatValue = v
                        pos.floatValue += v * st
                        if (abs(t - pos.floatValue) < 0.003f && abs(v) < 0.05f) { pos.floatValue = t; velocity.floatValue = 0f } else going = true
                    } else {
                        velocity.floatValue = 0f
                        if (abs(d) < 0.003f) pos.floatValue = t
                        else { pos.floatValue += d * (1f - kotlin.math.exp(-st * 22f)); going = true }
                    }
                }
                speedState.floatValue = abs(pos.floatValue - before) / dt // tabs per second
                val lt = if (solCube && (pressed || drag != null)) 1f else 0f
                val dl = lt - lift.floatValue
                if (abs(dl) < 0.004f) lift.floatValue = lt
                else { lift.floatValue += dl * (1f - kotlin.math.exp(-dt / timeScale * (if (lt > lift.floatValue) 22f else 16f))); going = true }
                going || drag != null
            }
            if (!more) { speedState.floatValue = 0f; break }
        }
    }
    val p = stillAt ?: pos.floatValue
    // Lede (12 Dec): the spring can carry the pill a little past the first or last tab, so the edges are
    // read from the nearest pair of tabs and carried on past them (not clamped to the end tab).
    val firstKey = keys.firstOrNull() ?: selected
    val lastKey = keys.lastOrNull() ?: selected
    val i0 = kotlin.math.floor(p).toInt().coerceIn(firstKey, maxOf(firstKey, lastKey - 1))
    val i1 = (i0 + 1).coerceAtMost(lastKey)
    val frac = if (i1 == i0) 0f else (p - i0).coerceIn(-0.25f, 1.25f)
    val r0 = state.local(i0) ?: state.local(selected) ?: return
    val r1 = state.local(i1) ?: r0
    fun lerp(a: Float, b: Float) = a + (b - a) * frac
    val overNow = kotlin.math.round(p).toInt()
    androidx.compose.runtime.SideEffect { state.over = overNow }
    val travelling = solCube && (dragging || abs(p - selected) > 0.01f)
    val leftNow = lerp(r0.left, r1.left)
    val rightNow = lerp(r0.right, r1.right)
    val centerNow = (leftNow + rightNow) / 2f
    androidx.compose.runtime.SideEffect { state.travelCenter = if (travelling) centerNow else null }
    val moving = (speedState.floatValue / 4f).coerceIn(0f, 1f) // 0 at rest, 1 when flying across
    val margin = with(androidx.compose.ui.platform.LocalDensity.current) { 5.dp.toPx() }
    val liftX = with(androidx.compose.ui.platform.LocalDensity.current) { 3.5.dp.toPx() } * lift.floatValue
    val liftY = with(androidx.compose.ui.platform.LocalDensity.current) { 4.dp.toPx() } * lift.floatValue
    var top = lerp(r0.top, r1.top)
    var bottom = lerp(r0.bottom, r1.bottom)
    if (state.boxHeight > 0f) { top = top.coerceAtLeast(margin); bottom = bottom.coerceAtMost(state.boxHeight - margin) }
    top = (top - liftY).coerceAtLeast(0f)
    bottom = if (state.boxHeight > 0f) (bottom + liftY).coerceAtMost(state.boxHeight) else bottom + liftY
    // Lede (12 Dec, Spring): the pill stretches along its path while it flies and squashes a little.
    val stretch = if (solCube && !dragging) 0.22f * moving else 0f
    val stretchX = (rightNow - leftNow) * stretch / 2f
    val squashY = (bottom - top) * stretch * 0.35f / 2f
    top += squashY; bottom -= squashY
    val left = leftNow - liftX - stretchX
    val widthPx = (rightNow + liftX + stretchX - left).roundToInt().coerceAtLeast(1)
    val heightPx = (bottom - top).roundToInt().coerceAtLeast(1)
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.SideEffect {
        state.pillRect = Rect(left, top, left + widthPx, top + heightPx)
        state.pillRadius = (shape as? androidx.compose.foundation.shape.RoundedCornerShape)
            ?.topStart?.toPx(androidx.compose.ui.geometry.Size(widthPx.toFloat(), heightPx.toFloat()), density) ?: (heightPx / 2f)
        state.pillLift = lift.floatValue
    }
    Box(
        Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .layout { m, _ ->
                val pl = m.measure(Constraints.fixed(widthPx, heightPx))
                layout(widthPx, heightPx) { pl.place(0, 0) }
            }
            // Lede (owner, 9 Dec): the glow is drawn by the bar, outside its clip (GlassPiece); see BriefFilterBar.
            .then(
                if (backdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        highlight = { if (me.ash.reader.brief.ui.GlassPiece.edge == 0) null else Highlight(width = 1.dp, alpha = (if (me.ash.reader.brief.ui.GlassPiece.edge == 2) 0.5f else 0.25f) + 0.35f * moving) },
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
                } else if (me.ash.reader.brief.ui.style.BriefStyle.paper) {
                    // Lede (owner, 12 Dec): E-ink marks the picked tab with a square ink outline, no fill.
                    Modifier.border(2.dp, androidx.compose.material3.MaterialTheme.colorScheme.onSurface, shape)
                } else {
                    // Lede (owner, 21 Dec): the plain pill's Edge setting on the sliding pill too.
                    Modifier.clip(shape).background(color).then(
                        when (me.ash.reader.brief.ui.GlassPiece.edgePlain) {
                            1 -> Modifier.border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
                            2 -> Modifier.border(1.5.dp, androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), shape)
                            else -> Modifier
                        }
                    )
                }
            )
            // Lede (owner, 9 Dec, pill mock-up): a soft inner highlight instead of the hard clear ring
            .then(if (backdrop == null && !me.ash.reader.brief.ui.style.BriefStyle.paper) Modifier.glassEdgeFor(shape, ring) else Modifier)
    )
}

/** Lede: the opaque pill's edge: the shared soft highlight, in the selected-ring colour. */
private fun Modifier.glassEdgeFor(shape: Shape, ring: Color): Modifier = this.glassEdge(shape, ring)
