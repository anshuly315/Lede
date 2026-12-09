package me.ash.reader.brief.list

import android.content.Context
import android.util.LruCache
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.core.content.edit
import org.jsoup.Jsoup

/**
 * Lede (9 Dec, the owner's idea after Google Discover): a story's own text in the list ends with a
 * small "more". Tapping it opens the story out in the list with a longer part of the article's own
 * text (from the feed, no AI), which ends with "Read full story" to open the article. Off by default
 * (Advanced settings → Lists and Feeds page). Prefs `lede_inline_more`.
 */
object InlineMore {
    private const val FILE = "lede_inline_more"
    private var ready = false

    var on by mutableStateOf(false)
        private set

    /** Stories opened out, by id (kept while the app runs, so coming back from an article keeps them open). */
    private val opened = mutableStateMapOf<String, Boolean>()
    private val excerpts = LruCache<String, String>(64)

    fun init(context: Context) {
        if (ready) return
        on = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("on", false)
        ready = true
    }

    fun set(context: Context, value: Boolean) {
        init(context)
        on = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("on", value) }
    }

    fun isOpen(id: String?) = id != null && opened[id] == true
    fun open(id: String) { opened[id] = true }

    /**
     * A longer part of the article's own text: its first paragraphs, up to about 900 characters, cut
     * at the end of a sentence. Empty when the feed sends no more than the list already shows.
     */
    fun excerpt(id: String, rawHtml: String?, shown: String): String {
        excerpts.get(id)?.let { return it }
        val text = runCatching {
            val doc = Jsoup.parse(rawHtml.orEmpty())
            doc.select("script, style, figure, img, iframe, video, audio").remove()
            val paragraphs = doc.select("p").map { it.text().trim() }.filter { it.length > 1 }
            if (paragraphs.isNotEmpty()) paragraphs.joinToString("\n\n") else doc.body().text().trim()
        }.getOrDefault("")
        val cut = if (text.length <= LIMIT) text else {
            val head = text.take(LIMIT)
            val end = maxOf(head.lastIndexOf(". "), head.lastIndexOf(".\n"), head.lastIndexOf("? "), head.lastIndexOf("! "))
            if (end > LIMIT / 2) head.take(end + 1) else head.trimEnd()
        }
        val result = if (cut.length <= shown.length + 40) "" else cut
        excerpts.put(id, result)
        return result
    }

    private const val LIMIT = 900
}

/**
 * Lede (9 Dec): the story's text cut at [maxLines] and ending with a small bold "more". Tapping
 * "more" calls [onMore]. When the whole text fits, "more" goes after it.
 */
@Composable
fun TextWithMore(text: String, style: TextStyle, color: androidx.compose.ui.graphics.Color, maxLines: Int, onMore: () -> Unit, modifier: Modifier = Modifier) {
    var cut by remember(text, maxLines) { mutableStateOf<Int?>(null) }
    var measured by remember(text, maxLines) { mutableStateOf(false) }
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
    val shown = buildAnnotatedString {
        val c = cut
        if (c == null) append(text) else append(text.take(maxOf(0, c - MORE_ROOM)).trimEnd())
        if (measured) {
            append(if (cut != null) "… " else " ")
            withLink(LinkAnnotation.Clickable("more", linkStyle) { onMore() }) { append("more") }
        }
    }
    Text(
        shown,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
        onTextLayout = { layout ->
            if (!measured) {
                if (layout.hasVisualOverflow) cut = layout.getLineEnd(maxLines - 1, visibleEnd = true)
                measured = true
            }
        },
    )
}

/** Room left at the end of the last line for "… more" (in characters). */
private const val MORE_ROOM = 9

/** Lede (9 Dec): the longer part of the article's text, ending with "Read full story". */
@Composable
fun LongerText(text: String, style: TextStyle, color: androidx.compose.ui.graphics.Color, onFull: () -> Unit, modifier: Modifier = Modifier) {
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
    Text(
        buildAnnotatedString {
            append(text.trimEnd())
            append("… ")
            withLink(LinkAnnotation.Clickable("full", linkStyle) { onFull() }) { append("Read full story") }
        },
        style = style,
        color = color,
        modifier = modifier,
    )
}
