package me.ash.reader.brief.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import android.os.SystemClock

/**
 * Lede (owner, 21 Dec, design round 5, board 6 pick A): a short list of choices drops from the settings row that was
 * tapped, as a menu in the app's menu look, instead of a sheet rising from the bottom. Long lists, and choices with a
 * picture or a line of explanation, keep the sheet. A row notes where it is when tapped ([PickAnchor]); the picker
 * that opens right after uses that spot.
 */
object PickAnchor {
    private var bounds: Rect? = null
    private var at = 0L

    fun note(b: Rect?) { bounds = b; at = SystemClock.uptimeMillis() }

    /** The row tapped a moment ago, or null (then the picker is a sheet, as before). */
    fun fresh(): Rect? = bounds?.takeIf { SystemClock.uptimeMillis() - at < 700 }

    const val MaxChoices = 5
}

@Composable
fun PickMenu(anchor: Rect, choices: List<Choice>, onDismiss: () -> Unit) {
    val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
    val side = with(LocalDensity.current) { 16.dp.roundToPx() }
    val provider = remember(anchor) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val x = (anchor.right.toInt() - side - popupContentSize.width).coerceIn(side, (windowSize.width - popupContentSize.width - side).coerceAtLeast(side))
                val below = anchor.bottom.toInt() - gap * 2
                val y = if (below + popupContentSize.height <= windowSize.height - side) below else (anchor.top.toInt() - popupContentSize.height + gap * 2).coerceAtLeast(side)
                return IntOffset(x, y)
            }
        }
    }
    val paper = BriefStyle.paper
    val classic = BriefStyle.design == DesignStyle.Classic && !paper
    val scheme = MaterialTheme.colorScheme
    Popup(popupPositionProvider = provider, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Surface(
            shape = RoundedCornerShape(if (paper) 2.dp else if (classic) 4.dp else 20.dp),
            color = if (paper) scheme.surface else scheme.surfaceContainerHigh,
            border = if (paper) BorderStroke(1.dp, scheme.onSurface) else if (classic || me.ash.reader.brief.ui.glass.glassActive()) BorderStroke(0.5.dp, scheme.outlineVariant) else null,
            shadowElevation = if (paper) 0.dp else 6.dp,
        ) {
            Column(Modifier.widthIn(min = 180.dp, max = 300.dp).width(IntrinsicSize.Max).padding(vertical = 4.dp)) {
                choices.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { LedeHaptics.tick(); c.onClick(); onDismiss() }.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(c.text, style = (c.style ?: MaterialTheme.typography.bodyLarge), fontWeight = if (c.selected) FontWeight.SemiBold else null, modifier = Modifier.weight(1f))
                        if (c.selected) { Spacer(Modifier.width(12.dp)); Icon(Icons.Outlined.Check, contentDescription = "Chosen", modifier = Modifier.size(18.dp), tint = scheme.primary) }
                    }
                }
            }
        }
    }
}
