package me.ash.reader.brief.looks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

// Lede (owner, 22 Dec): the startup pages were drawn for a phone 360 wide and 780 tall. On a larger screen their
// sizes were kept as numbers, so everything came out about a tenth smaller than the approved mock-up on a 405 wide
// phone. Here the pages are laid out on the mock-up's own grid and enlarged with the screen (never beyond a quarter,
// never shrunk), so the proportions are the mock-up's on any phone.

private val LocalStartupScaled = staticCompositionLocalOf { false }

/** How much larger than the mock-up's 360 × 780 grid this window is (1..1.25). */
@Composable
internal fun startupScale(): Float {
    val c = LocalConfiguration.current
    // Lede (owner, 23 Dec): the full scale looked too zoomed in on the phone; it now goes 40 % of the way.
    return 1f + (minOf(c.screenWidthDp / 360f, c.screenHeightDp / 780f).coerceIn(1f, 1.25f) - 1f) * .4f
}

/** Draws [content] on the mock-up's grid, enlarged to this window. Nesting it changes nothing. */
@Composable
internal fun StartupScale(content: @Composable () -> Unit) {
    val k = startupScale()
    if (LocalStartupScaled.current || k < 1.01f) return content()
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density * k, base.fontScale),
        LocalStartupScaled provides true,
        content = content,
    )
}
