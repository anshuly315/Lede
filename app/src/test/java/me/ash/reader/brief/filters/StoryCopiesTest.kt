package me.ash.reader.brief.filters

import java.util.Date
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Lede (24 Dec): "Hide duplicate stories" had no test, and trying it on the owner's phone would have marked his
 * stories read. These are the rules the Filters page describes, checked on the code that applies them.
 */
class StoryCopiesTest {
    private fun story(id: String, feed: String, title: String, hours: Int, unread: Boolean = true, link: String = "https://example.com/$id", page: String = "https://example.com/$feed.xml") =
        ArticleWithFeed(
            article =
                Article(
                    id = id,
                    date = Date(T0 + hours * 3_600_000L),
                    title = title,
                    rawDescription = "",
                    shortDescription = "",
                    link = link,
                    feedId = feed,
                    accountId = 1,
                    isUnread = unread,
                ),
            feed = Feed(id = feed, name = feed, url = page, groupId = "g", accountId = 1),
        )

    /** The copies found, as "copy<original". */
    private fun copies(vararg stories: ArticleWithFeed): List<String> =
        StoryCopies.find(stories.toList()).map { (copy, original) -> copy.article.id + "<" + original.article.id }

    @Test
    fun theSameStoryFromAnotherFeed_isACopyOfTheFirst() {
        assertEquals(
            listOf("b<a"),
            copies(
                story("a", "one", "Apple unveils iPhone 18 with a folding screen", 0),
                story("b", "two", "Apple unveils the iPhone 18 with folding screen, at last", 1),
            ),
        )
    }

    @Test
    fun everyLaterCopy_pointsAtTheFirstOne() {
        assertEquals(
            listOf("b<a", "c<a"),
            copies(
                story("a", "one", "Apple unveils iPhone 18 with a folding screen", 0),
                story("b", "two", "Apple unveils the iPhone 18 with folding screen", 2),
                story("c", "three", "Apple unveils iPhone 18 with folding screen", 5),
            ),
        )
    }

    /** Lede (25 Dec): it would have been marked read before its reader saw it. */
    @Test
    fun aNewNotice_namedLikeTheLastOne_isNoCopyOfIt() {
        val names = listOf("Eligibility notice", "Interview notice").map { "$it · Advertisement for recruitment of faculty posts in various departments of the institute" }
        val page = "https://office.example.gov.in/recruitment.php#lede-web"
        assertEquals(emptyList<String>(), copies(story("a", "one", names[0], 0, page = page), story("b", "one", names[1], 1, page = page)))
        // The same office, another of its pages; and an ordinary feed whose stories are documents.
        assertEquals(emptyList<String>(), copies(story("a", "one", names[0], 0, page = page), story("b", "two", names[1], 1, page = "https://www.office.example.gov.in/news#lede-web")))
        assertEquals(emptyList<String>(), copies(story("a", "one", names[0], 0, link = "https://example.org/1.pdf"), story("b", "two", names[1], 1, link = "https://example.org/2.pdf")))
        // One paper that two pages of the office list is one paper.
        val paper = "https://office.example.gov.in/files/notice-7.pdf"
        assertEquals(listOf("b<a"), copies(story("a", "one", names[0], 0, link = paper, page = page), story("b", "two", names[0], 1, link = paper, page = "https://office.example.gov.in/news#lede-web")))
    }

    @Test
    fun differentStories_stay() {
        assertEquals(
            emptyList<String>(),
            copies(
                story("a", "one", "Apple unveils iPhone 18 with a folding screen", 0),
                story("b", "two", "Apple faces EU fine over App Store payment rules", 1),
            ),
        )
    }

    @Test
    fun aCopy_countsOnlyWithin48HoursOfTheFirst() {
        val first = story("a", "one", "Parliament passes data protection bill after long debate", 0)
        assertEquals(listOf("b<a"), copies(first, story("b", "two", "Parliament passes data protection bill after long debate", 47)))
        assertEquals(emptyList<String>(), copies(first, story("b", "two", "Parliament passes data protection bill after long debate", 49)))
    }

    @Test
    fun aStoryAfterTheWindow_startsAgainAsAFirst() {
        assertEquals(
            listOf("b<a", "d<c"),
            copies(
                story("a", "one", "Parliament passes data protection bill after long debate", 0),
                story("b", "two", "Parliament passes data protection bill after long debate", 40),
                story("c", "three", "Parliament passes data protection bill after long debate", 50),
                story("d", "four", "Parliament passes data protection bill after long debate", 60),
            ),
        )
    }

    @Test
    fun withinOneFeed_onlyAnAlmostWordForWordTitleIsACopy() {
        val first = "Parliament passes the data protection bill after long debate"
        val reworded = "Parliament passes data protection bill after heated debate"
        // Six of eight words shared: a copy across feeds, a follow-up within one feed.
        assertEquals(listOf("b<a"), copies(story("a", "one", first, 0), story("b", "two", reworded, 1)))
        assertEquals(emptyList<String>(), copies(story("a", "one", first, 0), story("b", "one", reworded, 1)))
        assertEquals(listOf("b<a"), copies(story("a", "one", first, 0), story("b", "one", first, 1)))
    }

    @Test
    fun withinOneFeed_numberedPartsStay() {
        assertEquals(
            emptyList<String>(),
            copies(
                story("a", "one", "Best phones of 2026: our picks, part 1", 0),
                story("b", "one", "Best phones of 2026: our picks, part 2", 1),
            ),
        )
    }

    @Test
    fun shortTitles_areLeftAlone() {
        assertEquals(
            emptyList<String>(),
            copies(story("a", "one", "Markets wrap: Sensex up", 0), story("b", "two", "Markets wrap: Sensex up", 1)),
        )
    }

    @Test
    fun capitalsAndAccents_makeNoDifference() {
        assertEquals(
            listOf("b<a"),
            copies(
                story("a", "one", "Élysée confirms Macron visit to New Delhi next week", 0),
                story("b", "two", "ELYSEE CONFIRMS MACRON VISIT TO NEW DELHI NEXT WEEK", 1),
            ),
        )
    }

    @Test
    fun aCopyAlreadyRead_isNotTouched_andAReadFirstStillCounts() {
        val title = "Parliament passes data protection bill after long debate"
        assertEquals(emptyList<String>(), copies(story("a", "one", title, 0), story("b", "two", title, 1, unread = false)))
        assertEquals(listOf("b<a"), copies(story("a", "one", title, 0, unread = false), story("b", "two", title, 1)))
    }

    private companion object {
        const val T0 = 1_798_000_000_000L
    }
}
