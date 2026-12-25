package me.ash.reader.brief.reading

import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import com.rometools.rome.feed.synd.SyndContentImpl
import com.rometools.rome.feed.synd.SyndEntryImpl
import me.ash.reader.brief.feeds.NoticePage
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.documents.documentShown
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.ext.isDayOnly
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (owner, 25 Dec: "show in appropriate layout for them, if its a pdf, open as a pdf document viewer"): what a notice is taken for. */
class NoticeTest {
    private val at = "https://hospital.edu.in/n/1"
    private val listed = """<p class="lede-fact"><b>Adv No.</b>: 04/2025</p><p class="lede-fact"><b>Last date</b>: 12-09-2025</p>""" +
        """<p class="lede-paper"><a href="https://hospital.edu.in/a.pdf">Open the document (PDF)</a></p><p class="lede-paper"><a href="https://hospital.edu.in/b.pdf">Interview Notice 1</a></p>"""

    @Test fun aNotice_isTakenApart_andAStoryIsNot() {
        val notice = Notice.of("$listed<p>The posts are on contract.</p>")!!
        assertEquals(listOf(Notice.Fact("Adv No.", "04/2025"), Notice.Fact("Last date", "12-09-2025")), notice.facts)
        assertEquals(listOf("https://hospital.edu.in/a.pdf", "https://hospital.edu.in/b.pdf"), notice.papers.map { it.link })
        assertEquals("<p>The posts are on contract.</p>", notice.rest)
        assertEquals("", Notice.of(listed)!!.rest)
        assertNull(Notice.of("<p>An article about a <a href=\"https://x.org/a.pdf\">study</a>.</p>"))
    }

    @Test fun aNoticesOwnPage_comesBetweenItsFactsAndTheOtherPapers() {
        val page = """<p>The words of the notice.</p><p><a href="/b.pdf">the interview</a></p>"""
        val whole = NoticePage.joined(listed, page, at)
        assertTrue(whole, whole.indexOf("Last date") < whole.indexOf("The words of the notice") && whole.indexOf("The words of the notice") < whole.indexOf("a.pdf"))
        assertEquals("the page has this paper already", 1, Regex("b\\.pdf").findAll(whole).count())
        assertEquals("a story's page is left as it is", page, NoticePage.joined("<p>A summary.</p>", page, at))
        val named = NoticePage.joined("<p>Recruitment of faculty for ten posts</p>$listed", page, at, wordsToo = true)
        assertTrue("a document's words come after the list's own line", named.indexOf("Recruitment of faculty") in 0..<named.indexOf(page) && NoticePage.joined(listed, page, at, wordsToo = true) == whole)
    }

    // ---- A notice's own page, as the Rajasthan portal builds it: names and what they say, in tables ----

    private val portal = """<div><p>Issued By</p><div><div class="brief-table"><table><tbody><tr><td><strong>Sector :</strong></td><td><ul><li>Health</li><li>Family Welfare</li></ul></td>""" +
        """<td rowspan="2"><table><tbody><tr><td><strong>Attached Documents :</strong></td><td><a href="/files/o.pdf"> View Attachments</a></td></tr></tbody></table></td></tr>""" +
        """<tr><td><strong>Department :</strong></td><td>Medical Education Department</td></tr></tbody></table></div></div></div><div><p>Detail</p><table><tbody><tr><td><strong>Document No. :</strong></td><td colspan="2">F. 7 (86)/ DME</td></tr>""" +
        """<tr><td><strong>Effect From :</strong></td><td colspan="2">18/02/2022</td></tr><tr><td><strong>Type of Document :</strong></td><td>Order</td><td><table><tbody><tr><td><strong>Sub Type :</strong></td><td>Office Order</td></tr></tbody></table></td></tr>""" +
        """<tr><td><strong>Title :</strong></td><td colspan="2">Regarding relaxation of bond in various branches</td></tr><tr><td><strong>Description:</strong></td><td colspan="2">Regarding relaxation of bond in various branches</td></tr></tbody></table></div>"""

    private fun told(story: String, title: String = "Relaxation of bond") = Notice.of(NoticePage.withDocuments(story, story, at, title))!!

