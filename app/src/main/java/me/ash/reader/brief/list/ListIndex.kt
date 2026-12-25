package me.ash.reader.brief.list

import androidx.paging.compose.LazyPagingItems
import me.ash.reader.domain.model.article.ArticleFlowItem

/**
 * What each row of the article list holds: for every row, the number of its item in [items].
 *
 * With the date headings pinned (sticky) the list's rows and the items don't run side by side: a day that starts with
 * a gap above its heading has that gap as a row of its own (it is given its heading's number), and stories shown in
 * another story's strip ([hidden]), and days left with nothing of their own, have no row at all. Read You's jump back
 * to the article after reading used the item's number and landed a screen or so above it (Brief You); counting the
 * gaps but not the hidden stories, it landed as many rows below it (Lede, 25 Dec). Without pinned headings every item
 * has its row. Keep this in step with ArticleList.
 */
fun listRows(items: List<ArticleFlowItem?>, stickyHeaders: Boolean, hidden: Set<String> = emptySet(), allLoaded: Boolean = true): List<Int> {
    if (!stickyHeaders) return items.indices.toList()
    val rows = ArrayList<Int>(items.size)
    for (i in items.indices) when (val item = items[i]) {
        is ArticleFlowItem.Article -> if (item.articleWithFeed.article.id !in hidden) rows += i
        is ArticleFlowItem.Date -> if (!dayEmpty(items, i, hidden, allLoaded)) {
            if (item.showSpacer) rows += i
            rows += i
        }
        else -> {}
    }
    return rows
}

/** The list's own row for the item at [pagingIndex]; for one without a row, the row before its place. */
fun lazyIndexOf(items: List<ArticleFlowItem?>, pagingIndex: Int, stickyHeaders: Boolean, hidden: Set<String> = emptySet(), allLoaded: Boolean = true): Int {
    val rows = listRows(items, stickyHeaders, hidden, allLoaded)
    // The heading's gap row comes before the heading itself, so the last row with its number is its own.
    val row = rows.lastIndexOf(pagingIndex)
    return if (row >= 0) row else (rows.count { it < pagingIndex } - 1).coerceAtLeast(0)
}

/**
 * The row that shows story [id], by its key and its number: its own, or the story's whose strip it is in. Null when it
 * is not among the stories loaded so far.
 */
fun rowShowing(items: LazyPagingItems<ArticleFlowItem>, id: String?, stickyHeaders: Boolean, groupSimilar: Boolean): Pair<String, Int>? {
    val groups = if (groupSimilar) rememberSimilarGroups(items) else null
    val shown = (if (groups != null) groups.rowOf(id) else id) ?: return null
    val list = items.itemSnapshotList
    val at = list.indexOfFirst { it is ArticleFlowItem.Article && it.articleWithFeed.article.id == shown }
    return if (at == -1) null else shown to lazyIndexOf(list, at, stickyHeaders, groups?.hidden.orEmpty(), items.allLoaded)
}

/** Every story is loaded: the last day's stories are all known. */
val LazyPagingItems<ArticleFlowItem>.allLoaded: Boolean get() = loadState.append.endOfPaginationReached
