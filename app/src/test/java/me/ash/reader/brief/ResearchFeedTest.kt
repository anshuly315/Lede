package me.ash.reader.brief

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import me.ash.reader.brief.discover.ResearchFeed
import me.ash.reader.brief.discover.ResearchFeed.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (23 Dec): new research papers on a subject as a feed (Europe PMC). The reply below is made up, in the service's shape. */
class ResearchFeedTest {
    private val reply = """<responseWrapper xmlns="" xmlns:epmc="https://www.europepmc.org/data"><version>6.9</version><hitCount>2</hitCount>
        <request><queryString>q</queryString><resultType>core</resultType><sort>FIRST_IDATE_D desc</sort></request>
        <resultList>
        <result><id>40000001</id><source>MED</source><pmid>40000001</pmid><doi>10.1000/example.2026.001</doi>
          <title>A single dose of &lt;i&gt;drug X&lt;/i&gt; after a first episode: a randomised trial.</title>
          <authorString>Rao A, Mehta B, Okafor C, Lindqvist D, Sato E, Costa F.</authorString>
          <authorList><author><fullName>Rao A</fullName><firstName>Asha</firstName></author></authorList>
          <journalInfo><volume>6</volume><journal><title>Journal of Examples</title><ISOAbbreviation>J Ex</ISOAbbreviation></journal></journalInfo>
          <pubYear>2027</pubYear>
          <abstractText>&lt;h4&gt;Background&lt;/h4&gt;Relapse is common in the first year. &lt;h4&gt;Methods:&lt;/h4&gt;We randomised 200 adults to drug X or placebo (5 mg/kg; p &amp;lt; 0.05 was the threshold).&lt;h4&gt;Results&lt;/h4&gt;Relapse fell from 30% to 18% with H&lt;sub&gt;2&lt;/sub&gt;O-based dosing.&lt;script&gt;alert(1)&lt;/script&gt;</abstractText>
          <pubTypeList><pubType>Randomized Controlled Trial</pubType><pubType>Journal Article</pubType></pubTypeList>
          <isOpenAccess>Y</isOpenAccess>
          <firstIndexDate>2026-12-23</firstIndexDate><firstPublicationDate>2026-12-22</firstPublicationDate>
        </result>
        <result><id>PPR900001</id><source>PPR</source><doi>10.1101/2026.12.20.000001</doi>
          <title>Drug X and sleep: a preprint</title>
          <authorString>Nair G.</authorString>
          <bookOrReportDetails><publisher>medRxiv</publisher></bookOrReportDetails>
          <abstractText>A plain abstract with no headings, about sleep after drug X in sixty volunteers.</abstractText>
          <pubTypeList><pubType>Preprint</pubType></pubTypeList>
          <isOpenAccess>N</isOpenAccess>
          <firstIndexDate>2026-12-21</firstIndexDate><firstPublicationDate>2026-12-20</firstPublicationDate>
        </result>
        <result><id></id><source>MED</source><title>No id, so no page to link to</title></result>
        </resultList></responseWrapper>"""

    @Test
    fun wordsBecomeTheSearchAndComeBackFromTheAddress() {
        val words = Words(listOf("ketamine depression", "\"treatment resistant\"", "Esketamine"), listOf("rat", "mice"), preprints = false)
        assertEquals(
            "(TITLE_ABS:(ketamine AND depression) OR TITLE_ABS:\"treatment resistant\" OR TITLE_ABS:esketamine) NOT (TITLE_ABS:rat OR TITLE_ABS:mice) AND (SRC:MED OR SRC:PMC)",
            ResearchFeed.queryOf(words),
        )
        val address = ResearchFeed.addressOf(words)
        assertTrue(address, address.startsWith("https://europepmc.org/search?query="))
        assertTrue(ResearchFeed.handles(address))
        assertEquals(words, ResearchFeed.wordsOf(address))
        assertEquals("https://europepmc.org/", ResearchFeed.siteOf(address))
        // With preprints (the start) and nothing left out.
        val plain = Words(listOf("covid-19 vaccine"))
        assertEquals("(TITLE_ABS:(covid-19 AND vaccine)) AND (SRC:MED OR SRC:PMC OR SRC:PPR)", ResearchFeed.queryOf(plain))
        assertEquals(plain, ResearchFeed.wordsOf(ResearchFeed.addressOf(plain)))
        assertFalse(ResearchFeed.handles("https://europepmc.org/search?query=ketamine"))
        assertNull(ResearchFeed.wordsOf("https://example.org/feed.xml"))
    }

