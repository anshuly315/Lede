package me.ash.reader.brief.brand

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.LedeDuration

private val Unlit = Color(0xFFF25200).copy(alpha = 0.18f)
private val Failed = Color(0xFF9E9E9E)

/**
 * Lede: the pull-to-sync "signal" (roadmap item 10). The RSS dot, inner curve and outer curve on a
 * small white disc, brand orange whatever the theme.
 *
 * While pulling, the three parts light up in step with [pull] (0..1; all lit = release to sync).
 * While [syncing], they light in turn in a loop (dot → inner → outer, fade, repeat). When syncing
 * ends, all three glow once (the caller then slides the disc away); [failed] dims them to grey.
 */
@Composable
fun RssSignal(
    pull: () -> Float,
    syncing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    failed: Boolean = false,
) {
    val loop = rememberInfiniteTransition(label = "rssSignal")
    val phase by loop.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    // The one glow when a sync ends.
    val glow = remember { Animatable(0f) }
    var wasSyncing by remember { mutableStateOf(syncing) }
    LaunchedEffect(syncing) {
        if (wasSyncing && !syncing && !failed) {
            glow.snapTo(1f)
            glow.animateTo(0f, tween(LedeDuration.Long))
        }
        wasSyncing = syncing
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size).padding(size * 0.24f)) {
            fun lit(i: Int): Float {
                if (failed) return 0f
                val g = glow.value
                val base = if (syncing) {
                    if (phase < 3f) (phase - i).coerceIn(0f, 1f) else (4f - phase).coerceIn(0f, 1f)
                } else {
                    (pull() * 3f - i).coerceIn(0f, 1f)
                }
                return maxOf(base, g)
            }
            fun colour(i: Int): Color {
                if (failed) return Failed.copy(alpha = 0.6f)
                val t = lit(i)
                return Color(
                    red = Unlit.red + (LedeOrange.red - Unlit.red) * t,
                    green = Unlit.green + (LedeOrange.green - Unlit.green) * t,
                    blue = Unlit.blue + (LedeOrange.blue - Unlit.blue) * t,
                    alpha = Unlit.alpha + (1f - Unlit.alpha) * t,
                )
            }
            val s = this.size.minDimension
            val stroke = s * 0.16f
            val origin = Offset(s * 0.12f, s * 0.88f)
            // Dot
            drawCircle(colour(0), radius = s * 0.12f, center = origin)
            // Inner and outer curves, centred on the dot, from straight up to straight right.
            listOf(1 to 0.5f, 2 to 0.84f).forEach { (i, r) ->
                val radius = s * r
                drawArc(
                    color = colour(i),
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(origin.x - radius, origin.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
    }
}
