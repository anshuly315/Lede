package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import me.ash.reader.brief.reading.ArticleButtons
import me.ash.reader.brief.reading.ArticleButtons.BarStyle
import me.ash.reader.brief.reading.ArticleButtons.Item
import me.ash.reader.brief.ui.FoldingPreview
import me.ash.reader.brief.ui.PreviewFolds
import me.ash.reader.brief.ui.onlyAPicture
import me.ash.reader.brief.ui.style.FeedsPictures
import me.ash.reader.brief.ui.style.PictureChoice
import me.ash.reader.brief.ui.style.PictureChoices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (owner, 26 Dec, his mock-ups): the settings pages' folding previews, choices made by picture, and the three article bars. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h900dp")
class PreviewsAndPicturesTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun aPreviewFoldsToAStrip_comesBack_andEachPageKeepsItsOwnAnswer() {
        PreviewFolds.set(context, "feeds", false)
        compose.setContent { MaterialTheme { FoldingPreview("feeds") { Text("the picture") } } }
        compose.onNodeWithText("the picture").assertExists()
        compose.onNodeWithContentDescription("Preview").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the picture").assertDoesNotExist()
        assertTrue(PreviewFolds.isFolded(context, "feeds"))
        assertFalse("another page's preview", PreviewFolds.isFolded(context, "glass"))
        assertTrue("kept for the next visit", context.getSharedPreferences("lede_advanced", Context.MODE_PRIVATE).getBoolean("previewFolded_feeds", false))
        compose.onNodeWithText("Preview").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the picture").assertExists()
    }

    @Test fun aChoiceMadeByPicture_saysWhichIsChosen_andFollowsATap() {
        var on by mutableStateOf(0)
        compose.setContent {
            MaterialTheme {
                PictureChoices("Feeds page layout", listOf("Standard" to FeedsPictures.standard, "Compact" to FeedsPictures.compact).mapIndexed { i, (n, p) -> PictureChoice(n, on == i, p) { on = i } }, FeedsPictures.Phone)
            }
        }
        compose.onNodeWithText("Standard").assertIsSelected()
        compose.onNodeWithText("Compact").assertIsNotSelected().performClick()
        compose.onNodeWithText("Compact").assertIsSelected()
        compose.onNodeWithText("Standard").assertIsNotSelected()
    }

    // "arrows and round arrows unless chosen otherwise remain same" (owner, 26 Dec)
    @Test fun theThreeArticleBars_startWithDifferentButtons() {
        BarStyle.entries.forEach { ArticleButtons.reset(context, it) }
        val lists = BarStyle.entries.map { ArticleButtons.itemsFor(it) }
        assertEquals("no two alike", 3, lists.distinct().size)
        assertTrue(Item.Down in ArticleButtons.itemsFor(BarStyle.Arrows) && Item.Up !in ArticleButtons.itemsFor(BarStyle.Arrows))
        assertTrue(ArticleButtons.itemsFor(BarStyle.SmartRss).containsAll(listOf(Item.Up, Item.Down)))
        assertEquals(Item.Back, ArticleButtons.itemsFor(BarStyle.Sideways).first())
        assertEquals(Item.Forward, ArticleButtons.itemsFor(BarStyle.Sideways).last())
        lists.forEach { assertTrue(ArticleButtons.weight(it) <= ArticleButtons.MOST) }
        assertEquals("each has its own name", 3, BarStyle.entries.map { it.label }.distinct().size)
    }

    @Test fun aBarTheReaderMade_staysAsItIs() {
        ArticleButtons.readAgain(context) // as the app does first: it also does its once-only changes to old bars
        ArticleButtons.put(context, BarStyle.SmartRss, 0, null)
        val own = ArticleButtons.itemsFor(BarStyle.SmartRss)
        assertNotEquals(ArticleButtons.defaultItems(BarStyle.SmartRss), own)
        ArticleButtons.readAgain(context)
        assertEquals(own, ArticleButtons.itemsFor(BarStyle.SmartRss))
        ArticleButtons.reset(context, BarStyle.SmartRss)
        assertEquals(ArticleButtons.defaultItems(BarStyle.SmartRss), ArticleButtons.itemsFor(BarStyle.SmartRss))
    }

    @Test fun aPartThatIsOnlyAPicture_takesNoTaps_andTalkBackPassesOverIt() {
        var tapped = 0
        compose.setContent {
            MaterialTheme { Box(Modifier.size(200.dp).testTag("around")) { Box(Modifier.fillMaxSize().onlyAPicture()) { Text("Unread", Modifier.fillMaxSize().clickable { tapped++ }) } } }
        }
        compose.onNodeWithText("Unread").assertDoesNotExist()
        compose.onNodeWithTag("around").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(0, tapped)
    }
}
