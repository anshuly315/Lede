package me.ash.reader.brief.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import me.ash.reader.brief.filters.BriefFilters
import me.ash.reader.brief.sync.StandInServer
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F88): the alert after a refresh named stories with a muted word, and copies of a story already
 * there. They were collected while the feeds were read, and the filters ran afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PutAwayNotAnnouncedTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val feed = Feed(id = "f", name = "Evening Post", url = "https://post.example/feed", groupId = "g", accountId = 1, isNotification = true)
    private fun story(id: String, title: String, feedId: String = "f", accountId: Int = 1) =
        Article(id = id, date = Date(), title = title, rawDescription = "", shortDescription = "", link = "https://post.example/$id", feedId = feedId, accountId = accountId)
    private val helper by lazy { NotificationHelper(context, CoroutineScope(Dispatchers.Unconfined)) }
    private fun alerts() = context.getSystemService(NotificationManager::class.java).activeNotifications.map { it.notification }
    private fun Notification.says(key: String) = extras.getCharSequence(key)?.toString()

    @Test fun whatTheFiltersPutAway_isLeftOutOfTheAlert(): Unit = runBlocking {
        helper.syncStarted()
        helper.notify(feed, listOf(story("a", "Holiday list of the coming year"), story("b", "Celebrity gossip of the week")))
        helper.leaveOut(setOf("b"))
        helper.syncFinished()
        assertEquals("Holiday list of the coming year", alerts().single().says(Notification.EXTRA_TEXT))
        assertEquals("Mark all read no longer touches it either", setOf("a"), helper.digestArticleIds())
    }

    @Test fun whenAllOfThemWerePutAway_thereIsNoAlert(): Unit = runBlocking {
        helper.syncStarted()
        helper.notify(feed, listOf(story("b", "Celebrity gossip of the week")))
        helper.leaveOut(setOf("b"))
        helper.syncFinished()
        assertEquals(0, alerts().size)
    }

    @Test fun aFeedReportedAfterTheFilters_leavesThemOutToo(): Unit = runBlocking {
        helper.syncStarted()
        helper.leaveOut(setOf("b"))
        helper.notify(feed, listOf(story("a", "Holiday list of the coming year"), story("b", "Celebrity gossip of the week")))
        helper.syncFinished()
        assertEquals("Holiday list of the coming year", alerts().single().says(Notification.EXTRA_TEXT))
    }

    /** The whole way: a muted word, Lede's own filters over a real database, and the alert. */
    @Test fun aStoryWithAMutedWord_isNotAnnouncedAfterARefresh(): Unit = runBlocking {
        StandInServer(context).use { server ->
            val id = server.signIn(AccountType.FreshRSS)
            val blog = server.oneFeed(id).copy(isNotification = true)
            val came = listOf(story("$id\$9001", "Holiday list of the coming year", blog.id, id), story("$id\$9002", "Celebrity gossip of the week", blog.id, id))
            server.db.articleDao().insertList(came)
            val filters = BriefFilters(context, server.db.briefArticleDao(), server.service)
            filters.addKeyword("gossip")
            helper.syncStarted()
            helper.notify(blog, came)
            assertEquals(1, filters.apply(id) { helper.leaveOut(it) })
            helper.syncFinished()
            assertEquals("Holiday list of the coming year", alerts().single().says(Notification.EXTRA_TEXT))
        }
    }
}
