package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Lede (8 Dec motion batch): confetti when the Unread list empties (Advanced settings → Motion,
 * off by default), after SAConfettiView by Sudeep Agarwal (MIT): pieces in four shapes (confetti
 * strip, triangle, star, diamond) and five colours fall from above the top edge, each spinning
 * (its `spin` 3.5 × intensity) and drifting sideways within ±π/4 of straight down
 * (`emissionRange`), at half intensity. Drawn over the whole screen, centred on its caller.
 */
@Composable
fun ConfettiFall(colors: List<Color>, durationMillis: Int = 2600) {
    val config = LocalConfiguration.current
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(durationMillis, easing = LinearEasing)) }
    val pieces = remember {
        val r = Random(7)
        List(72) {
            Piece(
                x = r.nextFloat(),
                delay = r.nextFloat() * 0.35f,
                speed = 0.75f + r.nextFloat() * 0.6f,
                drift = (r.nextFloat() - 0.5f) * 0.5f,
                spin = (r.nextFloat() - 0.5f) * 2f * 3.5f * 0.5f * 57.3f * 2.6f,
                shape = it % 4,
                color = colors[it % colors.size],
            )
        }
    }
    Canvas(Modifier.requiredSize(config.screenWidthDp.dp, config.screenHeightDp.dp)) {
        val p = t.value
        if (p >= 1f) return@Canvas
        val w = size.width
        val h = size.height
        val s = 7.dp.toPx()
        for (piece in pieces) {
            val q = ((p - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (q <= 0f) continue
            val y = -s * 2 + (h + s * 4) * q * piece.speed
            if (y > h + s * 2) continue
            val x = w * piece.x + w * piece.drift * q
            val fade = if (q > 0.85f) (1f - q) / 0.15f else 1f
            val c = piece.color.copy(alpha = piece.color.alpha * fade)
            rotate(piece.spin * q, pivot = Offset(x, y)) {
                when (piece.shape) {
                    0 -> drawRect(c, Offset(x - s / 2f, y - s), Size(s * 0.6f, s * 1.6f))
                    1 -> drawPath(Path().apply { moveTo(x, y - s); lineTo(x + s, y + s); lineTo(x - s, y + s); close() }, c)
                    2 -> drawPath(star(x, y, s), c)
                    else -> drawPath(Path().apply { moveTo(x, y - s); lineTo(x + s * 0.7f, y); lineTo(x, y + s); lineTo(x - s * 0.7f, y); close() }, c)
                }
            }
        }
    }
}

private class Piece(val x: Float, val delay: Float, val speed: Float, val drift: Float, val spin: Float, val shape: Int, val color: Color)

private fun star(cx: Float, cy: Float, r: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val a = Math.toRadians(i * 36.0 - 90.0)
        val rr = if (i % 2 == 0) r else r * 0.45f
        val px = cx + rr * kotlin.math.cos(a).toFloat()
        val py = cy + rr * kotlin.math.sin(a).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
