package me.ash.reader.brief.feeds

import java.util.Date
import me.ash.reader.domain.model.article.Article
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (audit, 26 Dec, F01): which entries of a feed are new when their addresses don't tell. */
class ListedStoriesTest {
    private val hour = 3_600_000L
    private val day = 24 * hour
    private val now = 1_790_000_000_000L
    private val show = "https://show.example"

    /** An entry as it is read at [at]; [date] null: the feed gave no day, so it carries the moment it was read. */
    private fun entry(title: String, link: String, date: Long?, at: Long = now) =
        Article(id = "$title-$at", date = Date(date ?: at), title = title, rawDescription = "", shortDescription = "", link = link, feedId = "f", accountId = 1, updateAt = Date(at))

    private fun kept(vararg some: Article) = some.map { KnownStory(it.link, it.title, it.date, it.updateAt) }
    private fun fresh(listed: List<Article>, phone: List<KnownStory>) = ListedStories(listed).fresh(listed, phone).map { it.title }

    @Test fun anAddressOfItsOwnTellsAsBefore() {
        val old = entry("One", "$show/1", now - 3 * day)
        val changed = entry("One, corrected", "$show/1", now - day)
        assertEquals(listOf("Two"), fresh(listOf(changed, entry("Two", "$show/2", now)), kept(old)))
        assertEquals(emptySet<String>(), ListedStories(listOf(changed, entry("Two", "$show/2", now))).notOwn)
    }

    @Test fun episodesWithoutAnAddressAreToldByHeadlineAndDay() = listOf("", show).forEach { link ->
        fun ep(n: Int, at: Long = now) = entry("Episode $n", link, now - (10 - n) * day, at)
        val phone = kept(ep(1, now - 7 * day), ep(2, now - 7 * day), ep(3, now - 7 * day))
        assertEquals("address \"$link\"", listOf("Episode 5", "Episode 4"), fresh((5 downTo 1).map { ep(it) }, phone))
        assertEquals("nothing new, address \"$link\"", emptyList<String>(), fresh((3 downTo 1).map { ep(it) }, phone))
    }

    @Test fun anEpisodeWithAnotherHeadlineIsStillThatEpisode() {
        fun ep(n: Int, title: String = "Episode $n") = entry(title, "", now - (10 - n) * day)
        assertEquals(emptyList<String>(), fresh(listOf(ep(3, "Episode 3: the river"), ep(2), ep(1)), kept(ep(1), ep(2), ep(3))))
    }

    @Test fun theSameHeadlineOnAnotherDayIsAnotherEpisode() {
        fun news(d: Int) = entry("The morning news", show, now - d * day - hour)
        assertEquals(1, fresh(listOf(news(0), news(1), news(2)), kept(news(1), news(2))).size)
        assertEquals(0, fresh(listOf(news(0), news(1), news(2)), kept(news(0), news(1), news(2))).size)
    }

    @Test fun aDayThatMovesALittleIsNoNewStory() { // "3 hours ago", counted back from now each time
        val before = kept(entry("A", "", now - 5 * hour), entry("B", "", now - 3 * day))
        assertEquals(emptyList<String>(), fresh(listOf(entry("A", "", now - 4 * hour), entry("B", "", now - 3 * day + hour)), before))
    }

    @Test fun withoutDaysTheHeadlineTells() {
        val later = now + 6 * hour
        val phone = kept(entry("A", "", null), entry("B", "", null), entry("C", "", null))
        val listed = listOf("D", "C", "B", "A").map { entry(it, "", null, at = later) }
        assertEquals(listOf("D"), fresh(listed, phone))
    }

    @Test fun theOnlyEntryOfAFeed() {
        val bulletin = entry("News at nine", show, now - 3 * hour)
        assertEquals("a newer one", listOf("News at ten"), fresh(listOf(entry("News at ten", show, now - hour)), kept(bulletin)))
        assertEquals("the same one", emptyList<String>(), fresh(listOf(bulletin), kept(bulletin)))
        assertEquals("the same one, renamed", emptyList<String>(), fresh(listOf(entry("News at nine (corrected)", show, now - 3 * hour)), kept(bulletin)))
        assertEquals("renamed, no days", emptyList<String>(), fresh(listOf(entry("Other words", show, null, at = now + day)), kept(entry("Words", show, null))))
        assertEquals("the first", listOf("News at nine"), fresh(listOf(bulletin), emptyList()))
    }

    @Test fun theSameEntryTwiceInOneListComesOnce() {
        val twice = listOf(entry("A", "", now - day), entry("A", "", now - day), entry("B", "", now - 2 * day))
        assertEquals(listOf("A", "B"), fresh(twice, emptyList()))
    }

    @Test fun twoEntriesOfALongFeedWithOneAddressStayAsTheyWere() {
        val listed = (1..10).map { entry("Story $it", "$show/$it", now - it * hour) } + entry("Story 3, again", "$show/3", now)
        assertEquals(emptySet<String>(), ListedStories(listed).notOwn)
        assertEquals(emptyList<String>(), fresh(listed, kept(*(1..10).map { entry("Story $it", "$show/$it", now - it * hour) }.toTypedArray())))
    }

    // ---- after the clean-up of old stories

    private fun notes(gone: List<Article>, shared: Boolean) = gone.flatMap { ListedStories.notes(it, shared) }.toSet()

