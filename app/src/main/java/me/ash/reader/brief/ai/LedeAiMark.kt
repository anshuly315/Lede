package me.ash.reader.brief.ai

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import me.ash.reader.brief.brand.LedeOrange
import kotlin.math.cos
import kotlin.math.sin

/*
 * Lede: the on-device AI's mark. Lede's orange quarter-circle (the one beside "The Front Page")
 * with three dots in the empty part. Drawn on a 24-unit grid so every size keeps its proportions.
 */

private const val RING_R = 9f
private const val RING_W = 2.2f
private const val DOT_R = 1.15f
private const val DOT_AT = 3.2f // each dot's distance from the centre, along both axes
private const val ORBIT_R = 4.8f

private fun DrawScope.unit() = size.minDimension / 24f

private fun DrawScope.ring(color: Color, u: Float) =
    drawCircle(color, radius = RING_R * u, center = center, style = Stroke(RING_W * u))

private fun DrawScope.quarter(u: Float, alpha: Float = 1f) = drawArc(
    LedeOrange.copy(alpha = alpha), startAngle = -90f, sweepAngle = 90f, useCenter = true,
    topLeft = center - Offset(RING_R * u, RING_R * u), size = Size(RING_R * 2 * u, RING_R * 2 * u),
)

private fun DrawScope.dots(color: Color, u: Float) {
    listOf(1f to 1f, -1f to 1f, -1f to -1f).forEach { (x, y) ->
        drawCircle(color, radius = DOT_R * u, center = center + Offset(x * DOT_AT * u, y * DOT_AT * u))
    }
}

/** The mark at rest; [orbit] makes one dot sweep the empty part and back while the AI thinks. */
@Composable
fun LedeAiMark(modifier: Modifier, dots: Color, orbit: Boolean = false) {
    if (!orbit) {
        Canvas(modifier) {
            val u = unit()
            ring(LedeOrange, u); quarter(u); dots(dots, u)
        }
        return
    }
    val t = rememberInfiniteTransition(label = "orbit")
    // 0..270 degrees clockwise from three o'clock: the three quarters the orange doesn't cover.
    val angle by t.animateFloat(
        0f, 270f,
        infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "angle",
    )
    Canvas(modifier) {
        val u = unit()
        ring(LedeOrange, u); quarter(u)
        val a = Math.toRadians(angle.toDouble())
        drawCircle(
            dots, radius = 1.4f * u,
            center = center + Offset(ORBIT_R * u * cos(a).toFloat(), ORBIT_R * u * sin(a).toFloat()),
        )
    }
}

/**
 * The mark while the model downloads: the ring fills with [progress] (or a short arc goes round
 * when the progress isn't known). When [ready] turns true the orange floods the circle with a
 * little bounce, shrinks back into the quarter, and the dots fade in. Already ready: no animation.
 */
@Composable
fun LedeAiDownloadMark(modifier: Modifier, progress: Float?, ready: Boolean, dots: Color, track: Color) {
    val pop = remember { Animatable(if (ready) 1f else 0f) }
    LaunchedEffect(ready) {
        if (ready && pop.value < 1f) pop.animateTo(1f, tween(1100, easing = LinearEasing))
        if (!ready) pop.snapTo(0f)
    }
    val spin = rememberInfiniteTransition(label = "spin")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "turn")
    Canvas(modifier) {
        val u = unit()
        val p = pop.value
        if (!ready && p == 0f) {
            ring(track, u)
            val box = Size(RING_R * 2 * u, RING_R * 2 * u)
            val tl = center - Offset(RING_R * u, RING_R * u)
            val stroke = Stroke(RING_W * u, cap = StrokeCap.Round)
            if (progress != null) {
                drawArc(LedeOrange, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, box, style = stroke)
            } else {
                drawArc(LedeOrange, turn - 90f, 90f, false, tl, box, style = stroke)
            }
            return@Canvas
        }
        // The pop, in steps over p = 0..1.
        fun step(from: Float, to: Float) = ((p - from) / (to - from)).coerceIn(0f, 1f)
        val grow = FastOutSlowInEasing.transform(step(0f, 0.3f))
        val shrink = FastOutSlowInEasing.transform(step(0.42f, 0.7f))
        val bounce = if (p < 0.3f) 1f + 0.12f * grow else 1f + 0.12f * (1f - step(0.3f, 0.42f))
        scale(bounce) {
            ring(LedeOrange, u)
            if (p >= 0.42f) quarter(u, alpha = step(0.42f, 0.5f))
            val flood = RING_R * u * (grow - shrink).coerceIn(0f, 1f)
            if (flood > 0f) drawCircle(LedeOrange, radius = flood, center = center)
            dots(dots.copy(alpha = dots.alpha * step(0.72f, 0.92f)), u)
        }
    }
}


/**
 * Lede (owner, 6 Dec evening): the AI mark inside a brain shape (Pocket AI's card). A tap squashes and
 * stretches the brain; once the model is downloaded, a tap makes the brain swell and settle while
 * the mark plays its download-complete animation again.
 */
@Composable
fun AiBrainBadge(progress: Float?, ready: Boolean) {
    // Lede (owner, 8 Dec): the new Pocket AI icon (see PocketAiIcon); thinking while a summary is written.
    PocketAiIcon(size = 64.dp, progress = progress, ready = ready, thinking = SummaryBox.writingFor != null)
}
