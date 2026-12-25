package me.ash.reader.brief.notifications

import me.ash.reader.brief.notifications.NotificationHelper.Companion.digestLines
import me.ash.reader.brief.notifications.NotificationHelper.Entry
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lede (audit, 25 Dec): what an alert lists. One article with a watched word was listed twice. */
class DigestLinesTest {
    private fun e(feed: String, n: Int) = Entry(feed, "$feed story $n", "$feed-$n", n.toLong())
    private val more: (List<String>) -> String = { "+${it.size}: ${it.joinToString()}" }

    @Test fun oneWatchedArticle_isListedOnce() {
        val a = e("Times", 1)
        assertEquals(listOf("Times · Times story 1"), digestLines(listOf(listOf(a)), listOf(a), more))
    }

    @Test fun theFeedCountsOnlyWhatIsNotNamedAbove() {
        val times = (1..4).map { e("Times", it) }
        val post = listOf(e("Post", 1))
        assertEquals(
            listOf("Times · Times story 4", "Times (3) · Times story 3", "Post · Post story 1"),
            digestLines(listOf(times, post), listOf(times[3]), more),
        )
    }

    @Test fun moreThanTwoWatched_theRestStayWithTheirFeed() {
        val times = (1..3).map { e("Times", it) }
        assertEquals(
            listOf("Times · Times story 3", "Times · Times story 2", "Times · Times story 1"),
            digestLines(listOf(times), times.reversed(), more),
        )
    }

    @Test fun sixLinesAtMost_andNoFeedLeftOut() {
        val feeds = (1..8).map { listOf(e("F$it", 1)) }
        assertEquals(
            listOf("F1", "F2", "F3", "F4", "F5").map { "$it · $it story 1" } + "+3: F6, F7, F8",
            digestLines(feeds, emptyList(), more),
        )
        // With one named above, there is room for four feeds and the last line.
        assertEquals(
            listOf("F1", "F2", "F3", "F4", "F5").map { "$it · $it story 1" } + "+3: F6, F7, F8",
            digestLines(feeds, listOf(feeds[0][0]), more),
        )
    }
}
