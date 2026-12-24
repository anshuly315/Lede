package me.ash.reader.brief.app

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.R
import me.ash.reader.brief.reading.FeedContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Lede (audit, 25 Dec, the phone with its network off): a refresh asked for by hand says that it failed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RefreshWordsTest {
    @Test fun aRefreshThatWorkedSaysNothing() = assertNull(refreshWords(asked = true, online = true, failed = false))

    @Test fun anAutomaticOneStaysSilent() {
        assertNull(refreshWords(asked = false, online = false, failed = true))
        assertNull(refreshWords(asked = false, online = true, failed = true))
    }

    @Test fun oneAskedForSaysWhy() {
        assertEquals(R.string.lede_t_no_internet_showing_stories, refreshWords(asked = true, online = false, failed = true))
        assertEquals(R.string.lede_t_couldn_t_refresh, refreshWords(asked = true, online = true, failed = true))
    }

    @Test fun theAskCountsForOneRefreshOnly() {
        SyncStatus.ask()
        assertTrue(SyncStatus.takeAsked())
        assertFalse("the next automatic one", SyncStatus.takeAsked())
    }

    @Test fun aPhoneWithNoNetworkHasNoInternet() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.getSystemService(ConnectivityManager::class.java)).setActiveNetworkInfo(null)
        assertFalse(context.hasInternet())
    }

    @Test fun onlyATextWithSomethingInItStandsInForTheFullArticle() {
        assertTrue(FeedContent.hasSomething("<p>The council voted on Tuesday.</p>"))
        assertTrue(FeedContent.hasSomething("<p><img src=\"https://example.com/a.jpg\"></p>"))
        assertFalse(FeedContent.hasSomething(""))
        assertFalse(FeedContent.hasSomething("<div> <p></p>\n</div>"))
    }
}
