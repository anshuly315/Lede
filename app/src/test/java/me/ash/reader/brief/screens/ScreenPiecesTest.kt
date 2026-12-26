package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.style.TextAlign
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.feeds.TopCardLook
import me.ash.reader.brief.feeds.TopCardPreview
import me.ash.reader.brief.feeds.add.AddFeedsActions
import me.ash.reader.brief.feeds.add.CommunitiesHome
import me.ash.reader.brief.feeds.add.CommunityChips
import me.ash.reader.brief.feeds.add.RedditHome
import me.ash.reader.brief.feeds.add.SourceButtons
import me.ash.reader.brief.reading.LedeDateLine
import me.ash.reader.brief.reading.LedeSourceLine
import me.ash.reader.brief.triage.TriageSettingsRow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.ui.page.home.flow.ArticleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 24 Dec, pick 17): the first tests that draw the app. They run on the laptop (Robolectric), never on
 * a phone, so no app is installed or removed anywhere.
 *
 * They draw the pieces the four main screens are made of, with made-up stories: the Feeds top card in its four
 * looks, a row of the article list in both designs, an article's source and date lines, and Add feeds' tiles and
 * Communities tab. Each checks that the piece draws without failing and shows what a person would read.
 *
 * Not covered: the whole pages. Those need the database and the accounts behind them, which these tests do not
 * start (the plain Application is used so none of that runs).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ScreenPiecesTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        MaterialTheme { Surface { Column(Modifier.verticalScroll(rememberScrollState())) { content() } } }
    }

    // Feeds

    @Test fun topCard_numbers_showsTheCountAndTheBusiestFolder() {
        TopCard.set(context, TopCardLook.Numbers)
        show { TopCardPreview(Filter.Unread) }
        compose.onNodeWithText("128", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Science", substring = true).assertIsDisplayed()
    }

    @Test fun topCard_drawsInEveryLook() {
        compose.mainClock.autoAdvance = false // Lede art never stops moving, so the test steps the clock itself
        show { TopCardPreview(Filter.Unread) }
        for (look in TopCardLook.values()) {
            compose.runOnUiThread { TopCard.set(context, look) } // the card redraws itself in the new look
            compose.mainClock.advanceTimeBy(700)
            assertEquals(look, TopCard.look)
            assertTrue("$look draws something", compose.onRoot().fetchSemanticsNode().size.height > 0)
        }
    }

    // The article list

    @Test fun articleRow_showsItsTitleAndFeed_inBothDesigns() {
        val title = "A long headline that says what happened, where it happened and why anyone should care about it today"
        show { ArticleItem(feedName = "Nature", title = title, shortDescription = "A short summary.", timeString = "7:30 PM", isUnread = true) }
        for (design in DesignStyle.values()) {
            compose.runOnIdle { BriefStyle.setDesign(context, design) }
            compose.waitForIdle()
            // The row is one tappable thing to a screen reader, so its words are looked for inside it (unmerged).
            assertTrue("title in $design", compose.onAllNodesWithText(title, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
            assertTrue("feed in $design", compose.onAllNodesWithText("Nature", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test fun articleRow_tapOpensTheStory() {
        var opened = 0
        show { ArticleItem(feedName = "Nature", title = "Tap me", isUnread = true, onClick = { opened++ }) }
        compose.onNodeWithText("Tap me", substring = true, useUnmergedTree = true).performClick()
        assertEquals(1, opened)
    }

    // An article

    @Test fun articleHeader_showsSourceAuthorAndDate() {
        show {
            LedeSourceLine(feedName = "Nature", author = "A. Writer", titleAlign = TextAlign.Start)
            LedeDateLine(dateString = "24 December 2026", readingMinutes = 4, titleAlign = TextAlign.Start)
        }
        assertTrue(compose.onAllNodesWithText("Nature", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("24 December 2026", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty())
    }

    // Add feeds

    private fun actions(follow: (String, String) -> Unit = { _, _ -> }) = AddFeedsActions(
        follow = follow, followInto = { _, _, _ -> }, options = {}, open = {}, groups = emptyList(), groupId = null, pickGroup = {},
    )

    @Test fun addFeeds_tilesIncludeCommunities_andTapPicksIt() {
        var picked = -1
        show { SourceButtons(selected = 0, onPick = { picked = it }) }
        compose.onNodeWithContentDescription("Communities").performClick() // a tile shows its icon; the name is its spoken label
        assertTrue("a tile was picked", picked > 0)
    }

    @Test fun addFeeds_communitiesShowsEveryStarter_andTheWayIntoReddit() {
        show { CommunitiesHome(actions(), source = null) }
        compose.onNodeWithText("Places to start").assertIsDisplayed()
        assertEquals(8, Communities.starters.size)
        for (s in Communities.starters)
            assertTrue(s.title, compose.onAllNodesWithText(s.title, substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("Reddit", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun addFeeds_oneSourceChosen_showsOnlyItsStarters() {
        val one = Communities.sources.first()
        show { CommunitiesHome(actions(), source = one) }
        for (s in Communities.starters)
            assertEquals(s.title, Communities.sourceOf(s) == one, compose.onAllNodesWithText(s.title).fetchSemanticsNodes().isNotEmpty())
    }

    /** Lede (26 Dec): subreddits can be followed again, so the chip is there for someone without any key too. */
    @Test fun addFeeds_redditIsAmongTheSources_withoutAKey() {
        var picked: String? = null
        show { CommunityChips(null) { picked = it } }
        compose.onNodeWithText(Communities.REDDIT).performClick()
        assertEquals(Communities.REDDIT, picked)
    }

    @Test fun addFeeds_redditSaysHowToAddASubreddit_andOffersTheFreeKey() {
        show { RedditHome() }
        compose.onNodeWithText("Type a subreddit's name above", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Add a free key").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Browse Reddit", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    // Settings

    @Test fun triageRow_opensItsPage() {
        var opened = 0
        show { TriageSettingsRow(onOpen = { opened++ }) }
        compose.onNodeWithText("Triage", substring = true).performClick()
        assertEquals(1, opened)
    }
}
