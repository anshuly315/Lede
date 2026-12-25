package me.ash.reader.brief.feeds

import com.rometools.rome.feed.synd.SyndEntry
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Lede (owner, 25 Dec: "you click a notice that takes you to a page separate for that notice, which has a link for the
 * actual pdf"): a notice's own page is a few words and a document, and the words alone were all the full article showed.
 * What the list said of the notice (its last date, its department, its papers) belongs to it too.
 */
object NoticePage {
    /** Longer than this it is an article; the papers it links to stand in its own text. */
    private const val SHORT = 1500
    private const val FACTS = "p." + PageStories.FACT_CLASS
    private const val PAPERS = "p." + PageStories.PAPER_CLASS

    fun hasDocuments(story: String) = "\"${PageStories.PAPER_CLASS}\"" in story

    /** Whether [story] has facts or papers of a notice in it. */
    fun isNotice(story: String) = hasDocuments(story) || "\"${PageStories.FACT_CLASS}\"" in story

    /** The PDF of a notice that has no other paper. */
    fun onlyPaper(story: String): String? =
        if (!hasDocuments(story)) null
        else Jsoup.parseBodyFragment(story).select("$PAPERS a[href]").map { it.attr("href") }.distinctBy(PageStories::plainAddress).singleOrNull()?.takeIf(PageStories::isPaper)

    /** Whether most of [stories] are notices (rows with their facts, documents), whose arrival people want to hear of. */
    fun areNotices(stories: List<SyndEntry>): Boolean =
        stories.take(20).let { some -> some.count { isNotice(it.description?.value.orEmpty()) || PageStories.isPaper(it.link.orEmpty()) } * 2 > some.size }

    private fun addressOf(a: Element) = PageStories.plainAddress(PageStories.tidyAddress(a.absUrl("href").ifBlank { a.attr("href") }))

    /** [story] with the documents of its page ([html], at [link]) under it, when it is short. [title]: the headline it stands under. */
    fun withDocuments(story: String, html: String, link: String, title: String = ""): String {
        val read = Jsoup.parseBodyFragment(story, link)
        if (read.text().length > SHORT) return story
        val papers = PageStories.documents(html, link)
        if (papers.isEmpty()) return story
        val addresses = papers.map { PageStories.plainAddress(it.second) }
        // "Download" alone on its line says less than the button that opens the same file.
        read.select("a[href]").filter { addressOf(it) in addresses }.forEach { a ->
            var line: Element = a
            while (true) {
                val up = line.parent() ?: break
                if (up == read.body() || up.tagName() !in LINES || up.text().trim() != a.text().trim() || up.selectFirst("img") != null) break
                line = up
            }
            if (line.parent()?.tagName() !in setOf("td", "th") && (line !== a || a.parent() == read.body())) line.remove()
        }
        return takeFacts(read, addresses, title) + read.body().html() + PageStories.documentLines(papers)
    }

    /**
     * Lede (25 Dec, the Rajasthan notice portal): a notice's own page tells what it is in small tables of names and what
     * they say ("Document No.: F. 7 (86)"), which on a phone stood crooked and were cut off at the edge. They become facts,
     * like those its list gave. A table of anything else stays as it is.
     */
    private fun takeFacts(read: Document, papers: List<String>, title: String): String {
        val facts = LinkedHashMap<String, String>()
        read.select("table").filter { t -> t.parents().none { it.tagName() == "table" } }.forEach { table ->
            // A row may hold a second pair in a small table of its own ("Type: Order", and "Sub type: Office order" beside it).
            val rows = table.select("tr").mapNotNull { tr ->
                val (files, cells) = tr.children().filter { it.text().isNotBlank() && it.selectFirst("table") == null }.partition { c -> c.selectFirst("a[href]")?.let { a -> addressOf(a) in papers && a.text().trim() == c.text().trim() } == true }
                cells.takeUnless { it.isEmpty() || (files.isNotEmpty() && it.size == 1) }
            }
            if (rows.size < 2 || !rows.all(::isFact)) return@forEach
            rows.forEach { (name, words) -> facts.putIfAbsent(name.text().trim(':', '-', ' '), words.select("li").eachText().ifEmpty { listOf(words.text()) }.joinToString(", ").trim(':', ' ')) }
            // The small heading over it ("Detail") has nothing to stand over any more.
            var box: Element = table
            while (box.previousElementSibling() == null) box = box.parent()?.takeIf { it != read.body() && it.text() == box.text() } ?: break
            box.previousElementSibling()?.takeIf { it.text().length in 1..40 && it.text().none(Char::isDigit) && it.selectFirst("a[href], img, table") == null }?.remove()
            table.remove()
        }
        // A title and a description that say the headline once more.
        val said = mutableListOf(title.lowercase())
        return facts.filter { (_, words) -> words.lowercase().let { w -> w.length < 20 || said.none { w in it } && said.add(w) } }
            .entries.joinToString("") { PageStories.factLine(it.key, it.value) }
    }

    private fun isFact(cells: List<Element>): Boolean {
        if (cells.size != 2 || cells[1].selectFirst("a[href], img") != null) return false
        val name = cells[0].text().trim()
        return name.length in 2..40 && name.any(Char::isLetter) &&
            (cells[0].tagName() == "th" || name.endsWith(':') || cells[0].selectFirst("b, strong")?.text()?.trim() == name)
    }

    private val LINES = setOf("p", "div", "li", "ul", "span", "strong", "b", "em", "u", "h1", "h2", "h3", "h4", "h5", "h6")

    /**
     * A notice's own [page], at [link], with what its list said of it ([listed]): the facts before, the other papers
     * after. [wordsToo]: the list's few words as well, where the page is a document that doesn't begin with them.
     */
    fun joined(listed: String, page: String, link: String, wordsToo: Boolean = false): String {
        if (!isNotice(listed)) return page
        val said = Jsoup.parseBodyFragment(listed, link)
        val here = Jsoup.parseBodyFragment(page, link).select("a[href]").map(::addressOf).toSet() + PageStories.plainAddress(link)
        val papers = said.select(PAPERS).filter { p -> p.selectFirst("a[href]")?.let { addressOf(it) !in here } == true }
        val facts = said.select(FACTS).outerHtml()
        // What both tell is told once, in the list's words.
        val names = said.select("$FACTS b").eachText().map(String::lowercase)
        val own = if (names.isEmpty() || !isNotice(page)) page
            else Jsoup.parseBodyFragment(page).body().apply { select(FACTS).filter { it.selectFirst("b")?.text()?.lowercase() in names }.forEach(Element::remove) }.html()
        val after = papers.joinToString("") { it.outerHtml() }
        if (wordsToo) said.select("$FACTS, $PAPERS").remove()
        val words = if (wordsToo && said.text().any(Char::isLetter) && said.text().trim() != PageStories.plainAddress(link)) said.body().html() else ""
        return facts + words + own + after
    }

    /** An entry with no page of its own, at [link]: a few words that lead nowhere get the line that opens the board they stand on. */
    fun withWay(listed: String, link: String): String {
        val read = Jsoup.parseBodyFragment(listed)
        return if (read.text().length > 300 || read.selectFirst("a[href]") != null) listed
            else listed + PageStories.documentLines(listOf("Open the page" to PageStories.plainAddress(link)))
    }

    /** What stands under a notice's [title] in a list: its facts, or what kind of paper it is. Null when [story] is no notice. */
    fun excerpt(story: String, title: String = ""): String? {
        if (!isNotice(story)) return null
        val read = Jsoup.parseBodyFragment(story).body()
        val facts = read.select(FACTS).eachText()
        val type = read.select(PAPERS).firstNotNullOfOrNull { p -> p.selectFirst("a")?.attr("href")?.let { if (PageStories.isPaper(it)) "PDF" else PageStories.documentType(it) } }
        read.select("$FACTS, $PAPERS").remove()
        // "Interview notice · Recruitment of faculty posts": the notice it belongs to is named already.
        val named = title.substringAfter(" · ", "").trimEnd('…', '.', ' ')
        val words = read.text().takeUnless { named.length >= 20 && it.contains(named, ignoreCase = true) }.orEmpty()
        return (listOf(words) + facts).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { type?.let { "$it document" }.orEmpty() }
    }
}
