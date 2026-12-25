package me.ash.reader.brief.looks

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import me.ash.reader.brief.tour.LedeTourPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (26 Dec, the last part of the feature audit: TalkBack on the tour and the first run): what can be tapped has a name
 * and says it once, in all three looks; a page that comes in is told; the tour's moving demos stay silent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w411dp-h900dp")
class FirstRunNamesTest {
    @get:Rule val compose = createComposeRule()

    private fun panes() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).fetchSemanticsNodes()

    private fun pane(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private fun everyTapHasOneName(page: String, atLeast: Int) {
        val taps = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().filter { tap -> generateSequence(tap) { it.parent }.none { it.config.contains(SemanticsProperties.IsPopup) } }
        assertTrue("$page: ${taps.size} things to tap, at least $atLeast expected", taps.size >= atLeast)
        for (tap in taps) {
            val said = (tap.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + tap.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).filter { it.isNotBlank() }
            assertTrue("$page: something to tap has no name, at ${tap.boundsInRoot}", said.isNotEmpty())
            assertEquals("$page: a name is said twice", said.distinct(), said)
            // What lies under a named page is left out of what Android tells TalkBack (seen on the phone: Skip was gone).
            for (pane in panes()) if (generateSequence(tap) { it.parent }.none { it.id == pane.id })
                assertFalse("$page: \"${said.first()}\" lies under a named page", pane.boundsInRoot.overlaps(tap.boundsInRoot))
        }
    }

    @Test fun theFirstRunsPages_inEveryLook() {
        var look by mutableStateOf(StartStyle.Expressive)
        var at by mutableStateOf(0)
        compose.mainClock.autoAdvance = false // (the shapes behind the pages never stop moving)
        compose.setContent { StyleTour(look, { at.toFloat() }, previewTourUi(), previewNav) }
        for (style in StartStyle.entries) for (page in 0 until TOUR_PAGES) {
            compose.runOnIdle { look = style; at = page }
            compose.waitForIdle() // (or the clock runs before the change is noticed)
            compose.mainClock.advanceTimeBy(700)
            everyTapHasOneName("$style, page ${page + 1}", atLeast = if (page == 1) 8 else 2)
            assertEquals("$style: the page that comes in says its number", listOf("Page ${page + 1} of $TOUR_PAGES"), panes().map { it.config[SemanticsProperties.PaneTitle] })
        }
    }

    @Test fun pickYourStyle() {
        compose.mainClock.autoAdvance = false
        compose.setContent { StylePicker(onUse = {}, onSkip = {}) }
        compose.mainClock.advanceTimeBy(700)
        everyTapHasOneName("Pick your style", atLeast = 5)
    }

    @Test fun theTour_saysEachPagesHeadline_andNothingOfItsDemos() {
        compose.mainClock.autoAdvance = false
        compose.setContent { MaterialTheme { LedeTourPages(onShowMe = {}, onClose = {}) } }
        compose.mainClock.advanceTimeBy(3000)
        everyTapHasOneName("The tour", atLeast = 11)
        compose.onNodeWithText("The gist,").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onAllNodesWithText("Heavy rain from Friday night.").assertCountEquals(0)
        compose.onNode(pane("The gist, before you read.")).assertExists()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNode(pane("One story, every source.")).assertExists()
        compose.onNodeWithText("Show me").assertExists()
    }
}
