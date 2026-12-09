package me.ash.reader.brief.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (9 Dec, #25): placeholders the shape of what is loading, with a shine sweeping across them,
 * in place of a spinner. The shine follows Facebook's Shimmer (BSD): a soft highlight band one
 * width long ([shimmeringHighlightLength] 1.0) crosses at 230 dp a second, the content at half
 * opacity outside it ([shimmeringAnimationOpacity] 0.5), then rests 0.4 s ([shimmeringPauseDuration])
 * before the next pass. The skeleton idea is YouXianMing's SkeletonScreen demo (idea only). All
 * placeholders on screen shine together, as one sheet. Still with motion off and in E-ink.
 */
@Composable
fun Modifier.shimmer(): Modifier {
    if (LedeMotion.factor <= 0f || LedeMotion.still) return this
    val widthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val sweepMs = (widthPx * 2f / with(LocalDensity.current) { 230.dp.toPx() } * 1000f).toInt().coerceAtLeast(600)
    val t = rememberInfiniteTransition(label = "shimmer")
    val p = t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = sweepMs + 400
                0f at 0 using LinearEasing
                1f at sweepMs
                1f at sweepMs + 400
            },
            RepeatMode.Restart,
            StartOffset(0),
        ),
        label = "shimmer",
    )
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            // Window-wide band, so every placeholder shares one shine.
            val x = -widthPx + p.value * widthPx * 2f
            drawRect(
                brush = Brush.linearGradient(
                    0f to Color.Black.copy(alpha = 0.5f),
                    0.5f to Color.Black,
                    1f to Color.Black.copy(alpha = 0.5f),
                    start = Offset(x, 0f),
                    end = Offset(x + widthPx, widthPx * 0.36f), // tilted about 20°
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}

@Composable
private fun Bone(w: Dp?, h: Dp, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Box(
        (if (w == null) modifier.fillMaxWidth() else modifier.width(w))
            .height(h)
            .background(c, RoundedCornerShape(h / 2.5f))
    )
}

/** Story-shaped placeholders: a picture square and two lines of text per row. */
@Composable
fun SkeletonRows(count: Int = 5, picture: Boolean = true, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().shimmer().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        repeat(count) { i ->
            Row {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bone(90.dp, 10.dp)
                    Bone(null, 14.dp)
                    Bone(if (i % 2 == 0) 220.dp else 160.dp, 14.dp)
                }
                if (picture) {
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(14.dp)))
                }
            }
        }
    }
}

/** Article-shaped placeholders for the reading page: a picture, a headline and paragraphs. */
@Composable
fun SkeletonArticle(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().shimmer().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().height(200.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(20.dp)))
        Spacer(Modifier.height(6.dp))
        Bone(120.dp, 10.dp)
        Bone(null, 22.dp)
        Bone(240.dp, 22.dp)
        Spacer(Modifier.height(8.dp))
        repeat(3) { para ->
            repeat(3) { Bone(null, 11.dp) }
            Bone(if (para == 1) 180.dp else 250.dp, 11.dp)
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Lines only (a transcript, a briefing paragraph). */
@Composable
fun SkeletonLines(lines: Int = 4, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().shimmer().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(lines) { i -> Bone(if (i == lines - 1) 180.dp else null, 11.dp) }
    }
}
