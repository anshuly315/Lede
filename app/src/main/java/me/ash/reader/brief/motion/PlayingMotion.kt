package me.ash.reader.brief.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (9 Dec, #31, idea from YouXianMing's MusicBar demo; Lede's own code): four little bars that
 * bounce while something is playing, each at its own pace, like a sound meter. Paused (or motion
 * off, or E-ink) they rest at different heights.
 */
@Composable
fun PlayingBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val moving = playing && LedeMotion.factor > 0f && !BriefStyle.paper
    val t = rememberInfiniteTransition(label = "bars")
    val paces = intArrayOf(520, 410, 610, 460)
    val rest = floatArrayOf(0.45f, 0.75f, 0.35f, 0.6f)
    val levels = paces.mapIndexed { i, ms ->
        t.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse, StartOffset(i * 130)),
            label = "bar$i",
        )
    }
    Canvas(modifier.size(14.dp, 12.dp)) {
        val w = size.width / 7f
        for (i in 0 until 4) {
            val v = if (moving) levels[i].value else rest[i]
            val h = size.height * v
            drawRoundRect(color, Offset(i * 2f * w, size.height - h), Size(w, h), CornerRadius(w / 2f))
        }
    }
}

/**
 * Lede (9 Dec, #32, idea from YouXianMing's MixedColorProgressView demo; Lede's own code): a title
 * that fills with [fill] from the left as [progress] goes from 0 to 1, over the same text in
 * [base], like a karaoke line, so you see how far along it is.
 */
@Composable
fun FillText(text: String, progress: () -> Float, style: TextStyle, fontWeight: FontWeight?, base: Color, fill: Color, modifier: Modifier = Modifier) {
    Box(modifier) {
        Text(text, style = style, fontWeight = fontWeight, color = base, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text, style = style, fontWeight = fontWeight, color = fill, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.drawWithContent {
                clipRect(right = size.width * progress().coerceIn(0f, 1f)) { this@drawWithContent.drawContent() }
            },
        )
    }
}
