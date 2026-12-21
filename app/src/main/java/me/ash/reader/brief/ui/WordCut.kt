package me.ash.reader.brief.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints

/**
 * Lede (owner, 21 Dec, note 29): a name too long for its space is cut after its last whole word, not in the
 * middle of one ("Climate change – The Conversat…" becomes "Climate change…"). A separator or a small word
 * left hanging at the end ("–", "|", ",", "The", "and") goes too. A single word too long for the space is
 * still cut the usual way.
 */
object WordCut {
    private val separators = charArrayOf(' ', '–', '—', '-', '|', '·', ',', ':', ';', '/', '&', '(', '+')
    private val small = setOf("the", "a", "an", "and", "of", "for", "in", "on", "to", "by", "with", "at", "&")

    /** [text] as it fits [maxWidth] in [maxLines] lines of [style]: whole, or cut after a whole word with "…". */
    fun cut(measurer: TextMeasurer, text: String, style: TextStyle, maxLines: Int, maxWidth: Int): String {
        if (maxWidth <= 0 || text.isBlank()) return text
        val limits = Constraints(maxWidth = maxWidth)
        fun fits(s: String) = !measurer.measure(s, style, maxLines = maxLines, constraints = limits).hasVisualOverflow
        if (fits(text)) return text
        // Each place a word ends, longest first.
        val ends = (text.length - 1 downTo 1).filter { text[it] == ' ' && text[it - 1] != ' ' }
        for (end in ends) {
            val head = tidy(text.substring(0, end))
            if (head.isEmpty()) continue
            val candidate = "$head…"
            if (fits(candidate)) return candidate
        }
        return text // one long word: the usual cut
    }

    /** Drops what would hang at the end: separators, then a small word, then separators again. */
    private fun tidy(s: String): String {
        var t = s.trimEnd(*separators)
        val last = t.substringAfterLast(' ', t)
        if (last.lowercase() in small && last.length < t.length) t = t.dropLast(last.length).trimEnd(*separators)
        return t
    }
}

/** Measures [text] in the space it is given and hands [content] the word-cut version. */
@Composable
fun WordCutBox(
    text: String,
    style: TextStyle,
    maxLines: Int,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit,
) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val shown = remember(text, style, maxLines, width) {
            if (constraints.hasBoundedWidth) WordCut.cut(measurer, text, style, maxLines, width) else text
        }
        content(shown)
    }
}

/** A [androidx.compose.material3.Text] for a name: cut after its last whole word when it doesn't fit. */
@Composable
fun WordCutText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    maxLines: Int = 1,
    @Suppress("UNUSED_PARAMETER") overflow: androidx.compose.ui.text.style.TextOverflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
) {
    val merged = androidx.compose.material3.LocalTextStyle.current.merge(style)
    WordCutBox(text, merged, maxLines, modifier) { shown ->
        androidx.compose.material3.Text(shown, style = merged, color = color, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}
