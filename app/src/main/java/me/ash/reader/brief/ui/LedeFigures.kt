package me.ash.reader.brief.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.font.FontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/**
 * Lede (owner, 24 Dec): the font of a big figure (the count on a Filters or Reading stats tile, minutes read, a
 * month's articles, Triage's totals). It was Expressive's wide font in all three looks. Expressive keeps it;
 * Classic uses the app's own font, quietly; E-ink sets figures in serif, like the numbers on its masthead.
 */
@Composable
@ReadOnlyComposable
fun ledeFigureFont(): FontFamily? = when {
    BriefStyle.paper -> FontFamily.Serif
    BriefStyle.design == DesignStyle.Classic -> MaterialTheme.typography.titleLarge.fontFamily
    else -> GoogleSansWideFontFamily
}
