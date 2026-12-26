package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.ai.AiTitles
import me.ash.reader.brief.feeds.FeedSheetMix
import me.ash.reader.brief.feeds.FolderHoldCard
import me.ash.reader.brief.feeds.FolderSheetMix
import me.ash.reader.brief.feeds.GroupColourStoriesRow
import me.ash.reader.brief.feeds.GroupColours
import me.ash.reader.brief.feeds.Paused
import me.ash.reader.brief.reading.OpenMode
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lede (owner, 24 Dec): a feed's options as "the mix" (one tap for two or three choices, a drop-down for a long list)
 * a folder's long-press box in its new order, and the folder's "More" page without what the box already has.
 * Drawn on the laptop with a made-up feed; nothing is installed.
 *
 * What is checked is what a tap does: each control calls the same action, and keeps the same note, as the stacked
 * sheet it replaced. Not covered: the sheet itself (it needs the database behind it) and how the pieces look.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FeedSheetTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val groups = listOf(Group("g1", "Technology", 1), Group("g2", "Business", 1), Group("g3", "A little of everything", 1))

    private fun feed(browser: Boolean = false, url: String = "https://example.org/feed.xml", full: Boolean = false) =
        Feed(id = "f1", name = "Example", url = url, groupId = "g1", accountId = 1, isBrowser = browser, isFullContent = full)

    private class Taps { var full = 0; var notify = 0; var browser = 0; var moved: String? = null; var newFolder = 0; var clear = 0; var remove = 0 }

    private fun show(feed: Feed?, showGroup: Boolean = true, onPhone: Boolean = false): Taps {
        val taps = Taps()
        compose.setContent {
            MaterialTheme {
                Surface {
                    FeedSheetMix(
                        feed = feed,
                        onFullContent = { taps.full++ },
                        onNotification = { taps.notify++ },
                        onBrowser = { taps.browser++ },
                        groups = groups,
                        onGroupClick = { taps.moved = it },
                        onAddNewGroup = { taps.newFolder++ },
                        showGroup = showGroup,
                        readOnPhone = onPhone,
                        clear = "Clear articles" to { taps.clear++ },
                        remove = "Unsubscribe" to { taps.remove++ },
                    )
                }
            }
        }
        return taps
    }

    // Pause (owner, 26 Dec)

    @Test fun aFeedReadOnThePhone_canBePaused_andSwitchedOnAgain() {
        Paused.init(context)
        show(feed(), onPhone = true)
        compose.onNodeWithText("Refresh").assertIsDisplayed()
        compose.onNodeWithText("Paused").performClick()
        compose.waitForIdle()
        assertTrue(Paused.isPaused("f1"))
        compose.onAllNodesWithText("On")[1].performClick() // the first "On" is AI titles'
        compose.waitForIdle()
        assertTrue(!Paused.isPaused("f1"))
    }

    @Test fun aFeedTheServerReads_hasNoSuchRow() {
        show(feed())
        compose.onAllNodesWithText("Refresh").assertCountEquals(0)
    }

    @Test fun aWholeFolder_isPausedAndResumedFromItsBox() {
        Paused.init(context)
        compose.setContent {
            MaterialTheme { Surface { Column { FolderHoldCard(groups[0], unread = 12, feedCount = 2, canRename = true, onOpen = {}, onMarkRead = {}, onClear = {}, onRename = {}, onMore = {}, close = {}, pausable = listOf("f1", "f2")) } } }
        }
        compose.onNodeWithContentDescription("Pause").performClick() // the round button; the word under it is its label
        compose.waitForIdle()
        assertTrue(Paused.isPaused("f1") && Paused.isPaused("f2"))
        for (words in listOf("Open", "Mark read", "Clear", "Resume", "More")) compose.onNodeWithText(words).assertIsDisplayed()
        compose.onNodeWithContentDescription("Resume").performClick()
        compose.waitForIdle()
        assertTrue(!Paused.isPaused("f1") && !Paused.isPaused("f2"))
    }

    @Test fun aFolderOnAServerAccount_hasNoPauseButton() {
        showFolder()
        compose.onAllNodesWithText("Pause").assertCountEquals(0)
    }

    @After fun forget() {
        Paused.setAll(listOf("f1", "f2"), false)
        AiTitles.pickScope(context, "feed:f1", null)
        OpenMode.setFeed(context, "f1", null)
        AiTitles.pickScope(context, "group:g1", null)
        GroupColours.clear(context, "g1")
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, DesignStyle.Expressive)
    }

    // The rules behind the controls

    @Test fun aiTitles_pickAndChoice_agree() {
        for (own in listOf(null, true, false)) assertEquals(own, AiTitles.scopeFor(AiTitles.scopePick(own)))
        assertEquals(listOf(0, 1, 2), listOf(null, true, false).map { AiTitles.scopePick(it) })
    }

    @Test fun opensAs_pickAndChoice_agree() {
        assertEquals(0, OpenMode.feedPick(false, null))
        assertEquals(1, OpenMode.feedPick(false, OpenMode.Mode.Reader))
        assertEquals(2, OpenMode.feedPick(false, OpenMode.Mode.Page))
        // The feed's own "In browser" switch wins over a note left from before.
        assertEquals(OpenMode.PICK_BROWSER, OpenMode.feedPick(true, OpenMode.Mode.Page))
        assertEquals(listOf(null, OpenMode.Mode.Reader, OpenMode.Mode.Page, null), (0..3).map { OpenMode.ownFor(it) })
        // The list on screen is "same as the app" and then the modes in their own order, so Browser must be pick 3.
        assertEquals(OpenMode.PICK_BROWSER, OpenMode.Mode.entries.indexOf(OpenMode.Mode.Browser) + 1)
        assertEquals(1, OpenMode.Mode.entries.indexOf(OpenMode.Mode.Reader) + 1)
        assertEquals(2, OpenMode.Mode.entries.indexOf(OpenMode.Mode.Page) + 1)
    }

    // The feed's sheet

    @Test fun sheet_showsEveryLine() {
        show(feed())
        for (words in listOf("Full content", "Notify", "AI titles", "On", "Off", "Opens as", "Same as the app", "Folder", "Technology", "Clear articles", "Unsubscribe")) {
            compose.onNodeWithText(words).assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("Same as the app").assertIsDisplayed() // drawn as "App"
    }

    @Test fun toggles_areSwitches_andCallTheirActions() {
        val taps = show(feed(full = true))
        compose.onNodeWithText("Full content").assertIsOn().performClick()
        compose.onNodeWithText("Notify").assertIsOff().performClick()
        compose.runOnIdle { assertEquals(1, taps.full); assertEquals(1, taps.notify); assertEquals(0, taps.browser) }
    }

    @Test fun aiTitles_oneTapEach() {
        show(feed())
        compose.onNodeWithContentDescription("Same as the app").assertIsSelected()
        compose.onNodeWithText("On").performClick()
        compose.runOnIdle { assertEquals(true, AiTitles.scope("feed:f1")) }
        compose.onNodeWithText("On").assertIsSelected()
        compose.onNodeWithText("Off").performClick()
        compose.runOnIdle { assertEquals(false, AiTitles.scope("feed:f1")) }
        // "App" alone says little to a screen reader: it hears the full words, and each choice once (it was "On, On").
        compose.onNodeWithContentDescription("Same as the app").performClick()
        compose.runOnIdle { assertNull(AiTitles.scope("feed:f1")) }
        compose.onNodeWithContentDescription("Same as the app").assertIsSelected()
        for (words in listOf("App", "On", "Off")) compose.onAllNodesWithContentDescription(words).assertCountEquals(0)
        compose.onAllNodesWithText("App").assertCountEquals(0)
    }

    @Test fun opensAs_browser_flipsTheFeedsOwnSwitch_andKeepsNoNote() {
        val taps = show(feed())
        compose.onNodeWithContentDescription("Opens as").performClick()
        compose.onNodeWithText("Browser").performClick()
        compose.runOnIdle { assertEquals(1, taps.browser); assertNull(OpenMode.feedChoice("f1")) }
    }

    @Test fun opensAs_pageInsideLede_keepsTheNote_withoutTouchingTheSwitch() {
        val taps = show(feed())
        compose.onNodeWithContentDescription("Opens as").performClick()
        compose.onNodeWithText("Page inside Lede").performClick()
        compose.runOnIdle { assertEquals(0, taps.browser); assertEquals(OpenMode.Mode.Page, OpenMode.feedChoice("f1")) }
        compose.onNodeWithText("Page inside Lede").assertIsDisplayed() // the box now shows it, and the menu has closed
        assertEquals(1, compose.onAllNodesWithText("Page inside Lede").fetchSemanticsNodes().size)
    }

    @Test fun opensAs_fromBrowserToReader_turnsTheSwitchOff() {
        val taps = show(feed(browser = true))
        compose.onNodeWithText("Browser").assertIsDisplayed()
        compose.onNodeWithContentDescription("Opens as").performClick()
        compose.onNodeWithText("Reader").performClick()
        compose.runOnIdle { assertEquals(1, taps.browser); assertEquals(OpenMode.Mode.Reader, OpenMode.feedChoice("f1")) }
    }

    @Test fun opensAs_theChoiceAlreadyMade_changesNothing() {
        val taps = show(feed())
        compose.onNodeWithContentDescription("Opens as").performClick()
        compose.onAllNodesWithText("Same as the app")[1].performClick() // the menu's line (the box is the first)
        compose.runOnIdle { assertEquals(0, taps.browser); assertNull(OpenMode.feedChoice("f1")) }
    }

    @Test fun folder_movesOnlyOnAPickInItsMenu() {
        val taps = show(feed())
        // Closed, the other folders are not on the sheet at all: nothing to touch by accident.
        assertTrue(compose.onAllNodesWithText("Business").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Folder").performClick()
        compose.runOnIdle { assertNull(taps.moved) }
        compose.onNodeWithText("Business").performClick()
        compose.runOnIdle { assertEquals("g2", taps.moved); assertEquals(0, taps.newFolder) }
    }

    @Test fun folder_theOneItIsIn_movesNothing() {
        val taps = show(feed())
        compose.onNodeWithContentDescription("Folder").performClick()
        compose.onAllNodesWithText("Technology")[1].performClick()
        compose.runOnIdle { assertNull(taps.moved) }
    }

    @Test fun folder_newFolder_asksForOne() {
        val taps = show(feed())
        compose.onNodeWithContentDescription("Folder").performClick()
        compose.onNodeWithText("New folder").performClick()
        compose.runOnIdle { assertEquals(1, taps.newFolder); assertNull(taps.moved) }
    }

    @Test fun actions_stillCallClearAndUnsubscribe() {
        val taps = show(feed())
        compose.onNodeWithText("Clear articles").performClick()
        compose.onNodeWithText("Unsubscribe").performClick()
        compose.runOnIdle { assertEquals(1, taps.clear); assertEquals(1, taps.remove) }
    }

    @Test fun savedFeed_hasNoOpensAs() {
        show(feed(url = ReadLater.SAVED_FEED_URL))
        assertTrue(compose.onAllNodesWithText("Opens as").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("AI titles").assertIsDisplayed()
    }

    @Test fun anAccountThatCannotMoveFeeds_hasNoFolderLine() {
        show(feed(), showGroup = false)
        assertTrue(compose.onAllNodesWithContentDescription("Folder").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Opens as").assertIsDisplayed()
    }

    @Test fun noFeedYet_drawsWithoutFailing() {
        show(null)
        compose.onNodeWithText("Full content").assertIsOff()
        assertTrue(compose.onAllNodesWithText("AI titles").fetchSemanticsNodes().isEmpty())
    }

    @Test fun sheet_drawsInEveryLook() {
        show(feed())
        for ((design, paper) in listOf(DesignStyle.Expressive to false, DesignStyle.Classic to false, DesignStyle.Classic to true)) {
            compose.runOnIdle { BriefStyle.setDesign(context, design); BriefStyle.setPaper(context, paper) }
            compose.waitForIdle()
            for (words in listOf("Full content", "Notify", "On", "Same as the app", "Technology")) compose.onNodeWithText(words).assertIsDisplayed()
        }
    }

    // The folder's long-press box

    private fun showFolder() = compose.setContent {
        MaterialTheme { Surface { Column { FolderHoldCard(groups[0], unread = 12, feedCount = 4, canRename = true, onOpen = {}, onMarkRead = {}, onClear = {}, onRename = {}, onMore = {}, close = {}) } } }
    }

    private fun top(node: androidx.compose.ui.test.SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.top

    /** Lede (26 Dec): in E-ink the pencil in a folder's box stands in a square frame. The row's rounded edge cut its right corners. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h800dp-xhdpi")
    fun thePencilsFrame_isWhole_inEink() {
        val before = BriefStyle.design
        BriefStyle.setPaper(context, true)
        compose.setContent {
            MaterialTheme(lightColorScheme(surface = Color.White, onSurface = Color.Black)) {
                Surface { Column { FolderHoldCard(groups[0], unread = 12, feedCount = 4, canRename = true, onOpen = {}, onMarkRead = {}, onClear = {}, onRename = {}, onMore = {}, close = {}) } }
            }
        }
        compose.waitForIdle()
        val map = compose.onNodeWithContentDescription("Rename").captureToImage().toPixelMap()
        val corner = map.width / 4
        fun ink(x: Int, y: Int) = map[x, y].luminance() < 0.5f
        val left = (0 until corner).sumOf { x -> (0 until corner).count { y -> ink(x, y) } }
        val right = (0 until corner).sumOf { x -> (0 until corner).count { y -> ink(map.width - 1 - x, y) } }
        BriefStyle.setPaper(context, false)
        BriefStyle.setDesign(context, before)
        assertTrue("the frame is drawn ($left)", left > corner)
        assertTrue("both corners alike ($left, $right)", kotlin.math.abs(left - right) <= 4) // a dot or two is the smoothing of the curve; cut, it was 136 and 59
    }

    @Test fun folderBox_colourThenHowItShowsThenIcon() {
        showFolder()
        val colour = top(compose.onNodeWithText("COLOUR"))
        val chips = top(compose.onNodeWithContentDescription("Show colour as: Side line"))
        val icon = top(compose.onNodeWithText("ICON"))
        assertTrue("the chips sit under Colour ($colour, $chips)", chips > colour)
        assertTrue("Icon comes after the chips ($chips, $icon)", icon > chips)
        // The heading the chips had is gone from the screen; a screen reader still hears it with each chip.
        assertTrue(compose.onAllNodesWithText("SHOW COLOUR AS").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Show colour as: Row tint").assertIsDisplayed()
        compose.onNodeWithContentDescription("Show colour as: Light feeds").assertIsDisplayed()
    }

    @Test fun folderBox_classicHasNoLightFeeds_einkHasNoColourAtAll() {
        showFolder()
        compose.runOnIdle { BriefStyle.setDesign(context, DesignStyle.Classic) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Show colour as: Side line").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithContentDescription("Show colour as: Light feeds").fetchSemanticsNodes().isEmpty())
        compose.runOnIdle { BriefStyle.setPaper(context, true) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("COLOUR").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("Show colour as: Side line").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("ICON").assertIsDisplayed()
    }

    // The folder's "More" page

    private class FolderTaps { var full = 0; var browser = 0; var notify = 0; var movedTo: Group? = null; var clear = 0; var remove = 0 }

    private fun showFolderPage(others: List<Group> = groups.drop(1)): FolderTaps {
        val taps = FolderTaps()
        compose.setContent {
            MaterialTheme {
                Surface {
                    FolderSheetMix(
                        groupId = "g1",
                        onFullContent = { taps.full++ },
                        onBrowser = { taps.browser++ },
                        onNotification = { taps.notify++ },
                        others = others,
                        onMoveTo = { taps.movedTo = it },
                        clear = "Clear articles" to { taps.clear++ },
                        remove = "Delete group" to { taps.remove++ },
                    )
                }
            }
        }
        return taps
    }

    @Test fun folderPage_showsItsLines_andNoColourOrIcon() {
        showFolderPage()
        for (words in listOf("Full content", "In browser", "Notify", "AI titles", "Move feeds", "Pick a folder", "Clear articles", "Delete group")) {
            compose.onNodeWithText(words).assertIsDisplayed()
        }
        for (gone in listOf("Colour", "COLOUR", "Icon", "ICON", "Move to group")) assertTrue(gone, compose.onAllNodesWithText(gone).fetchSemanticsNodes().isEmpty())
    }

    @Test fun folderPage_theThreeForEveryFeed_callTheirActions() {
        val taps = showFolderPage()
        compose.onNodeWithText("Full content").performClick()
        compose.onNodeWithText("In browser").performClick()
        compose.onNodeWithText("Notify").performClick()
        compose.runOnIdle { assertEquals(listOf(1, 1, 1), listOf(taps.full, taps.browser, taps.notify)) }
    }

    @Test fun folderPage_aiTitles_areTheFoldersOwn() {
        showFolderPage()
        compose.onNodeWithText("Off").performClick()
        compose.runOnIdle { assertEquals(false, AiTitles.scope("group:g1")); assertNull(AiTitles.scope("feed:f1")) }
    }

    @Test fun folderPage_move_asksForTheFolderPicked_andOnlyThen() {
        val taps = showFolderPage()
        assertTrue(compose.onAllNodesWithText("Business").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Move feeds").performClick()
        compose.runOnIdle { assertNull(taps.movedTo) }
        compose.onNodeWithText("Business").performClick()
        compose.runOnIdle { assertEquals("g2", taps.movedTo?.id) }
        compose.onNodeWithText("Pick a folder").assertIsDisplayed() // still a prompt: the page asks before it moves anything
    }

    @Test fun folderPage_withNowhereToMoveTo_hasNoMoveLine() {
        showFolderPage(others = emptyList())
        assertTrue(compose.onAllNodesWithText("Move feeds").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Clear articles").assertIsDisplayed()
    }

    @Test fun storiesSwitch_isThereOnlyForAFolderWithAColour() {
        compose.setContent { MaterialTheme { Surface { GroupColourStoriesRow("g1") } } }
        assertTrue(compose.onAllNodesWithText("Colour its stories too").fetchSemanticsNodes().isEmpty())
        compose.runOnIdle { GroupColours.set(context, "g1", GroupColours.palette.first().first) }
        compose.waitForIdle()
        compose.onNodeWithText("Colour its stories too").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(true, GroupColours.stories["g1"]) }
        compose.runOnIdle { GroupColours.setStories(context, "g1", false) }
    }
}
