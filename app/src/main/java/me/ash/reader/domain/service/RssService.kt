package me.ash.reader.domain.service

import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import me.ash.reader.infrastructure.di.ApplicationScope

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

    fun flow() = currentServiceFlow

    fun get(accountTypeId: Int): AbstractRssRepository =
        when (accountTypeId) {
            me.ash.reader.domain.model.account.AccountType.Fever.id -> feverRssService
            me.ash.reader.domain.model.account.AccountType.GoogleReader.id -> googleReaderRssService
            me.ash.reader.domain.model.account.AccountType.FreshRSS.id -> googleReaderRssService
            else -> localRssService
        }
}
