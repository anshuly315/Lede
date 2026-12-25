package me.ash.reader.domain.service

import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.domain.model.account.AccountType

class RssService
@Inject
constructor(
    @ApplicationScope private val coroutineScope: CoroutineScope,
    private val accountService: AccountService,
    private val localRssService: LocalRssService,
    private val feverRssService: FeverRssService, // Lede (owner, 8 Dec): sync is back (it was removed in November)
    private val googleReaderRssService: GoogleReaderRssService,
) {

    private val currentServiceFlow =
        accountService.currentAccountFlow
            .mapNotNull { it }
            .map { it.type.id }
            .distinctUntilChanged()
            .map { get(it) }
            .stateIn(coroutineScope, SharingStarted.Eagerly, localRssService)

    fun get() = get(accountService.getCurrentAccount().type.id)

    /** Lede (audit, 25 Dec): which account a refresh set up for [asked] works on now (see [accountToRefresh]). */
    fun toRefresh(asked: Int, periodic: Boolean): Int? = accountToRefresh(asked, accountService.getCurrentAccountId(), periodic)

    fun flow() = currentServiceFlow

    fun get(accountTypeId: Int): AbstractRssRepository =
        when (accountTypeId) {
            AccountType.Fever.id -> feverRssService
            AccountType.GoogleReader.id -> googleReaderRssService
            AccountType.FreshRSS.id -> googleReaderRssService
            else -> localRssService
        }
}

/**
 * Lede (audit, 25 Dec): the account to refresh. The services read the login and the kind of the account that is open,
 * so a refresh set up in another one failed ("account type is invalid") at every try, or, between two servers of the
 * same kind, would have put one server's feeds into the other's account. The background refresh follows the account
 * that is open; a refresh asked for in an account that has been left since is not done (null).
 */
internal fun accountToRefresh(asked: Int, open: Int, periodic: Boolean): Int? = when {
    asked == open -> asked
    periodic -> open
    else -> null
}
