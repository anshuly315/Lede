package me.ash.reader.brief

import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.LemmyProvider
import me.ash.reader.brief.discover.MastodonTagProvider
import me.ash.reader.brief.discover.StackExchangeProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Lede (24 Dec): the Communities tab's sources. Only the parts that need no network. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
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

    // ---- Owner, 26 Dec: "no images present" in the Communities tab ----

    @Test
    fun aLemmyFeedIsKnownByItsServerAndName_andNoOtherAddressIs() {
        assertEquals("lemmy.world" to "technology", LemmyProvider.communityOf(LemmyProvider.feedOf("lemmy.world", "technology")))
        assertEquals("lemmy.ml" to "world", LemmyProvider.communityOf("https://lemmy.ml/feeds/c/world.xml?sort=Hot"))
        assertNull(LemmyProvider.communityOf("https://www.reddit.com/r/kotlin/.rss"))
        assertNull(LemmyProvider.communityOf("https://news.ycombinator.com/rss"))
        assertNull(LemmyProvider.communityOf("http://127.0.0.1/feeds/c/x.xml"))
    }

    @Test
    fun aCommunitysIconIsAskedForSmall_andAnAnswerWithoutOneIsNone() {
        fun answer(icon: String) = """{"community_view":{"community":{"name":"technology"$icon}}}"""
        assertEquals("https://lemmy.world/pictrs/image/a1.png?format=webp&thumbnail=256", LemmyProvider.iconIn(answer(""","icon":"https://lemmy.world/pictrs/image/a1.png"""")))
        assertEquals("another store's address stays as it is", "https://example.org/a1.png", LemmyProvider.iconIn(answer(""","icon":"https://example.org/a1.png"""")))
        assertEquals("https://lemmy.world/pictrs/image/a1.png?thumbnail=64", LemmyProvider.iconIn(answer(""","icon":"https://lemmy.world/pictrs/image/a1.png?thumbnail=64"""")))
        assertNull(LemmyProvider.iconIn(answer("")))
        assertNull(LemmyProvider.iconIn("<html>Too many requests</html>"))
        assertNull(LemmyProvider.iconIn(""))
    }

    @Test
    fun bothOfHackerNewsFeedsAreKnown_andItsSecondOneGetsItsIcon() {
        assertTrue(Communities.isHackerNews("https://news.ycombinator.com/rss"))
        assertTrue(Communities.isHackerNews("https://hnrss.org/best"))
        assertFalse(Communities.isHackerNews("https://lemmy.world/feeds/c/technology.xml?sort=New"))
        assertTrue(Communities.iconFor("https://hnrss.org/best").orEmpty().startsWith("https://"))
        assertNull("no request is made for any other feed", Communities.iconFor("https://example.org/feed.xml"))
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
