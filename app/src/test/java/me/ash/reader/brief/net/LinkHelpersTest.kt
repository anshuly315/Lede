package me.ash.reader.brief.net

import me.ash.reader.brief.media.WebUrl
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.webview.LedeYouTube
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 24 Dec, TEST-01): the small helpers that decide what counts as a web address Lede may open. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class LinkHelpersTest {
    @Test fun sharedText_givesItsAddress_withoutTheSentencesPunctuation() {
        assertEquals("https://example.com/a?b=1", ReadLater.findUrl("A headline https://example.com/a?b=1."))
        assertEquals("https://example.com/x", ReadLater.findUrl("(see https://example.com/x)"))
        assertEquals("http://example.com", ReadLater.findUrl("http://example.com"))
        assertNull(ReadLater.findUrl("no address here"))
        assertNull(ReadLater.findUrl("ftp://example.com/file"))
        assertNull(ReadLater.findUrl(null))
    }

    @Test fun onlyWebAddresses_countAsOpenable() {
        assertEquals("HTTPS://Example.com/a", WebUrl.of("  HTTPS://Example.com/a \n"))
        assertEquals("http://example.com", WebUrl.of("http://example.com"))
        assertNull(WebUrl.of("javascript:alert(1)"))
        assertNull(WebUrl.of("file:///sdcard/Download/x.html"))
        assertNull(WebUrl.of("intent://example.com#Intent;scheme=https;end"))
        assertNull(WebUrl.of("content://media/external/1"))
        assertNull(WebUrl.of(""))
        assertNull(WebUrl.of(null))
    }

    @Test fun aYouTubeLinkOfAnyShape_givesItsVideoId() {
        val id = "dQw4w9WgXcQ"
        listOf(
            "https://www.youtube.com/watch?v=$id",
            "https://m.youtube.com/watch?feature=share&v=$id&t=10s",
            "https://youtu.be/$id?si=abc",
            "https://www.youtube.com/shorts/$id",
            "https://www.youtube.com/live/$id",
            "https://www.youtube.com/embed/$id",
        ).forEach { assertEquals(it, id, LedeYouTube.videoId(it)) }
        assertNull(LedeYouTube.videoId("https://vimeo.com/123456789"))
        assertNull(LedeYouTube.videoId("https://www.youtube.com/watch?v=short"))
        assertNull(LedeYouTube.videoId("https://www.youtube.com/@somechannel"))
        assertNull(LedeYouTube.videoId(null))
    }
}
