package me.ash.reader.brief.ui

import me.ash.reader.brief.ui.drawGlowRect
import me.ash.reader.brief.motion.tabIconMotion
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlinx.coroutines.launch
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import me.ash.reader.brief.ui.style.BarFeel
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion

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
    // Lede (owner, 12 Dec): the motion follows the style (BriefStyle.barFeel): Spring (Expressive), Glide
    // (Classic) or none at all (E-ink, App animations Off), where the pill and names snap to the tab.
    val feel = BriefStyle.barFeel()
    val spring = feel == BarFeel.Spring
    val still = feel == BarFeel.Still
    val paper = BriefStyle.paper
    val glowColor = MaterialTheme.colorScheme.primary // Brief You (Lede)
    // Lede (owner, 12 Dec): E-ink: a square ink outline round the picked tab, no fill.
    val ringColor = if (paper) MaterialTheme.colorScheme.onSurface else SelectedLook.ring(true)
    val motion: AnimationSpec<Float> = if (still) androidx.compose.animation.core.snap() else if (spring) spring<Float>(dampingRatio = LedeMotion.bounce(0.62f), stiffness = 520f) else spring<Float>(dampingRatio = 1f, stiffness = 700f)
    // Lede: one position for the pill, which a finger can also drag along the bar (it lands on the
    // nearest tab when the finger lifts), so a swipe over the bar moves the pill and not the page.
    val anim = remember { Animatable(selected.toFloat()) }
    val dragging = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(selected) { if (!dragging.value) anim.animateTo(selected.toFloat(), motion) }
    val pos = anim.value
    val centres = remember(tabs.size) { FloatArray(tabs.size) } // each tab's centre (px) as last drawn
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun posAt(x: Float): Float {
        if (x <= centres.first()) return 0f
        if (x >= centres.last()) return tabs.lastIndex.toFloat()
        for (k in 0 until tabs.lastIndex) {
            val x0 = centres[k]; val x1 = centres[k + 1]
            if (x in x0..x1) return k + (x - x0) / (x1 - x0).coerceAtLeast(1f)
        }
        return pos
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelWidths = remember(tabs, labelStyle) { tabs.map { with(density) { measurer.measure(it.name, labelStyle).size.width.toDp() } } }
    val iconWidth = 48.dp
    val gap = 4.dp
    // How open each tab is (1 = the picked one), from the shared position.
    fun open(i: Int) = (1f - abs(pos - i)).coerceIn(0f, 1f)
    // Lede (owner, 6 Dec evening): every tab opens to the same width (the longest name), so the bar
    // keeps one width and the pill ends the same distance from the left and the right edge.
    val longest = labelWidths.maxOrNull() ?: 0.dp
    fun width(i: Int): Dp = iconWidth + (longest + labelGap + 12.dp) * open(i)
    fun lead(i: Int): Dp = (longest - labelWidths[i]) / 2 * open(i) // centres a shorter name's icon and name in the pill
    val left = FloatArray(tabs.size)
    var x = 0.dp
    tabs.indices.forEach { i -> left[i] = x.value; x += width(i) + gap }
    // The pill: between the two tabs around the position, same frame as the widths.
    val a = pos.toInt().coerceIn(0, tabs.lastIndex)
    val b = (a + 1).coerceAtMost(tabs.lastIndex)
    val f = (pos - a).coerceIn(0f, 1f)
    val pillLeft = left[a] + (left[b] - left[a]) * f
    val pillWidth = width(a).value + (width(b).value - width(a).value) * f
    with(density) { tabs.indices.forEach { i -> centres[i] = (left[i].dp + width(i) / 2).toPx() } }
    Box(
        Modifier.height((compactBarHeight() - 8f).dp)
            .pointerInput(tabs.size) {
                var x = 0f
                var near = -1 // Lede (9 Dec, #40): a light tick each time the finger slides onto another tab
                fun tickAt(p: Float) { val n = kotlin.math.round(p).toInt(); if (n != near) { if (near >= 0) LedeHaptics.tick(); near = n } }
                detectHorizontalDragGestures(
                    // Lede (12 Dec): with no motion the pill hops from tab to tab under the finger instead of sliding.
                    onDragStart = { o -> dragging.value = true; x = o.x; near = -1; tickAt(posAt(x)); scope.launch { anim.snapTo(if (still) kotlin.math.round(posAt(x)) else posAt(x)) } },
                    onHorizontalDrag = { change, dx -> change.consume(); x += dx; tickAt(posAt(x)); scope.launch { anim.snapTo(if (still) kotlin.math.round(posAt(x)) else posAt(x)) } },
                    onDragEnd = {
                        val i = kotlin.math.round(anim.value).toInt().coerceIn(0, tabs.lastIndex)
                        dragging.value = false
                        scope.launch { anim.animateTo(i.toFloat(), motion) }
                        onPick(i)
                    },
                    onDragCancel = { dragging.value = false; scope.launch { anim.animateTo(selected.toFloat(), motion) } },
                )
            }
            .drawBehind { // Lede: follows the Thickness slider
            // Lede (owner, 9 Dec): the shared glass-piece glow (Bottom bar → Look → Glow and Glow size)
            if (!paper) drawGlowRect(Offset(pillLeft.dp.toPx(), 0f), Size(pillWidth.dp.toPx(), size.height), pillShapeRadius.toPx(), glowColor, GlassPiece.glow / 100f, if (dragging.value) 1f else 0f)
            if (!paper) drawRoundRect(
                pillColor,
                topLeft = Offset(pillLeft.dp.toPx(), 0f),
                size = Size(pillWidth.dp.toPx(), size.height),
                cornerRadius = CornerRadius(pillShapeRadius.toPx().coerceAtMost(size.height / 2f)),
            )
            run { // Lede (owner, 9 Dec): the shared selected ring (Selected.kt)
                val w = if (paper) 2.dp.toPx() else SelectedLook.Ring.toPx()
                drawRoundRect(
                    ringColor,
                    topLeft = Offset(pillLeft.dp.toPx() + w / 2, w / 2),
                    size = Size(pillWidth.dp.toPx() - w, size.height - w),
                    cornerRadius = CornerRadius((pillShapeRadius.toPx() - w / 2).coerceAtMost(size.height / 2f)),
                    style = Stroke(w),
                )
            }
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
                    .clearAndSetSemantics { contentDescription = tab.name; role = Role.Tab; this.selected = i == selected; onClick { onPick(i); true } }, // Lede (25 Dec): the icon and the open label both said the name
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(lead(i)))
                Box(Modifier.width(iconWidth), contentAlignment = Alignment.Center) {
                    Icon(
                        if (o > 0.5f) tab.iconSelected else tab.icon,
                        contentDescription = null,
                        tint = lerp(content, selectedContent, o),
                        modifier = Modifier.tabIconMotion(me.ash.reader.brief.motion.tabMoveAt(i), i == selected), // Lede (8 Dec motion batch)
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
