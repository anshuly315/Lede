package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (9 Dec, owner's pick from the fantastic-ios-animation left-outs): a title that melts into
 * the next one when it changes (Unread → Starred, a folder's name…), after TOMSMorphingLabel and
 * LTMorphingLabel's "Evaporate" (MIT): the old words rise a little, blur and fade while the new ones
 * come up out of a blur into focus. 0.55 s. Blur needs Android 12; before that it only fades and moves.
 * With App animations off, or on E-ink, the title simply changes.
 */
@Composable
fun MorphingText(text: String, content: @Composable (String) -> Unit) {
    if (LedeMotion.factor == 0f || me.ash.reader.brief.ui.style.LedeMotion.still) { content(text); return }
    var shown by remember { mutableStateOf(text) }
    var old by remember { mutableStateOf<String?>(null) }
    val p = remember { Animatable(1f) }
    LaunchedEffect(text) {
        if (text != shown) {
            old = shown
            shown = text
            p.snapTo(0f)
            p.animateTo(1f, tween(me.ash.reader.brief.ui.LedeDuration.Long, easing = FastOutSlowInEasing))
            old = null
        }
    }
    Box {
        old?.let { previous ->
            val k = p.value
            Box(Modifier.graphicsLayer { alpha = (1f - k * 1.6f).coerceIn(0f, 1f); translationY = -10.dp.toPx() * k }.blur((12f * k).dp)) { content(previous) }
        }
        val k = p.value
        Box(Modifier.graphicsLayer { alpha = ((k - 0.2f) / 0.8f).coerceIn(0f, 1f); translationY = 10.dp.toPx() * (1f - k) }.blur((12f * (1f - k)).dp)) { content(shown) }
    }
}
