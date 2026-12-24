package me.ash.reader.brief.ui.adaptive

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext

/*
 * Lede (adaptive UI, phase 2): one description of the window the app is drawn in, read from the
 * window itself (never the device model), so it follows rotation, folding, split screen and
 * free-form resizing live. Screens read [LocalLedeWindow]; the list pane narrows it with
 * [ProvidePaneWidth] so a screen asks "how wide am I?", not "how big is the phone?".
 *
 * Width classes are Material's: Compact < 600 dp, Medium 600–839 dp, Expanded ≥ 840 dp.
 * Compact is every phone held upright, and must always look exactly as Lede did before.
 */

enum class WidthClass { Compact, Medium, Expanded }

/** Short windows: a phone on its side, split screen, a half-folded phone. */
enum class HeightClass { Compact, Medium, Expanded }

/** A fold or hinge, in window pixels. */
@Immutable
data class LedeHinge(
    val bounds: Rect,
    val isVertical: Boolean,
    /** Two separate screens, or a fold the user can see: nothing important goes across it. */
    val isSeparating: Boolean,
    /** Draws nothing where it is (a physical hinge between two screens). */
    val isOccluding: Boolean,
)

@Immutable
data class LedeWindow(
    val width: WidthClass,
    val height: HeightClass,
    /** The window's (or, inside a pane, the pane's) width. */
    val widthDp: Dp,
    val heightDp: Dp,
    val hinges: List<LedeHinge> = emptyList(),
    /** Half folded with the fold across: the top half shows, the bottom half holds controls. */
    val tabletop: Boolean = false,
) {
    val isCompact get() = width == WidthClass.Compact
    val isWide get() = width != WidthClass.Compact
    val isExpanded get() = width == WidthClass.Expanded
    val isShort get() = height == HeightClass.Compact

    /** A vertical fold that splits the window into two halves (book-style foldables, dual screens). */
    val verticalSplit: LedeHinge? get() = hinges.firstOrNull { it.isVertical && (it.isSeparating || it.isOccluding) }

    companion object {
        const val MEDIUM_DP = 600
        const val EXPANDED_DP = 840
        const val HEIGHT_MEDIUM_DP = 480
        const val HEIGHT_EXPANDED_DP = 900

        fun widthClassOf(widthDp: Dp): WidthClass = when {
            widthDp.value >= EXPANDED_DP -> WidthClass.Expanded
            widthDp.value >= MEDIUM_DP -> WidthClass.Medium
            else -> WidthClass.Compact
        }

        fun heightClassOf(heightDp: Dp): HeightClass = when {
            heightDp.value >= HEIGHT_EXPANDED_DP -> HeightClass.Expanded
            heightDp.value >= HEIGHT_MEDIUM_DP -> HeightClass.Medium
            else -> HeightClass.Compact
        }

        /** A typical phone held upright: what screens see in previews and before the window is known. */
        val Phone = LedeWindow(WidthClass.Compact, HeightClass.Medium, 393.dp, 852.dp)
    }
}

val LocalLedeWindow = staticCompositionLocalOf { LedeWindow.Phone }

/** The current window, measured now. Called once, in BriefRoot. */
@Composable
fun rememberLedeWindow(): LedeWindow {
    val density = LocalDensity.current
    val size = LocalWindowInfo.current.containerSize
    val widthDp = with(density) { size.width.toDp() }
    val heightDp = with(density) { size.height.toDp() }
    val posture = currentWindowAdaptiveInfo().windowPosture
    val hinges = posture.hingeList.map {
        LedeHinge(
            bounds = it.bounds,
            isVertical = it.isVertical,
            isSeparating = it.isSeparating,
            isOccluding = it.isOccluding,
        )
    }
    // A phone on its side (about 880 x 405 dp) is Expanded too, and gets the tablet layout (owner, 10 Dec); its short
    // height only slims the bars (see LedeShortWindow).
    SideEffect { LedeShortWindow.on = heightDp.value < LedeWindow.HEIGHT_MEDIUM_DP }
    return LedeWindow(
        width = LedeWindow.widthClassOf(widthDp),
        height = LedeWindow.heightClassOf(heightDp),
        widthDp = widthDp,
        heightDp = heightDp,
        hinges = hinges,
        tabletop = posture.isTabletop,
    )
}

/** Gives the app the window's description. */
@Composable
fun ProvideLedeWindow(content: @Composable () -> Unit) {
    LedeAdaptivePrefs.init(LocalContext.current) // phase 3: the wide-screen switches
    CompositionLocalProvider(LocalLedeWindow provides rememberLedeWindow(), content = content)
}

/** Inside a pane (the list beside an article): the same window, as wide as the pane. */
@Composable
fun ProvidePaneWidth(widthDp: Dp, content: @Composable () -> Unit) {
    val window = LocalLedeWindow.current
    CompositionLocalProvider(
        LocalLedeWindow provides window.copy(width = LedeWindow.widthClassOf(widthDp), widthDp = widthDp),
        content = content,
    )
}

/** Shorthand for screens. */
val ledeWindow: LedeWindow
    @Composable @ReadOnlyComposable get() = LocalLedeWindow.current

/** A short window now (a phone on its side), for code that isn't composable (the bar's height). */
object LedeShortWindow {
    var on by androidx.compose.runtime.mutableStateOf(false)
}
