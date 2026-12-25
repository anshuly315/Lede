package me.ash.reader.brief.feeds

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The days on pages from other countries, and days that are written once over many stories (owner, 25 Dec: "any international thing"). */
class PageDaysTest {
    private val dates = PageDates(Jsoup.parse("<p>x</p>"))
    private fun day(d: Date?) = d?.let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(it) }
    private fun only(text: String) = day(dates.only(text))
    private fun find(body: String) = PageStories.find(Jsoup.parse("<html><body><main>$body</main></body></html>", "https://board.gov.in/news"), "https://board.gov.in/news")
    private fun link(n: Int) = """<a href="/news/$n">The office says something new and long enough about matter $n</a>"""

    @Test fun otherLanguages_andScripts_areRead() {
        listOf(
            "২৪/১২/২০২৫", "२४/१२/२०२५", "२४ दिसंबर २०२५", "24 دسمبر 2025", "2025年12月24日（水）掲載", "令和7年12月24日", "2025년 12월 24일", "2025. 12. 24.",
            "Publié le 24 décembre 2025", "24. Dezember 2025", "24 de diciembre de 2025", "24 de dezembro de 2025", "24 dicembre 2025", "24 декабря 2025", "24 Aralık 2025", "2025 December 24",
        ).forEach { assertEquals(it, "2025-12-24", only(it)) }
        assertEquals("2025-12-01", only("le 1er décembre 2025"))
        assertEquals("a title may end in one", "2025-12-24", day(dates.atEdge("প্রেস রিলিজ (২৪/১২/২০২৫)")))
        assertEquals("the title is left without it", "The minister's press release", PageWords.titleFrom("The minister's press release (२४/१२/२०२५)"))
    }

    @Test fun aVersion_isNoDay() {
        assertNull(only("2.4.21"))
        assertNull(only("1.9.25"))
        assertEquals("2025-04-12", only("12.4.25"))
        assertEquals("2025-04-02", only("2.4.2025"))
    }

    private val today = LocalDate.now()
    private fun written(daysAgo: Long) = today.minusDays(daysAgo).let { "${it.month.name.lowercase().replaceFirstChar(Char::uppercase)} ${it.dayOfMonth}, ${it.year}" }

    @Test fun aDayOverItsStories_isTheirs() {
        val found = find("<dl>" + listOf(1L, 3L, 8L).joinToString("") { d -> "<dt>${written(d)}</dt><dd><ul><li>${link((d * 10).toInt())}</li><li>${link((d * 10 + 1).toInt())}</li></ul></dd>" } + "</dl>")
        assertEquals(listOf(1L, 1L, 3L, 3L, 8L, 8L).map { today.minusDays(it).toString() }, found.map { day(it.date) })
    }

    /** AIIMS Bhopal's "What's new": the day, then its notice, with nothing around the two. Each was given the day of the first. */
    @Test fun aDayAboveEachStory_isNotTheNextOnes() {
        val found = find("<div>" + (1..5L).joinToString("") { d -> """<p><b><font color="red"> ${written(d * 2)}</font></b><img src="/new.gif"></p> ${link(d.toInt())}<br><br>""" } + "</div>")
        assertEquals((1..5L).map { today.minusDays(it * 2).toString() }, found.map { day(it.date) })
    }

    @Test fun aYearOverItsPosts_isTheirYear() {
        fun entry(on: String, n: Int) = """<div class="entry"><div class="on">$on</div><div class="what">${link(n)}</div></div>"""
        val found = find("""<div><div class="year">2022</div>${entry("May 4", 1)}${entry("Jan 18", 2)}<div class="year">2021</div>${entry("Nov 2", 3)}${entry("Jul 27", 4)}</div>""")
        assertEquals(listOf("2022-05-04", "2022-01-18", "2021-11-02", "2021-07-27"), found.map { day(it.date) })
    }

    @Test fun yearsToChooseFrom_areNoYearOfTheStories() {
        val years = "<p>" + (2026 downTo 2016).joinToString("") { "<span>$it</span>" } + "</p>"
        val lately = today.minusDays(3)
        val found = find("<div>$years<ul>" + (1..5).joinToString("") { "<li>${link(it)} <i>${lately.month.name.take(3)} ${lately.dayOfMonth}</i></li>" } + "</ul></div>")
        assertEquals(5, found.size)
        found.forEach { assertEquals(lately.toString(), day(it.date)) }
    }

    /** The European Central Bank's menu: one entry in it has a day, and the rest are no news of that day. */
    @Test fun aDayBesideAnotherLink_isThatLinksOwn() {
        val found = find("<ul><li><a href='https://other.org/x'>Elsewhere</a> <i>${written(9)}</i></li>" + (1..6).joinToString("") { "<li>${link(it)}</li>" } + "<li><a href='https://other.org/y'>Elsewhere too</a> <i>${written(20)}</i></li></ul>")
        assertEquals(6, found.size)
        assertEquals(List(6) { null }, found.map { it.date })
    }

    @Test fun aDayInALinksHint_isRead() {
        val found = find("<div>" + (1..5L).joinToString("<br>") { """<a href="/$it/" title="${today.minusDays(it)}">Comic about the weather no. $it</a>""" } + "</div>")
        assertEquals((1..5L).map { today.minusDays(it).toString() }, found.map { day(it.date) })
    }
}
