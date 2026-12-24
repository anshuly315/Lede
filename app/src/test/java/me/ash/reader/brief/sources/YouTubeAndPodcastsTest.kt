package me.ash.reader.brief.sources

import me.ash.reader.brief.discover.YouTubeSearch
import me.ash.reader.brief.feeds.SavedSearches
import me.ash.reader.brief.feeds.add.PodcastDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (audit, 24 Dec, NET-01): a saved YouTube search's address, and Apple's podcast search reply as Lede reads it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class YouTubeAndPodcastsTest {
    @Test fun aYouTubeSearch_keepsItsDaysShortsAndLanguage_whenItsWordsAreEdited() {
        val old = YouTubeSearch.SavedSearch.addressOf("lofi", days = 7, shorts = YouTubeSearch.ShortsMode.Hide, language = "hi")
        assertEquals(YouTubeSearch.ShortsMode.Hide, YouTubeSearch.SavedSearch.shortsOf(old))
        assertEquals("hi", YouTubeSearch.SavedSearch.languageOf(old))
        val before = SavedSearches.parse(old)!!
        assertEquals(SavedSearches.Kind.YouTube, before.kind)
        assertEquals(listOf("lofi"), before.any)
        assertEquals(7, before.days)

        val edited = before.copy(any = listOf("lofi", "study music"), none = listOf("live"))
        val address = SavedSearches.addressOf(edited, old)
        val after = SavedSearches.parse(address)!!
        assertEquals(listOf("lofi", "study music"), after.any)
        assertEquals(listOf("live"), after.none)
        assertEquals(7, after.days)
        assertEquals("the Shorts setting survives the edit", YouTubeSearch.ShortsMode.Hide, YouTubeSearch.SavedSearch.shortsOf(address))
        assertEquals("hi", YouTubeSearch.SavedSearch.languageOf(address))
    }

    @Test fun aPlainYouTubeSearch_hasNoExtras() {
        val address = YouTubeSearch.SavedSearch.addressOf("  space news ")
        assertTrue(address, address.startsWith("https://www.youtube.com/results?search_query=space+news#"))
        assertEquals(YouTubeSearch.ShortsMode.Any, YouTubeSearch.SavedSearch.shortsOf(address))
        assertNull(YouTubeSearch.SavedSearch.languageOf(address))
        assertEquals(0, SavedSearches.parse(address)?.days)
    }

    @Test fun applesReply_becomesShows_withoutRepeatsOrShowsThatHaveNoFeed() {
        val reply = """{"resultCount":4,"results":[
            {"collectionName":"The Daily","artistName":"The New York Times","feedUrl":"https://feeds.example.org/daily","artworkUrl100":"https://img.example.org/d100.jpg","artworkUrl600":"https://img.example.org/d600.jpg","primaryGenreName":"News"},
            {"collectionName":"The Daily (again)","artistName":"The New York Times","feedUrl":"https://feeds.example.org/daily","primaryGenreName":"News"},
            {"collectionName":"No feed here","artistName":"Nobody","primaryGenreName":"News"},
            {"trackName":"In Our Time","artistName":"BBC Radio 4","feedUrl":"https://feeds.example.org/iot","artworkUrl100":"https://img.example.org/i100.jpg","primaryGenreName":"History"}]}"""
        val shows = PodcastDirectory.shows(reply)
        assertEquals(listOf("The Daily", "In Our Time"), shows.map { it.title })
        assertEquals("https://img.example.org/d600.jpg", shows[0].artwork)
        assertEquals("the small picture when there is no large one", "https://img.example.org/i100.jpg", shows[1].artwork)
        assertEquals("BBC Radio 4", shows[1].author)
        assertEquals("History", shows[1].genre)
    }

    @Test fun aBrokenOrMissingReply_givesNoShows_notACrash() {
        assertEquals(emptyList<PodcastDirectory.Show>(), PodcastDirectory.shows(null))
        assertEquals(emptyList<PodcastDirectory.Show>(), PodcastDirectory.shows("<html>Service unavailable</html>"))
        assertEquals(emptyList<PodcastDirectory.Show>(), PodcastDirectory.shows("""{"resultCount":0}"""))
    }
}
