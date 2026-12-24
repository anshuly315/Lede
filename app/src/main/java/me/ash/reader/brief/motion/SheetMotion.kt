package me.ash.reader.brief.motion

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.hypot
import kotlin.math.max
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect

/**
 * Lede (8 Dec motion batch): where the last finger touched the app, in window coordinates, so a
 * sheet can grow out of the button that opened it. Noted by [noteTaps] on the app's root.
 */
object TapOrigin {
    var position: Offset? = null
        private set
    private var at = 0L

    fun note(p: Offset) { position = p; at = SystemClock.uptimeMillis() }

    /** The last touch if it was a moment ago (a sheet opened by something else has none). */
    fun recent(): Offset? = position?.takeIf { SystemClock.uptimeMillis() - at < 1500 }
}

/** Watches every touch on the app without taking it (for [TapOrigin]). */
fun Modifier.noteTaps(): Modifier = this.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            if (e.type == PointerEventType.Press) e.changes.firstOrNull()?.let { TapOrigin.note(it.position) }
        }
    }
}

private val InOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * Lede (8 Dec motion batch): a sheet or dialog that grows out of the button that opened it, after
 * BubbleTransition by Andrea Mazzini (MIT): a circle centred on the touch grows until it covers
 * the whole sheet (its `duration = 0.5` with ease-in-out), revealing it. Put on the sheet's own
 * modifier. Without a recent touch, or with App animations off, the sheet opens as usual.
 */
@Composable
fun Modifier.bubbleReveal(state: BubbleRevealState = rememberBubbleReveal()): Modifier {
    val origin = state.origin
    if (!state.animates || origin == null) return this
    val radius = state.radius
    var corner by remember { mutableStateOf(Offset.Zero) }
    var full by remember { mutableStateOf(Size.Zero) }
    LaunchedEffect(Unit) { radius.animateTo(1f, BubbleSpec) }
    return this
        .onGloballyPositioned { corner = it.positionInWindow(); full = Size(it.size.width.toFloat(), it.size.height.toFloat()) }
        .graphicsLayer {
            val r = radius.value
            if (r < 1f && full.width > 0f) {
                val c = origin - corner
                // Far enough to cover the farthest corner of the sheet from the touch.
                val far = max(max(hypot(c.x, c.y), hypot(full.width - c.x, c.y)), max(hypot(c.x, full.height - c.y), hypot(full.width - c.x, full.height - c.y)))
                clip = true
                shape = RevealCircle(c, far * r + 24.dp.toPx() * (1f - r))
            } else clip = false
        }
}

/** Lede (owner, 9 Dec): the bubble's one curve, used both ways so closing is opening played backwards. */
private val BubbleSpec = tween<Float>(500, easing = InOut)

/**
 * Lede (owner, 9 Dec): "the opening and closing animation should be the same". The bubble's state, so
 * whatever closes the page can shrink it back into the button it grew from: [close] plays the opening
 * in reverse (same circle, same 500 ms ease-in-out, scaled by the app's motion speed like every
 * animation), and [seek] lets a back swipe drive the circle with the finger.
 */
class BubbleRevealState internal constructor(val origin: Offset?) {
    internal val radius = Animatable(0f)
    /** False with no recent touch, or with App animations off or E-ink: then it opens and closes at once. */
    val animates: Boolean get() = origin != null && LedeMotion.factor > 0f && !LedeMotion.still

    /** Shrinks the page back into where it grew from (or does nothing when it doesn't animate). */
    suspend fun close() { if (animates) radius.animateTo(0f, BubbleSpec) }

    /** A back swipe in progress: [progress] 0 → 1 shrinks the circle along the same curve. */
    suspend fun seek(progress: Float) { if (animates) radius.snapTo(1f - InOut.transform(progress.coerceIn(0f, 1f))) }

    /** A back swipe let go without closing: grows back to full. */
    suspend fun reopen() { if (animates) radius.animateTo(1f, BubbleSpec) }
}

@Composable
fun rememberBubbleReveal(): BubbleRevealState = remember { BubbleRevealState(TapOrigin.recent()) }

private class RevealCircle(private val c: Offset, private val r: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) })
}

/**
 * Lede (8 Dec motion batch): the page steps back while a sheet is open, after
 * ZFDragableModalTransition by Amornchai Kanokpullwad (MIT): the app behind shrinks to 0.92 ×,
 * rounds its corners and drops a little (its `behindViewScale` 0.9 and `behindViewAlpha`), and
 * comes forward again when the sheet closes. Each bottom sheet calls [Track] while it is shown.
 */
object SheetDepth {
    private var open by mutableIntStateOf(0)

    /** Put next to a ModalBottomSheet: counts it as open while it is in the composition. */
    @Composable
    fun Track() {
        DisposableEffect(Unit) {
            open++
            onDispose { open = (open - 1).coerceAtLeast(0) }
        }
    }

    /** 0 = no sheet, 1 = a sheet is open, animated. */
    @Composable
    fun depth(): State<Float> = animateFloatAsState(
        if (open > 0 && LedeMotion.factor > 0f && !LedeMotion.still) 1f else 0f,
        spring(dampingRatio = 1f, stiffness = 500f),
        label = "sheetDepth",
    )
}

/** The app's root, stepped back by [SheetDepth] (applied in BriefRoot). */
@Composable
fun Modifier.sheetDepth(): Modifier {
    val d by SheetDepth.depth()
    return this.graphicsLayer {
        if (d > 0f) {
            val k = 1f - 0.08f * d
            scaleX *= k
            scaleY *= k
            translationY = 10.dp.toPx() * d
            clip = true
            shape = RoundedCornerShape(28.dp * d)
        }
    }
}
