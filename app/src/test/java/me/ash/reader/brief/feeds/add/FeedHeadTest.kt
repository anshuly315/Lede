package me.ash.reader.brief.feeds.add

import java.io.File
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Lede (24 Dec, after the app ran out of memory on the Add feeds page): a preview reads the first megabyte of a
 * feed and must still show the same newest stories as reading all of it.
 */
class FeedHeadTest {
    private val filler = "Lorem ipsum dolor sit amet, consectetur adipiscing elit. ".repeat(60) // about 3.4 KB a story

    private fun rss(stories: Int, head: String = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") = buildString {
        append(head).append("<rss version=\"2.0\" xmlns:content=\"http://purl.org/rss/1.0/modules/content/\"><channel>")
        append("<title>A long show</title><link>https://example.org/</link><description>Every episode</description>\n")
        for (i in 1..stories) {
            append("<item><title>Episode ${stories - i + 1}</title><link>https://example.org/e/${stories - i + 1}</link>")
            append("<pubDate>${"%02d".format(1 + i % 27)} Dec 2026 10:00:00 GMT</pubDate>")
            append("<content:encoded><![CDATA[<p>$filler</p>]]></content:encoded></item>\n")
        }
        append("</channel></rss>")
    }.toByteArray()

    private fun atom(stories: Int, prefix: String = "") = buildString {
        val p = if (prefix.isEmpty()) "" else "$prefix:"
        append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<!-- made for a test -->\n")
        append("<${p}feed xmlns${if (prefix.isEmpty()) "" else ":$prefix"}=\"http://www.w3.org/2005/Atom\"><${p}title>A long blog</${p}title>")
        for (i in 1..stories) {
            append("<${p}entry><${p}title>Post ${stories - i + 1}</${p}title><${p}id>urn:post:${stories - i + 1}</${p}id>")
            append("<${p}link href=\"https://example.org/p/${stories - i + 1}\"/><${p}updated>2026-12-${"%02d".format(1 + i % 27)}T10:00:00Z</${p}updated>")
            append("<${p}content type=\"html\">&lt;p&gt;$filler&lt;/p&gt;</${p}content></${p}entry>\n")
        }
        append("</${p}feed>")
    }.toByteArray()

    private fun rdf(stories: Int) = buildString {
        append("<?xml version=\"1.0\"?>\n<rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\" xmlns=\"http://purl.org/rss/1.0/\">")
        append("<channel rdf:about=\"https://example.org/\"><title>An old feed</title><link>https://example.org/</link><description>d</description>")
        append("<items><rdf:Seq>")
        for (i in 1..stories) append("<rdf:li rdf:resource=\"https://example.org/s/$i\"/>")
        append("</rdf:Seq></items></channel>\n")
        for (i in 1..stories) {
            append("<item rdf:about=\"https://example.org/s/$i\"><title>Story $i</title><link>https://example.org/s/$i</link>")
            append("<description>$filler</description></item>\n")
        }
        append("</rdf:RDF>")
    }.toByteArray()

    private fun headOf(bytes: ByteArray) = FeedHead.head(Buffer().write(bytes), FeedHead.CAP)

    private fun firstTwelve(bytes: ByteArray): List<String> =
        FeedHead.parse(bytes, "application/xml")!!.entries.take(12).map { "${it.title} | ${it.link} | ${it.publishedDate ?: it.updatedDate}" }

    @Test fun aShortFeed_isReadWhole() {
        val bytes = rss(20)
        val head = headOf(bytes)
        assertTrue(head.whole)
        assertEquals(bytes.size, head.bytes.size)
        assertEquals(20, FeedHead.feedOf(head, "application/rss+xml")!!.entries.size)
    }

