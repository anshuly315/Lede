package me.ash.reader.brief.accounts

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.service.AbstractRssRepository
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.db.AndroidDatabase
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.stub
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 25 Dec): adding a server account that does not work out. The real account service and database; only the
 * server itself is played. Whatever goes wrong, nothing is left behind and the reader is still in their own account.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AddAccountTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var scope: CoroutineScope
    private lateinit var db: AndroidDatabase
    private lateinit var accounts: AccountService
    private var second = 0

    /** What the played server does when Lede signs in; it is told which account Lede is reading at that moment. */
    private var server: suspend (current: Int) -> Boolean = { true }

    @Before fun start(): Unit = runBlocking {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        db = Room.inMemoryDatabaseBuilder(context, AndroidDatabase::class.java).allowMainThreadQueries().build()
        accounts = AccountService(
            context = context, accountDao = db.accountDao(), groupDao = db.groupDao(), feedDao = db.feedDao(),
            articleDao = db.articleDao(), coroutineScope = scope,
            settingsProvider = SettingsProvider(context, scope, Dispatchers.IO),
        )
        accounts.addAccount(Account(name = "First", type = AccountType.Local))
        second = accounts.addAccount(Account(name = "Second", type = AccountType.Local)).id!!
        settled(second)
    }

    @After fun stop() { scope.cancel(); db.close() }

    private suspend fun settled(id: Int) = withTimeout(10_000) { accounts.currentAccountIdFlow.first { it == id } }

    private fun viewModel(): AccountViewModel {
        val repo = mock<AbstractRssRepository>()
        repo.stub { onBlocking { validCredentials(any()) } doSuspendableAnswer { server(accounts.getCurrentAccount().id!!) } }
        // The first refresh after signing in reads which account is open from this field; a mock has none of its own.
        AbstractRssRepository::class.java.getDeclaredField("accountService").apply { isAccessible = true }.set(repo, accounts)
        val rss = mock<RssService> { on { get(any()) } doReturn repo }
        return AccountViewModel(accounts, rss, mock(), Dispatchers.IO, Dispatchers.Default, Dispatchers.IO, scope)
    }

    private val home = Account(name = "Home", type = AccountType.FreshRSS)

    private fun add(vm: AccountViewModel): Pair<Account?, Exception?> {
        val done = CountDownLatch(1)
        var answer: Pair<Account?, Exception?> = null to null
        vm.addAccount(home) { account, e -> answer = account to e; done.countDown() }
        assertTrue("signing in never ended", done.await(20, TimeUnit.SECONDS))
        return answer
    }

    private fun names() = runBlocking { db.accountDao().queryAll().map { it.name } }

    @Test fun aServerThatAnswers_isAddedAndOpened() {
        var asked = -1
        server = { current -> asked = current; true }
        val (account, e) = add(viewModel())
        assertNull(e)
        assertEquals(listOf("First", "Second", "Home"), names())
        assertEquals("the login read is the new account's", account!!.id, asked)
    }

    @Test fun aRefusedLogin_leavesNothingAndStaysInTheSameAccount(): Unit = runBlocking {
        server = { false }
        val (account, e) = add(viewModel())
        assertNull(account)
        assertEquals("Unauthorized", e!!.message)
        assertEquals(listOf("First", "Second"), names())
        settled(second)
        assertEquals(second, accounts.getCurrentAccountId())
    }

    @Test fun aServerThatCannotBeReached_saysSo() {
        server = { throw IOException("unexpected end of stream") }
        val (_, e) = add(viewModel())
        assertTrue("$e", e is IOException)
        assertEquals(listOf("First", "Second"), names())
    }

    @Test fun cancelling_leavesNothingAndStaysInTheSameAccount(): Unit = runBlocking {
        val waiting = CountDownLatch(1)
        server = { waiting.countDown(); awaitCancellation() }
        val vm = viewModel()
        vm.addAccount(home) { _, _ -> }
        assertTrue(waiting.await(20, TimeUnit.SECONDS))
        val job = vm.addAccountJob!!
        vm.cancelAdd()
        withTimeout(10_000) { job.join() }
        assertEquals(listOf("First", "Second"), names())
        settled(second)
        assertEquals(second, accounts.getCurrentAccountId())
    }
}
