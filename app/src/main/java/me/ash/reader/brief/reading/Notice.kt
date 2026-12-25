package me.ash.reader.brief.reading

import androidx.compose.runtime.Immutable
import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.PageStories
import org.jsoup.Jsoup

/**
 * Lede (owner, 25 Dec: "show in appropriate layout for them"): a notice taken apart for its own layout: what its list said
 * of it ("Last date: 5 January"), the papers it offers, and the words left between the two ([rest], HTML). The page
 * reader marks the first two ([PageStories.FACT_CLASS], [PageStories.PAPER_CLASS]); any other story has neither.
 */
@Immutable
class Notice(val facts: List<Fact>, val papers: List<Paper>, val rest: String) {
    data class Fact(val name: String, val words: String)

    data class Paper(val name: String, val link: String)

    companion object {
        private const val LITTLE = 400

        fun of(html: String): Notice? {
            if (!NoticePage.isNotice(html)) return null
            val body = Jsoup.parseBodyFragment(html).body()
            val facts = body.select("p." + PageStories.FACT_CLASS).map { p ->
                val name = p.selectFirst("b")?.text().orEmpty()
                Fact(name, p.text().removePrefix(name).trimStart(':', ' '))
            }
            val papers = body.select("p." + PageStories.PAPER_CLASS + " a[href]").map { Paper(it.text(), it.attr("href")) }.distinctBy { it.link }
            body.select("p." + PageStories.FACT_CLASS + ", p." + PageStories.PAPER_CLASS).remove()
            val says = body.text().isNotBlank() || body.selectFirst("img, video, iframe, table") != null
            return Notice(facts, papers, if (says) body.html() else "")
        }

        /** The few words a story has beside its document, or none when they are only its address. */
        fun wordsBeside(html: String, link: String): String =
            Jsoup.parseBodyFragment(of(html)?.rest ?: html).text().trim().takeUnless { it == PageStories.plainAddress(link) }.orEmpty()

        /**
         * The headline over a notice whose words ([html]) say the rest of it right below: "Interview notice", over
         * "Advertisement for recruitment of faculty posts", not that whole name twice.
         */
        fun heading(title: String, html: String): String {
            val rest = title.substringAfter(" · ", "").trimEnd('…', '.', ' ')
            if (rest.length < 20) return title
            return if (Jsoup.parseBodyFragment(html).text().contains(rest, ignoreCase = true)) title.substringBefore(" · ") else title
        }

        /**
         * The document that is the story at [link], when [html] tells little more than that: a PDF, or the one PDF of a
         * notice. "If its a pdf, open as a pdf document viewer": a notice's own page is often a few facts and a button.
         */
        fun documentOf(link: String?, html: String?): String? {
            if (link == null || html == null) return null
            val paper = if (PageStories.isPaper(link)) link else NoticePage.onlyPaper(html) ?: return null
            return paper.takeIf { wordsBeside(html, link).length < LITTLE }
        }
    }
}