    @Test fun whatANoticesPageTellsInTables_becomesFacts() {
        val notice = told(portal)
        assertEquals(
            listOf("Sector" to "Health, Family Welfare", "Department" to "Medical Education Department", "Document No." to "F. 7 (86)/ DME", "Effect From" to "18/02/2022",
                "Type of Document" to "Order", "Sub Type" to "Office Order", "Title" to "Regarding relaxation of bond in various branches"),
            notice.facts.map { it.name to it.words },
        )
        assertEquals("neither the tables nor the headings over them stay", "", notice.rest)
        assertEquals(listOf("https://hospital.edu.in/files/o.pdf"), notice.papers.map { it.link })
        assertEquals("the headline is not said again", 6, told(portal, "Regarding relaxation of bond in various branches").facts.size)
    }

    @Test fun aTableOfAnythingElse_staysATable() {
        val paper = """<p><a href="/files/o.pdf">Download</a></p>"""
        val posts = "<table><tr><th>Post</th><th>Number</th></tr><tr><td>Professor</td><td>5</td></tr><tr><td>Reader</td><td>7</td></tr></table>"
        assertTrue(told(posts + paper).facts.isEmpty() && "Professor" in told(posts + paper).rest)
        val linked = """<table><tr><td>Apply at:</td><td><a href="https://apply.example/">the portal</a></td></tr><tr><td>Fee:</td><td>500</td></tr></table>"""
        assertTrue("a link would be lost", "apply.example" in told(linked + paper).rest)
        val short = "<table><tr><td>Note:</td><td>The office is closed on Friday.</td></tr></table>"
        assertTrue("one line is no table of facts", "closed on Friday" in told(short + paper).rest)
    }

    @Test fun whatTheListAndThePageBothTell_isToldOnce() {
        val page = NoticePage.withDocuments("<table><tr><th>Last date</th><td>12 September 2025</td></tr><tr><th>Venue</th><td>Room 4</td></tr></table>", """<a href="/a.pdf">Download</a>""", at)
        val facts = Notice.of(NoticePage.joined(listed, page, at))!!.facts
        assertEquals(listOf("Adv No." to "04/2025", "Last date" to "12-09-2025", "Venue" to "Room 4"), facts.map { it.name to it.words })
    }

    @Test fun underItsTitleInAList_aNoticeSaysItsFacts() {
        assertEquals("Adv No.: 04/2025 · Last date: 12-09-2025", NoticePage.excerpt(listed))
        assertEquals("PDF document", NoticePage.excerpt("""<p class="lede-paper"><a href="https://hospital.edu.in/a.pdf">Open the document (PDF)</a></p>"""))
        assertNull(NoticePage.excerpt("<p>An ordinary story.</p>"))
        val under = "<p>RECRUITMENT OF FACULTY FOR TEN POSTS IN VARIOUS DEPARTMENTS</p>$listed"
        assertEquals("not what its title says", "Adv No.: 04/2025 · Last date: 12-09-2025", NoticePage.excerpt(under, "Interview notice · Recruitment of faculty for ten posts in var…"))
        assertTrue(NoticePage.excerpt(under, "Interview notice")!!.startsWith("RECRUITMENT OF FACULTY"))
    }

    @Test fun aPaperWithAFewWords_isTheDocument_andAnArticleWithAPaper_isAnArticle() {
        val pdf = "https://hospital.edu.in/a.pdf"
        val called = "https://hospital.edu.in/download/77" + PageStories.PAPER
        assertEquals(pdf, Notice.documentOf(pdf, listed))
        assertEquals("a page calls it a download", called, Notice.documentOf(called, listed))
        assertNull("which of its two papers?", Notice.documentOf(at, listed))
        assertNull(Notice.documentOf(pdf, "<p>" + "Many words about the paper. ".repeat(30) + "</p>"))
    }

