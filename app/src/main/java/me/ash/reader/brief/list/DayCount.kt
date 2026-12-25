package me.ash.reader.brief.list

import androidx.compose.runtime.getValue
import androidx.paging.compose.LazyPagingItems
import me.ash.reader.domain.model.article.ArticleFlowItem
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable

/**
 * How many articles the day starting at [index] (a date header) has, for its label: the articles
 * up to the next header. A day longer than what has loaded so far shows what's loaded and a "+"
 * ([DayCount.more]); the number fills in as the list loads further.
 */
data class DayCount(val count: Int, val more: Boolean)

fun dayCount(items: LazyPagingItems<ArticleFlowItem>, index: Int, hidden: Set<String> = emptySet()): DayCount {
    var count = 0
    var i = index + 1
    while (i < items.itemCount) {
        val it = items.peek(i)
        if (it is ArticleFlowItem.Date) return DayCount(count, more = false)
        // Lede (owner, 22 Dec): a story shown in another day's similar-stories strip is not counted under its own day.
        if (!(it is ArticleFlowItem.Article && it.articleWithFeed.article.id in hidden)) count++
        i++
    }
    return DayCount(count, more = !items.loadState.append.endOfPaginationReached)
}

/**
 * Whether articles are passing under a pinned day header (the one with [headerKey]): the list's
 * first visible row is past the header's own place. False while the header scrolls with the list.
 */
@Composable
fun rememberScrolledUnder(listState: LazyListState?, headerKey: Any): Boolean {
    if (listState == null) return false
    val under by
        androidx.compose.runtime.remember(listState, headerKey) {
            androidx.compose.runtime.derivedStateOf {
                // A header pinned far above its own place (a long day) isn't among the visible
                // rows any more, though it's still on screen: then it's certainly scrolled under.
                val h = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == headerKey }?.index
                h == null ||
                    listState.firstVisibleItemIndex > h ||
                    (listState.firstVisibleItemIndex == h && listState.firstVisibleItemScrollOffset > 0)
            }
        }
    return under
}

/**
 * Lede (owner, 22 Dec: "why are there dates with articles written without any article here"): true when every story
 * loaded under the day at [index] sits in another day's similar-stories strip, so the day has nothing of its own to show.
 */
fun dayEmpty(items: LazyPagingItems<ArticleFlowItem>, index: Int, hidden: Set<String>): Boolean =
    dayEmpty(items.itemCount, { items.peek(it) }, index, hidden, items.allLoaded)

fun dayEmpty(items: List<ArticleFlowItem?>, index: Int, hidden: Set<String>, allLoaded: Boolean): Boolean =
    dayEmpty(items.size, { items[it] }, index, hidden, allLoaded)

private inline fun dayEmpty(size: Int, at: (Int) -> ArticleFlowItem?, index: Int, hidden: Set<String>, allLoaded: Boolean): Boolean {
    if (hidden.isEmpty()) return false
    var i = index + 1
    var any = false
    while (i < size) {
        val it = at(i)
        if (it is ArticleFlowItem.Date) break
        if (it is ArticleFlowItem.Article) { any = true; if (it.articleWithFeed.article.id !in hidden) return false }
        i++
    }
    return any && (i < size || allLoaded)
}
