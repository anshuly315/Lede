package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.style.TextAlign
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.RedlistenKeyDialog
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.feeds.TopCardLook
import me.ash.reader.brief.feeds.TopCardPreview
import me.ash.reader.brief.feeds.add.AddFeedsActions
import me.ash.reader.brief.feeds.add.CommunitiesHome
import me.ash.reader.brief.feeds.add.CommunityChips
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.feeds.add.LastLiveSearch
import me.ash.reader.brief.feeds.add.PodcastDirectory
import me.ash.reader.brief.feeds.add.RedditHome
import me.ash.reader.brief.feeds.add.SourceButtons
import me.ash.reader.brief.feeds.add.SourceDirectory
import me.ash.reader.brief.feeds.add.SourceTab
import me.ash.reader.brief.reading.LedeDateLine
import me.ash.reader.brief.reading.LedeSourceLine
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.search.searchHighlight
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

    /**
     * Lede (26 Dec): opening one find takes the start page away; Back brought an empty tab. Its words and its chip are kept
     * by the page (AddFeedPage's rememberSaveableStateHolder), its finds by LastLiveSearch, so nobody is asked again here.
     */
    @Test fun addFeeds_backFromAFind_stillHasTheSearch() {
        val question = Triple(FeedCatalogue.Kind.Reddit, "stars", PodcastDirectory.countryOverride)
        LastLiveSearch.keep(question, SourceDirectory.Found(listOf(Communities.entry("Stargazing club", "https://lemmy.world/feeds/c/stars.xml", "Lemmy · !stars@lemmy.world")), null))
        var looking by mutableStateOf(false)
        show {
            val kept = rememberSaveableStateHolder()
            if (looking) Text("One find") else kept.SaveableStateProvider("start") { Column { SourceTab(FeedCatalogue.Kind.Reddit, actions()) {} } }
        }
        compose.onNode(hasSetTextAction()).performTextInput("stars")
        compose.waitForIdle()
        LastLiveSearch.keep(question, SourceDirectory.Found(listOf(Communities.entry("Stargazing club", "https://lemmy.world/feeds/c/stars.xml", "Lemmy · !stars@lemmy.world")), null))
        compose.runOnIdle { looking = true }
        compose.onNodeWithText("One find").assertIsDisplayed()
        compose.runOnIdle { looking = false }
        compose.onNode(hasSetTextAction()).assertTextContains("stars")
        compose.onNodeWithText("Stargazing club", substring = true, useUnmergedTree = true).assertExists()
        LastLiveSearch.forget()
    }

    /** Lede (26 Dec): What's new's "Try it" comes with a subreddit typed already. */
    @Test fun addFeeds_communitiesOpensWithWhatItWasGiven() {
        val question = Triple(FeedCatalogue.Kind.Reddit, "r/space", PodcastDirectory.countryOverride)
        LastLiveSearch.keep(question, SourceDirectory.Found(listOf(Communities.entry("r/space", "https://www.reddit.com/r/space/.rss", "Space")), null))
        show { SourceTab(FeedCatalogue.Kind.Reddit, actions(), typed = "r/space") {} }
        compose.onNode(hasSetTextAction()).assertTextContains("r/space")
        LastLiveSearch.forget()
    }

    /** Lede (26 Dec): the answer of Test stood behind the keyboard. ("Bearer " alone is no key, so nobody is asked.) */
    @Test fun redlistenKey_testPutsTheKeyboardAway_andSaysWhatCame() {
        compose.setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { RedlistenKeyDialog {} } } }
        val field = compose.onNode(hasSetTextAction())
        field.performClick()
        field.performTextInput("Bearer ")
        field.assertIsFocused()
        compose.onNodeWithText("Test (uses 1 check)").performScrollTo().performClick()
        field.assertIsNotFocused()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Paste the key first").fetchSemanticsNodes().isNotEmpty() }
    }

    // Settings

    /** Lede (26 Dec): a page that fills itself a moment after it opened was given up on before its rows were there. */
    @Test fun settingsSearch_waitsForAPageThatFillsLate() {
        var filled by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        SettingsSearch.found = false
        SettingsSearch.target = "Back up now"
        compose.setContent { SettingsLazyColumn { item { Text(if (filled) "Back up now" else "One moment", Modifier.searchHighlight(if (filled) "Back up now" else "One moment")) } } }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        assertEquals("still looking", "Back up now", SettingsSearch.target)
        filled = true
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(200)
        compose.waitForIdle()
        assertTrue("found", SettingsSearch.found)
        SettingsSearch.target = null
        SettingsSearch.found = false
    }

    @Test fun triageRow_opensItsPage() {
        var opened = 0
        show { TriageSettingsRow(onOpen = { opened++ }) }
        compose.onNodeWithText("Triage", substring = true).performClick()
        assertEquals(1, opened)
    }
}
