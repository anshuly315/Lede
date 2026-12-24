package me.ash.reader.brief.screens

import android.content.Context
import android.net.ConnectivityManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Text
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import me.ash.reader.brief.readlater.LinkOnlyCard
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.brief.ui.barsStay
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Lede (audit, 25 Dec): the two faults seen on the owner's phone while stepping through a story with the Tab key (each
 * round button was two stops, and the bar hid itself), and the page saved with no internet that blamed its site.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class NoTouchTest {
    @get:Rule val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun aRoundButtonIsOneStop_andSaysItsName() {
        var closed = 0
        lateinit var focus: FocusManager
        rule.setContent {
            focus = LocalFocusManager.current
            Row {
                TonalCircleButton(icon = Icons.Outlined.Close, description = "Close") { closed++ }
                TonalCircleButton(icon = Icons.Outlined.Translate, description = "Translate") {}
            }
        }
        // The merged tree is what a screen reader walks; the button inside the button was a stop of its own there.
        rule.onAllNodesWithContentDescription("Close").assertCountEquals(1)
        rule.onAllNodes(hasClickAction()).assertCountEquals(2)
        rule.onNodeWithContentDescription("Close").assertHasClickAction().requestFocus()
        rule.onNodeWithContentDescription("Close").assertIsFocused()
        rule.runOnIdle { focus.moveFocus(FocusDirection.Next) }
        rule.onNodeWithContentDescription("Translate").assertIsFocused()
        rule.onNodeWithContentDescription("Close").performClick()
        rule.runOnIdle { assertEquals("one tap, one press", 1, closed) }
    }

    @Test fun theBarsStayWhileTalkBackIsOn() {
        val talkBack = shadowOf(context.getSystemService(AccessibilityManager::class.java))
        talkBack.setTouchExplorationEnabled(true)
        rule.setContent { Text(if (barsStay()) "stays" else "may hide") }
        rule.onNodeWithText("stays").assertIsDisplayed()
    }

    @Test fun aPageSavedWithNoInternet_doesNotBlameItsSite() {
        shadowOf(context.getSystemService(ConnectivityManager::class.java)).setActiveNetworkInfo(null)
        val link = "https://example.org/a-story"
        val feed = Feed(id = "1\$saved", name = "Saved", url = ReadLater.SAVED_FEED_URL, groupId = "1\$g", accountId = 1)
        val page = Article(
            id = "1\$a", accountId = 1, feedId = feed.id, date = Date(0), title = "A story", rawDescription = "<p><a href=\"$link\">$link</a></p>",
            shortDescription = link, link = link, updateAt = Date(0),
        )
        rule.setContent { LinkOnlyCard(ArticleWithFeed(page, feed)) }
        rule.onNodeWithText("No internet connection").assertExists()
        rule.onNodeWithText("Try again").assertExists().performClick()
        rule.onNodeWithText("No internet connection").assertExists()
        rule.onAllNodesWithText("didn't let Lede", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Load it inside Lede").assertCountEquals(0)
    }
}
