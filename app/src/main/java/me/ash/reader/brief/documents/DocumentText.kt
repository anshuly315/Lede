package me.ash.reader.brief.documents

import org.jsoup.nodes.Entities

/**
 * Lede (owner, 25 Dec): a PDF knows where each line stands, not where a paragraph begins. This puts its lines back
 * together, for the reader's own type, read aloud, the summary and translation.
 */
object DocumentText {
    private val PAGE_NUMBER = Regex("(?i)^[-–\\s]*(page\\s*)?\\d{1,4}(\\s*(/|of|\\|)\\s*(page\\s*)?\\d{1,4})?[-–\\s]*$|^page\\s*\\|\\s*\\d{1,4}$|^\\d{1,4}\\s*\\|\\s*page$")
    private val STARTS_ANEW = Regex("^(\\(?[0-9ivxIVX]{1,4}[.)]|\\(?[a-zA-Z][.)]|[•●▪◦‣∙*–—-])\\s+.*")
    /** A numbered row of a table: "24 Obstetrics and Gynaecology 0 0 1", when the row before it was number 23. */
    private val COUNTED = Regex("^(\\d{1,3})\\s+\\p{Lu}")
    private val ENDS = Regex(".*[.:;?!।|]['\")\\]]?$")
    private val SPACES = Regex("[\\s\\u00a0]+")

    /** [pages]: the words of each page, a line to a line. */
    fun story(pages: List<String>): String {
        val lines = pages.map(OldHindi::mended).map { page -> page.split('\n', '\r').map { it.replace(SPACES, " ").trim() }.filter { it.isNotEmpty() } }
        // The letterhead or the file's name at the top or foot of every page is said once.
        val edges = lines.flatMap { (it.take(2) + it.takeLast(2)).distinct() }.groupingBy { it }.eachCount()
        val often = edges.filterValues { it >= 3 && it * 2 > pages.size }.keys
        val said = HashSet<String>()
        val kept = lines.flatten().filterNot { PAGE_NUMBER.matches(it) || (it in often && !said.add(it)) }
        if (kept.isEmpty()) return ""
        val full = kept.map { it.length }.sorted().let { it[(it.size * 8 / 10).coerceAtMost(it.size - 1)] }
        val paragraphs = mutableListOf<String>()
        var before = ""
        var row = -1
        for (line in kept) {
            // A line that stops well short of the edge was the last of its paragraph.
            val count = COUNTED.find(line)?.groupValues?.get(1)?.toInt()
            val goesOn = before.isNotEmpty() && !STARTS_ANEW.matches(line) && !ENDS.matches(before) && before.length * 10 >= full * 7 && (count == null || count != row + 1)
            if (count != null && (!goesOn || count == row + 1)) row = count
            if (!goesOn) paragraphs += line
            else {
                val last = paragraphs.removeAt(paragraphs.lastIndex)
                paragraphs += if (last.endsWith("-") && line.first().isLowerCase()) last.dropLast(1) + line else "$last $line"
            }
            before = line
        }
        return paragraphs.joinToString("") { p ->
            val heading = p.length <= 90 && p.count(Char::isLetter) >= 4 && p.none(Char::isLowerCase) && p.any(Char::isUpperCase)
            if (heading) "<p><b>" + Entities.escape(p) + "</b></p>" else "<p>" + Entities.escape(p) + "</p>"
        }
    }
}
