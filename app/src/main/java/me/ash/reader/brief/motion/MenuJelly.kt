package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch

/**
 * Lede (owner, 6 Dec): every dropdown menu opens with the hold menu's jelly (after Zenith's
 * PopupJelly, see HoldMenu.kt): it grows from its corner, stretches a little too far, then settles
 * with a wobble. Follows the motion setting: with motion off the menu just appears.
 */
@Composable
fun Modifier.menuJelly(expanded: Boolean, origin: TransformOrigin = TransformOrigin(1f, 0f)): Modifier {
    val grow = remember { Animatable(1f) }
    val squash = remember { Animatable(1f) }
    LaunchedEffect(expanded) {
        if (!expanded || !HoldMenu.enabled || !me.ash.reader.brief.ui.style.LedeMotion.bouncy) return@LaunchedEffect // Lede (8 Dec): the wobble is Expressive's
        grow.snapTo(0.72f)
        squash.snapTo(0.9f)
        launch { grow.animateTo(1f, spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.42f), stiffness = 340f)) }
        launch { squash.animateTo(1f, spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.34f), stiffness = 260f)) }
    }
    return this.graphicsLayer {
        transformOrigin = origin
        scaleY = grow.value * (2f - squash.value) // taller while it is narrower, and the other way round
        scaleX = grow.value * squash.value.coerceAtLeast(0.6f) + (1f - grow.value) * 0.2f
        alpha = ((grow.value - 0.72f) / 0.2f).coerceIn(0f, 1f)
    }
}
