package me.ash.reader.brief

import java.util.Date
import java.util.Random
import me.ash.reader.brief.intel.Story
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (23 Dec): the Front page's grouping was made to compare only headlines that share a word; the groups must not change. */
class StoryClustersTest {
    private val outlets = listOf("The Hindu", "BBC News", "Reuters", "Mint", "Phys.org", "NDTV", "The Hindu - National", "Al Jazeera")

    private fun article(i: Int, title: String, desc: String, feed: String, at: Long) =
        ArticleWithFeed(
            Article(id = "a$i", date = Date(at), title = title, rawDescription = "", shortDescription = desc, link = "https://example.org/$i", feedId = feed, accountId = 1),
            Feed(id = feed, name = feed, url = "https://example.org/$feed", groupId = "g", accountId = 1),
        )

    /** The grouping as it was written before: every article against every other. */
    private fun reference(articles: List<ArticleWithFeed>): List<Story> {
        val toks = articles.map { StoryClusters.tokens(it.article.title) }
        val desc = articles.map { StoryClusters.tokens(it.article.shortDescription.take(240)) }
        val parent = IntArray(articles.size) { it }
        fun find(x: Int): Int { var r = x; while (parent[r] != r) r = parent[r]; return r }
        for (i in articles.indices) for (j in i + 1 until articles.size) {
            if (find(i) != find(j) && (StoryClusters.similar(toks[i], toks[j]) || StoryClusters.similarByText(toks[i], toks[j], desc[i], desc[j]))) parent[find(i)] = find(j)
        }
        return articles.indices.groupBy { find(it) }.values
            .map { idx -> Story(idx.sorted().map { articles[it] }) }
            .sortedWith(compareByDescending<Story> { it.sources }.thenByDescending { it.lead.article.date })
    }

    @Test
    fun groupsAreTheSameAsComparingEveryPair() {
        val random = Random(23)
        // 150 events, each with words of its own and one to five reports; every headline also has words that many
        // headlines share, so most pairs that share a word are not the same story.
        val common = listOf("thousands", "markets", "farmers", "ministers", "students", "hospitals", "exports", "talks", "ports", "schools", "india", "court")
        val articles = ArrayList<ArticleWithFeed>()
        for (event in 0 until 150) {
            val own = listOf("topic$event", "place$event", "actor$event", "thing$event")
            repeat(1 + random.nextInt(5)) {
                val i = articles.size
                val title = (own.shuffled(random).take(2 + random.nextInt(3)) + common[random.nextInt(common.size)] + common[random.nextInt(common.size)]).shuffled(random).joinToString(" ")
                // Some reports word their headline differently and meet the others only through their opening lines.
                val odd = random.nextInt(6) == 0
                val headline = if (odd) "${own[0]} " + (1..3).joinToString(" ") { common[random.nextInt(common.size)] } else title
                val desc = own.joinToString(" ") + " detail$event more$event again$event " + common[random.nextInt(common.size)]
                articles += article(i, headline, desc, outlets[random.nextInt(outlets.size)], 1_800_000_000_000L - i * 60_000L)
            }
        }
        articles.shuffle(random)
        val expected = reference(articles)
        val actual = StoryClusters.group(articles)
        assertTrue("many stories: ${expected.size}", expected.size > 60)
        assertTrue("some stories have several reports: ${expected.count { it.articles.size > 1 }}", expected.count { it.articles.size > 1 } > 30)
        assertEquals(expected.map { s -> s.articles.map { it.article.id } }, actual.map { s -> s.articles.map { it.article.id } })
    }

    @Test
    fun differentlyWordedHeadlinesMeetThroughTheirOpeningLines() {
        val lines = "The reservoir at Tehri will reopen on 14 March after repairs to its spillway gates costing 320 crore, the irrigation department said"
        val a = article(1, "Tehri dam to reopen in March", lines, "The Hindu", 2_000L)
        val b = article(2, "Repairs done, dam gates get a date", lines, "Mint", 1_000L)
        val c = article(3, "Tokyo summit lifts markets", "Shares rose across Asia as leaders met in Tokyo for a second day of trade talks", "Reuters", 500L)
        val stories = StoryClusters.group(listOf(a, b, c))
        assertEquals(2, stories.size)
        assertEquals(listOf("a1", "a2"), stories.first().articles.map { it.article.id })
        assertEquals(2, stories.first().sources)
    }
}
