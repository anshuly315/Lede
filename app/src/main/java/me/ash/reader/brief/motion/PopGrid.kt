package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (9 Dec, owner's pick from the fantastic-ios-animation left-outs): a grid whose tiles spring
 * up one after another, after PopMenu by CaliCastle (MIT): each item rises from below, small and
 * clear, with a springy settle, the next a moment later (PopMenu's `animationDelay`, 0.04 s here).
 * Runs once when the tile first shows; with App animations off the tiles are simply there.
 */
@Composable
fun Modifier.popIn(index: Int): Modifier {
    val p = remember { Animatable(if (LedeMotion.factor <= 0f) 1f else 0f) }
    val rise = with(LocalDensity.current) { 28.dp.toPx() }
    LaunchedEffect(Unit) {
        if (p.value >= 1f) return@LaunchedEffect
        delay((index * 40 * LedeMotion.factor).toLong())
        p.animateTo(1f, spring(dampingRatio = LedeMotion.bounce(0.6f), stiffness = 380f))
    }
    return graphicsLayer {
        val v = p.value
        val s = 0.5f + 0.5f * v
        scaleX = s; scaleY = s
        translationY = (1f - v) * rise
        alpha = v.coerceIn(0f, 1f)
    }
}
