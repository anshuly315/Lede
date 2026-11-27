package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Lede's brand colours (the logo): the orange lede lines. The book takes the theme's text colour. */
private val LedeOrange = Color(0xFFE8743B)

private fun seg(p: Float, from: Float, to: Float): Float = ((p - from) / (to - from)).coerceIn(0f, 1f)

/** Smoothstep: starts and ends gently. */
private fun ease(t: Float): Float = t * t * (3f - 2f * t)

/**
 * Lede: the opening animation, about 1.6 s. A book appears, its pages spread open, the orange lines of
 * the logo rise from the gutter, then the wordmark lands beside its dot and the whole picture fades to
 * the app. Flat outlines only: no gradients or shadows.
 */
@Composable
fun LedeSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 1600, easing = LinearEasing))
        onFinished()
    }
    val p = progress.value
    val appear = ease(seg(p, 0.00f, 0.22f))
    val spread = ease(seg(p, 0.22f, 0.50f))
    val waves = ease(seg(p, 0.45f, 0.78f))
    val word = ease(seg(p, 0.70f, 0.90f))
    val fade = ease(seg(p, 0.90f, 1.00f))
    val ink = MaterialTheme.colorScheme.onSurface

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - fade }
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = minOf(size.width, size.height)
            val bookW = unit * 0.56f
            val bookH = bookW * 0.66f
            val cx = size.width / 2f
            val cy = size.height / 2f + unit * 0.05f
            val top = cy - bookH / 2f
            val bottom = cy + bookH / 2f
            val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)

            // The book: two pages that spread from the gutter, drawn in ink, fading in.
            val half = bookW / 2f * (0.12f + 0.88f * spread)
            val inkAlpha = appear
            val left = Path().apply {
                moveTo(cx, top)
                quadraticBezierTo(cx - half * 0.5f, top - bookH * 0.07f, cx - half, top + bookH * 0.03f)
                lineTo(cx - half, bottom)
                quadraticBezierTo(cx - half * 0.5f, bottom - bookH * 0.05f, cx, bottom)
                close()
            }
            val right = Path().apply {
                moveTo(cx, top)
                quadraticBezierTo(cx + half * 0.5f, top - bookH * 0.07f, cx + half, top + bookH * 0.03f)
                lineTo(cx + half, bottom)
                quadraticBezierTo(cx + half * 0.5f, bottom - bookH * 0.05f, cx, bottom)
                close()
            }
            drawPath(left, ink.copy(alpha = inkAlpha), style = stroke)
            drawPath(right, ink.copy(alpha = inkAlpha), style = stroke)

            // The orange lines rise out of the gutter: three arcs, each a little wider than the last.
            if (waves > 0f) {
                for (i in 0 until 3) {
                    val r = bookH * (0.34f + 0.2f * i) * waves
                    drawArc(
                        color = LedeOrange.copy(alpha = waves),
                        startAngle = 225f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(cx - r, top - r),
                        size = Size(2f * r, 2f * r),
                        style = stroke,
                    )
                }
            }
        }
        // The wordmark: the orange dot and "Lede", under the book.
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
                .graphicsLayer { alpha = word },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(9.dp).background(LedeOrange, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text("Lede", style = MaterialTheme.typography.headlineMedium, color = ink)
        }
    }
}
