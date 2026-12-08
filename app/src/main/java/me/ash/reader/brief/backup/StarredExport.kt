package me.ash.reader.brief.backup

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Lede (owner, 8 Dec; FeedMe has the same three): the starred articles as a list other apps can open:
 * Markdown for notes apps, CSV for a spreadsheet, JSON for anything else. Titles and links only, with the
 * feed, author, date and the short summary; the full text stays in the "Everything in one file" backup.
 */
object StarredExport {
    enum class Format(val label: String, val ext: String) { Markdown("Markdown", "md"), Csv("CSV", "csv"), Json("JSON", "json") }

    @Serializable
    data class Row(val title: String, val link: String, val feed: String, val author: String? = null, val date: Long = 0, val summary: String = "")

    private val pretty = Json { prettyPrint = true; encodeDefaults = true }
    private fun day(ms: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))

    fun build(rows: List<Row>, format: Format, now: Long = System.currentTimeMillis()): String =
        when (format) {
            Format.Markdown -> buildString {
                append("# Starred articles\n\n")
                append("_").append(rows.size).append(if (rows.size == 1) " article" else " articles").append(", exported from Lede on ").append(day(now)).append("_\n")
                rows.forEach { r ->
                    append("\n- [").append(mdText(r.title)).append("](").append(r.link.replace(" ", "%20").replace(")", "%29")).append(")  \n")
                    append("  ").append(listOfNotNull(mdText(r.feed), r.author?.takeIf { it.isNotBlank() }?.let(::mdText), day(r.date)).joinToString(" · ")).append("\n")
                }
            }
            Format.Csv -> buildString {
                append("Title,Link,Feed,Author,Date,Summary\r\n")
                rows.forEach { r ->
                    append(listOf(r.title, r.link, r.feed, r.author.orEmpty(), day(r.date), r.summary).joinToString(",") { csv(it) }).append("\r\n")
                }
            }
            Format.Json -> pretty.encodeToString(rows)
        }

    /** Square brackets would end the link's text early; line breaks would end the list item. */
    private fun mdText(s: String) = s.replace("\n", " ").replace("\r", " ").replace("[", "\\[").replace("]", "\\]").trim()

    /** Quoted always; a leading = + - @ is held back with an apostrophe so a spreadsheet does not run it as a formula. */
    private fun csv(s: String): String {
        val t = s.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        val safe = if (t.isNotEmpty() && t[0] in "=+-@") "'$t" else t
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
