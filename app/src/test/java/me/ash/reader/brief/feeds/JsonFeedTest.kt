package me.ash.reader.brief.feeds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 24 Dec, NET-01): a JSON Feed, saved here as text, becomes the same kind of feed the RSS reader makes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class JsonFeedTest {
    private val feed = """
        {"version":"https://jsonfeed.org/version/1.1","title":"My feed","home_page_url":"https://example.org/",
         "items":[
          {"id":"1","url":"https://example.org/a","title":"First","content_html":"<p>Hello</p>",
           "date_published":"2026-12-01T10:00:00Z","image":"https://example.org/a.jpg",
           "attachments":[{"url":"https://example.org/a.mp3","mime_type":"audio/mpeg","size_in_bytes":123}]},
          {"id":"https://example.org/b","content_text":"Para one\n\nTwo <b>&amp; more"}
         ]}
    """.trimIndent()

    @Test fun aFullItem_keepsItsTitleLinkDatePictureAndAudio() {
        val f = JsonFeed.build(feed)
        assertEquals("My feed", f.title)
        assertEquals("https://example.org/", f.link)
        assertEquals(2, f.entries.size)
        val first = f.entries[0]
        assertEquals("First", first.title)
        assertEquals("https://example.org/a", first.link)
        assertNotNull(first.publishedDate)
        assertEquals(1_796_119_200_000L, first.publishedDate.time)
        assertTrue(first.description.value, first.description.value.startsWith("<p><img src=\"https://example.org/a.jpg\"></p>"))
        assertTrue(first.description.value.endsWith("<p>Hello</p>"))
        assertEquals("https://example.org/a.mp3", first.enclosures[0].url)
        assertEquals("audio/mpeg", first.enclosures[0].type)
        assertEquals(123L, first.enclosures[0].length)
    }

    @Test fun aTextOnlyItem_getsItsIdAsLink_aTitleFromItsText_andEscapedParagraphs() {
        val second = JsonFeed.build(feed).entries[1]
        assertEquals("https://example.org/b", second.link)
        assertTrue(second.title, second.title.startsWith("Para one"))
        val html = second.description.value
        assertTrue(html, html.startsWith("<p>Para one</p><p>"))
        assertFalse("text is not read as markup: $html", html.contains("<b>"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun otherJson_isRefused() {
        JsonFeed.build("""{"items":[]}""")
    }

    @Test fun recognisedByTypeOrByItsFirstLines_andNeverForAWebPage() {
        assertTrue(JsonFeed.looksLike("{\"a\":1}".toByteArray(), "application/feed+json; charset=utf-8"))
        assertTrue(JsonFeed.looksLike(("\uFEFF \n" + feed).toByteArray(), null))
        assertFalse(JsonFeed.looksLike("{\"a\":1}".toByteArray(), "text/plain"))
        assertFalse(JsonFeed.looksLike("<!doctype html><html>jsonfeed.org/version".toByteArray(), "application/json"))
        assertFalse(JsonFeed.looksLike(ByteArray(0), "application/json"))
    }
}
