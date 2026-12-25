package me.ash.reader.brief.accounts

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import me.ash.reader.R
import me.ash.reader.brief.app.LocalNetwork
import me.ash.reader.brief.readlater.ReadLater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 25 Dec): signing in to a server at home on Android 17, which blocks the home network until the reader
 * agrees. Lede never asked, so the form waited half a minute and said "Unauthorized" behind itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SignInHelpTest {
    @get:Rule val rule = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun addressesAtHome() {
        listOf(
            "http://192.168.1.20:8080/api/greader.php", "http://10.0.2.2:8765/greader/", "http://172.20.1.1", "http://100.101.102.103",
            "http://nas/feed", "http://freshrss:8080", "http://freshrss.lan", "https://rss.local/x", "http://[fd00::1]/x",
        ).forEach { assertTrue(it, LocalNetwork.isLocalAddress(it)) }
    }

    /** Lede (25 Dec, phone check): Android's question about nearby devices came up for a server on the phone itself. */
    @Test fun aServerOnThePhoneItself_isNoNeighbour() {
        listOf("http://localhost:4200/home", "http://127.0.0.1:1200/", "https://user@localhost/x", "http://[::1]:80/", "http://localhost").forEach {
            assertFalse(it, LocalNetwork.isAnotherMachine(it))
        }
        listOf("http://192.168.1.20:8080/", "http://nas/feed", "http://localhost.lan/", "http://10.0.0.2/localhost").forEach { assertTrue(it, LocalNetwork.isAnotherMachine(it)) }
    }

    @Test fun addressesOutOnTheInternet() {
        listOf(
            "https://news.ycombinator.com/rss", "http://100.63.0.1", "http://100.128.0.1", "http://172.32.0.1", "http://11.0.0.1",
            "https://demo.freshrss.org/api/greader.php", "", "rss.example.org",
        ).forEach { assertFalse(it, LocalNetwork.isLocalAddress(it)) }
    }

    /** Lede's own feeds have a bare name in them, and every copy of Lede has them: Android's question must not come for those. */
    @Test fun ledesOwnFeeds_areNotMachinesAtHome() {
        listOf(ReadLater.SAVED_FEED_URL, ReadLater.FOR_YOU_URL, "file:///sdcard/feed.xml", "web+feed://nas").forEach {
            assertFalse(it, LocalNetwork.isLocalAddress(it))
        }
    }

    @Test fun theAddFeedsBox_onlyAnAddressCountsAsOne() {
        assertEquals("http://192.168.1.5/feed", HomeNetwork.typed("192.168.1.5/feed"))
        assertEquals("http://nas:8080/x", HomeNetwork.typed("http://nas:8080/x"))
        assertEquals("", HomeNetwork.typed("psychiatry"))
        assertEquals("", HomeNetwork.typed("news about St. Louis"))
    }

    @Test fun anInternetAddress_startsAtOnce() {
        val said = mutableListOf<String>()
        val home = HomeNetwork { false }.apply { ask = { said += "asked" } }
        home.before("https://rss.example.org", refused = { said += "refused" }) { said += "go" }
        assertEquals(listOf("go"), said)
    }

    @Test fun aHomeAddress_waitsForAndroidsAnswer() {
        val said = mutableListOf<String>()
        val home = HomeNetwork { true }.apply { ask = { said += "asked" } }
        home.before("http://192.168.1.20", refused = { said += "refused" }) { said += "go" }
        assertEquals(listOf("asked"), said)
        home.answered(true)
        assertEquals(listOf("asked", "go"), said)
        home.answered(true) // a second answer runs nothing again
        assertEquals(listOf("asked", "go"), said)
    }

    @Test fun aRefusal_isSaidAndNothingStarts() {
        var started = false
        val home = HomeNetwork { true }
        val signIn = SignIn(context, home, ScrollState(0))
        signIn.start("http://192.168.1.20") { started = true }
        assertNull(signIn.problem)
        home.answered(false)
        assertFalse(started)
        assertEquals(context.getString(R.string.lede_t_home_network_blocked), signIn.problem)
    }

    @Test fun eachFailureHasItsOwnWords() {
        assertEquals(R.string.lede_t_sign_in_unreachable, signInWords(UnknownHostException("rss.example.org")))
        assertEquals(R.string.lede_t_sign_in_unreachable, signInWords(ConnectException("Connection refused")))
        assertEquals(R.string.lede_t_sign_in_unreachable, signInWords(IOException("unexpected end of stream")))
        assertEquals(R.string.lede_t_sign_in_slow, signInWords(SocketTimeoutException("timeout")))
        assertEquals(R.string.lede_t_sign_in_certificate, signInWords(SSLHandshakeException("Trust anchor not found")))
        assertEquals(R.string.lede_t_sign_in_not_a_server, signInWords(Exception("Unable to parse response")))
        assertEquals(R.string.lede_t_sign_in_refused, signInWords(Exception("Unauthorized")))
        assertEquals(R.string.lede_t_sign_in_refused, signInWords(null))
    }

    @Test fun theWords_areInTheFormAndGoWhenItStartsAgain() {
        val signIn = SignIn(context, HomeNetwork { false }, ScrollState(0))
        rule.setContent { Column { SignInProblem(signIn); Text("Server URL") } }
        rule.runOnIdle { signIn.failed(Exception("Unauthorized")) }
        rule.onNodeWithText(context.getString(R.string.lede_t_sign_in_refused)).assertIsDisplayed()
        rule.runOnIdle { signIn.start("https://rss.example.org") {} }
        rule.onNodeWithText(context.getString(R.string.lede_t_sign_in_refused)).assertDoesNotExist()
    }
}
