package me.ash.reader.brief.media

import android.content.Context
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndEntryImpl
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.backup.ledePrefs
import org.jdom2.Element
import org.jdom2.Namespace
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Lede (24 Dec): an episode's chapters and transcript are noted when its feed is read. Feed reading gives every
 * entry a new id on every refresh, so the notes of entries that did not become articles must leave nothing behind,
 * and making room must never throw away the notes of episodes that are still on the phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PodcastExtrasTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.ledePrefs("lede_podcast_extras")
    private val podcast = Namespace.getNamespace("podcast", "https://podcastindex.org/namespace/1.0")

    private fun episode(n: Int): SyndEntry = SyndEntryImpl().apply {
        foreignMarkup = listOf(
            Element("chapters", podcast).setAttribute("url", "https://example.org/$n/chapters.json"),
            Element("transcript", podcast).setAttribute("url", "https://example.org/$n/words.vtt").setAttribute("type", "text/vtt"),
        )
    }

    @Before fun empty() { prefs.edit().clear().commit() }

    @After fun letGo() { PodcastExtras.existing = { null } }

    @Test fun onlyAnEntryThatBecameAnArticle_keepsItsNote() = runBlocking {
        PodcastExtras.existing = { ids -> ids.filter { it == "stored" }.toSet() }
        PodcastExtras.found(context, "stored", episode(1))
        PodcastExtras.found(context, "thrown-away", episode(2))
        PodcastExtras.flush(context)
        assertTrue(PodcastExtras.hasChapters(context, "stored"))
        assertTrue(PodcastExtras.hasTranscript(context, "stored"))
        assertFalse(PodcastExtras.hasChapters(context, "thrown-away"))
        assertEquals(setOf("stored"), prefs.all.keys)
    }

    @Test fun readingTheFeedAgainAndAgain_addsNothing() = runBlocking {
        PodcastExtras.existing = { ids -> ids.filter { it == "stored" }.toSet() }
        PodcastExtras.found(context, "stored", episode(1))
        PodcastExtras.flush(context)
        repeat(4) { round -> // four refreshes of a feed of 600 episodes: 2,400 new ids, none of them stored
            repeat(600) { PodcastExtras.found(context, "refresh-$round-$it", episode(it)) }
            repeat(3) { PodcastExtras.flush(context) }
        }
        assertEquals("the one real note, and nothing else", setOf("stored"), prefs.all.keys)
        assertTrue(PodcastExtras.hasChapters(context, "stored"))
    }

    @Test fun makingRoom_dropsOnlyTheNotesOfArticlesThatAreGone() = runBlocking {
        val gone = (1..PodcastExtras.MAX_NOTES + 100).map { "gone-$it" }
        val alive = (1..40).map { "alive-$it" }
        prefs.edit().apply { (gone + alive).forEach { putString(it, "https://example.org/c.json\n\n") } }.commit()
        PodcastExtras.existing = { ids -> ids.filter { it.startsWith("alive-") || it == "new" }.toSet() }
        PodcastExtras.found(context, "new", episode(7))
        PodcastExtras.flush(context)
        assertEquals((alive + "new").toSet(), prefs.all.keys)
        assertTrue(PodcastExtras.hasChapters(context, "alive-1"))
    }

    @Test fun whenTheDatabaseCannotBeAsked_theNoteWaits() = runBlocking {
        PodcastExtras.existing = { null }
        PodcastExtras.found(context, "later", episode(3))
        PodcastExtras.flush(context)
        assertTrue("nothing written yet", prefs.all.isEmpty())
        PodcastExtras.existing = { ids -> ids.filter { it == "later" }.toSet() }
        PodcastExtras.flush(context)
        assertTrue(PodcastExtras.hasTranscript(context, "later"))
    }

    @Test fun anEpisodeWithoutTheTags_leavesNothing() = runBlocking {
        PodcastExtras.existing = { ids -> ids.filter { it == "plain" }.toSet() } // other tests' leftovers still wait in memory
        PodcastExtras.found(context, "plain", SyndEntryImpl())
        PodcastExtras.flush(context)
        assertTrue(prefs.all.isEmpty())
    }
}
