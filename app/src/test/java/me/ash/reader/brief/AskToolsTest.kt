package me.ash.reader.brief

import me.ash.reader.brief.ai.AskIntent
import me.ash.reader.brief.ai.AskTools
import me.ash.reader.brief.ai.AskTools.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskToolsTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L

    private fun filler(n: Int, word: String) = (1..n).joinToString(" ") { "The $word committee met again on day $it and nothing was decided about roads." }

    @Test
    fun intent() {
        assertEquals(AskIntent.Compare, AskTools.intent("How do other sources report this?"))
        assertEquals(AskIntent.Background, AskTools.intent("What is the background here?"))
        assertEquals(AskIntent.Background, AskTools.intent("What happened so far?"))
        assertEquals(AskIntent.Article, AskTools.intent("Why did the minister resign?"))
    }

    @Test
    fun paragraphsFromTagsAndFromPlainText() {
        val html = "<h2>Budget</h2><p>${filler(3, "budget")}</p><blockquote><p>${filler(2, "quote")}</p></blockquote><p>${filler(2, "last")}</p>"
        val paras = AskTools.paragraphs(html)
        assertEquals(3, paras.size)
        assertTrue(paras[0], paras[0].startsWith("Budget The budget committee")) // the heading joins its paragraph
        val plain = AskTools.paragraphs(filler(30, "plain"))
        assertTrue("cut by sentences: ${plain.size}", plain.size > 3)
        assertTrue(plain.all { it.length <= 900 })
    }

    @Test
    fun pickFindsTheEndOfALongArticle() {
        val paras = (1..40).map { filler(4, "para$it") } + "The governor said the dam at Tehri will reopen on 14 March after repairs costing 320 crore." + filler(3, "tail")
        val whole = paras.sumOf { it.length }
        val picked = AskTools.pick(paras, "When will the Tehri dam reopen?", room = 3_000)
        assertTrue(whole > 10_000)
        assertTrue(picked.partial)
        assertTrue(picked.text.length <= 3_100)
        assertTrue(picked.text, picked.text.contains("14 March")) // far past the first 4,500 characters
        assertTrue(picked.text.startsWith(paras[0].take(40))) // the opening comes along
        assertTrue(picked.text.contains("[…]"))
    }

    @Test
    fun pickPutsFiguresFirstForAComparison() {
        // Two paragraphs equally about the dam; only one has the numbers a comparison is about, and only one fits.
        val words = "The dam at Tehri and its gates were discussed again by the irrigation department at the meeting, where officials spoke at length about the dam."
        val figures = "The dam at Tehri and its gates will cost 320 crore to repair and reopen on 14 March, the irrigation department said, after 18 months of work on the dam."
        val paras = listOf(filler(3, "opening")) + (1..10).map { filler(4, "para$it") } + words + (11..20).map { filler(4, "para$it") } + figures + (21..30).map { filler(4, "para$it") }
        val room = paras[0].length + figures.length + 60
        val plain = AskTools.pick(paras, "Tehri dam gates irrigation department", room = room, lead = 1)
        val compared = AskTools.pick(paras, "Tehri dam gates irrigation department", room = room, lead = 1, figures = true)
        assertTrue(compared.text, compared.text.contains("320 crore"))
        assertFalse(compared.text, compared.text.contains("spoke at length"))
        assertTrue(plain.text, plain.text.contains("spoke at length") || plain.text.contains("320 crore")) // without it, either may win
    }

    @Test
    fun pickSamplesTheWholeArticleForAGeneralQuestion() {
        val paras = (1..30).map { filler(4, "para$it") }
        val picked = AskTools.pick(paras, "zzz qqq", room = 2_500)
        assertTrue(picked.text.contains("para1 ")) // start
        assertTrue(picked.text.contains("para30 ")) // end
        assertTrue(picked.text.contains("para16 ")) // middle
    }

    @Test
    fun pickUsesTheEarlierQuestionForAFollowUp() {
        val paras = (1..30).map { filler(4, "para$it") }.toMutableList()
        paras[20] = "Sitharaman told reporters the fiscal deficit target stays at 4.4 per cent and she would not resign."
        val picked = AskTools.pick(paras, "And what did she tell reporters?", room = 2_000, earlier = listOf("What is Sitharaman's deficit target?"))
        assertTrue(picked.text, picked.text.contains("4.4 per cent"))
    }

    @Test
    fun pickKeepsAShortArticleWhole() {
        val paras = listOf("One.", "Two.", "Three.")
        val picked = AskTools.pick(paras, "anything", room = 500)
        assertFalse(picked.partial)
        assertEquals("One.\n\nTwo.\n\nThree.", picked.text)
    }

    @Test
    fun relatedFindsOtherOutletsAndEarlierCoverage() {
        val self = Row("a", "Tehri dam to reopen in March after repairs, governor says", "The Tehri dam in Uttarakhand will reopen on 14 March.", now, "The Hindu - National")
        val noise = (1..200).map { Row("n$it", "Minister says new policy $it will help farmers and markets", "Something else entirely number $it.", now - it * 3_600_000L, "Feed ${it % 9}") }
        val pool = noise + listOf(
            self,
            Row("b", "Governor: Tehri dam reopens in March following repairs", "Repairs to the Tehri dam cost 320 crore.", now - 3_600_000L, "Indian Express › India"),
            Row("c", "Tehri dam reopen date set for March, says governor", "Same story from the same outlet.", now - 2 * 3_600_000L, "The Hindu - Science"),
            Row("d", "Cracks found in Tehri dam wall, officials order closure", "Engineers found cracks in the wall.", now - 12 * day, "BBC News"),
            Row("e", "Tehri dam closure leaves villages without water", "Villages downstream of the dam.", now - 9 * day, "Scroll"),
            Row("f", "Governor says budget will help farmers", "Nothing about any dam.", now - 5 * day, "Mint"),
        )
        val r = AskTools.related(self, pool)
        assertEquals(listOf("b"), r.same.map { it.id }) // "c" is the same outlet: not another source
        assertEquals(listOf("d", "e"), r.earlier.map { it.id }) // oldest first; "f" shares only a common word
    }

    @Test
    fun relatedIsEmptyWhenNothingMatches() {
        val self = Row("a", "Tehri dam to reopen in March after repairs", "", now, "The Hindu")
        val pool = (1..50).map { Row("n$it", "Cricket board names squad $it for the tour", "", now - it * 3_600_000L, "Feed") }
        val r = AskTools.related(self, pool)
        assertTrue(r.same.isEmpty())
        assertTrue(r.earlier.isEmpty())
    }

    @Test
    fun checkReportsWhatIsNotInTheSources() {
        val sources = "Repairs cost 320 crore. The dam reopens on 14 March. \"We will not open it a day early,\" the governor said. About 1,200 families moved."
        val good = "The dam reopens on 14 March [A]. Repairs cost 320 crore [A], and 1200 families moved [1]. The governor said \"we will not open it a day early\" [A]."
        assertTrue(AskTools.check(good, sources).toString(), AskTools.check(good, sources).clean)
        val bad = "The dam reopens on 21 March [A] at a cost of 450 crore [A]. The governor said \"the dam is perfectly safe for everyone\" [A]."
        val c = AskTools.check(bad, sources)
        assertEquals(listOf("21", "450"), c.numbers)
        assertEquals(listOf("the dam is perfectly safe for everyone"), c.quotes)
    }

    @Test
    fun checkLeavesTagsListsSmallNumbersAndOwnKnowledgeAlone() {
        val sources = "The dam reopens on 14 March."
        val answer = "1. It reopens on 14 March [A][B2].\n2. There are 3 reasons [12].\n\nFrom general knowledge: Tehri is 260 metres high and was finished in 2006."
        assertTrue(AskTools.check(answer, sources).toString(), AskTools.check(answer, sources).clean)
        assertTrue(AskTools.check("It was 45 in 2019.", sources, question = "What happened in 2019 to the 45?").clean) // from the question
    }

    @Test
    fun namesComeFromTheTextAndTheHeadlineFirst() {
        val text = "The Tehri Dam will reopen on 14 March, the governor said. Engineers from Bharat Heavy Electricals checked the wall. " +
            "However, villagers near the Tehri Dam are not convinced. Nirmala Sitharaman visited on Monday. Sitharaman promised funds. Repairs began in December."
        val names = AskTools.names("Tehri dam to reopen in March after repairs", text)
        assertEquals("Tehri Dam", names.first()) // in the headline, twice in the text
        assertTrue(names.toString(), "Nirmala Sitharaman" in names) // the full name, not "Sitharaman" too
        assertFalse(names.toString(), names.any { it == "Sitharaman" || it == "However" || it == "Repairs" || it == "Monday" || it == "December" })
        assertTrue(AskTools.names("कुछ शीर्षक", "यह एक वाक्य है। यह दूसरा वाक्य है।").isEmpty())
    }

    @Test
    fun newsQueryQuotesTheFirstName() {
        assertEquals("\"Tehri Dam\" Nirmala Sitharaman reopen March", AskTools.newsQuery("Tehri dam to reopen in March after repairs", listOf("Tehri Dam", "Nirmala Sitharaman")))
        assertEquals("Tehri dam reopen March repairs governor", AskTools.newsQuery("Tehri dam to reopen in March after repairs, governor says", emptyList()))
    }

    @Test
    fun wikiPageMustBeAboutTheName() {
        val article = me.ash.reader.brief.intel.StoryClusters.tokens("Tehri dam to reopen in March. Nirmala Sitharaman visited the dam in Uttarakhand.")
        assertTrue(AskTools.wikiFits("Tehri Dam", "Tehri Dam", article))
        assertTrue(AskTools.wikiFits("Nirmala Sitharaman", "Sitharaman", article))
        assertFalse(AskTools.wikiFits("Tehri (film)", "Tehri Dam", article))
        assertFalse(AskTools.wikiFits("Koteshwar Dam", "Tehri Dam", article)) // a neighbour the article never names
    }

    @Test
    fun searchedPoolNeedsNoRareWord() {
        val self = Row("a", "Tehri dam to reopen in March after repairs, governor says", "", now, "The Hindu")
        val pool = (1..12).map { Row("w$it", "Tehri dam: villagers protest closure, day $it", "", now - (it + 2) * day, "Outlet $it") } +
            Row("x", "Governor says Tehri dam reopens in March following repairs", "", now - 3_600_000L, "The Week")
        assertTrue(AskTools.related(self, pool).earlier.isEmpty()) // "tehri" and "dam" are in every headline: not rare
        val r = AskTools.related(self, pool, maxEarlier = 5, searched = true)
        assertEquals(listOf("x"), r.same.map { it.id })
        assertEquals(5, r.earlier.size)
        assertTrue(r.earlier.zipWithNext().all { (a, b) -> a.date <= b.date })
    }

    @Test
    fun bingFeed() {
        val feed = """<?xml version="1.0" encoding="utf-8" ?><rss version="2.0" xmlns:News="https://www.bing.com/news/search"><channel><title>x - BingNews</title>
            <item><title>Uttarakhand HC disposes of Tehri dam safety PIL</title><link>http://www.bing.com/news/apiclick.aspx?ref=FexRss&amp;aid=&amp;tid=6b2b&amp;url=https%3a%2f%2fwww.theweek.in%2fwire-updates%2fnational%2f2026%2f12%2f18%2fpil.html&amp;c=766&amp;mkt=en-in</link><description>The Uttarakhand High Court Friday disposed of a PIL ...</description><pubDate>Fri, 18 Dec 2026 08:00:00 GMT</pubDate><News:Source>The Week</News:Source><News:Image>http://www.bing.com/th?id=ON&amp;pid=News</News:Image></item>
            <item><title>No source here</title><link>https://example.org/a</link><pubDate>Fri, 18 Dec 2026 08:00:00 GMT</pubDate></item></channel></rss>"""
        val rows = AskTools.parseBing(feed)
        assertEquals(1, rows.size)
        assertEquals("https://www.theweek.in/wire-updates/national/2026/12/18/pil.html", rows[0].link)
        assertEquals("The Week", rows[0].feed)
        assertEquals("Uttarakhand HC disposes of Tehri dam safety PIL", rows[0].title)
        assertTrue(rows[0].desc.startsWith("The Uttarakhand High Court"))
        assertTrue(rows[0].date > 1_700_000_000_000L)
    }

    @Test
    fun wikipediaAndWikidataReplies() {
        val long = "is a multi-purpose rock and earth-fill embankment dam on the Bhagirathi River in New Tehri, Uttarakhand, India."
        val reply = """<?xml version="1.0"?><api batchcomplete=""><query><pages>
            <page _idx="3" pageid="3" ns="0" title="Koteshwar Dam" index="3"><extract xml:space="preserve">The Koteshwar Dam $long</extract></page>
            <page _idx="9" pageid="9" ns="0" title="Tehri" index="2"><extract xml:space="preserve">Tehri may refer to: several things, none of which is a page of its own, listed here one by one for the reader.</extract></page>
            <page _idx="1" pageid="1" ns="0" title="Tehri Dam" index="1"><extract xml:space="preserve">The Tehri Dam $long</extract></page></pages></query></api>"""
        val pages = AskTools.parseWiki(reply)
        assertEquals(listOf("Tehri Dam", "Koteshwar Dam"), pages.map { it.title }) // best first; the list of meanings is dropped
        assertTrue(pages[0].text.startsWith("The Tehri Dam is a multi-purpose"))
        val data = """<?xml version="1.0"?><api success="1"><search><entity id="Q69091" label="Tehri Dam" description="dam in India"><display/></entity></search></api>"""
        assertEquals("Tehri Dam: dam in India.", AskTools.parseWikidata(data, "tehri dam")?.text)
        assertEquals(null, AskTools.parseWikidata(data, "Tehri"))
    }

    @Test
    fun studies() {
        val abstract = "&lt;h4&gt;Background&lt;/h4&gt; Intravenous ketamine produces rapid antidepressant effects in treatment-resistant depression, but these benefits are often short-lived. We randomised 60 adults."
        val reply = """<responseWrapper><resultList>
            <result><id>1</id><title>Behavioural activation as an adjunct to intravenous ketamine for treatment-resistant depression.</title><authorList><author><fullName>X</fullName></author></authorList><journalInfo><journal><title>NEJM Evid</title></journal></journalInfo><pubYear>2026</pubYear><abstractText>$abstract</abstractText></result>
            <result><id>2</id><title>A paper without an abstract</title><pubYear>2025</pubYear></result>
            <result><id>3</id><title>Something on medRxiv about ketamine depression trials</title><pubYear>2026</pubYear><abstractText>$abstract</abstractText><bookOrReportDetails><publisher>medRxiv</publisher></bookOrReportDetails></result>
            </resultList></responseWrapper>"""
        val found = AskTools.parseStudies(reply)
        assertEquals(2, found.size)
        assertEquals("NEJM Evid", found[0].where)
        assertEquals("medRxiv", found[1].where)
        assertEquals("2026", found[0].year)
        assertTrue(found[0].abstract, found[0].abstract.startsWith("Background Intravenous ketamine"))
        val news = "Ketamine with therapy keeps depression away longer, trial finds"
        val text = "Researchers who ran the trial said behavioural activation helped patients on intravenous ketamine with treatment-resistant depression. The study was published in a journal."
        assertTrue(AskTools.studyLike(news, text))
        assertFalse(AskTools.studyLike("Tehri dam to reopen in March", "The governor said the dam will reopen."))
        val tokens = me.ash.reader.brief.intel.StoryClusters.tokens("$news $text")
        assertTrue(AskTools.studyFits(found[0], tokens))
        assertFalse(AskTools.studyFits(AskTools.Study("Dam safety in the Himalaya", "J", "2020", "x"), tokens))
        assertTrue(AskTools.check("The trial enrolled 60 adults [S1] and is described on Wikipedia [W2].", "We randomised 60 adults.").clean)
    }
}
