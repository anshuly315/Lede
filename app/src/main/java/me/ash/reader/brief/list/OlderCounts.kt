package me.ash.reader.brief.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import me.ash.reader.domain.model.general.MarkAsReadConditions
import me.ash.reader.domain.repository.ArticleDao
import me.ash.reader.ui.ext.currentAccountId

@EntryPoint
@InstallIn(SingletonComponent::class)
interface OlderCountDependencies {
    fun articleDao(): ArticleDao
}

/**
 * Lede (owner, 21 Dec): the Mark as read pop-up showed 7, 3 and 1 in its boxes (the days again). They now show how
 * many unread articles each choice would mark, in the list that is open ([groupId] or [feedId], or every feed).
 * Counted when the pop-up opens; null until then (the box shows the days meanwhile).
 */
@Composable
fun rememberOlderCounts(open: Boolean, groupId: String?, feedId: String?): Map<MarkAsReadConditions, Int> {
    val context = LocalContext.current
    val counts by produceState(emptyMap<MarkAsReadConditions, Int>(), open, groupId, feedId) {
        if (!open) return@produceState
        value = runCatching {
            val dao = EntryPointAccessors.fromApplication(context.applicationContext, OlderCountDependencies::class.java).articleDao()
            val account = context.currentAccountId
            listOf(MarkAsReadConditions.SevenDays, MarkAsReadConditions.ThreeDays, MarkAsReadConditions.OneDay).associateWith {
                dao.countUnreadOlderThan(account, groupId, feedId, it.toDate()!!)
            }
        }.getOrDefault(emptyMap())
    }
    return counts
}
