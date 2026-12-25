package me.ash.reader.brief.list

import java.util.Date
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Lede (25 Dec): which row of the list a story is in. Stories kept in another's strip have no row, and the jump to the
 * open story counted them: on a tablet the list beside a story went past it, and coming back to the list on a phone
 * could land below the story just read.
 */
class ListRowsTest {
    private val feed = Feed(id = "f1", name = "Example", url = "https://example.org/feed.xml", groupId = "g1", accountId = 1)
    private fun story(id: String) = ArticleFlowItem.Article(ArticleWithFeed(
        Article(id = id, date = Date(0), title = id, rawDescription = "", shortDescription = "", link = "", feedId = "f1", accountId = 1), feed))

    // Rows with pinned headings: Today, a, d, (gap), Yesterday's heading, e. b and c sit in a's strip; so does all of Monday.
    private val items = listOf(
        ArticleFlowItem.Date("Today", false), story("a"), story("b"), story("c"), story("d"),
        ArticleFlowItem.Date("Yesterday", true), story("e"),
        ArticleFlowItem.Date("Monday", true), story("f"),
        ArticleFlowItem.Date("Sunday", true), story("g"),
    )
    private val hidden = setOf("b", "c", "f")

    @Test fun storiesInAStrip_andDaysLeftEmpty_haveNoRow() {
        assertEquals(listOf(0, 1, 4, 5, 5, 6, 9, 9, 10), listRows(items, stickyHeaders = true, hidden = hidden))
    }

    @Test fun theJumpGoesToTheStorysOwnRow() {
        assertEquals(2, lazyIndexOf(items, 4, stickyHeaders = true, hidden = hidden))
        assertEquals(5, lazyIndexOf(items, 6, stickyHeaders = true, hidden = hidden))
        assertEquals(8, lazyIndexOf(items, 10, stickyHeaders = true, hidden = hidden))
    }

    @Test fun aHeadingsRowIsAfterItsGap() {
        assertEquals(4, lazyIndexOf(items, 5, stickyHeaders = true, hidden = hidden))
        assertEquals(6, lazyIndexOf(items, 5, stickyHeaders = true)) // nothing hidden: the gap is still a row
    }

    @Test fun withoutARow_itIsTheOneBeforeItsPlace() {
        assertEquals(1, lazyIndexOf(items, 3, stickyHeaders = true, hidden = hidden))
        assertEquals(0, lazyIndexOf(emptyList(), 0, stickyHeaders = true, hidden = hidden))
    }

    @Test fun headingsNotPinned_everyItemHasItsRow() {
        assertEquals(items.indices.toList(), listRows(items, stickyHeaders = false, hidden = hidden))
        assertEquals(6, lazyIndexOf(items, 6, stickyHeaders = false, hidden = hidden))
    }

    /** The last day may have more stories still to load, so it is not left out yet (as in the list). */
    @Test fun theLastDayStays_whileMoreIsLoading() {
        val cut = items.take(9)
        assertEquals(listOf(0, 1, 4, 5, 5, 6), listRows(cut, stickyHeaders = true, hidden = hidden, allLoaded = true))
        assertEquals(listOf(0, 1, 4, 5, 5, 6, 7, 7), listRows(cut, stickyHeaders = true, hidden = hidden, allLoaded = false))
    }

    @Test fun aStoryInAStripIsShownByTheStoryAboveIt() {
        val groups = SimilarGroups(mapOf("a" to listOf("b", "c", "f").map { (story(it).articleWithFeed) to 0 }), hidden)
        assertEquals("a", groups.rowOf("c"))
        assertEquals("d", groups.rowOf("d"))
        assertEquals(null, groups.rowOf(null))
    }
}
