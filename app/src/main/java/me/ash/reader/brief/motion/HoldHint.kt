package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (owner, 9 Dec: "dotted ring with ring that fills up"): marks a round button that does more
 * when held. A faint dotted ring sits around it, and while a finger is down a solid ring fills
 * clockwise over the long-press time, so you know to keep holding; it empties when you let go.
 * With E-ink motion the fill is skipped and only the dotted ring shows.
 */
/** Lede (owner, 9 Dec): off on the article's own top bar and reading bar, which stay plain. */
val LocalHoldHint = androidx.compose.runtime.compositionLocalOf { true }

@Composable
fun Modifier.holdHint(enabled: Boolean, interaction: InteractionSource, dotted: Boolean = true): Modifier { // Lede (owner, 9 Dec): dotted = false: no ring at rest, only the fill while held
    if (!enabled || !LocalHoldHint.current) return this
    val color = MaterialTheme.colorScheme.primary
    val pressed by interaction.collectIsPressedAsState()
    val fill = remember { Animatable(0f) }
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis
    LaunchedEffect(pressed) {
        if (pressed && !LedeMotion.still) fill.animateTo(1f, tween(timeout.toInt().coerceAtLeast(200), easing = LinearEasing))
        else fill.snapTo(0f)
    }
    return drawWithContent {
        drawContent()
        val w = 1.5.dp.toPx()
        val inset = 2.dp.toPx() + w / 2f
        val d = size.minDimension - inset * 2
        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        if (dotted) drawArc(
            color = color.copy(alpha = 0.55f),
            startAngle = 0f, sweepAngle = 360f, useCenter = false,
            topLeft = topLeft, size = Size(d, d),
            style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))),
        )
        val f = fill.value
        if (f > 0f) drawArc(
            color = color,
            startAngle = -90f, sweepAngle = 360f * f, useCenter = false,
            topLeft = topLeft, size = Size(d, d),
            style = Stroke(width = w * 1.8f, cap = StrokeCap.Round),
        )
    }
}
