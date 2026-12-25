package me.ash.reader.brief.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.page.common.ExtraName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Lede (owner, 25 Dec, "people who are following notices"): an alert for one new notice says which. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OneArticleAlertTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val feed = Feed(id = "f", name = "City Hospital", url = "https://hospital.edu.in/#lede-web", groupId = "g", accountId = 1, isNotification = true)
    private fun notice(id: String, title: String) = Article(id = id, date = Date(), title = title, rawDescription = "", shortDescription = "", link = "https://hospital.edu.in/$id.pdf", feedId = "f", accountId = 1)

    private fun alertFor(vararg titles: String, also: Feed? = null): Notification {
        val helper = NotificationHelper(context, CoroutineScope(Dispatchers.Unconfined))
        runBlocking {
            helper.syncStarted()
            helper.notify(feed, titles.mapIndexed { i, t -> notice("n$i", t) })
            also?.let { helper.notify(it, listOf(notice("other", "A story of theirs"))) }
            helper.syncFinished()
        }
        return context.getSystemService(NotificationManager::class.java).activeNotifications.single().notification
    }

    private fun Notification.says(key: String) = extras.getCharSequence(key)?.toString()

    @Test fun oneNotice_isNamed_andItsWholeTitleCanBeRead() {
        val title = "Result of the written test for the post of assistant professor in various departments, and the list of those called for the interview"
        val alert = alertFor(title)
        assertEquals("City Hospital", alert.says(Notification.EXTRA_TITLE))
        assertEquals(title, alert.says(Notification.EXTRA_TEXT))
        assertEquals(title, alert.says(Notification.EXTRA_BIG_TEXT))
        assertEquals("one article has nothing to go through", listOf("Mark as read"), alert.actions.map { it.title.toString() })
    }

    private fun Notification.opens(what: String) = shadowOf(contentIntent).savedIntent.getStringExtra(what)

    private fun Notification.lines() = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().map { it.toString() }

    /** It said "2 new articles" and, cut off, the name of the site: not a word of what they were. */
    @Test fun severalNotices_ofOneFeed_areEachNamed() {
        val both = setOf("Holiday list of the coming year", "Tender for the new library")
        val alert = alertFor(*both.toTypedArray())
        assertEquals("City Hospital", alert.says(Notification.EXTRA_TITLE))
        assertTrue(alert.says(Notification.EXTRA_TEXT).orEmpty(), both.any { alert.says(Notification.EXTRA_TEXT) == "2 new · $it" })
        assertEquals(both, alert.lines().toSet())
        assertEquals(2, alert.actions.size)
        assertEquals("a tap opens the list of that feed", "f", alert.opens(ExtraName.FEED_ID))
        assertEquals(null, alert.opens(ExtraName.ARTICLE_ID))
    }

    @Test fun moreThanFit_theLastLineSaysHowMany() {
        val lines = alertFor(*Array(9) { "Notice number ${it + 1}" }).lines()
        assertEquals(6, lines.size)
        assertEquals("+4 more", lines.last())
        assertEquals(5, lines.dropLast(1).toSet().size)
    }

    @Test fun severalFeeds_areCounted_andListedByFeed_asBefore() {
        val alert = alertFor("Holiday list", "Tender", also = Feed(id = "g", name = "Evening Post", url = "https://post.example/feed", groupId = "g", accountId = 1, isNotification = true))
        assertTrue(alert.says(Notification.EXTRA_TITLE).orEmpty(), "3" in alert.says(Notification.EXTRA_TITLE).orEmpty())
        assertEquals(setOf("City Hospital", "Evening Post"), alert.says(Notification.EXTRA_TEXT).orEmpty().split(", ").toSet())
        assertEquals(2, alert.lines().size)
        assertEquals(null, alert.opens(ExtraName.FEED_ID))
    }

    @Test fun thePreview_saysTheSame() {
        val helper = NotificationHelper(context, CoroutineScope(Dispatchers.Unconfined))
        assertEquals("City Hospital" to listOf("Holiday list"), helper.previewOf(listOf("City Hospital" to "Holiday list")))
        assertEquals("City Hospital" to listOf("Holiday list", "Tender"), helper.previewOf(listOf("City Hospital" to "Holiday list", "City Hospital" to "Tender")))
    }
}
