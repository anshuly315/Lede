package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import me.ash.reader.R
import me.ash.reader.brief.documents.DocumentActivity
import me.ash.reader.brief.feeds.add.TellMeRow
import me.ash.reader.brief.reading.Notice
import me.ash.reader.brief.reading.NoticeFacts
import me.ash.reader.brief.reading.NoticePapers
import me.ash.reader.brief.reading.OnlyHeadline
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.page.adaptive.ReaderState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Lede (owner, 25 Dec): the pieces a notice is shown with, and the switch that asks to be told of new ones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class NoticeScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val facts = listOf(Notice.Fact("Department", "Paediatrics"), Notice.Fact("Last date", "5 January 2027"))
    private val papers = listOf(Notice.Paper("Open the document (PDF)", "https://h.in/a.pdf"), Notice.Paper("Open the page", "https://h.in/n/1"))

    private val looks = listOf(DesignStyle.Expressive to false, DesignStyle.Classic to false, DesignStyle.Classic to true) // the last is E-ink

    @After fun back() { BriefStyle.setPaper(context, false); BriefStyle.setDesign(context, DesignStyle.Expressive) }

    @Test fun factsAndPapers_areShown_inEveryStyle() {
        compose.setContent { MaterialTheme { Surface { Column { NoticeFacts(facts); NoticePapers(papers, "A notice") } } } }
        for ((design, paper) in looks) {
            compose.runOnIdle { BriefStyle.setDesign(context, design); BriefStyle.setPaper(context, paper) }
            compose.onNodeWithText("Paediatrics", substring = true).assertIsDisplayed()
            compose.onNodeWithText("5 January 2027", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Open the document").assertIsDisplayed()
            compose.onNodeWithText("Open the page").assertIsDisplayed()
        }
    }

    /** A feed made from a page gives no more than the headline: with the full article switched off its page was empty. */
    @Test fun aStoryWithNoTextOfItsOwn_saysSo_andOpensInFull() {
        val story = ArticleWithFeed(
            Article(id = "n", date = Date(), title = "Holiday list", rawDescription = "", shortDescription = "", link = "https://h.in/n/1", feedId = "f", accountId = 1),
            Feed(id = "f", name = "City Hospital", url = "https://h.in/#lede-web", groupId = "g", accountId = 1),
        )
        var state by mutableStateOf(ReaderState(articleId = "n", content = ReaderState.Description("")))
        var plays by mutableStateOf(false)
        var asked = 0
        compose.setContent { MaterialTheme { Surface { OnlyHeadline(state, story, plays) { asked++ } } } }
        val line = "This feed gives only the headline."
        compose.onNodeWithText(line).assertIsDisplayed()
        compose.onNodeWithText("Open the full article").performClick()
        assertEquals(1, asked)
        compose.runOnIdle { plays = true }
        compose.onNodeWithText(line).assertDoesNotExist() // an episode: its player is the story
        compose.runOnIdle { plays = false; state = state.copy(content = ReaderState.Description("<p>The list is out.</p>")) }
        compose.onNodeWithText(line).assertDoesNotExist()
        compose.runOnIdle { state = state.copy(content = ReaderState.FullContent("")) }
        compose.onNodeWithText(line).assertDoesNotExist()
    }

    @Test fun aPdf_opensInLede() {
        compose.setContent { MaterialTheme { NoticePapers(papers, "A notice") } }
        compose.onNodeWithText("Open the document").performClick()
        val started = shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).nextStartedActivity
        assertEquals(DocumentActivity::class.java.name, started.component?.className)
    }

    @Test fun tellMe_isOneSwitch_andSaysWhenAndroidBlocksIt() {
        compose.setContent { MaterialTheme { Column { var on by remember { mutableStateOf(false) }; TellMeRow(on, mayNotify = false) { on = it } } } }
        val row = compose.onNodeWithText(context.getString(R.string.lede_t_web_tell_me))
        row.assertIsOff()
        compose.onNodeWithText(context.getString(R.string.lede_t_web_tell_me_allow)).assertDoesNotExist()
        row.performClick()
        row.assertIsOn()
        compose.onNodeWithText(context.getString(R.string.lede_t_web_tell_me_allow)).assertIsDisplayed()
    }
}
