package me.ash.reader.brief.motion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Lede (8 Dec motion batch): page dots whose current dot stretches like rubber toward the next one
 * as the page moves and snaps in when it lands, after TKRubberIndicator by TBXark (MIT). It
 * follows the finger: [position] is the pager's page plus its offset. The leading edge runs ahead
 * in the first half of the move and the trailing edge catches up in the second, and the dot gets a
 * little thinner while it is stretched, as TKRubberIndicator's does. With App animations off the
 * dot simply jumps.
 */
@Composable
fun RubberDots(position: () -> Float, count: Int, active: Color, idle: Color, modifier: Modifier = Modifier) {
    val dot = 8.dp
    val gap = 6.dp
    val wide = 24.dp
    Canvas(modifier.width(wide + (dot + gap) * (count - 1)).height(dot)) {
        val d = dot.toPx()
        val g = gap.toPx()
        val wd = wide.toPx()
        val step = d + g
        val p = position().coerceIn(0f, (count - 1).toFloat())
        val i = floor(p).toInt()
        val f = if (LedeMotion.factor == 0f) (if (p - i >= 0.5f) 1f else 0f) else p - i
        // Where each idle dot sits: the wide current one pushes the dots after it to the right.
        val slot = if (f >= 0.5f) i + 1 else i
        for (k in 0 until count) {
            if (k == slot) continue
            drawRoundRect(idle, Offset(k * step + (if (k > slot) wd - d else 0f), 0f), Size(d, d), CornerRadius(d / 2f))
        }
        // The rubber dot: from the current page's slot to the next one's.
        val from = i * step
        val to = min(i + 1, count - 1) * step
        val start = from + (to - from) * max(0f, (f - 0.5f) * 2f)
        val end = from + wd + (to - from) * min(1f, f * 2f)
        val stretch = ((end - start) - wd) / step
        val h = d * (1f - 0.25f * stretch.coerceIn(0f, 1f))
        drawRoundRect(active, Offset(start, (d - h) / 2f), Size(end - start, h), CornerRadius(h / 2f))
    }
}
