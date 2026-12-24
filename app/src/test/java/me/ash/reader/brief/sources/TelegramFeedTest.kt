package me.ash.reader.brief.sources

import me.ash.reader.brief.discover.TelegramFeed
import me.ash.reader.brief.feeds.SavedSearches
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, NET-01): Telegram channels are read from their public web page, which is not an API and
 * can change. The page below is cut down from a real one to its structure; if Telegram changes that structure,
 * the live feed breaks but this test still passes, so it guards Lede's reading, not Telegram.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TelegramFeedTest {
    private val page = """
        <html><body>
        <div class="tgme_channel_info_header_title"><span>Science Daily</span></div>
        <div class="tgme_widget_message_wrap"><div class="tgme_widget_message service_message">
          <a class="tgme_widget_message_date" href="https://t.me/sciencedaily/1"><time datetime="2026-12-01T08:00:00+00:00">08:00</time></a>
          <div class="tgme_widget_message_text">Channel photo updated</div></div></div>
        <div class="tgme_widget_message_wrap"><div class="tgme_widget_message">
          <a class="tgme_widget_message_photo_wrap" style="width:800px;background-image:url('https://cdn.example.org/p1.jpg')"></a>
          <div class="tgme_widget_message_text">A comet returns<br>Visible <b>tonight</b> &lt;after&gt; dusk. <a href="https://example.org/comet">Read</a></div>
          <a class="tgme_widget_message_date" href="https://t.me/sciencedaily/2"><time datetime="2026-12-01T10:00:00+00:00">10:00</time></a>
        </div></div>
        <div class="tgme_widget_message_wrap"><div class="tgme_widget_message">
          <div class="tgme_widget_message_reply"><span class="tgme_widget_message_author_name">Someone</span>
            <div class="tgme_widget_message_text">The other post's words</div></div>
          <div class="tgme_widget_message_poll"><div class="tgme_widget_message_poll_question">Best planet?</div>
            <div class="tgme_widget_message_poll_option_text">Mars</div><div class="tgme_widget_message_poll_option_text">Saturn</div></div>
          <a class="tgme_widget_message_date" href="https://t.me/sciencedaily/3"><time datetime="2026-12-01T11:00:00+00:00">11:00</time></a>
        </div></div>
        <div class="tgme_widget_message_wrap"><div class="tgme_widget_message">
          <div class="tgme_widget_message_text">No link on this one</div></div></div>
        </body></html>
    """.trimIndent()

    @Test fun posts_becomeArticles_newestFirst_withoutServiceNotes() {
        val kinds = mutableMapOf<String, Set<String>>()
        val entries = TelegramFeed.entries(Jsoup.parse(page, "https://t.me/s/sciencedaily"), kinds)
        assertEquals(listOf("https://t.me/sciencedaily/3", "https://t.me/sciencedaily/2"), entries.map { it.link })

        val comet = entries[1]
        assertEquals("A comet returns", comet.title)
        assertEquals("Science Daily", comet.author)
        assertEquals(1_796_119_200_000L, comet.publishedDate.time)
        val html = comet.description.value
        assertTrue(html, html.startsWith("<p><img src=\"https://cdn.example.org/p1.jpg\"></p>"))
        assertTrue(html, html.contains("<b>tonight</b>"))
        assertFalse("text stays text: $html", html.contains("<after>"))
        assertEquals(setOf("media", "link"), kinds["https://t.me/sciencedaily/2"])

        val poll = entries[0]
        assertEquals("Poll: Best planet?", poll.title)
        assertTrue(poll.description.value, poll.description.value.contains("<blockquote><b>Someone</b><br>The other post's words</blockquote>"))
        assertTrue(poll.description.value.contains("<li>Mars</li><li>Saturn</li>"))
        assertEquals(emptySet<String>(), kinds["https://t.me/sciencedaily/3"])
    }

    @Test fun aChannelName_isFoundInWhateverWasPasted() {
        listOf("@sciencedaily", "t.me/sciencedaily", "https://t.me/s/sciencedaily", "https://t.me/sciencedaily/1234?single", "sciencedaily")
            .forEach { assertEquals(it, "sciencedaily", TelegramFeed.channelOf(it)) }
        assertNull("too short", TelegramFeed.channelOf("@abc"))
        assertNull("not a name", TelegramFeed.channelOf("https://example.org/feed.xml"))
        assertEquals(listOf("sciencedaily", "nasa_news"), TelegramFeed.channelsOf("@sciencedaily, t.me/nasa_news\nSCIENCEDAILY"))
    }

    @Test fun typedWords_splitIntoWantedAndLeftOut() {
        val words = TelegramFeed.wordsOf("Local AI, gemma, #llm -giveaway")
        assertEquals(listOf("local ai", "gemma", "#llm"), words.any)
        assertEquals(listOf("giveaway"), words.none)
    }

    @Test fun aFeedsAddress_keepsChannelsWordsAndWhichPosts_andReadsBackTheSame() {
        val words = TelegramFeed.Words(listOf("local ai", "gemma"), listOf("giveaway"))
        val address = TelegramFeed.addressOf(listOf("sciencedaily", "nasa_news"), words, TelegramFeed.Keep.Links)
        assertTrue(address, address.startsWith("https://t.me/s/sciencedaily#"))
        assertTrue(TelegramFeed.handles(address))
        assertEquals(TelegramFeed.Keep.Links, TelegramFeed.Keep.of(address))
        assertEquals(TelegramFeed.Keep.All, TelegramFeed.Keep.of(TelegramFeed.addressOf(listOf("sciencedaily"))))

        val spec = SavedSearches.parse(address)!!
        assertEquals(SavedSearches.Kind.Telegram, spec.kind)
        assertEquals(listOf("sciencedaily", "nasa_news"), spec.channels)
        assertEquals(listOf("local ai", "gemma"), spec.any)
        assertEquals(listOf("giveaway"), spec.none)
        assertEquals("2 channels", spec.where)
        assertEquals("editing and saving changes nothing", address, SavedSearches.addressOf(spec, old = address))
        assertFalse(TelegramFeed.handles("https://t.me/s/sciencedaily"))
    }
}
