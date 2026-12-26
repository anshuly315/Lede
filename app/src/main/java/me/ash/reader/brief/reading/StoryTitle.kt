package me.ash.reader.brief.reading

import org.jsoup.Jsoup

/**
 * Lede (audit, 26 Dec, F78 and F79): a headline for every story.
 *
 * - Many feeds send stories without a title (Mastodon, micro.blog, Tumblr). Each of their rows carried the feed's own name, and one
 *   whose title was only blanks carried nothing. The first words of the story stand there now, as in other readers.
 * - A title could hold the hidden marks that turn the reading direction, and with them its whole line back to front. They
 *   come off; the letters of right-to-left languages turn a line by themselves and need no mark.
 */
internal object StoryTitle {
    private val turning = Regex("[\\u202A-\\u202E\\u2066-\\u2069]")
    private const val LENGTH = 90

    /** [title] tidied, else the first words of [html]; null when there is neither. */
    fun of(title: String?, html: String?): String? = clean(title) ?: firstWords(html)

    private fun clean(title: String?): String? = title?.replace(turning, "")?.takeIf { t -> t.any { !it.isWhitespace() && it != '\u00A0' && it != '\u200B' } }

    private fun firstWords(html: String?): String? {
        if (html.isNullOrBlank()) return null
        val text = clean(runCatching { Jsoup.parse(html).text() }.getOrNull())?.trim() ?: return null
        if (text.length <= LENGTH) return text
        val cut = text.lastIndexOf(' ', LENGTH)
        return text.substring(0, if (cut > LENGTH / 2) cut else LENGTH).trimEnd(' ', ',', ';', ':', '-', '\u2013', '\u2014') + "\u2026"
    }
}
