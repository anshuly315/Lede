package me.ash.reader.brief.sync

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.app.whyNot
import me.ash.reader.brief.ui.NO_CONNECTION
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.infrastructure.di.CoroutineScopeModule
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * Lede (audit, 26 Dec, F07 and F08): on an account on a server, renaming, moving or unfollowing a feed without a connection
 * closed Lede. It says why now, and the feed stays as it was.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ServerActionsFailTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var server: StandInServer
    private val fell = CopyOnWriteArrayList<Throwable>()
    private var before: Thread.UncaughtExceptionHandler? = null

    @Before fun start() {
        before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> fell += e } // what would close the app
        ShadowToast.reset()
        server = StandInServer(context)
    }

    @After fun stop() {
        Thread.setDefaultUncaughtExceptionHandler(before)
        server.close()
    }

    /** What the reader is told after [act] on a feed's sheet; the message is shown on the main thread, which the test stands in for. */
    private fun told(reachable: Boolean, act: FeedOptionViewModel.() -> Unit): String? = runBlocking {
        val id = server.signIn(AccountType.FreshRSS, reachable)
        val feed = server.oneFeed(id)
        val sheet = FeedOptionViewModel(server.service, Dispatchers.Main, Dispatchers.IO, server.scope, mock(), server.db.feedDao(), mock(), mock(), context)
        sheet.fetchFeed(feed.id)
        sheet.act()
        val said = withTimeoutOrNull(20_000) {
            while (ShadowToast.getTextOfLatestToast() == null) { shadowOf(Looper.getMainLooper()).idle(); delay(50) }
            ShadowToast.getTextOfLatestToast()
        }
        assertEquals("the app would have closed", emptyList<Throwable>(), fell.toList())
        assertEquals("the feed is as it was", feed, server.db.feedDao().queryById(feed.id))
        said
    }

    @Test fun noConnection_rename() = assertEquals(NO_CONNECTION, told(false) { inputNewName("Other"); renameFeed { error("nothing was renamed") } })
    @Test fun noConnection_move() = assertEquals(NO_CONNECTION, told(false) { selectedGroup("x") })
    @Test fun noConnection_unfollow() = assertEquals(NO_CONNECTION, told(false) { delete { error("nothing was unfollowed") } })
    @Test fun noConnection_newFolder() = assertEquals(NO_CONNECTION, told(false) { inputNewGroup("New"); addNewGroup() })

    @Test fun anAddressOnAServer_cantBeChanged() {
        val said = told(true) { inputNewUrl("https://blog.example/new"); changeFeedUrl { error("nothing was changed") } }
        assertTrue(said, said!!.startsWith("This account keeps its feeds on a server"))
    }

    @Test fun theServersOwnPage_isNotShown() {
        server.takesFeedChanges = false
        assertEquals("The server didn't accept this change", told(true) { inputNewName("Other"); renameFeed() })
        assertEquals("The server didn't accept your login. Check the account in Settings.", context.whyNot(Exception("Unauthorized")))
    }

    @Test fun itWorks_andSaysNothingWrong() = runBlocking {
        val id = server.signIn(AccountType.FreshRSS)
        val feed = server.oneFeed(id)
        val sheet = FeedOptionViewModel(server.service, Dispatchers.Default, Dispatchers.IO, server.scope, mock(), server.db.feedDao(), mock(), mock(), context)
        sheet.fetchFeed(feed.id)
        val done = CompletableDeferred<Unit>()
        sheet.inputNewName("Other")
        sheet.renameFeed { done.complete(Unit) }
        withTimeoutOrNull(20_000) { done.await() } ?: error("not renamed: " + ShadowToast.getTextOfLatestToast())
        assertEquals("Other", server.db.feedDao().queryById(feed.id)!!.name)
        assertTrue(server.asked.toString(), server.asked.any { "t=Other" in it })
        assertEquals(null, ShadowToast.getLatestToast())
    }

    /** Whatever is started for the app as a whole and fails is noted; the program's own breakdowns still close it. */
    @Test fun backgroundWork() = runBlocking {
        CoroutineScopeModule.provideCoroutineScope(Dispatchers.Default).launch { error("a story with no feed") }.join()
        assertEquals(emptyList<Throwable>(), fell.toList())
        CoroutineScopeModule.provideCoroutineScope(Dispatchers.Default).launch { throw OutOfMemoryError("made up") }.join()
        assertTrue(fell.toString(), fell.single() is OutOfMemoryError)
        assertTrue(server.scope.coroutineContext[CoroutineExceptionHandler] != null)
    }
}
