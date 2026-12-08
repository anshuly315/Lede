package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lede (8 Dec motion batch): the star burst when an article is starred, ported from
 * DOFavoriteButton by Daiki Okumura (MIT). One second in all, as in its `duration = 1.0`:
 * - a filled circle grows to 1.4 × the icon in the first third (`circleTransform`), and a hole
 *   opens in it from the middle (`circleMaskTransform`), so it ends as a vanishing ring;
 * - five sparks shoot out between 0 and 0.6 s (`lineStrokeStart` / `lineStrokeEnd`) and fade
 *   between 0.4 and 0.57 s (`lineOpacity`);
 * - the star itself pops from nothing to 1.25 ×, dips to 0.875 × and settles (`imageTransform`).
 * The keyframes below are DOFavoriteButton's own values and key times. Unstarring only fades
 * (no burst), and nothing moves with App animations off.
 */
@Composable
fun Modifier.starBurst(on: Boolean, circle: Color, sparks: Color): Modifier {
    val progress = remember { Animatable(1f) }
    val previous = remember { booleanArrayOf(on) }
    LaunchedEffect(on) {
        val was = previous[0]
        previous[0] = on
        if (on && !was && LedeMotion.factor > 0f) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1000, easing = LinearEasing))
        }
    }
    return this.drawWithContent {
        val t = progress.value
        if (t >= 1f) { drawContent(); return@drawWithContent }
        val icon = size.minDimension
        val c = center
        // The circle and its opening hole (the mask's scale is relative to the icon, up to 5 ×).
        val outer = icon / 2f * frame(t / 0.333f, CircleTimes, CircleValues)
        val hole = icon / 2f * 1.4f * (frame(t / 0.333f, MaskTimes, MaskValues) / 5f)
        if (t < 0.333f && outer > hole) {
            val ring = outer - hole
            drawCircle(circle, radius = hole + ring / 2f, center = c, style = Stroke(width = ring))
        }
        // Sparks along five rays, each drawn from its start to its end fraction.
        val opacity = frame(t, floatArrayOf(0f, 0.4f, 0.567f), floatArrayOf(1f, 1f, 0f))
        if (t < 0.6f && opacity > 0f) {
            val lt = t / 0.6f
            val start = frame(lt, LineStartTimes, LineStartValues)
            val end = frame(lt, LineEndTimes, LineEndValues)
            val from = icon * 0.5f
            val to = icon * 1.05f
            for (i in 0 until 5) {
                val a = Math.toRadians(i * 72.0 - 90.0)
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                val r1 = from + (to - from) * start
                val r2 = from + (to - from) * end
                if (r2 > r1) drawLine(
                    sparks.copy(alpha = sparks.alpha * opacity),
                    Offset(c.x + dx * r1, c.y + dy * r1), Offset(c.x + dx * r2, c.y + dy * r2),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                )
            }
        }
        val s = frame(t, ImageTimes, ImageValues)
        scale(s, pivot = c) { this@drawWithContent.drawContent() }
    }
}

/** The value at [t] (0..1) of keyframes [values] at [times], straight lines between them. */
private fun frame(t: Float, times: FloatArray, values: FloatArray): Float {
    val x = t.coerceIn(0f, 1f)
    if (x <= times[0]) return values[0]
    for (i in 1 until times.size) {
        if (x <= times[i]) {
            val span = times[i] - times[i - 1]
            val f = if (span <= 0f) 1f else (x - times[i - 1]) / span
            return values[i - 1] + (values[i] - values[i - 1]) * f
        }
    }
    return values.last()
}

private val CircleTimes = floatArrayOf(0f, 0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 1f)
private val CircleValues = floatArrayOf(0f, 0.5f, 1f, 1.2f, 1.3f, 1.37f, 1.4f, 1.4f)
private val MaskTimes = floatArrayOf(0f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.9f, 1f)
private val MaskValues = floatArrayOf(0f, 0f, 1.25f, 2.688f, 3.923f, 4.375f, 4.731f, 5f, 5f)
private val LineStartTimes = floatArrayOf(0f, 0.056f, 0.111f, 0.167f, 0.222f, 0.278f, 0.333f, 0.389f, 0.444f, 0.944f, 1f)
private val LineStartValues = floatArrayOf(0f, 0f, 0.18f, 0.2f, 0.26f, 0.32f, 0.4f, 0.6f, 0.71f, 0.89f, 0.92f)
private val LineEndTimes = floatArrayOf(0f, 0.056f, 0.111f, 0.167f, 0.222f, 0.278f, 0.944f, 1f)
private val LineEndValues = floatArrayOf(0f, 0f, 0.32f, 0.48f, 0.64f, 0.68f, 0.92f, 0.92f)
private val ImageTimes = floatArrayOf(0f, 0.1f, 0.3f, 0.333f, 0.367f, 0.467f, 0.5f, 0.533f, 0.567f, 0.667f, 0.7f, 0.733f, 0.833f, 0.867f, 0.9f, 0.967f, 1f)
private val ImageValues = floatArrayOf(0f, 0f, 1.2f, 1.25f, 1.2f, 0.9f, 0.875f, 0.875f, 0.9f, 1.013f, 1.025f, 1.013f, 0.96f, 0.95f, 0.96f, 0.99f, 1f)
