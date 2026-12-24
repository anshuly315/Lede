package me.ash.reader.ui.page.home.reading

import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.Idle
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PulledDown
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PulledUp
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PullingDown
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PullingUp
import kotlin.math.abs
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import me.ash.reader.brief.motion.GestureHaptics
import me.ash.reader.brief.ui.style.LedeMotion

@Composable
fun BoxScope.PullToLoadIndicator(
    modifier: Modifier = Modifier,
    state: PullToLoadState,
    canLoadPrevious: Boolean = true,
    canLoadNext: Boolean = true,
    pulledDownIcon: ImageVector? = null, // Lede: the chosen action's icon
    pulledUpIcon: ImageVector? = null, // Lede
    pulledDownLabel: String? = null, // Lede: what letting go does
    pulledUpLabel: String? = null, // Lede
) {
    val hapticFeedback = LocalHapticFeedback.current
    val status = state.status

    LaunchedEffect(status) {
        when {
            canLoadPrevious && status == PulledDown -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }

            canLoadNext && status == PulledUp -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }

            else -> {}
        }
    }

    val fraction = state.offsetFraction
    val pullingDown = fraction > 0f

    val visible = remember(status, canLoadPrevious, canLoadNext) {
        when (status) {
            Idle -> false
            PullingUp, PulledUp -> canLoadNext
            PulledDown, PullingDown -> canLoadPrevious
        }
    }

    // Lede: Smart RSS's pull. The article stays still; a small disc with the action's icon slides in
    // from under the top bar (pulling down) or up from above the bottom bar (pulling up), following the
    // finger. A ring fills as the pull nears the trigger; at the trigger the disc fills with the theme
    // colour and gives a tick. No label. It vanishes the moment the finger lets go.
    if (visible && !state.isSettled && !state.released) {
        val armed = status == PulledDown || status == PulledUp
        val icon = (if (pullingDown) pulledDownIcon ?: Icons.Outlined.KeyboardArrowUp
                    else pulledUpIcon ?: Icons.Outlined.KeyboardArrowDown)
        val label = if (pullingDown) pulledDownLabel else pulledUpLabel
        val progress = state.absProgress.coerceIn(0f, 1f)
        // Brief You (Lede, 9 Dec, #35): ticks that tighten as the pull nears its trigger.
        LaunchedEffect(Unit) { androidx.compose.runtime.snapshotFlow { state.absProgress }.collect { GestureHaptics.resist(it) } } // Brief You
        val fill by androidx.compose.animation.core.animateFloatAsState(
            if (armed) 1f else 0f,
            androidx.compose.animation.core.spring(dampingRatio = LedeMotion.bounce(0.7f), stiffness = 800f), // Lede (polish 10): no bounce in Classic and E-ink
            label = "pullFill",
        )
        val colours = MaterialTheme.colorScheme
        val ring = colours.primary
        val track = colours.outlineVariant.copy(alpha = 0.6f)
        val disc = androidx.compose.ui.graphics.lerp(colours.surfaceContainerHighest, colours.primary, fill)
        val tint = androidx.compose.ui.graphics.lerp(colours.onSurfaceVariant, colours.onPrimary, fill)
        val travel = state.absProgress.coerceAtMost(1.6f) / 1.6f // 0 at the edge … 1 at the furthest it goes
        Box(
            modifier = modifier
                .align(if (pullingDown) Alignment.TopCenter else Alignment.BottomCenter)
                .graphicsLayer {
                    // Brief You (Lede): starts tucked under the bar, ends 64 dp out from it.
                    val size = 34.dp.toPx()
                    val y = -size + (size + 64.dp.toPx()) * travel // Brief You (Lede)
                    translationY = if (pullingDown) y else -y
                    alpha = (progress * 2.5f).coerceIn(0f, 1f) // Brief You (Lede): fades in slower
                    val grow = 0.85f + 0.15f * progress + 0.12f * fill * (1f - fill) * 4f
                    scaleX = grow
                    scaleY = grow
                }
                .size(34.dp)
                .drawBehind {
                    drawCircle(colours.surface, radius = size.minDimension / 2) // a solid backing over the text
                    val stroke = 2.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                    drawArc(
                        ring, -90f, 360f * progress, false, topLeft, arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawCircle(disc, radius = size.minDimension / 2 - stroke - 1.5.dp.toPx())
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
        }
    }
}
