package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.feeds.GroupChips
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.motion.HoldMenuHost
import me.ash.reader.brief.reading.BriefTopBar
import me.ash.reader.brief.tour.InterestTiles
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.LedeTile
import me.ash.reader.brief.ui.LedeTileGrid
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.brief.ui.tapCloses
import me.ash.reader.domain.model.group.Group
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.list.UnreadLine
import me.ash.reader.brief.ui.WordCutText
import me.ash.reader.brief.ui.ChoiceRow
import me.ash.reader.brief.ui.CompactMorphTabs
import me.ash.reader.brief.ui.CompactTab
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.LedeFoldNote
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.settings.SettingItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (25 Dec, the last part of the feature audit: TalkBack on Settings, sheets and the first run). Choices drawn as boxes
 * and pills looked chosen, and TalkBack read only their names. What it is told is checked here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h900dp")
class ChosenToldTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val aRadioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    @Test fun oneOfSeveral_saysWhichIsChosen_andFollowsATap() {
        var picked by mutableStateOf(0)
        compose.setContent { MaterialTheme { Column { listOf("List bar", "Article page").forEachIndexed { i, name -> Text(name, Modifier.pickOne(picked == i) { picked = i }) } } } }
        compose.onNodeWithText("List bar").assert(aRadioButton).assertIsSelected()
        compose.onNodeWithText("Article page").assertIsNotSelected().performClick()
        compose.onNodeWithText("Article page").assertIsSelected()
        compose.onNodeWithText("List bar").assertIsNotSelected()
    }

    @Test fun theFoldersOfAFeed_sayWhichItIsIn_andNewIsAButton() {
        compose.setContent { MaterialTheme { GroupChips(listOf(Group("a", "News", 1), Group("b", "Health", 1)), "b", onGroupClick = {}, onAddNewGroup = {}) } }
        compose.onNodeWithText("Health").assertIsSelected()
        compose.onNodeWithText("News").assertIsNotSelected()
        compose.onNodeWithText("+ New").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test fun theFirstRunsTopics_sayWhetherTheyArePicked() {
        val (one, two) = Interests.all(context).take(2)
        var chosen by mutableStateOf(setOf(one.key))
        compose.setContent { MaterialTheme { InterestTiles(chosen, onToggle = { chosen = if (it in chosen) chosen - it else chosen + it }) } }
        compose.onNodeWithText(one.name).assertIsOn()
        compose.onNodeWithText(two.name).assertIsOff().performClick()
        compose.onNodeWithText(two.name).assertIsOn()
        assertEquals(setOf(one.key, two.key), chosen)
    }

    @Test fun aTileThatCanBeOn_saysIfItIs_andAPlainOneIsAButton() {
        compose.setContent { MaterialTheme { LedeTileGrid(listOf(LedeTile(Icons.Outlined.Star, "Compact", on = true) {}, LedeTile(Icons.Outlined.Star, "Export") {})) } }
        compose.onNodeWithText("Compact").assertIsSelected()
        compose.onNodeWithText("Export").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test fun aJoinedRow_saysWhichIsChosen_andFollowsATap() {
        var at by mutableStateOf(0)
        compose.setContent { MaterialTheme { JoinedChoices(count = 2, selected = at, onPick = { at = it }) { i, on -> JoinedLabel(listOf("Day", "Night")[i], on) } } }
        compose.onNodeWithText("Day").assert(aRadioButton).assertIsSelected()
        compose.onNodeWithText("Night").assertIsNotSelected().performClick()
        compose.onNodeWithText("Night").assertIsSelected()
    }

    @Test fun aRowOfASheet_saysWhetherItIsChosen() {
        compose.setContent {
            MaterialTheme {
                Column {
                    ChoiceRow("Serif", selected = true, shape = RectangleShape, onClick = {})
                    ChoiceRow("Sans", selected = false, shape = RectangleShape, onClick = {})
                }
            }
        }
        compose.onNodeWithText("Serif").assert(aRadioButton).assertIsSelected()
        compose.onNodeWithText("Sans").assertIsNotSelected()
    }

    @Test fun aFoldedNote_saysWhetherItIsOpen_andOpensFromTalkBack() {
        compose.setContent { MaterialTheme { LedeFoldNote("Why it may be late", "It saves the battery.") } }
        compose.onNodeWithText("Why it may be late").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).performSemanticsAction(SemanticsActions.Expand)
        compose.onNodeWithText("Why it may be late", substring = true).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        compose.onNodeWithText("It saves the battery.", useUnmergedTree = true).assertExists()
    }

    /** Its icon carried the same name, so TalkBack read "Swipe left, Swipe left, Toggle starred". */
    @Test fun aSettingsRow_saysItsNameOnce() {
        compose.setContent { MaterialTheme { SettingItem(title = "Swipe left", desc = "Toggle starred", icon = Icons.Outlined.Star, onClick = {}) } }
        compose.onAllNodesWithContentDescription("Swipe left", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Swipe left", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun theBarsTabs_sayTheirNameOnce_andWhichIsOpen() {
        val tabs = listOf("Starred", "Unread", "All").map { CompactTab(it, Icons.Outlined.Star, Icons.Outlined.Star) }
        compose.setContent {
            MaterialTheme { CompactMorphTabs(tabs, 1, Color.Gray, Color.White, Color.Black, TextStyle.Default, 4.dp, 20.dp, onPick = {}) }
        }
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertCountEquals(3)
        compose.onNodeWithContentDescription("Unread").assertIsSelected()
        compose.onNodeWithContentDescription("Starred").assertIsNotSelected()
        compose.onAllNodesWithText("Unread").assertCountEquals(0)
    }

    @Test fun thePageBehindAMenu_saysThatATapCloses() {
        var closed = 0
        compose.setContent { MaterialTheme { Box(Modifier.size(200.dp).tapCloses { closed++ }) } }
        compose.onNodeWithContentDescription("Close").performClick()
        compose.runOnIdle { assertEquals(1, closed) }
    }

    /** The held row is lifted as a picture: it says which it is, and a tap on it still opens it. */
    @Test fun aHeldRow_saysWhatItIs() {
        var opened = 0
        compose.setContent { MaterialTheme { HoldMenuHost { Text("The page behind") } } }
        compose.runOnIdle { HoldMenu.open(HoldMenu.Request(Rect(20f, 300f, 380f, 360f), null, { opened++ }, { Text("Mark all as read") }, name = "World news")) }
        compose.waitForIdle()
        compose.onNodeWithText("Mark all as read").assertExists()
        compose.onNodeWithContentDescription("Close").assertExists()
        compose.onNodeWithContentDescription("World news").performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
        assertEquals(null, HoldMenu.request)
    }

    /** Lede (26 Dec): a list's name too long for its place is drawn short and told whole, and the count under it once. */
    @Test fun aShortenedName_isToldInFull_andItsCountOnce() {
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(120.dp).clickable {}) {
                    WordCutText("Psychiatry & Medicine", style = TextStyle(fontSize = 19.sp))
                    UnreadLine(84 to 3, showFeeds = false, fit = true)
                }
            }
        }
        val told = compose.onNode(hasClickAction()).fetchSemanticsNode().config
        assertEquals(listOf("Psychiatry & Medicine"), told[SemanticsProperties.Text].map { it.text })
        assertEquals(listOf("84 unread"), told[SemanticsProperties.ContentDescription])
    }

    /** A tap on an article's top bar goes back to its start. Until the title came to stand on it, the bar had no name at all. */
    @Test fun anArticlesTopBar_saysWhatATapDoes() {
        var scrolled by mutableStateOf(false)
        var taps = 0
        compose.setContent {
            MaterialTheme { BriefTopBar(isShow = true, isScrolled = scrolled, title = "Harbour opens", navigationAction = NavigationAction.Close, onClick = { taps++ }, onNavigateToStylePage = {}) }
        }
        compose.onNodeWithContentDescription("Top of the article").performClick()
        compose.runOnIdle { assertEquals(1, taps); scrolled = true }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Top of the article").assertCountEquals(0)
        compose.onNode(hasText("Harbour opens") and hasClickAction())
            .assert(SemanticsMatcher("says where it goes") { it.config[SemanticsActions.OnClick].label == "Top of the article" })
    }
}
