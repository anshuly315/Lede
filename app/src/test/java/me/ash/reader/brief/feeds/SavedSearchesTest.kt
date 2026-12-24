package me.ash.reader.brief.feeds

import me.ash.reader.brief.feeds.SavedSearches.Kind
import me.ash.reader.brief.feeds.SavedSearches.Spec
import me.ash.reader.brief.foryou.GoogleNews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, TEST-01): a saved search lives in its feed's address. Editing one writes a new address and
 * reads it back; if the two ever disagree, the owner's words are silently changed or the search is lost.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SavedSearchesTest {
    private val edition = GoogleNews.Edition.entries.first()

    @Test fun googleNews_wordsLeftOutWordsDaysAndEdition_surviveTheAddress() {
        val spec = Spec(Kind.GoogleNews, any = listOf("udaipur", "lake city"), none = listOf("cricket"), days = 7, edition = edition, where = edition.label)
        val address = SavedSearches.addressOf(spec, old = "")
        assertTrue(address, address.startsWith("https://news.google.com/rss/search?q="))
        assertEquals(spec, SavedSearches.parse(address))
    }

    @Test fun googleNews_onePhraseStaysOnePhrase() {
        val spec = Spec(Kind.GoogleNews, any = listOf("lake city"), none = emptyList(), edition = edition, where = edition.label)
        assertEquals(spec, SavedSearches.parse(SavedSearches.addressOf(spec, old = "")))
    }

    @Test fun googleNews_hoursCountAsOneDay() {
        val spec = SavedSearches.parse("https://news.google.com/rss/search?q=monsoon+when%3A12h&hl=${edition.hl}&gl=${edition.region}&ceid=${edition.ceid}")
        assertEquals(1, spec?.days)
        assertEquals(listOf("monsoon"), spec?.any)
    }

    @Test fun reddit_keepsTheCommunityAndTheRestOfTheAddress() {
        val old = "https://www.reddit.com/r/india/search.rss?q=old&restrict_sr=1&sort=new"
        val address = SavedSearches.addressOf(Spec(Kind.Reddit, any = listOf("monsoon"), none = listOf("cricket")), old)
        assertTrue(address, address.startsWith("https://www.reddit.com/r/india/search.rss?q="))
        assertTrue(address, address.endsWith("&restrict_sr=1&sort=new"))
        val back = SavedSearches.parse(address)
        assertEquals(Kind.Reddit, back?.kind)
        assertEquals(listOf("monsoon"), back?.any)
        assertEquals(listOf("cricket"), back?.none)
        assertEquals("r/india", back?.where)
    }

    @Test fun anOrdinaryFeed_isNotASavedSearch() {
        assertNull(SavedSearches.parse("https://example.org/feed.xml"))
        assertNull(SavedSearches.parse(null))
        assertNull("a Google News search without words", SavedSearches.parse("https://news.google.com/rss/search?hl=en"))
    }

    @Test fun aNameLedeGave_followsTheNewWords_aNameTheOwnerGave_stays() {
        val spec = Spec(Kind.GoogleNews, any = listOf("udaipur", "jaipur"), none = emptyList())
        assertEquals("Google News: udaipur · jaipur", SavedSearches.renamed("Google News: old words", spec))
        assertEquals("Home town", SavedSearches.renamed("Home town", spec))
    }
}
