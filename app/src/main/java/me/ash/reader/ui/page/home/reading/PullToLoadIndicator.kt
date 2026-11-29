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

@Composable
fun BoxScope.PullToLoadIndicator(
    modifier: Modifier = Modifier,
    state: PullToLoadState,
    canLoadPrevious: Boolean = true,
    canLoadNext: Boolean = true,
    pulledDownIcon: androidx.compose.ui.graphics.vector.ImageVector? = null, // Lede: the chosen action's icon
    pulledUpIcon: androidx.compose.ui.graphics.vector.ImageVector? = null, // Lede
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

    // Lede (roadmap item 18, from Smart RSS): the action's icon shows from the first pixel of the
    // pull, a ring fills around it as the pull nears the trigger point, and at the trigger the disc
    // fills with the theme colour and the icon pops; the line under it says what letting go does.
    if (visible && !state.isSettled) {
        val armed = status == PulledDown || status == PulledUp
        val icon = (if (pullingDown) pulledDownIcon ?: Icons.Outlined.KeyboardArrowUp
                    else pulledUpIcon ?: Icons.Outlined.KeyboardArrowDown)
        val label = if (pullingDown) pulledDownLabel else pulledUpLabel
        val progress = state.absProgress.coerceIn(0f, 1f)
        val fill by androidx.compose.animation.core.animateFloatAsState(
            if (armed) 1f else 0f,
            androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 600f),
            label = "pullFill",
        )
        val colours = MaterialTheme.colorScheme
        val ring = colours.primary
        val track = colours.outlineVariant
        val disc = androidx.compose.ui.graphics.lerp(colours.surfaceContainerHighest, colours.primary, fill)
        val tint = androidx.compose.ui.graphics.lerp(colours.onSurfaceVariant, colours.onPrimary, fill)
        Column(
            modifier = modifier
                .align(if (pullingDown) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(vertical = 80.dp)
                .offset {
                    IntOffset(
                        x = 0,
                        y = (fraction * PullToLoadDefaults.ContentOffsetMultiple * .5f).dp.roundToPx()
                    )
                }
                .graphicsLayer { alpha = (progress * 2.5f).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            @Composable
            fun labelText() {
                if (label != null) {
                    androidx.compose.material3.Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (armed) colours.primary else colours.onSurfaceVariant,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .graphicsLayer { alpha = progress },
                    )
                }
            }
            if (!pullingDown) labelText()
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(48.dp)
                    .drawBehind {
                        val stroke = 3.dp.toPx()
                        val inset = stroke / 2
                        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                        val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                        drawArc(
                            ring, -90f, 360f * progress, false, topLeft, arcSize,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        )
                        drawCircle(disc, radius = size.minDimension / 2 - stroke - 2.dp.toPx())
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            val grow = 0.7f + 0.3f * progress + 0.15f * fill * (1f - fill) * 4f
                            scaleX = grow
                            scaleY = grow
                        },
                )
            }
            if (pullingDown) labelText()
        }
    }
}
