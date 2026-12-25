package me.ash.reader.brief.screens

import android.content.Context
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import me.ash.reader.brief.ui.adaptive.LocalDeskGrid
import me.ash.reader.brief.ui.adaptive.LocalDeskLines
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.page.home.flow.ArticleList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (25 Dec): with "Group similar stories" on, every story is somewhere in the list, whatever its layout. The tile
 * layouts left the alike stories out and drew no strip for them (a tablet said "5 unread" over a single card), and a
 * tile row that would have started with one was missing whole.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w1280dp-h2400dp-mdpi")
class SimilarStoriesTest {
    @get:Rule val compose = createComposeRule()

    private val feed = Feed(id = "f1", name = "Example", url = "https://example.org/feed.xml", groupId = "g1", accountId = 1)

    // The second and third are alike to the first; the others stand alone.
    private val titles = listOf(
        "City council approves new river bridge plan",
        "New river bridge plan approves city council vote",
        "River bridge plan approved: city council says new",
        "Bakers share a bread recipe",
        "Museum lends paintings abroad",
        "Quiet harbour opens for winter",
        "Kingfisher seen by the lake",
    )

    private fun show(mode: ListMode, grid: Int = 0, lines: Boolean = false, titles: List<String> = this.titles, feed: Feed = this.feed, link: (Int) -> String = { "https://example.org/$it" }) {
        BriefLook.setMode(ApplicationProvider.getApplicationContext<Context>(), mode)
        val items = listOf(ArticleFlowItem.Date("Today", false)) + titles.mapIndexed { i, title ->
            ArticleFlowItem.Article(ArticleWithFeed(
                Article(id = "a$i", date = Date(1_766_000_000_000 - i * 60_000), title = title, rawDescription = "", shortDescription = "",
                    link = link(i), feedId = "f1", accountId = 1).apply { dateString = "8:00" }, feed))
        }
        val done = LoadState.NotLoading(true)
        // A flow that keeps its value is there on the first frame; a cold one waits on a frame clock that other tests leave stuck.
        val pages = MutableStateFlow(PagingData.from(items, LoadStates(done, done, done)))
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDeskGrid provides grid, LocalDeskLines provides lines) {
                    val list = pages.collectAsLazyPagingItems()
                    LazyColumn {
                        ArticleList(pagingItems = list, diffMap = emptyMap(), isShowFeedIcon = false, isShowStickyHeader = false, articleListTonalElevation = 0, groupSimilar = true)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun everyStoryIsShown() {
        assertEquals(emptyList<String>(), titles.filter { title ->
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodesWithContentDescription(title, substring = true).fetchSemanticsNodes().isEmpty() // a usual row is one label
        })
        assertEquals(1, compose.onAllNodesWithText("2 similar stories", substring = true).fetchSemanticsNodes().size)
    }

    /** Lede (owner, 25 Dec): following AIIMS' recruitment page showed one notice, with 42 more folded under it. */
    @Test fun noticesOfOneOffice_areEachShown_howeverAlikeTheirNames() {
        val notices = listOf("Eligibility list", "Interview notice", "Cancellation notice", "Final result").map { "$it · Advertisement for recruitment of faculty posts in various departments" }
        show(ListMode.Text, titles = notices, feed = feed.copy(url = "https://example.org/recruitment.php#lede-web"))
        notices.forEach { compose.onNodeWithContentDescription(it, substring = true).assertExists() }
        assertEquals(0, compose.onAllNodesWithText("similar", substring = true).fetchSemanticsNodes().size)
    }

    /** The same for a feed the office makes itself, when what it lists are documents. */
    @Test fun papersOfAnOrdinaryFeed_areEachShown_too() {
        val papers = listOf("Corrigendum", "Result", "Notice").map { "$it: written examination for the post of nursing officer" }
        show(ListMode.Text, titles = papers) { "https://example.org/files/$it.pdf" }
        papers.forEach { compose.onNodeWithContentDescription(it, substring = true).assertExists() }
    }

    @Test fun theUsualList() { show(ListMode.Text); everyStoryIsShown() }
    @Test fun picturesTwoToARow() { show(ListMode.Pictures); everyStoryIsShown() }
    @Test fun sidebarAndCardsOnATablet() { show(ListMode.Text, grid = 3); everyStoryIsShown() }
    /** Two leads in one row of cards: their alike stories share a strip (each had a strip of its own, one card long). */
    @Test fun oneStripForARowOfCards() {
        val two = titles + listOf("Bakers share the bread recipe", "Bakers share their bread recipe")
        show(ListMode.Text, grid = 3, titles = two)
        assertEquals(1, compose.onAllNodesWithText("4 similar stories").fetchSemanticsNodes().size)
        assertEquals(emptyList<String>(), two.filter { compose.onAllNodesWithText(it).fetchSemanticsNodes().isEmpty() })
    }
    @Test fun oneLineAStoryOnATablet() { show(ListMode.Text, lines = true); everyStoryIsShown() }
}
