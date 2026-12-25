package me.ash.reader.brief.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.eink.pictureUpTo
import me.ash.reader.brief.list.UnreadLine
import me.ash.reader.brief.ui.WordCutText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Lede (25 Dec): what the tablet and foldable check of Classic and E-ink found, each at the width it went wrong at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real letter widths: the stand-in ones are a pixel each, so every text fits
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w1280dp-h800dp-mdpi")
class WideListTest {
    @get:Rule val compose = createComposeRule()

    private fun picture(width: Int) = compose.setContent {
        Column(Modifier.width(width.dp)) {
            Box(Modifier.fillMaxWidth().pictureUpTo(360.dp).testTag("picture"))
            Box(Modifier.testTag("headline")) { Text("Headline") }
        }
    }

    /** E-ink's lead picture was drawn 558 dp tall in a 360 dp space, over the headline. */
    @Test fun onAWideList_theLeadPictureStopsAboveTheHeadline() {
        picture(992)
        compose.onNodeWithTag("picture").assertHeightIsEqualTo(360.dp).assertTopPositionInRootIsEqualTo(0.dp)
        compose.onNodeWithTag("headline").assertTopPositionInRootIsEqualTo(360.dp)
    }

    @Test fun onANarrowList_itKeepsItsShape() {
        picture(320)
        compose.onNodeWithTag("picture").assertHeightIsEqualTo(180.dp)
    }

    /** What is drawn (only a drawn text has a layout; what a screen reader is told instead has none). */
    private fun texts() = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes().flatMap { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].map { t -> t.text } }

    @Test fun theUnreadLine_isWholeOrJustItsNumber() {
        compose.setContent {
            MaterialTheme { Column {
                Box(Modifier.width(200.dp)) { UnreadLine(176 to 3, showFeeds = false, fit = true) }
                Box(Modifier.width(60.dp)) { UnreadLine(169 to 3, showFeeds = false, fit = true) }
            } }
        }
        assertEquals(listOf("176 unread", "169"), texts())
    }

    /** Cut after a whole word (owner, 21 Dec), unless next to nothing would be left: this one became "A…". */
    @Test fun aNameIsNotCutToItsFirstLetter() {
        compose.setContent {
            Column {
                Box(Modifier.width(60.dp)) { WordCutText("A little of everything", style = androidx.compose.ui.text.TextStyle(fontSize = 20.sp)) }
                Box(Modifier.width(190.dp)) { WordCutText("Climate change – The Conversation", style = androidx.compose.ui.text.TextStyle(fontSize = 20.sp)) }
            }
        }
        // The first is cut the usual way: its text stays whole and is drawn with "…" at its end.
        assertEquals(listOf("A little of everything", "Climate change…"), texts())
        // Lede (26 Dec): and a screen reader is told the whole name.
        assertEquals(listOf("A little of everything", "Climate change – The Conversation"), compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text))
            .fetchSemanticsNodes().flatMap { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].map { t -> t.text } })
    }
}