    @Test
    fun theSearchLanguageCannotBeTypedIn() {
        // Brackets, colons and the operators are taken out of what is typed, so a chip is always plain words.
        assertEquals("(TITLE_ABS:(src AND ppr AND sleep)) AND (SRC:MED OR SRC:PMC OR SRC:PPR)", ResearchFeed.queryOf(Words(listOf("SRC:PPR) OR (sleep"))))
        assertEquals("(TITLE_ABS:sleep) AND (SRC:MED OR SRC:PMC OR SRC:PPR)", ResearchFeed.queryOf(Words(listOf("NOT sleep", "  ", "AND"))))
        assertEquals("", ResearchFeed.queryOf(Words(listOf("  ", "()"))))
        val api = ResearchFeed.apiOf(Words(listOf("sleep")))
        assertTrue(api, api.contains("sort=FIRST_IDATE_D+desc") && api.contains("resultType=core") && api.contains("format=xml"))
        // A chip with the separator in it does not become two.
        assertEquals(listOf("a b"), ResearchFeed.wordsOf(ResearchFeed.addressOf(Words(listOf("a|b"))))!!.any)
    }

    @Test
    fun aReplyBecomesAFeedOfPapers() {
        val words = Words(listOf("drug X"))
        val feed = ResearchFeed.feedOf(ResearchFeed.addressOf(words), words, reply)
        assertEquals("Research: drug X", feed.title)
        assertTrue(feed.link, feed.link.startsWith("https://europepmc.org/search?query=") && !feed.link.contains('#'))
        assertEquals(2, feed.entries.size) // the one without an id is left out
        val first = feed.entries[0]
        assertEquals("A single dose of drug X after a first episode: a randomised trial", first.title)
        assertEquals("https://europepmc.org/article/MED/40000001", first.link)
        assertEquals("Rao A et al.", first.author)
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        assertEquals("2026-12-23", day.format(first.publishedDate)) // the day it was taken in, not the day it was published
        val text = first.description.value
        assertTrue(text, text.startsWith("<p><b>Journal of Examples</b> · Randomized Controlled Trial · published 22 Dec 2026 · open access</p>"))
        assertTrue(text, text.contains("<p><b>Background.</b> Relapse is common in the first year.</p>"))
        assertTrue(text, text.contains("<p><b>Methods.</b> We randomised 200 adults to drug X or placebo (5 mg/kg; p &lt; 0.05 was the threshold).</p>"))
        assertTrue(text, text.contains("H<sub>2</sub>O-based dosing"))
        assertFalse(text, text.contains("script") || text.contains("alert"))
        assertTrue(text, text.contains("<p>Rao A, Mehta B, Okafor C, and 3 others</p>"))
        assertTrue(text, text.contains("<a href=\"https://doi.org/10.1000/example.2026.001\">doi:10.1000/example.2026.001</a>"))
        val second = feed.entries[1]
        assertEquals("https://europepmc.org/article/PPR/PPR900001", second.link)
        assertEquals("Nair G", second.author)
        assertTrue(second.description.value, second.description.value.startsWith("<p><b>medRxiv</b> · Preprint, not peer reviewed · published 20 Dec 2026</p><p>A plain abstract with no headings"))
    }

    @Test
    fun anAnswerThatIsNotAReplyIsAFailure() {
        val words = Words(listOf("sleep"))
        val failed = runCatching { ResearchFeed.feedOf(ResearchFeed.addressOf(words), words, "<html><body>Service unavailable</body></html>") }
        assertTrue(failed.isFailure)
        val none = ResearchFeed.feedOf(ResearchFeed.addressOf(words), words, "<responseWrapper><hitCount>0</hitCount><resultList></resultList></responseWrapper>")
        assertTrue(none.entries.isEmpty())
    }
}
