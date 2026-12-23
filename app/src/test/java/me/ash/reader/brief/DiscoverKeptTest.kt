package me.ash.reader.brief

import me.ash.reader.brief.foryou.DiscoverKept
import me.ash.reader.brief.foryou.DiscoverKept.Kept
import me.ash.reader.brief.foryou.DiscoverKept.Meta
import me.ash.reader.brief.foryou.ForYouItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (23 Dec): Discover's kept list and the summaries read from the stories' pages. */
class DiscoverKeptTest {
    private val items = listOf(
        ForYouItem("Dam at Tehri to reopen\tin March", "https://news.google.com/rss/articles/AAA?oc=5", "The Hindu", 1_800_000_000_000L, "Uttarakhand"),
        ForYouItem("Two lines\nin one title", "https://news.google.com/rss/articles/BBB?oc=5", "", 0L, "Top stories"),
    )

    @Test
    fun aListComesBackAsItWasKept() {
        val key = DiscoverKept.key(null, listOf("Psychiatry", "Health policy India"), "IndiaEnglish", top = true)
        val back = DiscoverKept.decode(key, DiscoverKept.encode(key, Kept(items, 42L)))!!
        assertEquals(42L, back.savedMs)
        assertEquals(2, back.items.size)
        assertEquals("Dam at Tehri to reopen in March", back.items[0].title) // a tab in a title cannot break the line
        assertEquals(items[0].link, back.items[0].link)
        assertEquals("The Hindu", back.items[0].source)
        assertEquals(1_800_000_000_000L, back.items[0].publishedMs)
        assertEquals("Two lines in one title", back.items[1].title)
        assertEquals("", back.items[1].source)
        assertEquals("Top stories", back.items[1].topic)
    }

    @Test
    fun aListForOtherTopicsOrABrokenFileIsNotUsed() {
        val key = DiscoverKept.key(null, listOf("Psychiatry"), "IndiaEnglish", top = true)
        val text = DiscoverKept.encode(key, Kept(items, 42L))
        assertNull(DiscoverKept.decode(DiscoverKept.key(null, listOf("Cricket"), "IndiaEnglish", top = true), text))
        assertNull(DiscoverKept.decode(DiscoverKept.key(null, listOf("Psychiatry"), "IndiaEnglish", top = false), text))
        assertNull(DiscoverKept.decode(DiscoverKept.key("Top", listOf("Psychiatry"), "IndiaEnglish", top = true), text))
        assertNull(DiscoverKept.decode(key, ""))
        assertNull(DiscoverKept.decode(key, "something else entirely"))
        assertNull(DiscoverKept.decode(key, text.lineSequence().first() + "\n")) // no stories in it
    }

    @Test
    fun picturesAndSummariesComeBack() {
        val entries = listOf("https://a/1" to (Meta("https://img/1.jpg", "A summary\twith a tab") to 7L), "https://a/2" to (Meta("", "Only words") to 9L))
        val back = DiscoverKept.decodeMeta(DiscoverKept.encodeMeta(entries))
        assertEquals(2, back.size)
        assertEquals(Meta("https://img/1.jpg", "A summary with a tab"), back[0].second.first)
        assertEquals(9L, back[1].second.second)
        assertEquals("", back[1].second.first.image)
        assertTrue(DiscoverKept.decodeMeta("not the file").isEmpty())
    }

    @Test
    fun aPageGivesItsPictureAndItsSummary() {
        val html = """<html><head><meta charset="utf-8">
            <meta property="og:image" content="/img/dam.jpg">
            <meta property="og:description" content="The reservoir will reopen on 14 March after repairs to its spillway gates, the irrigation department said on Tuesday.">
            <meta name="description" content="Something else that is long enough to count as a description of the page."></head><body>…</body></html>"""
        val meta = DiscoverKept.pageMeta(html, "https://www.example.org/news/dam", "Dam at Tehri to reopen in March")
        assertEquals("https://www.example.org/img/dam.jpg", meta.image)
        assertTrue(meta.summary, meta.summary.startsWith("The reservoir will reopen on 14 March"))
        // No og tags: the older ones.
        val old = """<head><meta name="twitter:image" content="https://cdn.example.org/a.png"><meta name="description" content="Farmers downstream had asked for the gates to be repaired before the summer sowing begins in April."></head>"""
        val older = DiscoverKept.pageMeta(old, "https://www.example.org/x", "Dam at Tehri to reopen in March")
        assertEquals("https://cdn.example.org/a.png", older.image)
        assertTrue(older.summary.startsWith("Farmers downstream"))
        assertTrue(DiscoverKept.pageMeta("<html><body>nothing</body></html>", "https://www.example.org/x", "T").empty)
    }

    @Test
    fun whatIsNotASummaryIsLeftOut() {
        val title = "Some Google AI Pro subscribers are unexpectedly losing their Black Friday deals"
        assertEquals("", DiscoverKept.summaryOf("Too short to say anything.", title))
        assertEquals("", DiscoverKept.summaryOf("Get the latest news, breaking news and videos from across India and the world on our site every day.", title))
        assertEquals("", DiscoverKept.summaryOf("Please enable JavaScript to view this page properly, or try another browser if that does not work.", title))
        // The headline over again.
        assertEquals("", DiscoverKept.summaryOf("Some Google AI Pro subscribers are unexpectedly losing their Black Friday deals - Android Authority", title))
        // A real one that happens to say "subscribers" stays.
        val real = "A year of savings is ending eleven months early for some subscribers, who say the discounted price vanished after one billing cycle."
        assertEquals(real, DiscoverKept.summaryOf(real, title))
        // Entities left in the attribute are read, and a long one is cut at a word.
        assertEquals("Tom & Jerry return for a second season, the studio said on Monday after weeks of rumours.", DiscoverKept.summaryOf("Tom &amp; Jerry return   for a second season, the studio said on Monday after weeks of rumours.", "Cartoon news"))
        val long = DiscoverKept.summaryOf((1..80).joinToString(" ") { "word$it" }, "Other")
        assertTrue(long.length <= 321 && long.endsWith("…") && !long.contains("  "))
    }

    @Test
    fun aSummarySharedByStoriesIsTheSitesBlurb() {
        val blurb = "Independent journalism from our newsroom, every day of the week, for readers everywhere."
        assertEquals(setOf(blurb), DiscoverKept.shared(listOf(blurb, "One story's own summary of what happened.", blurb, "", "")))
    }

    @Test
    fun aPageIsReadInItsOwnEncoding() {
        val page = "<html><head><meta charset=\"windows-1252\"><meta property=\"og:description\" content=\"Jaén café reopens\"></head></html>"
        val bytes = page.toByteArray(charset("windows-1252"))
        assertTrue(DiscoverKept.decodePage(bytes, bytes.size, null).contains("Jaén café"))
        assertTrue(DiscoverKept.decodePage(bytes, bytes.size, "text/html; charset=ISO-8859-1").contains("Jaén café")) // the server's word first
        val utf = "<html><head><title>Jaén café</title></head></html>".toByteArray(Charsets.UTF_8)
        assertTrue(DiscoverKept.decodePage(utf, utf.size, "text/html").contains("Jaén café")) // nothing named: UTF-8
        assertTrue(DiscoverKept.decodePage(utf, utf.size, "text/html; charset=no-such-thing").contains("Jaén café"))
    }
}
