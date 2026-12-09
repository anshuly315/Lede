package me.ash.reader.brief.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/*
 * Lede (adaptive UI, phase 2): the width and spacing tokens that change with the window.
 * They sit beside the fixed tokens of LEDE_DESIGN_SYSTEM.md (LedeSpace, Corner, …) and never
 * change anything in a Compact window: every phone held upright keeps today's values.
 */

/** How wide a kind of content may grow before it is centred instead of stretched. */
object LedeWidth {
    /** Article text: Read You's MediumContentWidth, unchanged. */
    val Reading = 600.dp
    /** Article text with the list hidden in two panes: Read You's ExpandedContentWidth. */
    val ReadingWide = 768.dp
    /** Story lists, Feeds, Discover, Front page in one pane. */
    val List = 640.dp
    /** Settings pages, Add feeds, Filters, Reading stats. */
    val Form = 720.dp
    /** Dialogs (InWindowAlertDialog's existing cap). */
    val Dialog = 560.dp
    /** Bottom sheets (Material's existing default). */
    val Sheet = 640.dp
    /** The Settings list beside its page, and the rail's list pane. */
    val SidePane = 400.dp
    /** The story list beside an article (was Material's 360 dp). */
    val ListPane = 400.dp
    /** …on very wide windows (1200 dp and up). */
    val ListPaneWide = 440.dp
    /** Navigation rail. */
    val Rail = 88.dp
    /** Discover and the Front page in two columns: their cap, and the content width they need first. */
    val TwoColumn = 1040.dp
    val TwoColumnMin = 960.dp
}

/**
 * Discover and the Front page, from the list's own width (beside the rail, if it shows): two
 * columns from 960 dp (a tablet on its side; an unfolded phone of about 860 dp stays one column),
 * and the side padding that centres the content at 1040 dp, or at 640 dp in one column.
 * On a phone the width is under 640 dp, so one column and no side padding, exactly as before.
 */
class LedePageColumns(val two: Boolean, val side: Dp)

fun ledePageColumns(width: Dp): LedePageColumns {
    val two = width >= LedeWidth.TwoColumnMin
    val cap = if (two) LedeWidth.TwoColumn else LedeWidth.List
    return LedePageColumns(two, ((width - cap) / 2).coerceAtLeast(0.dp))
}

/** Spacing that grows once from phone to wider windows, then stops (the width caps take over). */
object LedeAdaptiveSpace {
    /** Screen and sheet sides: 24 on phones (LedeSpace.Page), 32 wider. */
    val page: Dp @Composable @ReadOnlyComposable get() = if (LocalLedeWindow.current.isCompact) 24.dp else 32.dp
    /** Between groups on a page: 24, 32 on Expanded. */
    val section: Dp @Composable @ReadOnlyComposable get() = if (LocalLedeWindow.current.isExpanded) 32.dp else 24.dp
}

/** Width of the story list beside an article. */
fun listPaneWidth(window: LedeWindow): Dp = if (window.widthDp >= 1200.dp) LedeWidth.ListPaneWide else LedeWidth.ListPane

/**
 * Caps this content at [max] and centres it, on Medium and Expanded windows only. The caller's
 * background should sit outside this modifier, so the colour still reaches the window's edges.
 * On a phone it is just fillMaxWidth().
 */
@Composable
fun Modifier.ledeContentWidth(max: Dp): Modifier =
    if (LocalLedeWindow.current.isCompact) this.fillMaxWidth()
    else this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/**
 * Side padding that centres content of at most [max] in the current window (or pane), never less
 * than [min]. For lists: the scroll area and background stay full width, the rows sit in the middle.
 * On a phone it is just [min].
 */
@Composable
@ReadOnlyComposable
fun ledeSidePadding(max: Dp, min: Dp = 0.dp): Dp {
    val w = LocalLedeWindow.current
    return if (w.isCompact) min else maxOf(min, (w.widthDp - max) / 2)
}

/**
 * Like [ledeContentWidth], but on a phone the modifier is left exactly as it was (not even
 * fillMaxWidth), for Read You's own screens where a phone must not change at all.
 */
@Composable
fun Modifier.ledeWideCap(max: Dp): Modifier =
    if (LocalLedeWindow.current.isCompact) this
    else this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/** Same as [ledeContentWidth], as a box around content that can't take a modifier. */
@Composable
fun LedeContentWidth(max: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.ledeContentWidth(max)) { content() }
}

/**
 * How many tiles fit in a row: the phone's [phone] count on Compact, otherwise as many tiles of at
 * least [minTile] as fit in the available [width], never fewer than the phone count nor more than
 * [max]. Used where a row was a fixed chunked(2) / chunked(4).
 */
fun ledeColumns(width: Dp, phone: Int, minTile: Dp, max: Int = phone * 2, gap: Dp = 12.dp): Int {
    if (width < LedeWindow.MEDIUM_DP.dp) return phone
    val fit = ((width + gap) / (minTile + gap)).toInt()
    return fit.coerceIn(phone, max)
}

/** [ledeColumns] for the space this call is drawn in. */
@Composable
fun LedeColumns(phone: Int, minTile: Dp, max: Int = phone * 2, modifier: Modifier = Modifier, content: @Composable (columns: Int) -> Unit) {
    BoxWithConstraints(modifier) {
        val columns = if (LocalLedeWindow.current.isCompact) phone else ledeColumns(maxWidth, phone, minTile, max)
        content(columns)
    }
}

/**
 * A fixed height made safe for short windows: the phone's [height], but never more than
 * [share] of the window's height when the window is short (a phone on its side, split screen).
 */
@Composable
@ReadOnlyComposable
fun shortSafeHeight(height: Dp, share: Float = 0.45f): Dp {
    val w = LocalLedeWindow.current
    return if (w.isShort) min(height, w.heightDp * share) else height
}
