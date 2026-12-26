package me.ash.reader.brief.lock

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.NewSinceRefresh
import me.ash.reader.brief.notifications.NotificationHelper
import me.ash.reader.brief.splash.LocalOpeningQuiet
import me.ash.reader.brief.splash.OpeningDetails
import me.ash.reader.brief.splash.rememberOpeningDetails
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.ext.currentAccountId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Lede (owner, 26 Dec: "app password / biometric authentication for the app"): off unless switched on; a start of the
 * app begins locked; leaving Lede for as long as chosen locks it again; nothing of its pages can be reached meanwhile;
 * an alert can keep the headlines to itself. Not covered here: the phone's own fingerprint or PIN box (a real phone).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AppLockTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val minute = 60_000L

    private fun phoneHasScreenLock(has: Boolean) = shadowOf(context.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(has)

    @Before fun fresh() { context.ledePrefs(AppLock.FILE).edit(commit = true) { clear() }; AppLock.readAgain(context); phoneHasScreenLock(true) }
    @After fun forget() {
        context.ledePrefs(AppLock.FILE).edit(commit = true) { clear() }
        AppLock.readAgain(context)
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Expressive)
    }

    @Test fun itIsOff_untilItIsSwitchedOn() {
        assertFalse(AppLock.on)
        assertFalse(AppLock.locked)
        AppLock.left(0); AppLock.cameBack(60 * minute)
        assertFalse("off: leaving Lede locks nothing", AppLock.locked)
        assertFalse(AppLock.hidesHeadlines(context))
    }

    @Test fun aStartOfTheApp_beginsLocked_andLeavingLocksItAgainAfterTheChosenTime() {
        AppLock.setOn(context, true)
        assertFalse("switched on while inside: not thrown out", AppLock.locked)
        AppLock.readAgain(context) // the app is started anew
        assertTrue(AppLock.locked)
        AppLock.unlocked()

        AppLock.left(10 * minute); AppLock.cameBack(10 * minute + 30_000)
        assertFalse("back within the minute", AppLock.locked)
        AppLock.left(20 * minute); AppLock.cameBack(21 * minute)
        assertTrue("away for the minute", AppLock.locked)

        AppLock.unlocked()
        AppLock.setAgain(context, AppLock.Again.AtOnce)
        AppLock.left(30 * minute); AppLock.cameBack(30 * minute + 1)
        assertTrue("at once", AppLock.locked)

        AppLock.unlocked()
        AppLock.setAgain(context, AppLock.Again.Fifteen)
        AppLock.readAgain(context)
        assertEquals("the choice is kept", AppLock.Again.Fifteen, AppLock.again)
        AppLock.setOn(context, false)
        assertFalse(AppLock.locked)
    }

    private fun show() = compose.setContent { MaterialTheme { AppLockGate { Text("A story being read") } } }

    @Test fun whileLocked_nothingOfLedesPagesCanBeReached_andTheyAreStillThereAfterwards() {
        BriefStyle.setDesign(context, DesignStyle.Classic)
        AppLock.setOn(context, true)
        AppLock.readAgain(context)
        show()
        compose.waitForIdle()
        compose.onAllNodesWithText("A story being read").assertCountEquals(0)
        compose.onNodeWithText("Lede is locked").assertIsDisplayed()
        compose.onNodeWithText("Unlock").assertIsDisplayed()
        compose.runOnIdle { AppLock.unlocked() }
        compose.waitForIdle()
        compose.onNodeWithText("A story being read").assertIsDisplayed()
        compose.onAllNodesWithText("Unlock").assertCountEquals(0)
    }

    @Test fun onAPhoneWhoseScreenLockWasTakenAway_ledeOpens() {
        AppLock.setOn(context, true)
        AppLock.readAgain(context)
        phoneHasScreenLock(false)
        show()
        compose.waitForIdle()
        compose.onNodeWithText("A story being read").assertIsDisplayed()
        assertFalse(AppLock.locked)
    }

    @Test fun theLockPage_asksAgain_whenItsButtonIsPressed() {
        var asked = 0
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Classic)
        compose.setContent { MaterialTheme { LockPage(onUnlock = { asked++ }) } }
        compose.onNodeWithText("Lede is locked").assertIsDisplayed()
        compose.onNodeWithText("Unlock").performClick()
        compose.waitForIdle()
        assertEquals(1, asked)
    }

    /** The opening's picture stands on the lock page; its figures ("5 new since you last read") must not. */
    @Test fun theLockPagesPicture_keepsTheCountsToItself() {
        val account = context.currentAccountId
        NewSinceRefresh.init(context)
        NewSinceRefresh.set(context, account, 5)
        var open: OpeningDetails? = null
        var locked: OpeningDetails? = null
        compose.setContent {
            open = rememberOpeningDetails(fresh = false)
            CompositionLocalProvider(LocalOpeningQuiet provides true) { locked = rememberOpeningDetails(fresh = false) }
        }
        compose.waitForIdle()
        assertEquals("the test has a count to hide", 5, open?.newSince)
        assertEquals(OpeningDetails(null, null), locked)
    }

    // Alerts

    private val feed = Feed(id = "f", name = "Evening Post", url = "https://post.example/feed", groupId = "g", accountId = 1, isNotification = true)
    private fun alert(): Notification {
        val helper = NotificationHelper(context, CoroutineScope(Dispatchers.Unconfined))
        runBlocking {
            helper.syncStarted()
            helper.notify(feed, listOf(Article(id = "a", date = Date(), title = "A headline for nobody else", rawDescription = "", shortDescription = "", link = "https://post.example/a", feedId = "f", accountId = 1)))
            helper.syncFinished()
        }
        return context.getSystemService(NotificationManager::class.java).activeNotifications.single().notification
    }
    private fun Notification.everything() = extras.keySet().joinToString("\n") { extras.get(it).let { v -> if (v is Array<*>) v.joinToString() else v.toString() } }

    @Test fun withTheLockOn_anAlertSaysOnlyHowManyAreNew() {
        AppLock.setOn(context, true)
        val said = alert().everything()
        assertFalse(said, "A headline for nobody else" in said)
        assertFalse("nor whose it is", "Evening Post" in said)
        assertTrue(said, "Unlock Lede to read them" in said)
    }

    @Test fun headlinesStay_whenThatIsSwitchedOff_andWithoutTheLock() {
        assertTrue("A headline for nobody else" in alert().everything())
        AppLock.setOn(context, true)
        AppLock.setHideHeadlines(context, false)
        assertTrue("A headline for nobody else" in alert().everything())
    }
}
