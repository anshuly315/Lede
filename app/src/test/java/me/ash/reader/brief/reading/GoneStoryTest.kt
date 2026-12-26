package me.ash.reader.brief.reading

import android.content.Context
import android.os.Looper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import java.util.Date
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.ash.reader.brief.documents.DocumentFiles
import me.ash.reader.brief.feeds.FeedOrdering
import me.ash.reader.brief.sync.StandInServer
import me.ash.reader.domain.data.ArticlePagingListUseCase
import me.ash.reader.domain.data.DiffMapHolder
import me.ash.reader.domain.data.FilterStateUseCase
import me.ash.reader.domain.data.GroupWithFeedsListUseCase
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.article.Article
import me.ash.reader.infrastructure.android.AndroidStringsHelper
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.infrastructure.rss.ReaderCacheHelper
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Lede (audit, 26 Dec, F82): an alert, a widget or the list of caught words can name a story that has been cleaned up since, or whose feed
 * was unfollowed. A tap on it closed Lede; the page is told now, says so and goes back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class GoneStoryTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var app: StandInServer
    private val fell = CopyOnWriteArrayList<Throwable>()
    private var before: Thread.UncaughtExceptionHandler? = null

    @Before fun start() {
        before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> fell += e }
        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().setMinimumLoggingLevel(Log.ERROR).build())
        app = StandInServer(context)
    }

    @After fun stop() { Thread.setDefaultUncaughtExceptionHandler(before); app.close() }

    private fun reader(): ArticleListReaderViewModel {
        val settings = SettingsProvider(context, app.scope, Dispatchers.IO)
        val filters = FilterStateUseCase(settings, app.db.feedDao(), app.db.groupDao(), app.scope)
        val marks = DiffMapHolder(context, app.scope, Dispatchers.IO, app.accounts, app.service)
        val groups = GroupWithFeedsListUseCase(app.scope, Dispatchers.IO, settings, app.service, filters, marks, app.accounts, FeedOrdering(context, app.accounts) { app.db.briefArticleDao() })
        val list = ArticlePagingListUseCase(app.service, AndroidStringsHelper(context), app.scope, Dispatchers.IO, settings, filters, app.accounts)
        val pages = ReaderCacheHelper(context, Dispatchers.IO, RssHelper(context, Dispatchers.IO, OkHttpClient()), app.accounts, DocumentFiles(context, OkHttpClient()))
        return ArticleListReaderViewModel(app.service, Dispatchers.IO, app.scope, marks, filters, groups, settings, pages, mock(), mock(), list, WorkManager.getInstance(context), context)
    }

    /** [wanted] once it is there; the main thread's work is done here meanwhile. */
    private suspend fun <T : Any> soon(wanted: () -> T?): T = withTimeout(20_000) {
        while (true) { shadowOf(Looper.getMainLooper()).idle(); wanted()?.let { return@withTimeout it }; delay(30) }
        @Suppress("UNREACHABLE_CODE") error("")
    }

    @Test fun aStoryThatIsGone_isSaid_andNothingCloses() = runBlocking {
        val id = app.signIn(AccountType.FreshRSS, reachable = false)
        val reader = reader()
        val gone = async(Dispatchers.Default) { reader.goneStory.first() }
        reader.initData("$id\$not-there")
        soon { if (gone.isCompleted) true else null }
        assertEquals("$id\$not-there", gone.await())
        assertNull(reader.readingUiState.value.articleWithFeed)
        reader.updateReadStatus(isUnread = true) // the bar's button with no story open closed Lede too
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(emptyList<Throwable>(), fell.toList())
    }

    @Test fun aStoryThatIsThere_opens() = runBlocking {
        val id = app.signIn(AccountType.FreshRSS, reachable = false)
        val feed = app.oneFeed(id)
        app.db.articleDao().insert(
            Article(id = "$id\$1001", accountId = id, feedId = feed.id, date = Date(), title = "Rain", rawDescription = "<p>It rained.</p>", shortDescription = "It rained.", link = "https://blog.example/1001", updateAt = Date()),
        )
        val reader = reader()
        reader.initData("$id\$1001")
        assertEquals("Rain", soon { reader.readingUiState.value.articleWithFeed }.article.title)
        assertEquals(emptyList<Throwable>(), fell.toList())
    }
}
