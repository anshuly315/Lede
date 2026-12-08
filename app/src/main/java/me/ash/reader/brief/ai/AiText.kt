package me.ash.reader.brief.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/*
 * Lede: what AI answers are written in. Models answer in Markdown whatever they are asked, so every
 * place that shows an answer (the summary box, the sheet's cards, actions such as Key facts, Ask)
 * reads it here: headings, bullets (nested too), numbered lists, quotes, **bold**, __bold__,
 * *italic*, _italic_, `code`, ~~struck~~ and [links](…) (shown as their text). The marks themselves
 * are never shown.
 */

private sealed interface Block {
    data class Heading(val text: String) : Block
    data class Bullet(val text: String, val depth: Int) : Block
    data class Numbered(val number: String, val text: String, val depth: Int) : Block
    data class Quote(val text: String) : Block
    data class Para(val text: String, val lead: String? = null) : Block
}

private val HeadingHash = Regex("""^#{1,6}\s+(.*)$""")
private val BulletLine = Regex("""^([*\-•–+])\s+(.*)$""")
private val NumberedLine = Regex("""^(\d{1,3})[.)]\s+(.*)$""")
private val Lead = Regex("""^\**(Summary|Background)\**\s*:?\s*\**\s*""", RegexOption.IGNORE_CASE)

/** A line that is only bold or ends in a colon with nothing after it reads as a heading. */
private fun asHeading(line: String): String? {
    HeadingHash.matchEntire(line)?.let { return it.groupValues[1].trim().trim('*').trimEnd(':') }
    val bare = line.trim()
    if (bare.startsWith("**") && bare.endsWith("**") && bare.length > 4 && !bare.substring(2, bare.length - 2).contains("**")) {
        return bare.substring(2, bare.length - 2).trimEnd(':').trim()
    }
    if (bare.startsWith("**") && bare.endsWith(":**")) return bare.removePrefix("**").removeSuffix(":**").trim()
    if (bare.endsWith(":") && bare.length < 40 && !bare.contains(". ") && bare.split(' ').size <= 5) return bare.trimEnd(':')
    return null
}

private fun parse(text: String): List<Block> {
    val out = mutableListOf<Block>()
    for (rawLine in text.lines()) {
        if (rawLine.isBlank()) continue
        val indent = rawLine.takeWhile { it == ' ' || it == '\t' }.fold(0) { a, ch -> a + if (ch == '\t') 4 else 1 }
        val depth = (indent / 2).coerceAtMost(3)
        val line = rawLine.trim()
        if (line.matches(Regex("""^[-*_]{3,}$"""))) continue
        val bullet = BulletLine.matchEntire(line)
        val numbered = NumberedLine.matchEntire(line)
        val block = when {
            line.startsWith(">") -> Block.Quote(line.trimStart('>').trim())
            bullet != null -> Block.Bullet(bullet.groupValues[2], depth)
            numbered != null -> Block.Numbered(numbered.groupValues[1], numbered.groupValues[2], depth)
            else -> asHeading(line)?.let { Block.Heading(it) } ?: run {
                val lead = Lead.find(line)
                if (lead != null && lead.range.last + 1 < line.length) Block.Para(line.substring(lead.range.last + 1), lead.groupValues[1].replaceFirstChar { it.uppercase() })
                else Block.Para(line)
            }
        }
        out += block
    }
    return out
}

/** Markdown inline marks as styles; the marks are not shown. */
fun inlineMarkdown(s: String, codeColour: Color = Color.Unspecified): AnnotatedString = buildAnnotatedString {
    var i = 0
    var bold = false
    var italic = false
    var strike = false
    fun wordChar(c: Char?) = c != null && (c.isLetterOrDigit())
    while (i < s.length) {
        val c = s[i]
        // [text](url): the text only.
        if (c == '[') {
            val close = s.indexOf("](", i)
            val end = if (close > 0) s.indexOf(')', close) else -1
            if (close > i && end > close) {
                val start = length
                append(s.substring(i + 1, close))
                addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, length)
                i = end + 1
                continue
            }
        }
        if (c == '`') {
            val end = s.indexOf('`', i + 1)
            if (end > i) {
                val start = length
                append(s.substring(i + 1, end))
                addStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = codeColour), start, length)
                i = end + 1
                continue
            }
        }
        if (s.startsWith("**", i) || s.startsWith("__", i)) { bold = !bold; i += 2; continue }
        if (s.startsWith("~~", i)) { strike = !strike; i += 2; continue }
        if (c == '*' || c == '_') {
            val prev = s.getOrNull(i - 1)
            val next = s.getOrNull(i + 1)
            // Opens before a word, closes after one; "a * b" and snake_case stay as they are.
            val opens = !italic && next != null && next != ' ' && !(c == '_' && wordChar(prev))
            val closes = italic && prev != null && prev != ' ' && !(c == '_' && wordChar(next))
            if (opens || closes) { italic = !italic; i++; continue }
        }
        val start = length
        append(c)
        if (bold || italic || strike) addStyle(
            SpanStyle(
                fontWeight = if (bold) FontWeight.SemiBold else null,
                fontStyle = if (italic) FontStyle.Italic else null,
                textDecoration = if (strike) TextDecoration.LineThrough else null,
            ), start, length,
        )
        i++
    }
}

/** An AI answer, laid out: headings, lists and paragraphs, with a cursor while it is still coming. */
@Composable
fun AiMarkdown(
    text: String,
    streaming: Boolean = false,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified,
    /** Lede (8 Dec motion batch): letters shine in as they arrive (RQShineLabel). */
    shine: Boolean = false,
) {
    val blocks = remember(text) { parse(text) }
    val colours = MaterialTheme.colorScheme
    val ink = if (color == Color.Unspecified) colours.onSurface else color
    val code = colours.primary
    val shineState = if (shine) me.ash.reader.brief.motion.rememberShine() else null
    shineState?.begin()
    fun lit(a: androidx.compose.ui.text.AnnotatedString, c: Color = ink) = shineState?.apply(a, c) ?: a
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEachIndexed { i, b ->
            val cursor = if (streaming && i == blocks.lastIndex) " ▍" else ""
            when (b) {
                is Block.Heading -> Text(
                    lit(inlineMarkdown(b.text + cursor, code)),
                    style = MaterialTheme.typography.titleSmall, color = ink,
                    modifier = Modifier.padding(top = if (i > 0) 6.dp else 0.dp),
                )
                is Block.Bullet -> Row(Modifier.padding(start = (b.depth * 14).dp)) {
                    Text(if (b.depth == 0) "•" else "◦", style = style, color = ink, modifier = Modifier.width(18.dp).padding(start = 4.dp))
                    Text(lit(inlineMarkdown(b.text + cursor, code)), style = style, color = ink)
                }
                is Block.Numbered -> Row(Modifier.padding(start = (b.depth * 14).dp)) {
                    Text("${b.number}.", style = style.copy(fontWeight = FontWeight.SemiBold), color = ink, modifier = Modifier.width(24.dp))
                    Text(lit(inlineMarkdown(b.text + cursor, code)), style = style, color = ink)
                }
                is Block.Quote -> Text(
                    lit(inlineMarkdown(b.text + cursor, code), colours.onSurfaceVariant), style = style.copy(fontStyle = FontStyle.Italic),
                    color = colours.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp),
                )
                is Block.Para -> Text(
                    lit(inlineMarkdown((b.lead?.let { "**$it** " } ?: "") + b.text + cursor, code)),
                    style = style, color = ink,
                    modifier = Modifier.padding(top = if (b.lead != null && i > 0) 6.dp else 0.dp),
                )
            }
        }
    }
}
