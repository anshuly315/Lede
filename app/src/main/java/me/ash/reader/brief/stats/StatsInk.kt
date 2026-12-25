package me.ash.reader.brief.stats

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import me.ash.reader.brief.feeds.readableFill
import me.ash.reader.brief.ui.contrastRatio

/**
 * Lede (25 Dec, the recap seen for the first time by moving a test phone's clock): the colours of a coloured stats
 * card. On Lede's own blue the bars and the week's ring were drawn in nearly the card's blue (1.2:1) and the small
 * faded words were 3:1. Now every word on the card and on its tiles reaches 4.5:1 and the bars at least 3:1, whatever
 * the theme colour; a scheme that already passes keeps its colours.
 */
@Immutable
internal class StatsInk(container: Color, val ink: Color, accent: Color, onAccent: Color) {
    /** The card itself: the theme's colour, deepened (or lightened, for dark words) only until its words pass. */
    val fill: Color = readableFill(container, ink)

    /** The small boxes on the card: a tint of the words' colour, or a shade when that would wash the words out. */
    val tile: Color =
        ink.copy(alpha = 0.1f).compositeOver(fill).takeIf { contrastRatio(ink, it) >= WORDS }
            ?: (if (ink.luminance() > 0.5f) Color.Black else Color.White).copy(alpha = 0.1f).compositeOver(fill)

    /** The quieter words (labels, "since"): faded to 80 % where they can be. */
    val quiet: Color =
        listOf(0.8f, 0.85f, 0.9f, 0.95f).map { ink.copy(alpha = it).compositeOver(fill) }
            .firstOrNull { contrastRatio(it, fill) >= WORDS && contrastRatio(it, tile) >= WORDS } ?: ink

    private val accentShows = contrastRatio(accent, fill) >= MARKS

    /** Bars, days read and the week's ring: the accent colour, or the words' own where the accent is lost on the card. */
    val mark: Color = if (accentShows) accent else ink

    /** Words on a [mark]-coloured badge. */
    val onMark: Color = if (accentShows) onAccent else fill

    /** A day or month without reading. */
    val empty: Color = ink.copy(alpha = 0.13f)

    private companion object {
        const val WORDS = 4.5f
        const val MARKS = 3f
    }
}

/** The stats cards' colours on the theme's main filled colour. */
internal fun statsInk(scheme: ColorScheme) = StatsInk(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary, scheme.onPrimary)

/** The same for the shared picture, which is drawn on the page's plain card colour. */
internal fun statsPictureInk(scheme: ColorScheme) = StatsInk(scheme.surfaceContainerHigh, scheme.onSurface, scheme.primary, scheme.onPrimary)

@Composable
internal fun rememberStatsInk(): StatsInk {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { statsInk(scheme) }
}
