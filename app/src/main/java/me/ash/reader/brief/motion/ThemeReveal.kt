package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.hypot
import kotlin.math.max
import androidx.compose.ui.geometry.Rect
import me.ash.reader.brief.ui.LedeDuration

/**
 * Lede (9 Dec, #21, after lgvalle's Material-Animations "circular reveal from touch point", MIT):
 * switching light and dark, or the theme colour, no longer flips the whole screen at once. The
 * last frame in the old look is kept as a picture, the app switches underneath, and the picture is
 * cut away by a circle that grows from where you last touched (the middle if nothing was touched)
 * until the new look covers the screen. App animations Off (or E-ink): the plain instant switch.
 *
 * Wraps the app's theme: [content] gets the dark value to use, which lags [dark] by one frame.
 */
@Composable
fun ThemeReveal(dark: Boolean, key: Any?, content: @Composable (dark: Boolean) -> Unit) {
    var shownDark by remember { mutableStateOf(dark) }
    var shownKey by remember { mutableStateOf(key) }
    var frozen by remember { mutableStateOf<ImageBitmap?>(null) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    val reveal = remember { Animatable(1f) }
    val layer = rememberGraphicsLayer()

    LaunchedEffect(dark, key) {
        if (dark == shownDark && key == shownKey) return@LaunchedEffect
        if (LedeMotion.factor <= 0f || layer.size == IntSize.Zero) {
            shownDark = dark; shownKey = key
            return@LaunchedEffect
        }
        val picture = runCatching { layer.toImageBitmap() }.getOrNull()
        origin = TapOrigin.recent()
        frozen = picture
        shownDark = dark; shownKey = key
        if (picture != null) {
            reveal.snapTo(0f)
            try {
                reveal.animateTo(1f, tween(LedeDuration.Long, easing = FastOutSlowInEasing))
            } finally {
                frozen = null
            }
        }
    }

    Box(
        Modifier.fillMaxSize().drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
            val old = frozen ?: return@drawWithContent
            val o = origin ?: center
            val far = max(
                max(hypot(o.x, o.y), hypot(size.width - o.x, o.y)),
                max(hypot(o.x, size.height - o.y), hypot(size.width - o.x, size.height - o.y)),
            )
            val r = far * reveal.value
            val hole = Path().apply {
                addOval(Rect(o, r))
            }
            clipPath(hole, ClipOp.Difference) { drawImage(old) }
        }
    ) { content(shownDark) }
}
