package me.ash.reader.brief.readlater

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.runBlocking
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
 * Lede (owner, 24 Dec: "a way to delete a single saved article"): the delete runs against a real (in-memory)
 * database. It takes one saved page and nothing else: not its neighbours, not a story of a real feed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SavedDeleteTest {
    private lateinit var db: AndroidDatabase
    private var me = 0

    private fun article(id: String, feed: String, starred: Boolean = false) = Article(
        id = id, date = Date(), title = "Story $id", rawDescription = "", shortDescription = "",
        link = "https://example.org/$id", feedId = feed, accountId = me, isUnread = true, isStarred = starred,
    )

    private fun ids(): List<String> = db.openHelper.readableDatabase.query("SELECT id FROM article ORDER BY id").use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0)) }
    }

    @Before fun open() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        me = db.accountDao().insert(Account(name = "Mine", type = AccountType.Local)).toInt()
        db.groupDao().insert(Group("g1", "News", me), Group("gs", "Saved", me))
        db.feedDao().insert(
            Feed(id = "news", name = "One", url = "https://one.example/feed", groupId = "g1", accountId = me),
            Feed(id = "saved", name = "Saved", url = ReadLater.SAVED_FEED_URL, groupId = "gs", accountId = me),
        )
        db.articleDao().insert(article("n1", "news"), article("s1", "saved", starred = true), article("s2", "saved", starred = true))
    }

    @After fun close() = db.close()

    @Test fun oneSavedPage_goes_andOnlyThatOne() = runBlocking {
        assertTrue(ReadLater.deleteSaved(db.articleDao(), "s1"))
        assertEquals(listOf("n1", "s2"), ids())
    }

    @Test fun aStarredSavedPage_goesToo() = runBlocking {
        // every saved page is starred when it is saved: the star must not protect it from its own Delete
        assertTrue(ReadLater.deleteSaved(db.articleDao(), "s2"))
        assertEquals(listOf("n1", "s1"), ids())
    }

    @Test fun aStoryOfARealFeed_isNeverDeletedThisWay() = runBlocking {
        assertFalse(ReadLater.deleteSaved(db.articleDao(), "n1"))
        assertEquals(listOf("n1", "s1", "s2"), ids())
    }

    @Test fun anUnknownStory_changesNothing() = runBlocking {
        assertFalse(ReadLater.deleteSaved(db.articleDao(), "nobody"))
        assertEquals(listOf("n1", "s1", "s2"), ids())
    }

    @Test fun deletedTwice_theSecondTimeIsANo() = runBlocking {
        assertTrue(ReadLater.deleteSaved(db.articleDao(), "s1"))
        assertFalse(ReadLater.deleteSaved(db.articleDao(), "s1"))
    }

    @Test fun theMenuOffersIt_onlyForASavedPage() = runBlocking {
        val saved = db.articleDao().queryById("s1")!!
        val news = db.articleDao().queryById("n1")!!
        assertTrue(SavedDelete.offered(saved))
        assertFalse(SavedDelete.offered(news))
        assertTrue("a page of the For you list too", SavedDelete.offered(ArticleWithFeed(saved.article, saved.feed.copy(url = ReadLater.FOR_YOU_URL))))
    }

    @Test fun theFirstTapOnlyAsks_theSecondDeletes() {
        assertFalse(SavedDelete.deletesOn(1))
        assertTrue(SavedDelete.deletesOn(2))
    }
}
