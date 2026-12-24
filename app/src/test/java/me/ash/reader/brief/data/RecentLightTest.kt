package me.ash.reader.brief.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.util.Date
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.db.AndroidDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (owner, 24 Dec: "Tidy both"): "AI picks after each refresh" read up to 600 whole articles to use their
 * feed, headline and opening lines. It now asks for those alone; this shows it is offered the same stories in
 * the same order with the same words, and that the articles' text stays in the database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RecentLightTest {
    private lateinit var db: AndroidDatabase
    private var me = 0
    private val now = System.currentTimeMillis()
    private val text = "<p>" + "A long article body. ".repeat(400) + "</p>"

    @Before fun open() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        me = db.accountDao().insert(Account(name = "Mine", type = AccountType.Local)).toInt()
        db.groupDao().insert(Group("g1", "News", me))
        db.feedDao().insert(
            Feed(id = "f1", name = "One", url = "https://one.example/feed", groupId = "g1", accountId = me),
            Feed(id = "f2", name = "Two", url = "https://two.example/feed", groupId = "g1", accountId = me),
        )
        val titles = listOf(
            "Rain floods the old harbour town", "Parliament votes on the new budget", "A comet returns after eighty years",
            "Local team wins the autumn cup", "New railway line opens to the coast", "Scientists map a deep sea trench",
        )
        db.articleDao().insert(*titles.mapIndexed { i, title ->
            Article(
                id = "a$i", date = Date(now - (i + 1) * 60 * 60 * 1000L), title = title, rawDescription = text,
                shortDescription = "Opening lines of story $i. " + "More of it. ".repeat(40), link = "https://example.org/a$i",
                feedId = if (i % 2 == 0) "f1" else "f2", accountId = me,
            )
        }.toTypedArray())
    }

    @After fun close() = db.close()

    /** The line the picks job gives the AI for a story (see FeaturedPicks.afterRefresh). */
    private fun line(a: ArticleWithFeed) = "[${a.feed.name}] ${a.article.title}. ${a.article.shortDescription.take(220)}"

    @Test fun withoutTheText_theSameStories_inTheSameOrder_withTheSameWords() = runBlocking {
        val since = Date(now - 86_400_000L)
        val whole = db.briefArticleDao().queryRecentForFilters(me, since, 600)
        val light = db.briefArticleDao().queryRecentLight(me, since, 600)
        assertEquals(6, whole.size)
        assertEquals(whole.map(::line), light.map(::line))
        assertEquals(StoryClusters.group(whole).map { line(it.lead) }, StoryClusters.group(light).map { line(it.lead) })
        assertTrue(whole.all { it.article.rawDescription.length > 5000 })
        assertTrue(light.all { it.article.rawDescription.isEmpty() })
    }

    @Test fun thePicksJob_asksForHeadlinesOnly() {
        val source = File("src/main/java/me/ash/reader/brief/intel/FeaturedPicks.kt").readText()
        assertTrue(source.contains("queryRecentLight("))
        assertFalse(source.contains("queryRecentForFilters("))
    }
}
