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
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    // Lede (owner, 7 Dec): a better brain: two rounded hemispheres with a gap between them and folds on each.
    val hemisphere = androidx.compose.runtime.remember {
        androidx.compose.ui.graphics.vector.PathParser().parsePathString(
            "M24.2 4.5C21 2 15.5 2.5 13.5 6.6C9.6 6.2 6.4 9.8 7.4 13.4C3.8 15.4 3.4 20 5.9 22.6C3.4 25.6 4.4 30.2 8 31.7C7.9 35.6 11.5 38.6 15.4 37.6C17 41.2 22 42.2 24.2 39.4Z"
        ).toPath()
    }
    val folds = androidx.compose.runtime.remember {
        androidx.compose.ui.graphics.vector.PathParser().parsePathString(
            "M11.5 12.5C14.8 13.6 17.2 11.8 18 8.6M8 22.4C12 22.4 14.3 20 14.2 16.4M9 31C12.4 30.4 14.6 27.6 14.2 24.2M16 37.4C15.6 33.6 18.8 31.2 21.4 32.4M19 13C21.2 15.8 20.6 18.8 18 20.6M18.6 25.6C21 26.2 22 28.6 21.4 31"
        ).toPath()
    }
    val swell = androidx.compose.runtime.remember { Animatable(1f) }
    var plays by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val fill = scheme.primaryContainer
    val groove = scheme.primary.copy(alpha = 0.45f)
    val outline = scheme.primary.copy(alpha = 0.55f)
    androidx.compose.foundation.layout.Box(
        contentAlignment = androidx.compose.ui.Alignment.Center,
        modifier = Modifier.size(width = 70.dp, height = 62.dp)
            .graphicsLayer { scaleX = swell.value; scaleY = swell.value }
            .clickable(
                interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) {
                me.ash.reader.brief.ui.LedeHaptics.tap()
                if (ready) plays++
                scope.launch {
                    swell.animateTo(if (ready) 1.22f else 1.1f, tween(160))
                    swell.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f, stiffness = 300f))
                }
            },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val sx = size.width / 52f; val sy = size.height / 46f
            scale(sx, sy, pivot = Offset.Zero) {
                for (mirror in listOf(1f, -1f)) {
                    scale(mirror, 1f, pivot = Offset(26f, 0f)) {
                        drawPath(hemisphere, fill)
                        drawPath(hemisphere, outline, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1f))
                        drawPath(folds, groove, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f, cap = StrokeCap.Round))
                    }
                }
            }
        }
        androidx.compose.runtime.key(plays) {
            var shownReady by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(ready && plays == 0) }
            androidx.compose.runtime.LaunchedEffect(ready) { shownReady = ready }
            LedeAiDownloadMark(
                modifier = Modifier.size(28.dp),
                progress = progress ?: if (shownReady) null else 0f,
                ready = shownReady,
                dots = scheme.onSurface,
                track = scheme.onSurface.copy(alpha = 0.16f),
            )
        }
    }
}
