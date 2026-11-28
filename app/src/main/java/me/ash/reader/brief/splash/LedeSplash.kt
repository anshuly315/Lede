package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.brand.MARK_X
import me.ash.reader.brief.brand.MARK_Y
import me.ash.reader.brief.brand.ledeLettersVector
import me.ash.reader.brief.brand.ledeSwishVector

private fun seg(t: Float, from: Float, to: Float): Float = ((t - from) / (to - from)).coerceIn(0f, 1f)
private fun ease(t: Float): Float = t * t * (3f - 2f * t)
/** Ease out with a little overshoot, for the pop. */
private fun pop(t: Float): Float { val c = 1.7f; val x = t - 1f; return 1f + (c + 1f) * x * x * x + c * x * x }

/**
 * Lede: the opening animation, "Signal" (owner's pick, 28 Nov). A ripple spreads from the last "e",
 * the two orange curves draw out of it like a signal, "Lede" slides in sharp from a blur, the blue
 * swish sweeps underneath and "News, understood." appears. Then the mark glides up and shrinks into
 * the small logo in the Feeds top bar while the background fades away (when that logo is on screen;
 * otherwise it fades and grows slightly). Navy background on dark themes, near-white on light ones.
 */
@Composable
fun LedeSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val ms = remember { Animatable(0f) }
    DisposableEffect(Unit) {
        LogoAnchor.splashShowing = true
        onDispose { LogoAnchor.splashShowing = false }
    }
    LaunchedEffect(Unit) {
        ms.animateTo(3100f, tween(durationMillis = 3100, easing = LinearEasing))
        LogoAnchor.splashShowing = false
        onFinished()
    }
    val t = ms.value
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = if (dark) Color.White else Color(0xFF0E244D)
    val letters = remember(ink) { ledeLettersVector(ink) }
    val swish = remember { ledeSwishVector() }

    val ripple = seg(t, 350f, 1350f)
    val inner = ease(seg(t, 450f, 900f))
    val outer = ease(seg(t, 650f, 1150f))
    val word = seg(t, 900f, 1450f)
    val sweep = ease(seg(t, 1250f, 1800f))
    val tag = ease(seg(t, 1550f, 2050f))
    val fly = ease(seg(t, 2450f, 3050f))
    val anchor = LogoAnchor.bounds

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        // The mark's size and place at rest, in the middle of the screen.
        val restW = minOf(screenW * 0.62f, with(density) { 260.dp.toPx() })
        val restH = restW * MARK_H / MARK_W
        val restX = (screenW - restW) / 2f
        val restY = (screenH - restH) / 2f - restH * 0.15f
        // Where it lands: the top bar's logo, or (no logo on screen) where it is, a little larger.
        val endW = anchor?.width ?: (restW * 1.06f)
        val endX = anchor?.left ?: (restX - restW * 0.03f)
        val endY = anchor?.top ?: (restY - restH * 0.03f)
        val w = restW + (endW - restW) * fly
        val h = w * MARK_H / MARK_W
        val x = restX + (endX - restX) * fly
        val y = restY + (endY - restY) * fly
        val markAlpha = if (anchor == null) 1f - fly else 1f

        // The background, fading away as the mark lands.
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - fly }) {
            if (dark) drawRect(Brush.radialGradient(listOf(Color(0xFF16316B), Color(0xFF0A1A3A), Color(0xFF071230)), center = Offset(size.width / 2f, size.height * 0.4f), radius = size.maxDimension * 0.75f))
            else drawRect(Brush.radialGradient(listOf(Color.White, Color(0xFFF3F6FB), Color(0xFFE9EEF7)), center = Offset(size.width / 2f, size.height * 0.4f), radius = size.maxDimension * 0.75f))
        }

        val wDp = with(density) { w.toDp() }
        val hDp = with(density) { h.toDp() }
        Box(
            Modifier
                .offset { IntOffset(x.toInt(), y.toInt()) }
                .size(wDp, hDp)
                .graphicsLayer { alpha = markAlpha },
        ) {
            // The swish, swept in from the left.
            Image(
                swish, null,
                Modifier.fillMaxSize().drawWithContent { clipRect(right = size.width * sweep) { this@drawWithContent.drawContent() } },
            )
            // The letters, sliding in sharp from a blur.
            val wordE = ease(word)
            Image(
                letters, "Lede",
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = wordE; translationX = (1f - wordE) * -14.dp.toPx() }
                    .blur(((1f - wordE) * 6f).dp),
            )
            // The ripple and the two curves, drawn in the mark's own units.
            Canvas(Modifier.fillMaxSize()) {
                val k = size.width / MARK_W
                val o = Offset((475.57f - MARK_X) * k, (130f - MARK_Y) * k)
                if (ripple in 0.001f..0.999f) {
                    drawCircle(Color(0xFFF25200).copy(alpha = 0.7f * (1f - ripple)), radius = 6f * k + 90f * k * ripple, center = o, style = Stroke(3f * k))
                }
                val st = Stroke(16f * k, cap = StrokeCap.Round)
                val orange = Brush.linearGradient(listOf(Color(0xFFFF931E), Color(0xFFF25200)), start = Offset((475.57f - MARK_X) * k, (58f - MARK_Y) * k), end = Offset((547.57f - MARK_X) * k, o.y))
                if (inner > 0f) drawArc(orange, -90f, 90f * inner, false, topLeft = o - Offset(40f * k, 40f * k), size = Size(80f * k, 80f * k), style = st)
                if (outer > 0f) drawArc(orange, -90f, 90f * outer, false, topLeft = o - Offset(72f * k, 72f * k), size = Size(144f * k, 144f * k), style = st)
            }
        }
        // The tagline under the mark, gone before the mark flies.
        Text(
            "NEWS, UNDERSTOOD.",
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp, fontWeight = FontWeight.Medium),
            color = if (dark) Color(0xFFC9D6F2) else Color(0xFF4B5E86),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = with(density) { (restH * 0.75f).toDp() })
                .graphicsLayer { alpha = tag * (1f - ease(seg(t, 2300f, 2600f))) },
        )
    }
}