    @Test fun aLongRssFeed_givesTheSameNewestStories() {
        val bytes = rss(900) // about 3 MB
        assertTrue(bytes.size > 2 * FeedHead.CAP)
        val head = headOf(bytes)
        assertFalse(head.whole)
        assertTrue("no more than the cap and one read past it", head.bytes.size <= FeedHead.CAP + 64 * 1024)
        val feed = FeedHead.feedOf(head, "application/rss+xml")!!
        assertEquals("A long show", feed.title)
        assertEquals("Every episode", feed.description)
        assertTrue("far fewer than all 900", feed.entries.size in 12..400)
        assertEquals(firstTwelve(bytes), feed.entries.take(12).map { "${it.title} | ${it.link} | ${it.publishedDate ?: it.updatedDate}" })
    }

    @Test fun aLongAtomFeed_givesTheSameNewestStories() {
        for (prefix in listOf("", "a")) {
            val bytes = atom(900, prefix)
            val head = headOf(bytes)
            assertFalse(head.whole)
            val feed = FeedHead.feedOf(head, "application/atom+xml")!!
            assertEquals("A long blog", feed.title)
            assertEquals(firstTwelve(bytes), feed.entries.take(12).map { "${it.title} | ${it.link} | ${it.publishedDate ?: it.updatedDate}" })
        }
    }

    @Test fun aLongRss1Feed_givesTheSameNewestStories() {
        val bytes = rdf(900)
        val head = headOf(bytes)
        assertFalse(head.whole)
        val feed = FeedHead.feedOf(head, "application/rdf+xml")!!
        assertEquals("An old feed", feed.title)
        assertEquals(firstTwelve(bytes), feed.entries.take(12).map { "${it.title} | ${it.link} | ${it.publishedDate ?: it.updatedDate}" })
    }

    @Test fun theCut_endsAfterAWholeStoryAndClosesTheFeed() {
        val whole = rss(40)
        val cut = FeedHead.cut(whole.copyOf(whole.size / 2))!! // stops in the middle of a story
        val text = String(cut)
        assertTrue(text.endsWith("</item>\n</channel></rss>"))
        assertEquals("only whole stories are kept", text.split("<item>").size - 1, text.split("</item>").size - 1)
        assertTrue(FeedHead.parse(cut, null)!!.entries.size in 15..20)
    }

    @Test fun whatComesBeforeTheFeed_isSteppedOver() {
        val start = "\uFEFF<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<?xml-stylesheet type=\"text/xsl\" href=\"style.xsl\"?>\n" +
            "<!-- <rss> is not here -->\n<!DOCTYPE rss PUBLIC \"-//Netscape Communications//DTD RSS 0.91//EN\" \"http://example.org/rss-0.91.dtd\">\n"
        val whole = rss(40, start)
        val cut = FeedHead.cut(whole.copyOf(whole.size / 2))
        assertNotNull(cut)
        assertTrue(String(cut!!).endsWith("</channel></rss>"))
    }

    @Test fun aNameThatOnlyStartsLikeAStory_isNotACut() {
        val whole = String(rdf(40))
        val beforeTheFirstStoryEnds = whole.substring(0, whole.indexOf("</item>")) // holds </items> but no whole story
        assertTrue("</items>" in beforeTheFirstStoryEnds)
        assertNull(FeedHead.cut(beforeTheFirstStoryEnds.toByteArray()))
    }

    @Test fun nothingToCut_givesNothing() {
        val oneHugeStory = String(rss(1)).replace(filler, filler.repeat(400)).toByteArray() // one story of over a megabyte
        assertNull("no whole story in reach", FeedHead.feedOf(headOf(oneHugeStory), "application/rss+xml"))
        assertNull("a web page", FeedHead.cut("<!DOCTYPE html><html><head><title>x</title></head><body></item></body></html>".toByteArray()))
        assertNull("a web page read whole", FeedHead.feedOf(FeedHead.Head("<html><body>Hello</body></html>".toByteArray(), whole = true), "text/html"))
        assertNull("half a JSON feed", FeedHead.feedOf(FeedHead.Head("{\"version\":\"https://jsonfeed.org/version/1.1\",\"items\":[{\"id\":\"1\"},".toByteArray(), whole = false), "application/feed+json"))
        assertNull("no text at all", FeedHead.cut(ByteArray(0)))
        assertNull("an unknown kind of document", FeedHead.cut("<opml version=\"2.0\"><body></item></body></opml>".toByteArray()))
    }

