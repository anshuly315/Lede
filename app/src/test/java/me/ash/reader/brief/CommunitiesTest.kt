package me.ash.reader.brief

import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.MastodonTagProvider
import me.ash.reader.brief.discover.StackExchangeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (24 Dec): the Communities tab's sources. Only the parts that need no network. */
class CommunitiesTest {
    @Test
    fun everyStarterSaysWhereItIsFrom() {
        val from = Communities.starters.map { Communities.sourceOf(it) }
        assertTrue("no starter should fall back to Reddit: $from", Communities.REDDIT !in from)
        assertEquals(Communities.sources.toSet(), from.toSet())
        assertTrue(Communities.starters.all { it.url.startsWith("https://") })
    }

    @Test
    fun anEntryWithoutASourceIsReddits() {
        assertEquals(Communities.REDDIT, Communities.sourceOf(Communities.entry("r/kotlin", "https://www.reddit.com/r/kotlin/.rss", "Kotlin · 90,000 members")))
        assertEquals(Communities.LEMMY, Communities.sourceOf(Communities.entry("Technology", "https://lemmy.world/feeds/c/technology.xml", "Lemmy · !technology@lemmy.world")))
    }

    @Test
    fun wordsBecomeOneHashtag() {
        assertEquals("machinelearning", MastodonTagProvider.tagOf("machine learning"))
        assertEquals("rust", MastodonTagProvider.tagOf(" #rust "))
        assertEquals("c", MastodonTagProvider.tagOf("c++"))
        assertEquals("", MastodonTagProvider.tagOf("!!!"))
    }

    @Test
    fun stackSitesMatchOnNameOrAudienceAndEveryWord() {
        val sites = listOf(
            "Stack Overflow" to "professional and enthusiast programmers",
            "Seasoned Advice" to "professional and amateur chefs",
            "Home Improvement" to "contractors and serious DIYers",
        )
        assertEquals(listOf(1), StackExchangeProvider.matching("chefs", sites))
        assertEquals(listOf(0, 1), StackExchangeProvider.matching("professional", sites))
        assertEquals(listOf(2), StackExchangeProvider.matching("home diy", sites))
        assertEquals(emptyList<Int>(), StackExchangeProvider.matching("x", sites))
    }
}
