package me.ash.reader.brief.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Brief You's connected lists, one design everywhere: rows rounded big on the group's outside and
 * small between them, a small gap apart. Lists on pages and sheets use the big corners; lists
 * nested inside something smaller (a dialog, a card) use the nested ones.
 */
object Group {
    // Brief You: Classic Material 3 (Color & Style > Design style) uses smaller corners everywhere.
    private val classic get() = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    // Lede (design system, 9 Dec): E-ink is nearly square, like its dialogs, sheets and menus (PaperShapes).
    private val paper get() = me.ash.reader.brief.ui.style.BriefStyle.paper
    val Outer get() = if (paper) 4.dp else if (classic) 8.dp else 24.dp
    val Inner get() = if (paper) 2.dp else if (classic) 2.dp else 6.dp
    /** The space between two rows (draw each row with half of it above and below). */
    val Gap = 3.dp
    val NestedOuter get() = if (paper) 4.dp else if (classic) 6.dp else 16.dp
    val NestedInner get() = if (paper) 2.dp else if (classic) 2.dp else 4.dp
}

/**
 * The app's corner sizes, one scale for everything: inner joins of a group, pictures and small
 * cards, cards and groups, tiles and heroes, banners. Buttons, chips and pills are fully round.
 */
object Corner {
    // Brief You: Classic Material 3 uses smaller corners than Material Expressive (Color & Style > Design style).
    private val classic get() = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    // Lede (design system, 9 Dec): E-ink gets its own nearly square steps (see LEDE_DESIGN_SYSTEM.md §4).
    private val paper get() = me.ash.reader.brief.ui.style.BriefStyle.paper
    val Inner get() = if (paper) 2.dp else if (classic) 2.dp else 6.dp
    /** Small labels on pictures, hint boxes, the video length badge. */
    val Badge get() = if (paper) 2.dp else if (classic) 4.dp else 8.dp
    /** Every 40 dp icon tile (a circle in Classic). */
    val IconTile get() = if (paper) 2.dp else if (classic) 20.dp else 14.dp
    val Small get() = if (paper) 4.dp else if (classic) 6.dp else 16.dp
    val Card get() = if (paper) 4.dp else if (classic) 8.dp else 24.dp
    val Tile get() = if (paper) 6.dp else if (classic) 10.dp else 28.dp
    val Banner get() = if (paper) 6.dp else if (classic) 12.dp else 32.dp
    /** Pills and round buttons. */
    val Full = RoundedCornerShape(50)
    /** Lede (owner, 11 Dec): a pill or round button that turns nearly square in E-ink ([Inner]); [Full] in the other looks. */
    val Pill: androidx.compose.ui.graphics.Shape get() = if (paper) RoundedCornerShape(Inner) else Full
    /**
     * Lede (design system, phase 3): a list row's or tile's corner. Expressive keeps the row's own value
     * ([expressive]); Classic is 6 dp and E-ink nearly square ([eink], 4 dp; 2 dp for small thumbnails).
     */
    fun row(expressive: Dp, eink: Dp = 4.dp): Dp = if (paper) eink else if (classic) 6.dp else expressive
}

/** The shape of row [index] of [count] in a connected list. */
fun groupShape(index: Int, count: Int, outer: Dp = Group.Outer, inner: Dp = Group.Inner): RoundedCornerShape {
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** The same for a list nested in something smaller (a dialog, a card). */
fun nestedGroupShape(index: Int, count: Int): RoundedCornerShape =
    groupShape(index, count, Group.NestedOuter, Group.NestedInner)
