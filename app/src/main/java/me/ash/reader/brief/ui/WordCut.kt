package me.ash.reader.brief.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow

/**
 * Lede (owner, 21 Dec, note 29): a name too long for its space is cut after its last whole word, not in the
 * middle of one ("Climate change – The Conversat…" becomes "Climate change…"). A separator or a small word
 * left hanging at the end ("–", "|", ",", "The", "and") goes too. A single word too long for the space is
 * still cut the usual way.
 *
 * Lede (25 Dec): so is a name that would keep fewer than [KEEP] letters: "A little of everything" became "A…" in a
 * phone's title bar, which says nothing; "A littl…" says more.
 */
object WordCut {
    private const val KEEP = 4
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
            if (head.length < KEEP) break
            val candidate = "$head…"
            if (fits(candidate)) return candidate
        }
        return text // one long word: the usual cut
    }

    /**
     * Lede (owner, 24 Dec: "the big list title breaking a long word"): the largest size, from [max] down to [floor],
     * at which a word [widestAtMax] px wide at [max] still fits one line of [width] px. A title that shrinks to fit
     * counted a word broken in the middle ("Entertainmen / t Weekly") as fitting, so it never shrank for it.
     * Letters grow evenly with the size, so the answer is a plain proportion, less 2% for rounding, in half steps.
     */
    fun wholeWordSize(max: Float, floor: Float, widestAtMax: Float, width: Float): Float {
        if (widestAtMax <= width || widestAtMax <= 0f || width <= 0f) return max
        val fits = max * width / widestAtMax * 0.98f
        return (kotlin.math.floor(fits * 2f) / 2f).coerceIn(minOf(floor, max), max)
    }

    /** [lineHeight], made for letters of [full] size, in the same proportion for letters held to [held] (sp only; otherwise as it is). */
    fun lineHeightFor(lineHeight: androidx.compose.ui.unit.TextUnit, full: androidx.compose.ui.unit.TextUnit, held: androidx.compose.ui.unit.TextUnit): androidx.compose.ui.unit.TextUnit =
        if (!lineHeight.isSp || !full.isSp || !held.isSp || full.value <= 0f || held.value >= full.value) lineHeight
        else androidx.compose.ui.unit.TextUnit(lineHeight.value * held.value / full.value, androidx.compose.ui.unit.TextUnitType.Sp)

    /** The width in px of [text]'s widest word at [style]'s size. */
    fun widestWord(measurer: androidx.compose.ui.text.TextMeasurer, text: String, style: TextStyle): Int =
        text.split(' ', '\n', '\t').filter { it.isNotEmpty() }.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0

    /** Drops what would hang at the end: separators, then a small word, then separators again. */
    private fun tidy(s: String): String {
        var t = s.trimEnd(*separators)
        val last = t.substringAfterLast(' ', t)
        if (last.lowercase() in small && last.length < t.length) t = t.dropLast(last.length).trimEnd(*separators)
        return t
    }
}

/** Lede (26 Dec): a screen reader hears the whole [name], however much of it is drawn (it read "Psychiatry…"). */
private fun Modifier.toldInFull(name: String) = clearAndSetSemantics { text = AnnotatedString(name) }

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
    BoxWithConstraints(modifier.toldInFull(text)) {
        val width = constraints.maxWidth
        val shown = remember(text, style, maxLines, width) {
            if (constraints.hasBoundedWidth) WordCut.cut(measurer, text, style, maxLines, width) else text
        }
        content(shown)
    }
}

/**
 * [WordCutBox] for a big title that shrinks to fit: [content] also gets the largest size, from [max] down to [floor],
 * at which none of its words breaks in the middle. [style] carries the size the word cut is measured at.
 */
@Composable
fun WordCutTitleBox(
    text: String,
    style: TextStyle,
    maxLines: Int,
    max: androidx.compose.ui.unit.TextUnit,
    floor: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    content: @Composable (String, androidx.compose.ui.unit.TextUnit) -> Unit,
) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    BoxWithConstraints(modifier.toldInFull(text)) {
        val width = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth
        val shown = remember(text, style, maxLines, width) { if (bounded) WordCut.cut(measurer, text, style, maxLines, width) else text }
        val most = remember(shown, style, max, floor, width) {
            if (!bounded || !max.isSp) max
            else androidx.compose.ui.unit.TextUnit(WordCut.wholeWordSize(max.value, floor.value, WordCut.widestWord(measurer, shown, style.copy(fontSize = max)).toFloat(), width.toFloat()), androidx.compose.ui.unit.TextUnitType.Sp)
        }
        content(shown, most)
    }
}

/** A [androidx.compose.material3.Text] for a name: cut after its last whole word when it doesn't fit. */
@Composable
fun WordCutText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    @Suppress("UNUSED_PARAMETER") overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val merged = LocalTextStyle.current.merge(style)
    WordCutBox(text, merged, maxLines, modifier) { shown ->
        Text(shown, style = merged, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}
