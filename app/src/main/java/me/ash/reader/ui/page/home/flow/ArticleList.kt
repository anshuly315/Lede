package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.remember // Brief You
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import me.ash.reader.domain.data.Diff
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed

@Suppress("FunctionName")
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.ArticleList(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    diffMap: Map<String, Diff>,
    isShowFeedIcon: Boolean,
    isShowStickyHeader: Boolean,
    articleListTonalElevation: Int,
    isSwipeEnabled: () -> Boolean = { false },
    isMenuEnabled: Boolean = true,
    onClick: (ArticleWithFeed, Int) -> Unit = { _, _ -> },
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    listState: androidx.compose.foundation.lazy.LazyListState? = null, // Brief You: for the pinned day's line
    groupSimilar: Boolean = false, // Lede
) {
    // Lede: similar stories in a strip under the first one (All and Unread only)
    val groups = if (groupSimilar) me.ash.reader.brief.list.rememberSimilarGroups(pagingItems) else null
    // https://issuetracker.google.com/issues/193785330
    // FIXME: Using sticky header with paging-compose need to iterate through the entire list
    //  to figure out where to add sticky headers, which significantly impacts the performance
    if (!isShowStickyHeader) {
        items(
            count = pagingItems.itemCount,
            key = pagingItems.itemKey(::key),
            contentType = pagingItems.itemContentType(::contentType),
        ) { index ->
            when (val item = pagingItems[index]) {
                is ArticleFlowItem.Article -> {
                    // Brief You: a reload that brings the same article keeps the row as it is (articles
                    // are compared as objects, so a reload rebuilt every row on screen).
                    val articleWithFeed = remember(item.articleWithFeed) { item.articleWithFeed } // Brief You
                    val article = articleWithFeed.article // Brief You
                    if (groups != null && article.id in groups.hidden) return@items // Lede: shown in a strip
                    androidx.compose.foundation.layout.Column { // Lede
                    if (me.ash.reader.brief.eink.PaperList.on && index == 1) { // Lede: E-ink hero for the first story
                        me.ash.reader.brief.eink.PaperHero(articleWithFeed) { onClick(articleWithFeed, index) }
                    } else
                    androidx.compose.runtime.CompositionLocalProvider(LocalLeadStoryCard provides (groups?.members?.containsKey(article.id) == true)) { // Lede: the lead of similar stories is a card
                    SwipeableArticleItem(
                        articleWithFeed = articleWithFeed, // Brief You
                        isUnread = diffMap[article.id]?.isUnread ?: article.isUnread,
                        articleListTonalElevation = articleListTonalElevation,
                        onClick = { onClick(it, index) },
                        isSwipeEnabled = isSwipeEnabled,
                        isMenuEnabled = isMenuEnabled,
                        onToggleStarred = onToggleStarred,
                        onToggleRead = onToggleRead,
                        onMarkAboveAsRead =
                            if (index == 1) null
                            else onMarkAboveAsRead, // index == 0 -> ArticleFlowItem.Date
                        onMarkBelowAsRead =
                            if (index == pagingItems.itemCount - 1) null else onMarkBelowAsRead,
                        onShare = onShare,
                    )
                    } // Lede: lead card
                    groups?.members?.get(article.id)?.let { me.ash.reader.brief.list.SimilarStrip(it, onClick) } // Lede
                    if (me.ash.reader.brief.eink.PaperList.on && index != 1) me.ash.reader.brief.eink.PaperRule() // Lede: hairline rules
                    } // Lede
                }

                is ArticleFlowItem.Date -> {
                    if (item.showSpacer) {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                    StickyHeader(item.date, isShowFeedIcon, articleListTonalElevation, me.ash.reader.brief.list.dayCount(pagingItems, index)) // Brief You: with the day's count
                }

                else -> {}
            }
        }
    } else {
        for (index in 0 until pagingItems.itemCount) {
            when (val item = pagingItems.peek(index)) {
                is ArticleFlowItem.Article -> {
                    if (groups != null && item.articleWithFeed.article.id in groups.hidden) continue // Lede: shown in a strip
                    item(key = key(item), contentType = contentType(item)) {
                        val articleWithFeed = remember(item.articleWithFeed) { item.articleWithFeed } // Brief You: see above
                        val article = articleWithFeed.article // Brief You
                        androidx.compose.foundation.layout.Column { // Lede
                        if (me.ash.reader.brief.eink.PaperList.on && index == 1) { // Lede: E-ink hero for the first story
                            me.ash.reader.brief.eink.PaperHero(articleWithFeed) { onClick(articleWithFeed, index) }
                        } else
                        androidx.compose.runtime.CompositionLocalProvider(LocalLeadStoryCard provides (groups?.members?.containsKey(article.id) == true)) { // Lede
                        SwipeableArticleItem(
                            articleWithFeed = articleWithFeed, // Brief You
                            isUnread = diffMap[article.id]?.isUnread ?: article.isUnread,
                            articleListTonalElevation = articleListTonalElevation,
                            onClick = { onClick(it, index) },
                            isSwipeEnabled = isSwipeEnabled,
                            isMenuEnabled = isMenuEnabled,
                            onToggleStarred = onToggleStarred,
                            onToggleRead = onToggleRead,
                            onMarkAboveAsRead =
                                if (index == 1) null
                                else onMarkAboveAsRead, // index == 0 -> ArticleFlowItem.Date
                            onMarkBelowAsRead =
                                if (index == pagingItems.itemCount - 1) null else onMarkBelowAsRead,
                            onShare = onShare,
                        )
                        } // Lede: lead card
                        groups?.members?.get(article.id)?.let { me.ash.reader.brief.list.SimilarStrip(it, onClick) } // Lede
                    if (me.ash.reader.brief.eink.PaperList.on && index != 1) me.ash.reader.brief.eink.PaperRule() // Lede: hairline rules
                        } // Lede
                    }
                }

                is ArticleFlowItem.Date -> {
                    if (item.showSpacer) {
                        item { Spacer(modifier = Modifier.height(32.dp)) }
                    }
                    stickyHeader(key = key(item), contentType = contentType(item)) {
                        val under = me.ash.reader.brief.list.rememberScrolledUnder(listState, key(item)) // Brief You: articles passing under it
                        StickyHeader(item.date, isShowFeedIcon, articleListTonalElevation, me.ash.reader.brief.list.dayCount(pagingItems, index), line = under) // Brief You: with the day's count, and a line while articles pass under it
                    }
                }

                else -> {}
            }
        }
    }
}

private fun key(item: ArticleFlowItem): String {
    return when (item) {
        is ArticleFlowItem.Article -> item.articleWithFeed.article.id
        is ArticleFlowItem.Date -> item.date
    }
}

private fun contentType(item: ArticleFlowItem): Int {
    return when (item) {
        is ArticleFlowItem.Article -> CONTENT_TYPE_ARTICLE
        is ArticleFlowItem.Date -> CONTENT_TYPE_DATE_HEADER
    }
}

const val CONTENT_TYPE_ARTICLE = 1
const val CONTENT_TYPE_DATE_HEADER = 2
