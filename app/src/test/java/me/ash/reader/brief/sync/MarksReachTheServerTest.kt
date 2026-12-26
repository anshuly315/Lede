package me.ash.reader.brief.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.accounts.ServerMarks
import me.ash.reader.brief.accounts.ServerMarks.Mark
import me.ash.reader.domain.model.account.AccountType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F09, F10, F11, F13, F15, F111): on an account on a server, what the reader marks on the phone reaches the
 * server, also when there was no connection at that moment, and a refresh doesn't take it back meanwhile.
 * Lede's own services, against a stand-in that speaks as FreshRSS does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class MarksReachTheServerTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var server: StandInServer
    private var id = 0

    @Before fun start(): Unit = runBlocking {
        context.getSharedPreferences("lede_server_marks", Context.MODE_PRIVATE).edit().clear().commit()
        server = StandInServer(context)
        id = server.signIn(AccountType.FreshRSS)
        refresh()
        assertEquals(listOf("1001", "1002", "1003", "1004"), server.unreadHere(id))
    }

    @After fun stop() = server.close()

    private suspend fun refresh() { server.google.sync(id, null, null) }
    private fun story(n: Int) = "$id\$$n"
    private fun nothingWaits() = assertTrue(ServerMarks.waiting(context, id).toString(), ServerMarks.waiting(context, id).values.all { it.isEmpty() })

    @Test fun aStarMadeWithoutAConnection_staysAndReachesTheServerLater(): Unit = runBlocking {
        server.takesMarks = false
        server.google.markAsStarred(story(1002), true)
        refresh()
        assertEquals("a refresh took the star away", listOf("1002"), server.starredHere(id))
        assertEquals(emptySet<String>(), server.starred.toSet())
        server.takesMarks = true
        refresh()
        assertEquals(setOf("1002"), server.starred.toSet())
        assertEquals(listOf("1002"), server.starredHere(id))
        nothingWaits()
    }

    @Test fun storiesReadWithoutAConnection_stayRead(): Unit = runBlocking {
        server.takesMarks = false
        val read = setOf(story(1001), story(1003))
        // What the list does for a story swiped or scrolled past: written here, then the server is told.
        server.service.get().batchMarkAsRead(read, isUnread = false)
        assertEquals(read, server.service.get().syncReadStatus(read, isUnread = false))
        assertEquals(setOf("1001", "1003"), ServerMarks.waiting(context, id, Mark.Read)) // kept, also when Lede is closed now
        refresh()
        assertEquals("a refresh made them unread again", listOf("1002", "1004"), server.unreadHere(id))
        server.takesMarks = true
        refresh()
        assertEquals(setOf("1001", "1003"), server.read.toSet())
        assertEquals(listOf("1002", "1004"), server.unreadHere(id))
        nothingWaits()
    }

    @Test fun whatIsMarkedForTheReader_reachesTheServerToo(): Unit = runBlocking { // muted words, the alert's button, a gist, a widget
        server.service.get().markStories(setOf(story(1004), "99\$5"), isUnread = false)
        assertEquals(setOf("1004"), server.read.toSet())
        refresh()
        assertEquals(listOf("1001", "1002", "1003"), server.unreadHere(id))
        nothingWaits()
    }

    @Test fun undoAfterMarkAllAsRead_isAFewWrites_andTheServerFollows(): Unit = runBlocking {
        val all = (1001..1004).map { story(it) }.toSet()
        server.service.get().markStories(all, isUnread = false)
        assertEquals(emptyList<String>(), server.unreadHere(id))
        server.asked.clear()
        server.service.get().markStories(all, isUnread = true)
        assertEquals(listOf("1001", "1002", "1003", "1004"), server.unreadHere(id))
        assertEquals(emptySet<String>(), server.read.toSet())
        assertEquals("one request for all four", 1, server.asked.size)
        nothingWaits()
    }

    @Test fun whenOnlyTheListOfStarsDoesNotCome_theStarsStay(): Unit = runBlocking {
        server.starred += "1001"
        refresh()
        assertEquals(listOf("1001"), server.starredHere(id))
        server.tellsStars = false
        refresh()
        assertEquals("every star was taken away", listOf("1001"), server.starredHere(id))
        server.tellsStars = true
        server.starred -= "1001"
        refresh()
        assertEquals(emptyList<String>(), server.starredHere(id))
    }

    @Test fun oneFeedRefreshed_bringsTheServersStarsAndKeepsWhatWaits(): Unit = runBlocking {
        server.starred += listOf("1001", "1002")
        server.takesMarks = false
        server.google.markAsRead(groupId = null, feedId = null, articleId = story(1003), before = null, isUnread = false)
        server.google.sync(id, "$id\$1", null)
        assertEquals(listOf("1001", "1002"), server.starredHere(id))
        assertEquals(listOf("1001", "1002", "1004"), server.unreadHere(id))
    }

    @Test fun aMarkTakesItsOppositeAway_andAnAccountThatIsGoneLeavesNothing() {
        ServerMarks.add(context, 7, Mark.Read, listOf("a", "b"))
        ServerMarks.add(context, 7, Mark.Unread, listOf("b"))
        ServerMarks.add(context, 7, Mark.Star, listOf("c"))
        assertEquals(mapOf(Mark.Read to setOf("a"), Mark.Unread to setOf("b"), Mark.Star to setOf("c"), Mark.Unstar to emptySet()), ServerMarks.waiting(context, 7))
        ServerMarks.told(context, 7, Mark.Read, listOf("a", "never there"))
        assertEquals(emptySet<String>(), ServerMarks.waiting(context, 7, Mark.Read))
        ServerMarks.forget(context, 7)
        assertTrue(ServerMarks.waiting(context, 7).values.all { it.isEmpty() })
    }
}
