package me.ash.reader.brief.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.runBlocking
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.db.AndroidDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, TEST-01): the queries behind "Mark all as read", "Older than N days" and its Undo, run
 * against a real (in-memory) database. A wrong WHERE here marks the wrong stories read on someone's phone.
 *
 * Two accounts, two folders, three feeds:
 *   g1: f1 (a1 old unread, a2 new unread, a3 old read and starred), f2 (b1 old unread)
 *   g2: f3 (c1 old unread, c2 new unread)
 *   the other account: f9 (z1 old unread)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ArticleDaoTest {
    private lateinit var db: AndroidDatabase
    private var me = 0
    private var other = 0
    private val day = 24L * 60 * 60 * 1000
    private val now = System.currentTimeMillis()
    private val fiveDaysAgo = Date(now - 5 * day)

    private fun article(id: String, feed: String, account: Int, daysOld: Int, unread: Boolean = true, starred: Boolean = false) = Article(
        id = id, date = Date(now - daysOld * day), title = "Story $id", rawDescription = "", shortDescription = "",
        link = "https://example.org/$id", feedId = feed, accountId = account, isUnread = unread, isStarred = starred,
    )

    private fun count(where: String): Int = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM article WHERE $where").use { it.moveToFirst(); it.getInt(0) }

    @Before fun open() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        me = db.accountDao().insert(Account(name = "Mine", type = AccountType.Local)).toInt()
        other = db.accountDao().insert(Account(name = "Other", type = AccountType.Local)).toInt()
        db.groupDao().insert(Group("g1", "News", me), Group("g2", "Science", me), Group("g9", "Elsewhere", other))
        db.feedDao().insert(
            Feed(id = "f1", name = "One", url = "https://one.example/feed", groupId = "g1", accountId = me),
            Feed(id = "f2", name = "Two", url = "https://two.example/feed", groupId = "g1", accountId = me),
            Feed(id = "f3", name = "Three", url = "https://three.example/feed", groupId = "g2", accountId = me),
            Feed(id = "f9", name = "Nine", url = "https://nine.example/feed", groupId = "g9", accountId = other),
        )
        db.articleDao().insert(
            article("a1", "f1", me, 12), article("a2", "f1", me, 1), article("a3", "f1", me, 12, unread = false, starred = true),
            article("b1", "f2", me, 12),
            article("c1", "f3", me, 12), article("c2", "f3", me, 2),
            article("z1", "f9", other, 12),
        )
    }

    @After fun close() = db.close()

    @Test fun olderThan_countsOnlyOldUnread_everywhere_inAFolder_inAFeed() = runBlocking {
        val dao = db.articleDao()
        assertEquals(3, dao.countUnreadOlderThan(me, null, null, fiveDaysAgo))
        assertEquals(2, dao.countUnreadOlderThan(me, "g1", null, fiveDaysAgo))
        assertEquals(1, dao.countUnreadOlderThan(me, "g2", null, fiveDaysAgo))
        assertEquals(1, dao.countUnreadOlderThan(me, null, "f1", fiveDaysAgo))
    }

    @Test fun foldersWithNews_countsFoldersNotStories_unreadOnly_newerOnly_thisAccountOnly() = runBlocking {
        val dao = db.articleDao()
        val day = 24 * 60 * 60 * 1000L
        val now = System.currentTimeMillis()
        assertEquals(2, dao.countGroupsWithNews(me, fiveDaysAgo)) // News (a2) and Science (c2); the read a3 and the old ones do not count
        assertEquals(1, dao.countGroupsWithNews(me, java.util.Date(now - day - day / 2))) // only a2 is that new
        assertEquals(0, dao.countGroupsWithNews(me, java.util.Date(now - day / 2)))
        assertEquals(0, dao.countGroupsWithNews(other, fiveDaysAgo))
        assertEquals(1, dao.countGroupsWithNews(other, java.util.Date(now - 20 * day)))
    }

    @Test fun undoList_namesExactlyTheStoriesAMarkWouldChange() = runBlocking {
        val dao = db.articleDao()
        assertEquals(setOf("a1", "b1", "c1"), dao.queryUnreadIdsBefore(me, null, null, fiveDaysAgo).toSet())
        assertEquals(setOf("a1", "b1"), dao.queryUnreadIdsBefore(me, "g1", null, fiveDaysAgo).toSet())
        assertEquals(setOf("a1"), dao.queryUnreadIdsBefore(me, null, "f1", fiveDaysAgo).toSet())
    }

    @Test fun markAFeedRead_leavesNewerStoriesAndOtherFeedsAlone() = runBlocking {
        db.articleDao().markAllAsReadByFeedId(me, "f1", isUnread = false, before = fiveDaysAgo)
        assertEquals("only the newer story stays unread in f1", 1, db.articleDao().countUnreadInFeed("f1"))
        assertEquals(1, db.articleDao().countUnreadInFeed("f2"))
        assertEquals(2, db.articleDao().countUnreadInFeed("f3"))
        assertEquals(1, db.articleDao().countUnreadInFeed("f9"))
    }

    @Test fun markAFolderRead_staysInsideTheFolder() = runBlocking {
        db.articleDao().markAllAsReadByGroupId(me, "g1", isUnread = false, before = fiveDaysAgo)
        assertEquals(1, count("isUnread = 1 AND feedId IN ('f1','f2')"))
        assertEquals(2, db.articleDao().countUnreadInFeed("f3"))
        assertEquals(1, db.articleDao().countUnreadInFeed("f9"))
    }

    @Test fun markEverythingRead_keepsStarsAndTheOtherAccount() = runBlocking {
        db.articleDao().markAllAsRead(me, isUnread = false, before = Date(now + day))
        assertEquals(0, count("isUnread = 1 AND accountId = $me"))
        assertEquals("the other account is untouched", 1, count("isUnread = 1 AND accountId = $other"))
        assertEquals("the star survives", 1, count("isStarred = 1 AND id = 'a3'"))
        assertEquals("nothing is deleted", 7, count("1 = 1"))
    }

    @Test fun deletingAFeed_takesItsStoriesAndNoOthers() {
        db.openHelper.writableDatabase.execSQL("DELETE FROM feed WHERE id = 'f1'")
        assertEquals(0, count("feedId = 'f1'"))
        assertEquals(4, count("1 = 1"))
    }
}
