package me.ash.reader.brief.feeds

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import me.ash.reader.infrastructure.di.UserAgentInterceptor
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (owner, 25 Dec): lists on pages without RSS, in the shapes notice boards are written in. The pages are made up. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PageStoriesTest {
    private val site = "https://hospital.edu.in/notices.php"
    private val menu = """<nav><ul class="menu">""" + (1..12).joinToString("") { """<li><a href="/office/page$it.php">Office of the Registrar, section $it</a></li>""" } + "</ul></nav>"
    private val footer = """<footer><ul>""" + (1..8).joinToString("") { """<li><a href="/help/page$it">Website policies and help, part $it</a></li>""" } + "</ul></footer>"

    private fun page(body: String, title: String = "City Hospital") = "<html><head><title>$title</title></head><body>$menu<main>$body</main>$footer</body></html>"
    private fun find(body: String, hint: String = "", at: String = site) = PageStories.find(Jsoup.parse(page(body), at), at, hint)
    private fun day(d: Date?) = d?.let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(it) }

    // ---- Links ----

    private val dated = """<h2>Latest notices</h2><ul class="list">
        <li><a href="/n/3">Holiday list of the coming year for all staff</a><span>14/12/2025</span></li>
        <li><a href="/n/2">Convocation of the 2025 batch in the main hall</a><span>02/12/2025</span></li>
        <li><a href="/n/1">Tender for the new library furniture and lights</a><span>28/11/2025</span></li></ul>"""

    @Test fun theMenusAreLeftOut_andTheNoticesDatesAreRead() {
        val found = find(dated)
        assertEquals(listOf("https://hospital.edu.in/n/3", "https://hospital.edu.in/n/2", "https://hospital.edu.in/n/1"), found.map { it.link })
        assertEquals(listOf("2025-12-14", "2025-12-02", "2025-11-28"), found.map { day(it.date) })
    }

    @Test fun aLinkThatOnlySaysDownload_takesTheWordsBesideIt() {
        val found = find((1..4).joinToString("") { """<div class="item"><p>Admission schedule for round $it of counselling</p><a href="files/round $it [final].pdf">Download</a></div>""" })
        assertEquals("Admission schedule for round 1 of counselling", found.first().title)
        // The file's address has spaces and brackets, which no request accepts as they are.
        assertEquals("https://hospital.edu.in/files/round%201%20%5Bfinal%5D.pdf", found.first().link)
        assertTrue(found.first().html, "Open the document (PDF)" in found.first().html)
    }

    @Test fun aHeadlineMayLeadToAnotherPartOfTheSite_butNotToAnotherSite() {
        val found = find("<ul>" + """<li><a href="https://exams.hospital.edu.in/r/1">Results of the first professional examination</a></li>
            <li><a href="https://exams.hospital.edu.in/r/2">Results of the second professional examination</a></li>
            <li><a href="https://exams.hospital.edu.in/r/3">Results of the third professional examination</a></li>
            <li><a href="https://elsewhere.org/x">Results of quite another university's examination</a></li></ul>""")
        assertEquals(3, found.size)
        assertEquals("hospital.edu.in", PageStories.siteOf("exams.hospital.edu.in"))
        assertEquals("example.org", PageStories.siteOf("www.example.org"))
    }

    @Test fun aHeadlineThatPointsToAFixedPage_isKnownByItsWords() {
        fun board(first: String) = find("""<marquee><a href="recruitment.php">$first</a> <a href="exam.php">Results of the entrance test of this July session</a> <a href="phd.php">Booklet for students who join this December</a></marquee>""")
        val before = board("Interview notice for the post of senior resident")
        val after = board("Result for the post of senior resident, all rounds")
        assertEquals(before[1].link, after[1].link)
        assertTrue("a new headline to the same page is a new story", before[0].link != after[0].link)
        assertTrue(after[0].link.startsWith("https://hospital.edu.in/recruitment.php" + PageStories.PLACE))
    }

    @Test fun boxesUnderNewsHeadings_areOneBoard_andTheQuickLinksAreNot() {
        fun box(name: String, from: Int) = """<div class="card"><h3>$name</h3><ul class="links">""" + (from..from + 5).joinToString("") { """<li><a href="/d/$it">$name from the department, number $it of this year</a></li>""" } + "</ul></div>"
        val found = find(box("Quick links", 100) + box("Latest news", 200) + box("Circulars", 300) + box("Tenders", 400) + box("Useful places", 500))
        assertEquals(18, found.size)
        assertEquals(listOf("200", "300", "400", "201"), found.take(4).map { it.link.substringAfterLast('/') })
    }

    @Test fun aListWrittenOldestFirst_isTurnedRound_soTheNewestIsNotCut() {
        val found = find("<ul>" + (1..60).joinToString("") { """<li><a href="/n/$it">Notice of the office about matter number $it</a> <i>${LocalDate.of(2025, 1, 1).plusDays(it.toLong())}</i></li>""" } + "</ul>")
        assertEquals(40, found.size)
        assertEquals("https://hospital.edu.in/n/60", found.first().link)
    }

    // ---- Rows ----

    private fun table(extra: String = "") = """<table class="table"><thead><tr><th>Adv No.</th><th>Subject</th><th>Start Date</th><th>End Date</th><th>Documents</th></tr></thead><tbody>
        <tr><td>04/2025</td><td>Recruitment of nursing officers in various departments<div><a href="ads/four.pdf">View Document</a></div></td><td>14-08-2025</td><td>12-09-2025</td>
            <td><ul>$extra<li><a href="papers/Interview Notice 1.pdf">Interview Notice 1</a></li><li><a href="papers/hindi.pdf">Hindi</a></li></ul></td></tr>
        <tr><td>03/2025</td><td>Recruitment of senior residents on contract basis<div><a href="ads/three.pdf">View Document</a></div></td><td>01-07-2025</td><td>30-07-2025</td><td></td></tr>
        </tbody></table>"""

    @Test fun aTable_givesARowPerNotice_andEachNamedPaperAStoryOfItsOwn() {
        val found = find(table())
        assertEquals(
            listOf("Interview Notice 1 · Recruitment of nursing officers in various departments", "Recruitment of nursing officers in various departments", "Recruitment of senior residents on contract basis"),
            found.map { it.title },
        )
        assertEquals("the day it was put up, not the last day to apply", listOf("2025-08-14", "2025-07-01"), found.mapNotNull { day(it.date) })
        assertEquals("a paper has no day of its own: its row's is a guess", "2025-08-14", day(found.first().guess))
        assertTrue(found[1].html, "Adv No." in found[1].html && "12-09-2025" in found[1].html)
    }

    @Test fun aNewPaperInAnOldRow_isANewStory() {
        val before = find(table()).map { it.link }.toSet()
        val after = find(table("""<li><a href="papers/Result 1.pdf">Result 1</a></li>"""))
        assertEquals(listOf("Result 1 · Recruitment of nursing officers in various departments"), after.filter { it.link !in before }.map { it.title })
    }

    @Test fun aRowWithOnlyADate_datesTheRowsUnderIt() {
        val found = find("""<table class="t"><tr><td colspan="2">Dec 24, 2025</td></tr>""" + (1..2).joinToString("") { """<tr><td><a href="/r/$it">Directions to banks on digital payments, part $it</a></td><td><a href="/p/$it.pdf">120 kb</a></td></tr>""" } +
            """<tr><td colspan="2">Dec 22, 2025</td></tr><tr><td><a href="/r/9">Directions to banks on gold loans and pledges</a></td><td><a href="/p/9.pdf">90 kb</a></td></tr></table>""")
        assertEquals(listOf("2025-12-24", "2025-12-24", "2025-12-22"), found.map { day(it.date) })
        assertTrue("two of one day keep their order", found[0].date!! > found[1].date!!)
    }

    // ---- Blocks ----

    private val events = """<h1>Events</h1><div class="accordion">""" + (1..4).joinToString("") {
        """<div class="accordion-item"><h2><button aria-expanded="false">Foundation day of the hospital, year $it - ${20 - it}/09/2025</button></h2>
           <div class="body"><p>The day began with a walk through the gardens and ended with the staff awards of the year.</p>
           <a href="photos/$it.jpg" onclick="zoom()"><img src="photos/$it.jpg" onload="x()"></a></div></div>"""
    } + "</div>"

    @Test fun headingsThatOpenInPlace_areStoriesWithTheirTextAndPictures() {
        val found = find(events)
        assertEquals(4, found.size)
        assertEquals("Foundation day of the hospital, year 1", found.first().title)
        assertEquals("2025-09-19", day(found.first().date))
        assertTrue(found.first().html, "walk through the gardens" in found.first().html && "src=\"https://hospital.edu.in/photos/1.jpg\"" in found.first().html)
        assertFalse(found.first().html, "onclick" in found.first().html || "onload" in found.first().html)
        assertEquals("the same entry has the same address at the next refresh", found.map { it.link }, find(events).map { it.link })
    }

    /** Hindi letters are letters: a title with a number in it was taken for a bare "12", and the notice was left out. */
    @Test fun noticesInHindi_areReadLikeAnyOther() {
        val found = find("""<ul>
            <li><a href="/h/1">अस्पताल में 12वां अंतर्राष्ट्रीय योग दिवस - 21/06/2025</a></li>
            <li><a href="/h/2">कर्मचारियों के मूल्यांकन के संबंध में, दिनांकः- 14.05.2025</a></li>
            <li><a href="/h/3">जनवरी 2025 बैच के नए शैक्षणिक सत्र का शुभारंभ</a></li></ul>""")
        assertEquals(3, found.size)
        assertEquals("अस्पताल में 12वां अंतर्राष्ट्रीय योग दिवस", found[0].title)
        assertEquals("2025-06-21", day(found[0].date))
        assertEquals("कर्मचारियों के मूल्यांकन के संबंध में", found[1].title)
        assertEquals("2025-05-14", day(found[1].date))
        assertTrue(PageWords.isGeneric("View Document 12") && PageWords.isGeneric("Download (PDF) 242.5 KB") && PageWords.isGeneric("120 kb"))
        assertFalse(PageWords.isGeneric("12वां योग दिवस") || PageWords.isGeneric("Notice of 12 posts"))
    }

    // ---- Choosing ----

    @Test fun everyListOffered_isFoundAgainByItsSelector() {
        listOf(dated, table(), events).forEach { body ->
            val doc = Jsoup.parse(page(body), site)
            val offered = PageStories.lists(doc, site)
            assertEquals("the first offered is the one Lede picks", PageStories.find(doc, site).map { it.link }, offered.first().stories.map { it.link })
            offered.forEach { l -> assertEquals(l.selector, l.stories.map { it.link }.toSet(), PageStories.find(doc, site, l.selector!!).map { it.link }.toSet()) }
        }
    }

    @Test fun wordsAReaderGives_stillNarrowTheList() {
        val found = find((1..6).joinToString("") { """<h3><a href="/${if (it % 2 == 0) "sport" else "news"}/$it">A headline that is long enough, number $it</a></h3>""" }, "sport")
        assertEquals(listOf("/sport/2", "/sport/4", "/sport/6"), found.map { it.link.removePrefix("https://hospital.edu.in") })
    }

    // ---- Dates ----

    @Test fun datesThatAreNotThePublicationDay_areLeftAlone() {
        val dates = PageDates(Jsoup.parse("<p>x</p>"))
        val next = LocalDate.now().year + 1
        assertNull("a last day", dates.atEdge("Transfer of technologies (Last Date: January 4, 2025)"))
        assertNull("a day still to come", dates.atEdge("Convocation - 17/09/$next"))
        assertNull("a day in the middle of a title", dates.atEdge("Exam on 12/01/2025 for all batches"))
        assertEquals("2025-12-22", day(dates.atEdge("22/12/2025- Holiday notice")))
        assertEquals("2025-12-22", day(dates.atEdge("Merit list (Uploaded on 22/12/2025)")))
        assertEquals("Merit list of the year", PageDates.withoutEdgeDate("Merit list of the year (Uploaded on 22/12/2025)"))
        assertEquals("2025-12-25", day(dates.only("Published on: 25th December, 2025 10:30 AM")))
        assertNull(dates.only("Room 12 on the 3rd floor"))
    }

    @Test fun theDayInAFilesName_isAGuess() {
        val dates = PageDates(Jsoup.parse("<p>x</p>"))
        assertEquals("2025-12-22", day(dates.inAddress("https://x.in/a/NOTICE_SEAT_WITHDRAWN_22122025.pdf")))
        assertEquals("2025-12-22", day(dates.inAddress("https://x.in/a/Annexure%20A-%2022.12.25.pdf")))
        assertEquals("2025-11-01", day(dates.inAddress("https://x.in/uploads/2025/11/form.pdf")))
        assertNull(dates.inAddress("https://x.in/a/form_99887766.pdf"))
    }

    @Test fun aPageThatWritesTheMonthFirst_isReadThatWay() {
        assertEquals("2025-03-04", day(PageDates(Jsoup.parse("<p>03/04/2025 and 12/22/2025</p>")).only("03/04/2025")))
        assertEquals("2025-04-03", day(PageDates(Jsoup.parse("<p>03/04/2025</p>")).only("03/04/2025")))
    }

    // ---- The feed ----

    @Test fun onARefresh_aStoryWithNoDayOfItsOwn_isNewNow() {
        val address = WebFeed.addressOf(site)
        val first = WebFeed.build(address, page(table()))
        assertEquals("2025-08-14", day(first.entries.first().updatedDate))
        assertNull(first.entries.first().publishedDate)
        val now = Date()
        val later = WebFeed.build(address, page(table()), arrived = now)
        assertEquals(now, later.entries.first().updatedDate)
        assertEquals("a day on the page stays", "2025-08-14", day(later.entries[1].publishedDate))
        assertEquals("City Hospital", first.title)
        assertEquals("Events · City Hospital", WebFeed.build(address, page(events)).title)
    }

    @Test fun aPageReadInTheBrowser_keepsThatInItsAddress() {
        val plain = WebFeed.addressOf(site, "div.list > li > a", listOf("tender"))
        val live = WebFeed.asLive(plain)
        assertFalse(WebFeed.isLive(plain))
        assertTrue(WebFeed.isLive(live) && WebFeed.isWeb(live))
        assertEquals(site, WebFeed.pageOf(live))
        assertEquals(live, WebFeed.asLive(live))
        assertEquals(3, WebFeed.build(WebFeed.asLive(WebFeed.addressOf(site)), page(dated)).entries.size)
        assertFalse("leave-out words may leave nothing, and that is no fault", WebFeed.expectsStories(live))
        assertTrue(WebFeed.expectsStories(WebFeed.asLive(WebFeed.addressOf(site, "div.list > li > a"))))
        assertFalse(WebFeed.expectsStories(WebFeed.addressOf(site, "sport")))
    }

    @Test fun aProtectionsPage_isNotAStory() {
        assertTrue(WebPages.isRefusal("<html><head><title>Error</title></head><body>This page can't be displayed. Contact support for additional information.<br/>The incident ID is: N/A.</body></html>"))
        assertFalse(WebPages.isRefusal(page(dated + "<p>Access denied to visitors after six in the evening. " + "The wards are open to families in the afternoon. ".repeat(20) + "</p>")))
        assertEquals("windows-1252", WebPages.charsetIn("<meta http-equiv='Content-Type' content='text/html; charset=windows-1252'>".toByteArray()).name().lowercase())
    }

    @Test fun aNoticesOwnPage_keepsItsDocument() {
        val html = page("""<h1>Leave rules</h1><p>The leave rules are changed as per the order.</p><p><a href="/download/77">Download PDF</a> <a href="/notices.php">View all documents</a></p>""")
        val story = NoticePage.withDocuments("<div><p>The leave rules are changed as per the order.</p></div>", html, site)
        assertTrue(story, "https://hospital.edu.in/download/77" in story)
        assertFalse(story, "notices.php" in story)
        assertTrue(NoticePage.hasDocuments(story))
        val long = "<p>" + "A long article about the hospital. ".repeat(80) + "</p>"
        assertEquals("an article is left as it is", long, NoticePage.withDocuments(long, html, site))
    }

    // ---- The name a request carries ----

    private fun sentAs(request: Request): String? {
        var sent: Request? = null
        val chain = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Interceptor.Chain::class.java)) { _, method, args ->
            when (method.name) {
                "request" -> request
                "proceed" -> (args[0] as Request).let { sent = it; Response.Builder().request(it).protocol(okhttp3.Protocol.HTTP_1_1).code(200).message("OK").build() }
                else -> null
            }
        } as Interceptor.Chain
        UserAgentInterceptor.intercept(chain)
        return assertNotNull(sent).let { sent!!.header("User-Agent") }
    }

    @Test fun aPageAskedForAsTheBrowser_keepsThatName_andAFeedHasLedes() {
        val url = "https://hospital.edu.in/a"
        val asBrowser = Request.Builder().url(url).header("User-Agent", "Phone browser").tag(UserAgentInterceptor.KeepName::class.java, UserAgentInterceptor.KeepName).build()
        assertEquals("Phone browser", sentAs(asBrowser))
        assertEquals(me.ash.reader.infrastructure.di.USER_AGENT_STRING, sentAs(Request.Builder().url(url).header("User-Agent", "okhttp/5").build()))
    }
}
