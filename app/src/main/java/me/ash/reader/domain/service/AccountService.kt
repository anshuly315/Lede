package me.ash.reader.domain.service

import me.ash.reader.brief.accounts.ServerMarks
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.intPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.repository.AccountDao
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.domain.repository.FeedDao
import me.ash.reader.domain.repository.GroupDao
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.getDefaultGroupId
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.spacerDollar
import me.ash.reader.brief.app.LocalNetwork

class AccountService
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val accountDao: AccountDao,
    private val groupDao: GroupDao,
    private val feedDao: FeedDao,
    private val articleDao: ArticleDao,
    @ApplicationScope private val coroutineScope: CoroutineScope,
    settingsProvider: SettingsProvider,
) {

    private val accountIdKey = intPreferencesKey(DataStoreKey.currentAccountId)

    val currentAccountIdFlow =
        settingsProvider.preferencesFlow
            .map { it[accountIdKey] }
            .stateIn(scope = coroutineScope, started = SharingStarted.Eagerly, initialValue = null)

    val currentAccountFlow =
        currentAccountIdFlow
            .combine(getAccounts()) { id, accounts ->
                id?.let { accounts.firstOrNull { it.id == id } }
            }
            .stateIn(scope = coroutineScope, SharingStarted.Eagerly, initialValue = null)

    fun getAccounts(): Flow<List<Account>> = accountDao.queryAllAsFlow()

    fun getAccountFlowById(accountId: Int): Flow<Account?> = accountDao.queryAccount(accountId)

    suspend fun getAccountById(accountId: Int): Account? = accountDao.queryById(accountId)

    fun getCurrentAccount(): Account = runBlocking {
        currentAccountFlow.first { it != null } as Account
    }

    fun getCurrentAccountId(): Int = runBlocking {
        currentAccountIdFlow.first { it != null } as Int
    }

    /** Brief You: whether an account's server, or one of its feeds, is on the home network (Android 17 asks first). */
    suspend fun usesLocalNetwork(): Boolean = // Brief You
        accountDao.queryAll().any { account -> // Brief You
            LocalNetwork.isAnotherMachine(LocalNetwork.serverUrl(account)) || // Brief You
                account.id?.let { id -> feedDao.queryAll(id).any { LocalNetwork.isAnotherMachine(it.url) } } == true // Brief You
        } // Brief You

    suspend fun isNoAccount(): Boolean = accountDao.queryAll().isEmpty()

    /**
     * Lede (14 Dec): an account the reader has already set up: a server or service account, or a
     * local one with more than the single starter feed a fresh install makes for itself. Used to
     * keep the first-start screen away from someone who already has their feeds.
     */
    suspend fun hasSetUpAccount(): Boolean = setUpAccount() != null

    private suspend fun setUpAccount(): Account? =
        accountDao.queryAll().firstOrNull { account ->
            account.type.id != AccountType.Local.id || account.id?.let { feedDao.queryAll(it).size > 1 } == true
        }

    /**
     * Lede (14 Dec): when the first start is skipped for a set-up account, mark the first start done and,
     * if no account is chosen (the settings were lost), choose that account. Nothing is created or
     * changed in the accounts themselves. Returns whether the first start should be skipped.
     */
    suspend fun adoptSetUpAccount(): Boolean {
        val account = setUpAccount() ?: return false
        context.dataStore.put(DataStoreKey.isFirstLaunch, false)
        val chosen = context.dataStore.data.first()[accountIdKey]
        if (chosen == null || accountDao.queryById(chosen) == null) {
            context.dataStore.put(DataStoreKey.currentAccountId, account.id!!)
            context.dataStore.put(DataStoreKey.currentAccountType, account.type.id)
        }
        return true
    }

    suspend fun addAccount(account: Account): Account {
        val id = accountDao.insert(account).toInt()
        return account.copy(id = id).also {
            when (it.type) {
                AccountType.Local -> {
                    groupDao.insert(
                        Group(
                            id = it.id!!.getDefaultGroupId(),
                            name = context.getString(R.string.defaults),
                            accountId = it.id!!,
                        )
                    )
                }
            }
            context.dataStore.put(DataStoreKey.currentAccountId, it.id!!)
            context.dataStore.put(DataStoreKey.currentAccountType, it.type.id)
        }
    }

    private fun getDefaultAccount(): Account =
        Account(type = AccountType.Local, name = context.getString(R.string.read_you))

    private suspend fun addDefaultAccount(): Account = addAccount(getDefaultAccount())

    suspend fun initWithDefaultAccount() {
        val account = addDefaultAccount()
        val group = getDefaultGroup()
        val initialFeed = getInitialFeed(account, group)
        feedDao.insert(initialFeed)
    }

    /**
     * Lede (9 Dec): the starter feed moved from the source repository to Lede-releases, so the
     * source can be private. Copies installed before then still point at the old address.
     */
    suspend fun moveStarterFeed() {
        feedDao.moveUrl(
            oldUrl = "https://raw.githubusercontent.com/anshuly315/Lede/main/.github/assets/feed/lede.xml",
            newUrl = STARTER_FEED_URL,
            newIcon = STARTER_FEED_ICON,
        )
    }

    private fun getInitialFeed(account: Account, group: Group): Feed =
        Feed(
            id = account.id!!.spacerDollar(UUID.randomUUID().toString()),
            // Lede: the starter feed is Lede's own (welcome and tips, with pictures), kept in the
            // public Lede-releases repository at feed/ on main (9 Dec; it was in the source repo).
            name = "Lede",
            icon = STARTER_FEED_ICON,
            url = STARTER_FEED_URL,
            groupId = group.id,
            accountId = account.id,
        )

    fun getDefaultGroup(): Group =
        getCurrentAccountId().let {
            Group(
                id = it.getDefaultGroupId(),
                name = context.getString(R.string.defaults),
                accountId = it,
            )
        }

    suspend fun update(accountId: Int, block: Account.() -> Account) {
        accountDao.queryById(accountId)?.let { accountDao.update(it.run(block)) }
    }

    suspend fun update(account: Account) = accountDao.update(account)

    suspend fun delete(accountId: Int) {
        if (accountDao.queryAll().size == 1) {
            // Lede (audit, 26 Dec, F06): said on the main thread. It was said from here with a message loop of its own,
            // which never ended, so whatever asked never got its answer.
            withContext(Dispatchers.Main) { context.showToast(context.getString(R.string.must_have_an_account)) }
            return
        }
        accountDao.queryById(accountId)?.let {
            articleDao.deleteByAccountId(accountId)
            feedDao.deleteByAccountId(accountId)
            groupDao.deleteByAccountId(accountId)
            accountDao.delete(it)
            ServerMarks.forget(context, accountId) // Lede (audit, 26 Dec): nothing left to tell its server
            // Lede (audit, 25 Dec): only when it was the open one; deleting another account moved you to the first.
            if (accountId == getCurrentAccountId()) accountDao.queryAll().getOrNull(0)?.let {
                context.dataStore.put(DataStoreKey.currentAccountId, it.id!!)
                context.dataStore.put(DataStoreKey.currentAccountType, it.type.id)
            }
        }
    }

    suspend fun switch(account: Account) {
        context.dataStore.put(DataStoreKey.currentAccountId, account.id!!)
        context.dataStore.put(DataStoreKey.currentAccountType, account.type.id)
    }
}

private const val STARTER_FEED_URL = "https://raw.githubusercontent.com/anshuly315/Lede-releases/main/feed/lede.xml" // Lede (9 Dec)
private const val STARTER_FEED_ICON = "https://raw.githubusercontent.com/anshuly315/Lede-releases/main/feed/icon.png" // Lede (9 Dec)