    @Test fun whatWasClearedStaysAwayAndNewEpisodesStillCome() = listOf("", show).forEach { link ->
        fun ep(n: Int) = entry("Episode $n", link, now - (100 - n) * day)
        val noted = notes((1..50).map { ep(it) }, shared = true)
        val listed = ListedStories((99 downTo 1).map { ep(it) })
        for (limit in listOf(Date(now - 30 * day), Date(now - 90 * day), null)) // 30 days as it was, a longer time, and "Always"
            assertEquals("address \"$link\", clears up to $limit", (99 downTo 51).map { "Episode $it" }, listed.without(noted, limit).map { it.title })
    }

    @Test fun anOlderEpisodeAddedLaterStillComes() { // a show puts its early episodes back
        fun ep(n: Int) = entry("Episode $n", "", now - (100 - n) * day)
        val noted = notes((10..20).map { ep(it) }, shared = true)
        assertEquals(listOf("Episode 21", "Episode 9"), ListedStories((21 downTo 9).map { ep(it) }).without(noted, Date(now - 30 * day)).map { it.title })
    }

    @Test fun aClearedEpisodeWhoseDayMovesALittleStaysAway() { // a feed that writes its days anew at each reading
        fun ep(n: Int, moved: Long = 0) = entry("Episode $n", "", now - (100 - n) * day + moved)
        val noted = notes((1..5).map { ep(it) }, shared = true)
        assertEquals(listOf("Episode 7", "Episode 6"), ListedStories((7 downTo 1).map { ep(it, moved = 2000) }).without(noted, Date(now - 30 * day)).map { it.title })
    }

    @Test fun aNewEpisodeUnderAnOldHeadlineComesAfterAClearing() {
        fun news(d: Int) = entry("The morning news", show, now - d * day - hour)
        val noted = notes((40..45).map { news(it) }, shared = true)
        assertEquals(listOf(0, 1, 2).map { news(it).date }, ListedStories((0..45).map { news(it) }).without(noted, Date(now - 30 * day)).map { it.date }.take(3))
        // What is older than the clean-up's limit under that headline counts as cleared; the month before it comes.
        assertEquals(30, ListedStories((0..45).map { news(it) }).without(noted, Date(now - 30 * day)).size)
    }

    @Test fun oneStoryListedTwiceAndClearedStaysAway() { // two entries of a long feed with one address
        val twice = listOf(entry("Story 3", "$show/3", now - 60 * day, at = now - 50 * day), entry("Story 3, again", "$show/3", now - 59 * day, at = now - 50 * day))
        val listed = (1..10).map { entry("Story $it", "$show/$it", now - (63 - it) * day) } + entry("Story 3, again", "$show/3", now - 59 * day)
        val came = ListedStories(listed).without(notes(twice, shared = true), Date(now - 30 * day)).map { it.title }
        assertEquals((1..10).filter { it != 3 }.map { "Story $it" }, came)
    }

    @Test fun notesFromBeforeOnlyHoldTheAddress() {
        fun ep(n: Int) = entry("Episode $n", "", now - (100 - n) * day)
        val came = ListedStories((99 downTo 1).map { ep(it) }).without(setOf(""), Date(now - 30 * day)).map { it.title }
        assertEquals((99 downTo 70).map { "Episode $it" }, came)
    }

    @Test fun clearedStoriesWithoutDaysStayAway() {
        val gone = listOf("A", "B", "C").map { entry(it, "", null, at = now - 40 * day) }
        val listed = ListedStories(listOf("E", "D", "C", "B", "A").map { entry(it, "", null) })
        assertEquals(listOf("E", "D"), listed.without(notes(gone, shared = true), Date(now - 30 * day)).map { it.title })
    }

    @Test fun theOnlyEntryOfAFeedDoesNotComeBackAfterAClearing() {
        val limit = Date(now - 30 * day)
        val withDay = entry("Notice", show, now - 60 * day, at = now - 50 * day)
        assertEquals(emptyList<Article>(), ListedStories(listOf(entry("Notice", show, now - 60 * day))).without(notes(listOf(withDay), shared = false), limit))
        val withoutDay = entry("Notice", show, null, at = now - 50 * day)
        assertEquals(emptyList<Article>(), ListedStories(listOf(entry("Notice", show, null))).without(notes(listOf(withoutDay), shared = false), limit))
        assertEquals("the next one comes", 1, ListedStories(listOf(entry("Another notice", show, now - day))).without(notes(listOf(withDay), shared = false), limit).size)
    }

    @Test fun anAddressOfItsOwnIsNotedAsBefore() {
        val gone = entry("One", "$show/1", now - 60 * day, at = now - 50 * day)
        assertEquals(setOf("$show/1"), notes(listOf(gone), shared = false))
        val listed = ListedStories(listOf(entry("Two", "$show/2", now), entry("One, corrected", "$show/1", now)))
        assertEquals(listOf("Two"), listed.without(notes(listOf(gone), shared = false), Date(now - 30 * day)).map { it.title })
    }

    @Test fun whatIsStillListedIsStillRemembered() { // else the notes would be forgotten after some days and the stories come back
        fun ep(n: Int, at: Long = now) = entry("Episode $n", show, now - (100 - n) * day, at)
        val noted = notes((1..5).map { ep(it, at = now - 60 * day) }, shared = true)
        assertTrue(ListedStories((9 downTo 1).map { ep(it) }).notes.containsAll(noted))
    }
}
