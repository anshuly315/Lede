package me.ash.reader.brief.feeds

import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import me.ash.reader.infrastructure.html.Readability
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 25 Dec: "check this features for other sites too, i want it to work properly"): what the page reader got
 * wrong on 184 pages of exam boards, hospitals, courts, ministries, papers and blogs, each fault on a page made up for it.
 */
class PageShapesTest {
    private val site = "https://board.gov.in/notices"
    private fun find(body: String, hint: String = "", at: String = site) = PageStories.find(Jsoup.parse("<html><head><title>City Board</title></head><body>$body</body></html>", at), at, hint)
    private fun day(d: Date?) = d?.let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(it) }
    private fun daysAgo(n: Long) = LocalDate.now().minusDays(n)
    private val subjects = listOf("Admission to the evening classes", "Repair of the main road bridge", "Water supply on the coming Sunday", "Closing of the old market gate", "Meeting of the ward committee")

    // ---- Menus ----

    @Test fun aWrapperNamedAfterItsSidebar_isStillThePage() {
        val list = subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i">$s, order $i</a></li>""" }
        for (wrapper in listOf("container layout-right-sidebar", "page has-sidebar", "table no-footer dataTable", "dropdown-page")) {
            val found = find("""<div class="$wrapper"><h1>Orders</h1><ul>$list</ul></div>""")
            assertEquals(wrapper, 5, found.size)
        }
    }

    /** PGIMER's front page: an old script's menu of plain boxes, drawn in a table, was offered as 40 stories. */
    @Test fun aMenuOfPlainBoxes_isNoList() {
        fun box(from: Int) = (from..from + 9).joinToString("") { """<a href="/page.jsp?dep=$it" target="iframe">About the office $it</a><span class="qmdivider"></span>""" }
        val menu = (0..4).joinToString("") { """<a href="#" class="qmparent">Offices ${'a' + it}</a><div id="">${box(it * 10)}</div>""" }
        assertEquals(0, find("""<table><tr><td><div id="qm0" class="qmmc">$menu</div></td></tr></table><p>Welcome to the institute.</p>""").size)
        // Notices under a heading that opens on the page are none: they say more in their own names.
        val opened = """<a href="#">Orders of this year</a><div>""" + subjects.withIndex().joinToString("") { (i, s) -> """<p><a href="/files/$i.pdf">$s, in full, with its annexures</a></p>""" } + "</div>"
        assertEquals(10, find("<div>$opened${opened.replace("/files/", "/old/").replace("this year", "last year")}</div>").size)
    }

    @Test fun aMenu_isNotOffered_whenTheListIsFilledInByScripts() {
        val menu = """<div class="main-menu"><ul>""" + (1..30).joinToString("") { """<li><a href="/office/$it">Section $it of the office</a></li>""" } + "</ul></div>"
        assertEquals(emptyList<String>(), find(menu + """<div id="app">{{notice.title}}</div>""").map { it.title })
        assertTrue("so the page is opened in the hidden browser next", PageStories.isThin(0, 0) && PageStories.isThin(3, 0))
        assertFalse(PageStories.isThin(3, 2) || PageStories.isThin(10, 0))
    }

    /** PGIMER's front page: 160 short names hanging under its menu's entries, and no word like "menu" anywhere. */
    @Test fun aMenuThatDropsDown_isNoList_whateverItIsCalled() {
        fun part(name: String, entries: List<String>) = """<li><a class="qmparent" href="#">$name</a><ul>""" + entries.withIndex().joinToString("") { (i, e) -> """<li><a href="/page.jsp?id=$name$i">$e</a></li>""" } + "</ul></li>"
        val menu = """<table><tr><td><ul class="qmmc">""" + part("About", listOf("Mission statement", "Directory of head of departments", "Golden jubilee souvenir", "Location map")) +
            part("Patients", listOf("Schedule of the outdoor clinics", "Reports of the laboratory", "Duty roster", "Drug de-addiction centre")) + "</ul></td></tr></table>"
        assertEquals(emptyList<String>(), find(menu).map { it.title })
        // Notices filed under their year hang under a link too, and are the list.
        val years = "<ul>" + listOf(2025, 2024).joinToString("") { y -> """<li><a href="/orders?year=$y">$y</a><ul>""" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$y-$i.pdf">$s, the order in full</a></li>""" } + "</ul></li>" } + "</ul>"
        assertEquals(10, find(years).size)
    }

    // ---- The site's other pages ----

    private val frontPage = """<ul class="menu"><li><a href="/about">About us</a></li><li><a href="/circulars">CIRCULARS</a></li><li><a href="/recruitment.jsp">Recruitment</a></li>
        <li><a href="/results">Click here for all results</a></li><li><a href="/whats-new">What's new</a></li><li><a href="/a.pdf">Notice of the board</a></li>
        <li><a href="https://elsewhere.com/news">News</a></li><li><a href="/committee">Examination committee</a></li>
        <li><a href="/n/7">Notice of the meeting of the ward committee on the closing of the bridge</a></li><li><a href="/tenders">View all tenders</a></li></ul>"""

    @Test fun aSitesOwnLists_areOfferedByName() {
        assertEquals(listOf("Circulars", "Recruitment", "What's new", "Results", "Tenders"), PageStories.boards(frontPage.replace("Click here for all results", "Results – click here"), "https://board.gov.in/").map { it.first })
        assertEquals("https://board.gov.in/circulars", PageStories.boards(frontPage, "https://board.gov.in/").first().second)
    }

    /** The Rajasthan departments' portal: three boxes, each with "View All" beside its heading. */
    @Test fun aListBehindViewAll_isNamedByItsHeading() {
        fun box(name: String, link: String) = """<div class="box"><div><h3>$name</h3><a href="$link">View All</a></div><ul><li><a href="$link/7">${subjects[2]}</a></li></ul></div>"""
        val offered = PageStories.boards(box("Press Releases", "/press-release/964") + box("Latest Updates", "/latest-update/964") + box("Our Schemes", "/schemes"), site)
        assertEquals(mapOf("Press Releases" to "https://board.gov.in/press-release/964", "Latest Updates" to "https://board.gov.in/latest-update/964"), offered.toMap())
    }

    @Test fun theyAreOffered_onAFrontPage_andWhereNothingWasFound() {
        fun offered(page: String, body: String) = WebFeed.addressOf(page).let { WebPages.elsewhere(WebPages.Look(it, body, WebFeed.build(it, body))) }.isNotEmpty()
        val list = "<main><ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i">$s, order $i</a> ${daysAgo(i + 1L)}</li>""" } + "</ul></main>"
        for (front in listOf("https://board.gov.in", "https://board.gov.in/", "https://board.gov.in/home", "https://board.gov.in/en/", "https://board.gov.in/PORTAL/GATE/home.jsp?x=1", "https://board.gov.in/index.php"))
            assertTrue(front, offered(front, frontPage + list))
        assertFalse("a page that gave its list needs no other", offered("https://board.gov.in/circulars", frontPage + list))
        assertTrue("one that gave none does", offered("https://board.gov.in/circulars", frontPage))
    }

    @Test fun socialLinks_areNoList() {
        assertEquals(emptyList<String>(), find((1..6).joinToString("") { """<p><a href="https://twitter.com/board/status/$it">The board says something short, number $it</a></p>""" }).map { it.title })
    }

    // ---- Headlines ----

    @Test fun aCardsLabelDayAndSummary_areNotItsHeadline() {
        val found = find(subjects.withIndex().joinToString("") { (i, s) ->
            """<div class="card"><a href="/n/$i"><span class="tag">Press releases</span><span>NEW</span><time>${daysAgo(i + 1L)}</time>
               <h3>$s</h3><p>The board met on this and has decided. The work begins next week, and the office will answer questions.</p></a></div>"""
        })
        assertEquals(subjects, found.map { it.title })
        assertEquals(day(Date.from(daysAgo(1).atStartOfDay(ZoneId.systemDefault()).toInstant())), day(found.first().date))
        assertTrue(found.first().html, "The board met on this" in found.first().html)
    }

    @Test fun aPictureLink_takesTheHeadlineBesideIt_notThePicturesWords() {
        val found = find(subjects.withIndex().joinToString("") { (i, s) ->
            """<div class="card"><a href="/n/$i"><img src="/p/$i.jpg" alt="A photograph of a building in the morning sun"></a><div><h3>$s</h3><a href="/n/$i">Read more</a></div></div>"""
        })
        assertEquals(subjects, found.map { it.title })
    }

    @Test fun theDistrictAStoryIsFiledUnder_isNoSecondLinkToIt() {
        val found = find(subjects.withIndex().joinToString("") { (i, s) ->
            """<div class="row"><a href="/n/$i"><h3>$s</h3></a><div class="meta"><a href="/district-$i-news">District number $i</a></div></div>"""
        })
        assertEquals(subjects, found.map { it.title })
        assertTrue(found.map { it.link }.toString(), found.all { "/n/" in it.link })
    }

    @Test fun aShortHeading_joinsWhatItAnnounces() {
        val found = find((1..4).joinToString("") { """<div class="card"><a href="/n/$it"><h4>Town Bank $it</h4><p>Engagement of officers in the second scale</p></a></div>""" })
        assertEquals("Town Bank 1: Engagement of officers in the second scale", found.first().title)
    }

    @Test fun theGapInsideAHeadline_isKept_andReadMoreIsNoPartOfIt() {
        fun titles(link: (Int) -> String) = find("<ul>" + (1..4).joinToString("") { "<li>${link(it)}</li>" } + "</ul>").map { it.title }
        assertEquals("Trains stand still How to get home on evening no. 1", titles { """<a href="/n/$it"><h3><span class="top">Trains stand still</span> <span class="headline">How to get home on evening no. $it</span></h3></a>""" }.first())
        assertEquals("Data breach hits railway customers in town no. 1", titles { """<a href="/n/$it"><span class="hidden">Read more: </span>Data breach hits railway customers in town no. $it</a>""" }.first())
    }

    @Test fun oneNameThirtyTimes_isNoList() {
        val rows = (1..9).joinToString("") { """<div class="row"><a href="/dl/$it-all.zip">With sources and docs of it</a></div>""" }
        assertEquals(emptyList<String>(), find("<main>$rows</main>").map { it.title })
    }

    /** The American food agency's recalls: the reason is written longest, the product is what the row is about. */
    @Test fun theReasonForANotice_isNotItsName_andAShortLinkedNameIs() {
        val recalls = "<table><tr><th>Date</th><th>Brand</th><th>Product Description</th><th>Recall Reason Description</th></tr>" + listOf("Pear and Apple Sauce", "Hazelnut Croissants", "Frozen Raw Cat Food").withIndex()
            .joinToString("") { (i, s) -> """<tr><td>${daysAgo(i + 1L)}</td><td><a href="/recall/$i">Brand $i</a></td><td>$s</td><td>Potential for a contamination of the kind numbered $i that was found in the works</td></tr>""" } + "</table>"
        assertEquals("Pear and Apple Sauce", find(recalls).first().title)
        val bulletins = "<table><tr><th>Bulletin</th><th>Languages</th><th>Published date</th></tr>" + listOf("June 2025", "May 2025", "April 2025").withIndex()
            .joinToString("") { (i, s) -> """<tr><td><a href="/bulletin/$i">$s</a></td><td>Translations of this bulletin are coming soon</td><td>${daysAgo(i * 30 + 1L)}</td></tr>""" } + "</table>"
        assertEquals(listOf("June 2025", "May 2025", "April 2025"), find(bulletins).map { it.title })
    }

    @Test fun aListWithItsPageNumbers_isNoPager() {
        val list = "<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i">$s</a></li>""" } + "</ul>"
        assertEquals(5, find("""<div class="pagination__parent">$list<div class="pagination"><a href="?p=2">2</a><a href="?p=3">3</a></div></div>""").size)
    }

    // ---- AIIMS Exams: cards that open by a script, files whose address is signed anew at every visit ----

    private fun signed(file: String, pass: String) = "https://store.board.gov.in/$file?X-Amz-Algorithm=AWS4&amp;X-Amz-Date=20261225T1249${pass}Z&amp;X-Amz-Expires=604800&amp;X-Amz-Signature=$pass"

    private fun board(pass: String) = "<div class='ticker'><marquee>" + (0..1).joinToString(" | ") { """<span><a href="${signed("$it.pdf", pass)}">${subjects[it]}, ward ${it + 1}</a></span>""" } + "</marquee></div><main>" +
        subjects.withIndex().joinToString("") { (i, s) -> """<div role="button" class="notice-card"><div><h6>$s, ward ${i + 1}</h6><span class="material-symbols-outlined">notifications</span><p><span class="material-symbols-outlined">calendar_today</span>Published: ${daysAgo(i + 1L)}</p></div></div>""" } + "</main>"

    @Test fun cardsThatOpenByAScript_haveTheirDays_andTheirPapersFromTheTicker() {
        val found = find(board("11"))
        assertEquals(subjects.withIndex().map { (i, s) -> "$s, ward ${i + 1}" }, found.map { it.title })
        assertEquals((1..5L).map { daysAgo(it).toString() }, found.map { day(it.date) })
        assertTrue(found[0].html, "https://store.board.gov.in/0.pdf\"" in found[0].html)
        assertFalse("the third has none anywhere", ".pdf" in found[2].html)
        assertTrue("the first shows its paper", NoticePage.onlyPaper(found[0].html) != null)
        assertFalse("its day stands over it already", "Published" in found[0].html)
        assertTrue("and one with nothing more to say leads to its page", "Open the page" in found[2].html)
        assertEquals("another visit, another pass, the same notices", found.map { it.link }, find(board("22")).map { it.link })
    }

    @Test fun aSignedAddress_isKnownWithoutItsPass_andOpenedWithIt() {
        val plain = "https://store.board.gov.in/0.pdf"
        assertEquals(plain, PageStories.unsigned(signed("0.pdf", "11").replace("&amp;", "&")))
        assertEquals("the pass last seen", signed("0.pdf", "22").replace("&amp;", "&"), SignedLinks.inPage(board("22"))[plain])
        assertEquals("what says which file stays", "https://files.org/get?id=7", PageStories.unsigned("https://files.org/get?id=7&Expires=1798202929&Signature=ab~c&Key-Pair-Id=K1"))
        listOf("https://files.org/get?id=7&sp=2", "https://files.org/a.pdf?v=3").forEach { assertEquals("no pass at all", it, PageStories.unsigned(it)) }
        assertTrue(SignedLinks.inPage("<a href='/a.pdf'>A</a>").isEmpty())
    }

    @Test fun wordsKeptOutOfSight_areNoPartOfAHeadline_andOneDiseaseOnTwoDays_isTwoStories() {
        val names = listOf("Middle East respiratory syndrome - a kingdom", "Middle East respiratory syndrome - a kingdom", "Yellow fever in the south of the region", "Mpox in the north of the region")
        val found = find("<div>" + names.withIndex().joinToString("") { (i, n) -> """<a class="item" href="/item/$i"><h4><span style="display: none">$n and all there is to say about it</span> <span>${daysAgo(i + 1L)} | </span> <span class="trimmed">$n</span></h4></a>""" } + "</div>")
        assertEquals(names, found.map { it.title })
    }

    @Test fun aCardCoveredByOneLink_leadsToItsPage_andACategoryIsNoStory() {
        val cards = subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/news/$i" class="cover"><span class="sr-only">$s today</span></a><div><h2>$s today</h2><p>The office tells what this means for everybody who lives in the town and near it. ${daysAgo(i + 1L)}</p></div></li>""" }
        assertEquals((0..4).map { "https://board.gov.in/news/$it" }, find("<main><ol>$cards</ol></main>").map { it.link })
        val named = find("<main>" + subjects.withIndex().joinToString("") { (i, s) -> """<div class="teaser"><a href="/news/$i">$s today</a><a href="/list?of=$i">Category: Things of the town</a></div>""" } + "</main>")
        assertEquals(subjects.map { "$it today" }, named.map { it.title })
    }

    @Test fun aSitesName_leavesOutItsFrontDoor() {
        listOf(
            "Home : Sector - Medical Education Portal, Government of Rajasthan" to "Sector - Medical Education Portal, Government of Rajasthan",
            "Home || AIIMS || Bathinda" to "AIIMS Bathinda", "Welcome to UGC, New Delhi, India" to "UGC, New Delhi, India", "City Hospital | Home" to "City Hospital",
            "होम : सेक्टोरल पोर्टल, राजस्थान सरकार" to "सेक्टोरल पोर्टल, राजस्थान सरकार", "Home" to "", "Home-made bread" to "Home-made bread", "The Home Office" to "The Home Office",
        ).forEach { (whole, name) -> assertEquals(name, PageWords.siteName(whole)) }
        val named = WebFeed.build(WebFeed.addressOf("https://board.gov.in/"), "<html><head><title>Home</title><meta property='og:site_name' content='State Board'></head><body>" + "<p>x</p>" + "</body></html>")
        assertEquals("State Board", named.title)
    }

    @Test fun aSitesOwnParts_areNoPartOfAStory() {
        val page = "<html><body><app-header><p>Menu</p></app-header><app-order><p>The order.</p></app-order><app-footer><p>The website is made by the office.</p></app-footer></body></html>"
        assertEquals("The order.", Readability.withoutParts(Jsoup.parse(page)).body().text())
        val way = "<body class='with-breadcrumbs'><nav aria-label='breadcrumb'><h2>Order Detail</h2><ol class='breadcrumb'><li><a href='/'>Home</a></li><li>Order Detail</li></ol></nav><div><p>The order.</p></div></body>"
        assertEquals("the way to the page is not the page", "The order.", Readability.withoutParts(Jsoup.parse(way)).body().text())
        val named = "<div class='page breadcrumb-page'><a href='/'>Home</a><p>The order.</p></div>"
        assertEquals("a wrapper named after it stays", "Home The order.", Readability.withoutParts(Jsoup.parse(named)).body().text())
    }

    @Test fun anEntryThatLeadsNowhere_opensItsBoard() {
        val entry = site + PageStories.ENTRY + "7"
        assertTrue("\"https://board.gov.in/notices\"" in NoticePage.withWay("<p>Published: 24 December 2026</p>", entry))
        val withPaper = PageStories.documentLines(listOf("Open the document (PDF)" to "https://board.gov.in/a.pdf"))
        assertEquals("it leads somewhere", withPaper, NoticePage.withWay(withPaper, entry))
    }

    @Test fun aPdfShownOnThePage_isItsDocument() {
        fun papers(body: String) = PageStories.documents("<body><main>$body</main></body>", "https://board.gov.in/notice/7").map { it.second }
        assertEquals(listOf("https://board.gov.in/files/7.pdf"), papers("""<iframe src="/files/7.pdf"></iframe>"""))
        assertEquals("told to a viewer", listOf("https://board.gov.in/files/7%20a.pdf"), papers("""<iframe src="/viewer/web/viewer.html?file=%2Ffiles%2F7%20a.pdf"></iframe>"""))
        assertEquals(listOf("https://files.org/7.pdf"), papers("""<iframe src="https://docs.google.com/gview?url=https://files.org/7.pdf&embedded=true"></iframe>"""))
        assertEquals("a map is none", emptyList<String>(), papers("""<iframe src="https://maps.example.org/embed?place=7"></iframe>"""))
    }

    @Test fun aHeadlineWrittenOnceForEachLanguage_isSaidOnce() {
        val found = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i"><span>$s</span><span>$s</span><span>$s</span></a></li>""" } + "</ul>")
        assertEquals(subjects, found.map { it.title })
    }

    @Test fun theListsOwnNumbers_areNotPartOfTheTitles() {
        val found = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i">${i + 1}. $s</a></li>""" } + "</ul>")
        assertEquals(subjects, found.map { it.title })
    }

    @Test fun aStoryAndItsVideo_areOneStory_butTwoPapersOfOneName_areTwo() {
        fun twice(second: (Int) -> String) = find("<ul>" + (1..4).joinToString("") { """<li><a href="/news/$it">The long headline of a story in town, number $it</a> <a href="${second(it)}">The long headline of a story in town, number $it</a></li>""" } + "</ul>")
        assertEquals(4, twice { "/video/$it" }.size)
        assertEquals(8, twice { "/papers/$it.pdf" }.size)
    }

    @Test fun addressesAndPlaceholders_areNoHeadlines() {
        assertEquals(emptyList<String>(), find((1..5).joinToString("") { """<p><a href="/n/$it">https://mirror$it.example.org/pub/files</a></p>""" }).map { it.title })
        assertEquals(emptyList<String>(), find((1..5).joinToString("") { """<p><a href="/n/$it">some-longer-name$it.org</a></p>""" }).map { it.title })
    }

    @Test fun aNoticeNamedOnlyAdvertisement_isKept_andADownloadButtonIsNot() {
        fun list(name: String) = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i.pdf">$s</a></li>""" } + """<li><a href="/n/9.pdf">$name</a></li></ul>""").map { it.title }
        assertTrue("Advertisement" in list("Advertisement"))
        assertFalse("Download" in list("Download"))
    }

    // ---- Where a link leads ----

    @Test fun aPageUnderAbout_isAStory_andAboutItselfIsNot() {
        val found = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/about/news/$i">$s</a></li>""" } + """<li><a href="/about">All about the board and its long history</a></li><li><a href="/category/water">Everything about water in the town</a></li></ul>""")
        assertEquals(subjects, found.map { it.title })
    }

    @Test fun aNoticeThatOpensByAScript_isFollowed() {
        val rows = subjects.withIndex().joinToString("") { (i, s) ->
            """<tr><td>Department of Roads</td><td>$s</td><td>${daysAgo(i + 2L)}</td><td><button onclick="window.location.href='order_$i.html'">View</button></td></tr>"""
        }
        val found = find("""<table><tr><th>Office</th><th>Post</th><th>Opening date</th><th>More</th></tr>$rows</table>""", at = "https://board.gov.in/orders/all.html")
        assertEquals("the office is the same in every row: the title is what differs", subjects, found.map { it.title })
        assertEquals("https://board.gov.in/orders/order_0.html", found.first().link)
        val links = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="javascript:openPdf('/files/$i.pdf')">$s</a></li>""" } + "</ul>")
        assertEquals("https://board.gov.in/files/0.pdf", links.first().link)
    }

    @Test fun noticesKeptOnGoogleDrive_areTheSitesOwn_andOpenAsDocuments() {
        val found = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="https://drive.google.com/file/d/1AbCdEfGhIjKlMnOp$i/view?usp=sharing">$s</a></li>""" } + "</ul>")
        assertEquals(5, found.size)
        assertTrue(PageStories.isPaper(found.first().link))
        assertEquals("https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOp0", PageStories.fileAddress(found.first().link))
        assertEquals("https://docs.google.com/document/d/1AbCdEfGhIjKl/export?format=pdf", PageStories.fileAddress("https://docs.google.com/document/d/1AbCdEfGhIjKl/edit"))
        assertFalse("a folder is no document", PageStories.isPaper("https://drive.google.com/drive/folders/1AbCdEfGhIjKl"))
        assertEquals("https://board.gov.in/a.pdf", PageStories.fileAddress("https://board.gov.in/a.pdf" + PageStories.PAPER))
    }

    // ---- Lists beside one another ----

    @Test fun aListInsideAMixOfOneStyle_isFoundByItsOtherStyles() {
        fun link(i: Int, words: String, own: String) = """<div class="box base card_${own}__4xY2z"><a href="/x/$own/$i">$words</a></div>"""
        val body = (1..12).joinToString("") { link(it, "Place $it here", "region") } + subjects.withIndex().joinToString("") { (i, s) -> link(i, "$s, says the mayor today", "story") } + (1..12).joinToString("") { link(it, "Policy no. $it", "foot") }
        val found = find("<main>$body</main>")
        assertEquals(5, found.size)
        assertTrue(found.map { it.link }.toString(), found.all { "/x/story/" in it.link })
    }

    @Test fun aVeryLongTable_givesItsNewest_whicheverEndTheyAreAt() {
        fun rows(newestFirst: Boolean) = (0 until 1000).map { if (newestFirst) it else 999 - it }.joinToString("") { n -> """<tr><td>$n</td><td><a href="/n/$n.pdf">Notice of the board about matter number $n of the town</a></td><td>${daysAgo(n + 1L)}</td></tr>""" }
        for (newestFirst in listOf(true, false)) {
            val found = find("<table><tr><th>S.No.</th><th>Subject</th><th>Date</th></tr>${rows(newestFirst)}</table>")
            assertEquals(60, found.size)
            assertEquals("https://board.gov.in/n/0.pdf", found.first().link)
        }
    }

    // ---- Dates ----

    private val dates = PageDates(Jsoup.parse("<p>x</p>"))

    @Test fun daysInAFewWords_areRead() {
        assertEquals(daysAgo(2).toString(), day(dates.only("2d ago")))
        assertEquals(daysAgo(1).toString(), day(dates.only("Yesterday")))
        assertEquals(daysAgo(14).toString(), day(dates.only("Posted 2 weeks ago")))
        val lately = daysAgo(10)
        val name = lately.month.name.take(3).lowercase().replaceFirstChar(Char::uppercase)
        assertEquals("a day without its year is the last such day", lately.toString(), day(dates.only("$name ${"%02d".format(lately.dayOfMonth)}")))
        assertEquals("2025-12-24", day(dates.only("24-Dec-25")))
        assertNull("no day at all", dates.only("Room for 3 more"))
        assertNull("a time of day beside a day is no year", dates.only("24 Dec, 25 people came"))
    }

    @Test fun aMonthAlone_isALikelyDay() {
        assertEquals("2025-12-01", day(dates.monthIn(Jsoup.parse("<div><b>December 2025</b><p>Minutes of the meeting held in the hall</p></div>"))))
        assertEquals("2025-12-01", day(dates.monthOf("December", "https://board.gov.in/files/2025/137_Order.pdf")))
        assertNull(dates.monthOf("December", "https://board.gov.in/files/137_Order.pdf"))
    }

    @Test fun theMomentAFileWasPutUp_isInItsName() {
        assertEquals("2025-12-24", day(dates.inAddress("https://board.gov.in/a/Notice_20251224183448.pdf")))
        val second = Instant.parse("2025-12-24T10:00:00Z").epochSecond
        assertEquals("2025-12-24", day(dates.inAddress("https://board.gov.in/a/${second}_advt07.pdf")))
        assertNull(dates.inAddress("https://board.gov.in/a/9998887770.pdf"))
    }

    @Test fun shortYears_followThePagesOwnOrder() {
        assertEquals("2025-03-04", day(PageDates(Jsoup.parse("<p>03/04/25, 12/22/25</p>")).only("03/04/25")))
        assertEquals("2025-04-03", day(PageDates(Jsoup.parse("<p>03/04/25, 22/12/25</p>")).only("03/04/25")))
    }

    /** The owner's phone, 25 Dec: the site's blinking "New!" stood as every notice's picture. */
    @Test fun aBadge_isNoPicture_andNorIsOneThatAllShare() {
        fun list(picture: (Int) -> String) = find("<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="/n/$i">$s, order $i</a> ${picture(i)}</li>""" } + "</ul>").map { it.html }
        for (badge in listOf("/img/new.gif", "/img/New-1.gif", "/a/new_red.gif?v=2", "/a/ibpsnewg.gif", "/i/pdf.png", "/i/new-icon.png"))
            assertTrue(badge, list { i -> if (i == 0) """<img src="$badge">""" else "" }.none { "<img" in it })
        assertTrue("one picture on all of them", list { """<img src="/theme/featured.jpg">""" }.none { "<img" in it })
        // Their own pictures stay, a moving one and one of something new among them, also beside a badge.
        val own = list { i -> """<img src="/img/new.gif"><img src="/photos/${if (i == 0) "cat-$i.gif" else "new-bridge-$i.jpg"}">""" }
        assertTrue(own.toString(), own.withIndex().all { (i, h) -> "/photos/" in h && "-$i." in h && "new.gif" !in h })
    }

    @Test fun aRefresh_findsTheSameStories() {
        val body = "<ul>" + subjects.withIndex().joinToString("") { (i, s) -> """<li><a href="board.php">$s</a> <i>${daysAgo(i + 1L)}</i></li>""" } + "</ul>"
        assertEquals(find(body).map { it.link }, find(body).map { it.link })
        assertEquals("five notices behind one address are five stories", 5, find(body).map { it.link }.distinct().size)
        assertNotEquals(find(body).first().link, PageStories.plainAddress(find(body).first().link))
    }
}
