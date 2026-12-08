package me.ash.reader.brief.feeds.add

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/**
 * Lede (owner, 8 Dec): one set of shapes and fills for every Add feeds page, so the three looks are each
 * themselves there as on the rest of the app (the pages had fixed corners and fills):
 *  - Expressive: soft filled boxes with round corners and pill buttons;
 *  - Classic: thin outlined boxes, no fill, small corners;
 *  - E-ink: ink outlines on paper, square-ish corners, no colour.
 * Glass (Expressive) keeps its frosted fill with a light edge.
 */
internal object AddLook {
    val paper get() = BriefStyle.paper
    val classic get() = !paper && BriefStyle.design == DesignStyle.Classic

    /** The corner for a box drawn with [expressive] dp in Expressive. */
    fun r(expressive: Int) = RoundedCornerShape((if (paper) minOf(expressive, 4) else if (classic) minOf(expressive, 8) else expressive).dp)

    /** A pill in Expressive; a small-cornered box in Classic and E-ink. */
    val pill: RoundedCornerShape get() = if (paper) RoundedCornerShape(4.dp) else if (classic) RoundedCornerShape(8.dp) else RoundedCornerShape(50)
}

/** The fill of a box on these pages ([tonal] in Expressive; none in Classic and E-ink, which outline it). */
@Composable
internal fun addFill(tonal: Color = MaterialTheme.colorScheme.surfaceContainerHigh): Color = when {
    AddLook.paper || AddLook.classic -> Color.Transparent
    BriefStyle.glass -> tonal.copy(alpha = 0.55f)
    else -> tonal
}

/** The outline of a box on these pages: ink in E-ink, a hairline in Classic, a light edge with glass, none otherwise. */
@Composable
internal fun addBorder(): BorderStroke? = when {
    AddLook.paper -> BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
    AddLook.classic -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    BriefStyle.glass -> BorderStroke(1.dp, Color.White.copy(alpha = if (MaterialTheme.colorScheme.surface.red + MaterialTheme.colorScheme.surface.green + MaterialTheme.colorScheme.surface.blue < 1.5f) 0.10f else 0.45f))
    else -> null
}

/** [shape] clipped, filled and outlined the way the look in use draws a box. */
@Composable
internal fun Modifier.addTile(shape: Shape, tonal: Color = MaterialTheme.colorScheme.surfaceContainerHigh): Modifier {
    val b = addBorder()
    return clip(shape).background(addFill(tonal)).then(if (b != null) Modifier.border(b, shape) else Modifier)
}
