package me.ash.reader.brief.motion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints

/**
 * Lede (9 Dec, owner's pick from the fantastic-ios-animation left-outs): the hold menu's rows flip
 * in one after another from the menu's outer edge, after Yalantis' Context-Menu.iOS (Apache-2.0), whose
 * menu cells turn in about the vertical axis from 90° to flat, each a little after the one before,
 * and turn away again in reverse when it closes. [progress] is the menu's open progress (0..1);
 * [fromEnd] says which edge the rows hinge on. Used by HoldMenu when Advanced settings → Motion →
 * Hold menu is "Flip in".
 */
@Composable
fun FlipInColumn(progress: () -> Float, fromEnd: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val loose = Constraints(minWidth = constraints.minWidth, maxWidth = constraints.maxWidth)
        val placeables = measurables.map { it.measure(loose) }
        val w = maxOf(constraints.minWidth, placeables.maxOfOrNull { it.width } ?: 0)
        val h = placeables.sumOf { it.height }.coerceIn(constraints.minHeight, constraints.maxHeight)
        val n = placeables.size.coerceAtLeast(1)
        val stagger = 0.35f
        layout(w, h) {
            var y = 0
            placeables.forEachIndexed { i, p ->
                p.placeWithLayer(0, y) {
                    val t = progress() * (1f + stagger * (n - 1)) - stagger * i
                    val k = t.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(if (fromEnd) 1f else 0f, 0.5f)
                    rotationY = (1f - k) * (if (fromEnd) -90f else 90f)
                    cameraDistance = 10f * density
                    alpha = (k * 2f).coerceIn(0f, 1f)
                }
                y += p.height
            }
        }
    }
}
