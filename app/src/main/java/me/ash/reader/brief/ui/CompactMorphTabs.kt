package me.ash.reader.brief.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Lede: one tab of the compact bar. */
class CompactTab(val name: String, val icon: ImageVector, val iconSelected: ImageVector)

/**
 * Lede: the compact bar's tabs, all driven by ONE animated position. Each tab's width (icon, plus
 * its name opening beside it), its name's fade and the pill under it are worked out from that same
 * value in the same frame, so the pill, the opening name and the neighbours moving aside can never
 * fall out of step: the pill used to be animated on its own and the tabs on theirs, and they met
 * late (the jerk and lag the owner saw). Glide is critically damped; Spring settles with a little give.
 */
@Composable
fun CompactMorphTabs(
    tabs: List<CompactTab>,
    selected: Int,
    pillColor: Color,
    selectedContent: Color,
    content: Color,
    labelStyle: TextStyle,
    labelGap: Dp,
    pillShapeRadius: Dp,
    onPick: (Int) -> Unit,
) {
    val spring = me.ash.reader.brief.ui.style.BriefStyle.barMotion == me.ash.reader.brief.ui.style.BarMotion.SolCube
    val pos by animateFloatAsState(
        selected.toFloat(),
        if (spring) spring(dampingRatio = 0.72f, stiffness = 520f) else spring(dampingRatio = 1f, stiffness = 700f),
        label = "compactTabs",
    )
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelWidths = remember(tabs, labelStyle) { tabs.map { with(density) { measurer.measure(it.name, labelStyle).size.width.toDp() } } }
    val iconWidth = 48.dp
    val gap = 4.dp
    // How open each tab is (1 = the picked one), from the shared position.
    fun open(i: Int) = (1f - abs(pos - i)).coerceIn(0f, 1f)
    fun width(i: Int): Dp = iconWidth + (labelWidths[i] + labelGap + 12.dp) * open(i)
    val left = FloatArray(tabs.size)
    var x = 0.dp
    tabs.indices.forEach { i -> left[i] = x.value; x += width(i) + gap }
    // The pill: between the two tabs around the position, same frame as the widths.
    val a = pos.toInt().coerceIn(0, tabs.lastIndex)
    val b = (a + 1).coerceAtMost(tabs.lastIndex)
    val f = (pos - a).coerceIn(0f, 1f)
    val pillLeft = left[a] + (left[b] - left[a]) * f
    val pillWidth = width(a).value + (width(b).value - width(a).value) * f
    Box(
        Modifier.height((compactBarHeight() - 8f).dp).drawBehind { // Lede: follows the Thickness slider
            drawRoundRect(
                pillColor,
                topLeft = Offset(pillLeft.dp.toPx(), 0f),
                size = Size(pillWidth.dp.toPx(), size.height),
                cornerRadius = CornerRadius(pillShapeRadius.toPx().coerceAtMost(size.height / 2f)),
            )
        },
    ) {
        tabs.forEachIndexed { i, tab ->
            val o = open(i)
            Row(
                Modifier
                    .offset(x = left[i].dp)
                    .width(width(i))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(pillShapeRadius))
                    // Lede: picked the moment the finger touches it (a click waits for the finger to lift).
                    .pointerInput(i) { detectTapGestures(onPress = { onPick(i) }) }
                    .semantics { role = Role.Tab; this.selected = i == selected; onClick { onPick(i); true } },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(iconWidth - labelGap * 0f).padding(start = 0.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        if (o > 0.5f) tab.iconSelected else tab.icon,
                        contentDescription = tab.name,
                        tint = lerp(content, selectedContent, o),
                    )
                }
                if (o > 0.01f) {
                    Spacer(Modifier.width(labelGap))
                    Text(
                        tab.name,
                        style = labelStyle,
                        color = selectedContent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(end = 12.dp).graphicsLayer { alpha = o * o },
                    )
                }
            }
        }
        // The row's own width, for the bar around it.
        Spacer(Modifier.width(x - gap).height(1.dp))
    }
}
