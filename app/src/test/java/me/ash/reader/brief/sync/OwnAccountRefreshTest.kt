package me.ash.reader.brief.sync

import android.content.Context
import androidx.room.Room
import androidx.work.ListenableWorker
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.ash.reader.brief.settings.syncErrorTime
import me.ash.reader.domain.data.SyncLogger
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.GoogleReaderSecurityKey
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.GoogleReaderRssService
import me.ash.reader.domain.service.accountToRefresh
import me.ash.reader.infrastructure.db.AndroidDatabase
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderAPI
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 25 Dec): a refresh and the account it belongs to. After switching accounts the background refresh went on
 * for the old one with the login of the one now open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OwnAccountRefreshTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var scope: CoroutineScope
    private lateinit var db: AndroidDatabase
    private lateinit var accounts: AccountService
    private lateinit var server: HttpServer
    private val signedIn = CopyOnWriteArrayList<String>()

    @Before fun start(): Unit = runBlocking {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        accounts = AccountService(
            context = context, accountDao = db.accountDao(), groupDao = db.groupDao(), feedDao = db.feedDao(),
            articleDao = db.articleDao(), coroutineScope = scope,
            settingsProvider = SettingsProvider(context, scope, Dispatchers.IO),
        )
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val body = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val login = exchange.requestURI.path.endsWith("accounts/ClientLogin")
            if (login) signedIn += Regex("Email=([^&]*)").find(body)?.groupValues?.get(1).orEmpty()
            val bytes = (if (login) "SID=none\nLSID=none\nAuth=LOGIN\n" else "{}").toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        GoogleReaderAPI.clearInstance()
    }

    @After fun stop() { server.stop(0); GoogleReaderAPI.clearInstance(); scope.cancel(); db.close() }

    private suspend fun add(name: String): Account = accounts.addAccount(
        Account(
            name = name, type = AccountType.FreshRSS,
            securityKey = GoogleReaderSecurityKey("http://127.0.0.1:${server.address.port}/", name, "secret", null).toString(),
        )
    )

    @Test fun oneServersRefresh_neverSignsInAsTheOther(): Unit = runBlocking {
        val first = add("first")
        val second = add("second")
        withTimeout(10_000) { accounts.currentAccountFlow.first { it?.id == second.id } }
        val logger = SyncLogger(context, scope)
        logger.clear()
        val result = GoogleReaderRssService(
            context, db.articleDao(), db.feedDao(), mock(), mock(), db.groupDao(),
            Dispatchers.IO, Dispatchers.IO, Dispatchers.Default, mock(), accounts, logger,
        ).sync(first.id!!, null, null)
        assertEquals(listOf("first"), signedIn.distinct())
        // This server's answers are empty, so the refresh fails midway: it is kept as an error, once, and tried again.
        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(1, logger.list().size)
        logger.clear()
    }

    @Test fun deletingAnotherAccount_leavesYouWhereYouAre(): Unit = runBlocking {
        add("first")
        val second = add("second")
        val third = add("third")
        withTimeout(10_000) { accounts.currentAccountFlow.first { it?.id == third.id } }
        accounts.delete(second.id!!)
        assertEquals(third.id, accounts.getCurrentAccountId())
        accounts.delete(third.id!!)
        withTimeout(10_000) { accounts.currentAccountFlow.first { it?.name == "first" } }
    }

    @Test fun theBackgroundRefreshFollowsTheOpenAccount_anOldRequestIsDropped() {
        assertEquals(1, accountToRefresh(asked = 1, open = 1, periodic = true))
        assertEquals(1, accountToRefresh(asked = 1, open = 1, periodic = false))
        assertEquals(2, accountToRefresh(asked = 1, open = 2, periodic = true))
        assertNull(accountToRefresh(asked = 1, open = 2, periodic = false))
    }

    @Test fun aRefreshThatGaveWayToANewerOne_isNotKeptAsAnError(): Unit = runBlocking {
        val logger = SyncLogger(context, scope)
        logger.clear()
        logger.log(CancellationException("Job was cancelled"))
        assertTrue(logger.list().isEmpty())
        logger.log(java.io.IOException("unexpected end of stream"))
        assertEquals(1, logger.list().size)
        logger.clear()
    }

    @Test fun anErrorsTime_isReadFromItsFile() {
        assertTrue(syncErrorTime("2026-12-25_08-45-36-629.log").let { "2026" in it && "45" in it && "log" !in it })
        assertEquals("notes.txt", syncErrorTime("notes.txt"))
    }
}