    @Test fun aStoryEndingWrittenInsideAStory_fallsBackInsteadOfBreaking() {
        // The cut lands on a "</item>" quoted inside a story's text; what is left is not a feed, so nothing is returned
        // and the caller reads the feed the old way.
        val text = String(rss(3)).replaceFirst("<p>$filler</p>", "<p>how to write </item> in RSS</p>")
        val upTo = text.indexOf("in RSS")
        assertNull(FeedHead.feedOf(FeedHead.Head(text.substring(0, upTo).toByteArray(), whole = false), "application/rss+xml"))
    }

    @Test fun lettersOutsideEnglish_surviveTheCut() {
        val latin1 = String(rss(40, "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n")).replace("Episode 40<", "Caf\u00E9 na\u00EFve 40<").toByteArray(Charsets.ISO_8859_1)
        assertEquals("Caf\u00E9 na\u00EFve 40", FeedHead.parse(FeedHead.cut(latin1.copyOf(latin1.size / 2))!!, "text/xml; charset=ISO-8859-1")!!.entries.first().title)
        val utf8 = String(rss(40)).replace("Episode 40<", "\u0939\u093F\u0928\u094D\u0926\u0940 \u65E5\u672C\u8A9E 40<").replace(filler, "\u20AC".repeat(1000)).toByteArray()
        for (drop in 0..3) { // the head may stop in the middle of a letter of several bytes
            val feed = FeedHead.parse(FeedHead.cut(utf8.copyOf(utf8.size / 2 - drop))!!, "application/rss+xml")!!
            assertEquals("\u0939\u093F\u0928\u094D\u0926\u0940 \u65E5\u672C\u8A9E 40", feed.entries.first().title)
        }
    }

    @Test fun reading_stopsAtTheCap() {
        val exact = Buffer().write(ByteArray(FeedHead.CAP))
        assertTrue("a feed of exactly the cap is whole", FeedHead.head(exact, FeedHead.CAP).whole)
        val onePast = FeedHead.head(Buffer().write(ByteArray(FeedHead.CAP + 1)), FeedHead.CAP)
        assertFalse(onePast.whole)
        val long = Buffer().write(ByteArray(5 * FeedHead.CAP))
        val head = FeedHead.head(long, FeedHead.CAP)
        assertFalse(head.whole)
        assertTrue("the rest is left unread", long.size >= 4L * FeedHead.CAP - 64 * 1024)
        assertEquals(5L * FeedHead.CAP, head.bytes.size + long.size)
    }

    /**
     * Real feeds, when a folder of saved ones is named in LEDE_REAL_FEEDS (it is not on the build server, where
     * this is skipped): each one's head must give the same first twelve stories as the whole feed.
     */
    @Test fun realFeeds_giveTheSameNewestStories() {
        val folder = System.getenv("LEDE_REAL_FEEDS")?.let(::File)?.takeIf { it.isDirectory }
        assumeTrue("no folder of real feeds given", folder != null)
        val feeds = folder!!.listFiles { f -> f.extension == "xml" }!!.sortedBy { it.name }
        assertTrue(feeds.isNotEmpty())
        for (file in feeds) {
            val bytes = file.readBytes()
            val head = headOf(bytes)
            val feed = FeedHead.feedOf(head, "application/xml")
            assertNotNull("${file.name}: its head reads as a feed", feed)
            assertEquals("${file.name}: the same newest stories", firstTwelve(bytes), feed!!.entries.take(12).map { "${it.title} | ${it.link} | ${it.publishedDate ?: it.updatedDate}" })
            println("FeedHead real feed ${file.name}: ${bytes.size / 1024} KB and ${FeedHead.parse(bytes, "application/xml")!!.entries.size} stories whole; ${head.bytes.size / 1024} KB and ${feed.entries.size} stories from its head")
        }
    }
}
