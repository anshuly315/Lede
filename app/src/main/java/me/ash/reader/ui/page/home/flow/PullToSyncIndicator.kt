package me.ash.reader.ui.page.home.flow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CircularProgressIndicator // Brief You
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.shape.CircleShape // Brief You
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.BriefStyle // Brief You
import me.ash.reader.brief.motion.ElasticPull // Brief You (Lede, 8 Dec motion batch)
import me.ash.reader.brief.ui.style.DesignStyle // Brief You
import me.ash.reader.ui.page.home.reading.PullToLoadDefaults
import me.ash.reader.ui.page.home.reading.PullToLoadState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoxScope.PullToSyncIndicator(
    pullToLoadState: PullToLoadState,
    modifier: Modifier = Modifier,
    isSyncing: Boolean,
) {
    val hapticFeedback = LocalHapticFeedback.current

    val animateOffsetFraction = remember { Animatable(if (isSyncing) 1f else 0f) }
    val animateAlpha = remember { Animatable(if (isSyncing) 1f else 0f) }
    val animateScale = remember { Animatable(if (isSyncing) 1f else .2f) }

    val progressFlow = remember(pullToLoadState) { snapshotFlow { pullToLoadState.progress } }

    val offsetFractionFlow =
        remember(pullToLoadState) { snapshotFlow { pullToLoadState.offsetFraction } }

    var showIndeterminateIndicator by remember { mutableStateOf(isSyncing) }

    val isSyncingFlow = snapshotFlow { isSyncing }

    val offsetSpec = remember {
        spring<Float>(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(Spring.DampingRatioMediumBouncy)
        )
    }

    val scaleSpec = remember {
        spring<Float>(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(Spring.DampingRatioMediumBouncy)
        )
    }

    val alphaSpec = remember {
        spring<Float>(
            stiffness = Spring.StiffnessMediumLow,
            dampingRatio = Spring.DampingRatioNoBouncy
        )
    }

    LaunchedEffect(isSyncingFlow) {
        isSyncingFlow.collect { isSyncing ->
            if (isSyncing) {
                showIndeterminateIndicator = true
                animateAlpha.snapTo(1f)
                animateScale.snapTo(1f)
                launch {
                    animateOffsetFraction.animateTo(0f, offsetSpec)
                }
            } else {
                if (showIndeterminateIndicator) kotlinx.coroutines.delay(600) // Lede: let the signal glow once first
                animateAlpha.animateTo(0f, alphaSpec)
                animateScale.snapTo(0f)
                showIndeterminateIndicator = false
            }
        }
    }

    LaunchedEffect(progressFlow) {
        progressFlow.collect { progress ->
            if (!showIndeterminateIndicator) {
                animateScale.snapTo(progress.fastCoerceAtMost(1f))
                animateAlpha.snapTo(progress.fastCoerceAtMost(1f))
            }
        }
    }

    LaunchedEffect(offsetFractionFlow) {
        offsetFractionFlow.collect {
            if (!showIndeterminateIndicator) {
                animateOffsetFraction.snapTo(it.fastCoerceAtMost(3f))
            }
        }
    }

    LaunchedEffect(progressFlow) {
        progressFlow.map { it > 1f }.distinctUntilChanged().collect {
            if (it && !showIndeterminateIndicator) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
        }
    }


    // Brief You (Lede, 9 Dec, #35): ticks that tighten as the pull nears the point where it syncs.
    LaunchedEffect(progressFlow) { // Brief You
        progressFlow.collect { if (!showIndeterminateIndicator) me.ash.reader.brief.motion.GestureHaptics.resist(it) } // Brief You
    } // Brief You

    val fraction by remember { derivedStateOf { animateOffsetFraction.value } }
    // Brief You: Classic Material 3 gets the plain round indicator, Expressive keeps the turning shape.


    // Lede: on the article lists (Unread, All, Starred) the indicator follows the look: a turning
    // Expressive shape, a plain Material circle on Classic, a frosted disc with glass, and a still,
    // stepped ring on e-ink (no motion to smear the screen). The Feeds page keeps the Lede logo.
    val failed = me.ash.reader.brief.app.SyncStatus.failed
    val place = modifier
        .statusBarsPadding()
        .padding(top = 72.dp)
        .align(Alignment.TopCenter)
        .offset { IntOffset(x = 0, y = (fraction * PullToLoadDefaults.ContentOffsetMultiple).dp.roundToPx()) }
        .graphicsLayer {
            this.alpha = animateAlpha.value
            this.scaleX = animateScale.value
            this.scaleY = animateScale.value
        }
    val colours = MaterialTheme.colorScheme
    val tint = if (failed) colours.error else colours.primary
    val pull = { fraction.coerceIn(0f, 1f) }
    when {
        me.ash.reader.brief.motion.MotionExtras.pull == me.ash.reader.brief.motion.PullStyle.Elastic && !BriefStyle.paper -> // Brief You (Lede, 8 Dec motion batch): elastic pull
            ElasticPull(pull = fraction, syncing = showIndeterminateIndicator, color = tint, onColor = if (failed) colours.onError else colours.onPrimary) // Brief You
        BriefStyle.paper -> Box(
            place.size(40.dp)
                .background(colours.surface, androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                .border(1.5.dp, colours.onSurface, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // Eight ticks, filled with the pull and stepping round once a second while it syncs.
            var step by remember { mutableStateOf(0) }
            LaunchedEffect(showIndeterminateIndicator) {
                while (showIndeterminateIndicator) { kotlinx.coroutines.delay(1000); step = (step + 1) % 8 }
            }
            androidx.compose.foundation.Canvas(Modifier.size(26.dp)) {
                val filled = if (showIndeterminateIndicator) -1 else (pull() * 8).toInt()
                for (i in 0 until 8) {
                    val on = if (showIndeterminateIndicator) i == step || i == (step + 7) % 8 else i < filled
                    val a = Math.toRadians(i * 45.0 - 90.0)
                    val r1 = size.minDimension * 0.22f
                    val r2 = size.minDimension * 0.48f
                    val c = center
                    drawLine(
                        if (on) colours.onSurface else colours.onSurface.copy(alpha = 0.25f),
                        androidx.compose.ui.geometry.Offset(c.x + r1 * Math.cos(a).toFloat(), c.y + r1 * Math.sin(a).toFloat()),
                        androidx.compose.ui.geometry.Offset(c.x + r2 * Math.cos(a).toFloat(), c.y + r2 * Math.sin(a).toFloat()),
                        strokeWidth = 3.dp.toPx(),
                    )
                }
            }
        }
        BriefStyle.glass -> Surface(
            modifier = place.size(44.dp),
            shape = CircleShape,
            color = colours.surface.copy(alpha = 0.55f),
            border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f)),
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (showIndeterminateIndicator) CircularProgressIndicator(Modifier.size(24.dp), color = tint, strokeWidth = 2.5.dp)
                else CircularProgressIndicator(progress = pull, modifier = Modifier.size(24.dp), color = tint, strokeWidth = 2.5.dp, trackColor = tint.copy(alpha = 0.15f))
            }
        }
        BriefStyle.design == DesignStyle.Expressive -> Surface(
            modifier = place.size(48.dp),
            shape = CircleShape,
            color = colours.primaryContainer,
            shadowElevation = 3.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                val c = if (failed) colours.error else colours.onPrimaryContainer
                if (showIndeterminateIndicator) LoadingIndicator(Modifier.size(38.dp), color = c)
                else LoadingIndicator(progress = pull, modifier = Modifier.size(38.dp), color = c)
            }
        }
        else -> Surface(
            modifier = place.size(40.dp),
            shape = CircleShape,
            color = colours.surfaceContainerHigh,
            shadowElevation = 3.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (showIndeterminateIndicator) CircularProgressIndicator(Modifier.size(22.dp), color = tint, strokeWidth = 2.5.dp)
                else CircularProgressIndicator(progress = pull, modifier = Modifier.size(22.dp), color = tint, strokeWidth = 2.5.dp, trackColor = tint.copy(alpha = 0.15f))
            }
        }
    }
}
