package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lede (8 Dec motion batch): the elastic pull to sync (Advanced settings → Motion → Pull to sync),
 * ported from DGElasticPullToRefresh by Danil Gontovnik (MIT).
 *
 * While pulling, the top of the screen fills with the app colour and its lower edge bulges toward
 * the middle like a stretched sheet of liquid: DGElastic's seven control points (l3 l2 l1 c r1 r2
 * r3), with the wave `min(height / 3 × 1.6, 70)` tall and the centre point 1.36 × the wave below
 * the base. On release the edge snaps flat and wobbles to the loading height (50) on a spring with
 * damping 0.43 in about 0.9 s, as in its `animateBounce`, and a spinner turns in it until the sync
 * ends.
 */
@Composable
fun BoxScope.ElasticPull(pull: Float, syncing: Boolean, color: Color, onColor: Color) {
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.getTop(density).toFloat()
    val pullPx = with(density) { pull * me.ash.reader.ui.page.home.reading.PullToLoadDefaults.ContentOffsetMultiple.dp.toPx() }
    val currentPull by rememberUpdatedState(pullPx)
    val loadingH = with(density) { 50.dp.toPx() }
    val maxWave = with(density) { 70.dp.toPx() }
    val held = remember { Animatable(if (syncing) loadingH else 0f) }
    LaunchedEffect(syncing) {
        if (syncing) {
            held.snapTo(max(currentPull, held.value))
            held.animateTo(loadingH, spring(dampingRatio = LedeMotion.bounce(0.43f), stiffness = 220f))
        } else if (held.value > 0f) {
            kotlinx.coroutines.delay((600 * LedeMotion.factor).toLong()) // let the spinner finish its turn
            held.animateTo(0f, tween(300))
        }
    }
    val holding = syncing || held.value > 0.5f
    val height = if (holding) held.value else pullPx
    if (height <= 0.5f) return
    Canvas(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(with(density) { (top + max(height, pullPx) * 1.4f + maxWave).toDp() })) {
        val w = size.width
        val path = Path()
        if (holding) {
            path.moveTo(0f, 0f); path.lineTo(w, 0f); path.lineTo(w, top + height); path.lineTo(0f, top + height); path.close()
        } else {
            val wave = min(height / 3f * 1.6f, maxWave)
            val base = top + height - wave
            val x = w / 2f // the finger's x in DGElastic; here always the middle
            val minLeft = min((x - w / 2f) * 0.28f, 0f)
            val maxRight = max(w + (x - w / 2f) * 0.28f, w)
            val leftW = x - minLeft
            val rightW = maxRight - x
            val c = Offset(x, base + wave * 1.36f)
            val l1 = Offset(minLeft + leftW * 0.71f, base + wave * 0.64f)
            val l2 = Offset(minLeft + leftW * 0.44f, base)
            val l3 = Offset(minLeft, base)
            val r1 = Offset(maxRight - rightW * 0.71f, base + wave * 0.64f)
            val r2 = Offset(maxRight - rightW * 0.44f, base)
            val r3 = Offset(maxRight, base)
            path.moveTo(0f, 0f)
            path.lineTo(0f, l3.y)
            path.cubicTo(l3.x, l3.y, l2.x, l2.y, l1.x, l1.y)
            path.cubicTo(c.x, c.y, r1.x, r1.y, r1.x, r1.y)
            path.cubicTo(r1.x, r1.y, r2.x, r2.y, r3.x, r3.y)
            path.lineTo(w, 0f)
            path.close()
        }
        drawPath(path, color)
    }
    // The loading view sits in the middle of the coloured band (DGElastic's layoutLoadingView).
    val spinner = with(density) { 26.dp.toPx() }
    val y = top + (height - spinner) / 2f
    Box(
        Modifier.align(Alignment.TopCenter)
            .offset { IntOffset(0, y.roundToInt()) }
            .size(26.dp)
            .graphicsLayer { alpha = ((height - spinner * 0.6f) / spinner).coerceIn(0f, 1f) },
    ) {
        if (syncing) CircularProgressIndicator(Modifier.size(26.dp), color = onColor, strokeWidth = 2.5.dp)
        else CircularProgressIndicator(progress = { (pull).coerceIn(0f, 1f) }, modifier = Modifier.size(26.dp), color = onColor, strokeWidth = 2.5.dp, trackColor = onColor.copy(alpha = 0.25f))
    }
}
