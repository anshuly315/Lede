package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.ui.LedeDuration

private val Decelerate = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f) // decelerate_cubic

/**
 * Lede (9 Dec, #24, after Material-Animations' sequential Slide transition set, lgvalle, MIT):
 * the reading page arrives in steps: the headline and byline slide up first, then the text, each
 * [step] 0.12 s after the one before, on the decelerate-cubic curve the sample uses. Runs once per
 * article ([key]); with App animations off everything is simply there.
 */
@Composable
fun Modifier.stepIn(step: Int, key: Any?): Modifier {
    val p = remember(key) { Animatable(if (LedeMotion.factor <= 0f) 1f else 0f) }
    val rise = with(LocalDensity.current) { 36.dp.toPx() }
    LaunchedEffect(key) {
        if (p.value >= 1f) return@LaunchedEffect
        delay((120L + step * 120L).times(LedeMotion.factor).toLong())
        p.animateTo(1f, tween(LedeDuration.Emphasized, easing = Decelerate))
    }
    return graphicsLayer {
        translationY = (1f - p.value) * rise
        alpha = p.value
    }
}