    @Test fun aNoticeWithOnePdf_showsIt_andIsReadInItsWords() {
        val pdf = "https://hospital.edu.in/a.pdf"
        val page = """<p class="lede-fact"><b>Type</b>: Order</p>""" + PageStories.documentLines(listOf("Open the document (PDF)" to pdf))
        assertEquals(pdf, Notice.documentOf(at, page))
        assertNull("an article with a paper under it", Notice.documentOf(at, "<p>" + "Many words about the paper. ".repeat(30) + "</p>" + page))
        assertNull("a form to fill in is no page to read", Notice.documentOf(at, PageStories.documentLines(listOf("Form" to "https://hospital.edu.in/form.docx"))))
        assertNull(Notice.documentOf(at, PageStories.documentLines(listOf("Open the page" to at))))
        val words = NoticePage.joined(page, "<p>The office is closed.</p>", pdf, wordsToo = true)
        assertTrue(words, "Order" in words && "The office is closed." in words)
        assertNull("its words have taken the document's place", Notice.documentOf(at, words))
        // On the story page: a PDF's own full text is its words, a notice's page still shows its document.
        assertEquals(pdf, documentShown(at, ReaderState.FullContent(page)))
        assertEquals(pdf, documentShown(pdf, ReaderState.Description("")))
        assertNull(documentShown(pdf, ReaderState.FullContent("<p>Closed.</p>")))
        assertNull(documentShown(pdf, ReaderState.Loading))
    }

    @Test fun theHeadline_doesNotSayTheLineBelowIt() {
        val name = "Advertisement for recruitment of faculty posts (Group A) in various departments"
        assertEquals("Interview notice", Notice.heading("Interview notice · $name.", "<p>${name.uppercase()}.</p>"))
        assertEquals("Interview notice · $name…", Notice.heading("Interview notice · $name…", "<p>The list of candidates is below.</p>"))
        assertEquals("Holiday list · 2027", Notice.heading("Holiday list · 2027", "<p>Holiday list for 2027</p>"))
        assertEquals("Holiday list", Notice.heading("Holiday list", ""))
    }

    @Test fun aListOfNotices_isKnown_soItsNewOnesAreTold() {
        fun entry(link: String, html: String) = SyndEntryImpl().apply { this.link = link; description = SyndContentImpl().apply { value = html } }
        val notices = (1..5).map { entry("https://hospital.edu.in/$it.pdf", "") } + entry(at, "<p>words</p>")
        assertTrue(NoticePage.areNotices(notices))
        assertFalse(NoticePage.areNotices((1..5).map { entry("https://paper.example/$it", "<p>A summary of the story.</p>") }))
        assertFalse(NoticePage.areNotices(emptyList()))
    }

    private fun story(link: String, html: String = "", web: Boolean = true, full: Boolean = false) = ArticleWithFeed(
        article = Article(id = link, date = Date(), title = "t", rawDescription = html, shortDescription = "", link = link, feedId = "f", accountId = 1),
        feed = Feed(id = "f", name = "f", url = if (web) WebFeed.addressOf("https://hospital.edu.in") else "https://hospital.edu.in/feed", groupId = "g", accountId = 1, isFullContent = full),
    )

    @Test fun aNoticeWithNoWords_opensWithItsOwnPage() {
        assertTrue(FullArticleChoice.opensInFull(story(at)))
        assertFalse("an ordinary feed keeps what its owner chose", FullArticleChoice.opensInFull(story(at, web = false)))
        assertTrue(FullArticleChoice.opensInFull(story(at, web = false, full = true)))
        assertFalse("its page is all there already", FullArticleChoice.opensInFull(story(at, "<p>" + "Many words. ".repeat(40) + "</p>")))
        assertFalse("a PDF opens as its pages", FullArticleChoice.opensInFull(story("https://hospital.edu.in/a.pdf", full = true)))
        assertFalse("an entry has no page of its own", FullArticleChoice.opensInFull(story("https://hospital.edu.in/events.php" + PageStories.ENTRY + "ab12")))
        assertTrue("a fixed page has the notice's words", FullArticleChoice.opensInFull(story("https://hospital.edu.in/phd.php" + PageStories.PLACE + "ab12")))
    }

    @Test fun aDayWithNoHour_saysNoHour() {
        val day = LocalDate.of(2025, 12, 22).atStartOfDay(ZoneId.systemDefault()).toInstant()
        assertTrue(Date.from(day).isDayOnly())
        assertTrue("its place among that day's notices is no hour", Date(day.toEpochMilli() + 3).isDayOnly())
        assertFalse(Date(day.toEpochMilli() + 60_000).isDayOnly())
    }
}
