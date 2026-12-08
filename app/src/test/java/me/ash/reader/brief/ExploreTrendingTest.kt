package me.ash.reader.brief

import me.ash.reader.brief.feeds.add.ExploreTrending
import me.ash.reader.brief.feeds.add.FeedCatalogue.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede: the order of Explore topics from Google News' headlines (made-up headlines here). */
class ExploreTrendingTest {
    @Test
    fun nothingKnownKeepsTheFixedOrder() {
        assertEquals(ExploreTrending.topics, ExploreTrending.rank(emptyList(), emptyMap()))
    }

    @Test
    fun aStoryThatFitsNothingIsWorldNews() {
        val order = ExploreTrending.rank(listOf("Ministers meet for talks", "Storm closes roads in the north"), emptyMap())
        assertEquals(Category.World, order.first())
    }

    @Test
    fun aBusySpaceDayPutsSpaceFirst() {
        val top = listOf(
            "Rocket lifts off for the Moon", "Astronauts dock with the space station", "NASA shows first pictures from the telescope",
            "Ministers meet for talks", "Cup final goes to penalties in football thriller",
        )
        val order = ExploreTrending.rank(top, emptyMap())
        assertEquals(listOf(Category.Space, Category.World, Category.Sport), order.take(3))
        assertEquals(ExploreTrending.topics.size, order.size)
        assertEquals(ExploreTrending.topics.toSet(), order.toSet())
    }

    @Test
    fun googlesOwnSectionCountsEvenWithoutAKnownWord() {
        val top = listOf("Central bank surprises with a cut", "Central bank surprises with a cut", "Ministers meet for talks")
        val order = ExploreTrending.rank(top, mapOf(Category.Money to listOf("Central bank surprises with a cut")))
        assertEquals(Category.Money, order.first())
    }

    @Test
    fun wholeWordsOnly() {
        // "ai" inside "said", "film" inside "filmed": neither may count.
        val order = ExploreTrending.rank(listOf("Mayor said the bridge will reopen", "Witness filmed the flood"), emptyMap())
        assertEquals(Category.World, order.first())
        assertEquals(ExploreTrending.topics, order)
    }

    @Test
    fun tiesGoToTheTopicTheSectionsMentionMore() {
        val sections = mapOf(Category.Tech to listOf("New console sells out as PlayStation fans queue", "Xbox maker shows its next game"))
        val order = ExploreTrending.rank(listOf("Ministers meet for talks"), sections)
        assertTrue(order.indexOf(Category.Gaming) < order.indexOf(Category.Tech))
        assertEquals(Category.World, order.first())
    }
}
