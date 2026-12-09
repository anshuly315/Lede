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
import me.ash.reader.brief.list.passes // Brief You (Lede)
import me.ash.reader.brief.motion.ledeRowMotion // Brief You (Lede): wave in, layout morph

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
                    if (!ledeListRow(pagingItems, index, articleWithFeed, diffMap) { a, i -> onClick(a, i) }) return@items // Brief You (Lede): Show filter / Pictures pairs
                    androidx.compose.foundation.layout.Column(ledeRowMotion(pagingItems, index)) { // Brief You (Lede): wave in, layout morph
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
                    groups?.members?.get(article.id)?.let { me.ash.reader.brief.list.SimilarStrip(it, onClick) } // Brief You (Lede): the sideways strip (owner, 9 Dec: always)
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
                        if (!ledeListRow(pagingItems, index, articleWithFeed, diffMap) { a, i -> onClick(a, i) }) return@item // Brief You (Lede): Show filter / Pictures pairs
                        androidx.compose.foundation.layout.Column(ledeRowMotion(pagingItems, index)) { // Brief You (Lede): wave in, layout morph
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
                        groups?.members?.get(article.id)?.let { me.ash.reader.brief.list.SimilarStrip(it, onClick) } // Brief You (Lede): the sideways strip (owner, 9 Dec: always)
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

/**
 * Brief You (Lede): what a row does before it is drawn the usual way. Returns false when the row is done: left
 * out by the Show filter, or drawn here in the Pictures layout, which pairs the stories of each day
 * two to a row (the first of a pair draws both, the second draws nothing).
 */
@androidx.compose.runtime.Composable
private fun ledeListRow(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    index: Int,
    articleWithFeed: ArticleWithFeed,
    diffMap: Map<String, Diff>,
    onClick: (ArticleWithFeed, Int) -> Unit,
): Boolean {
    val look = me.ash.reader.brief.list.ListLook.current()
    val article = articleWithFeed.article
    fun picture(a: me.ash.reader.domain.model.article.Article) =
        me.ash.reader.brief.reading.FeedContent.listImage(a.img, a.link) ?: me.ash.reader.brief.webview.LedeYouTube.thumbnail(a.link)
    fun ok(a: ArticleWithFeed) = look.show.passes(a.article.id, a.article.link, a.article.img, a.feed.id, picture(a.article))
    if (!ok(articleWithFeed)) return false
    if (look.mode != me.ash.reader.brief.ui.style.ListMode.Pictures) return true
    // Where this story sits among the day's stories that pass the filter.
    var position = 0
    var i = index - 1
    while (i >= 0) {
        val prev = pagingItems.peek(i) as? ArticleFlowItem.Article ?: break
        if (ok(prev.articleWithFeed)) position++
        i--
    }
    // Brief You (Lede, #26): the Pinboard look takes six stories at a time into its two columns.
    if (me.ash.reader.brief.motion.MotionExtras.pinboard) {
        if (position % 6 != 0) return false
        val group = mutableListOf(articleWithFeed to index)
        var j = index + 1
        while (j < pagingItems.itemCount && group.size < 6) {
            val next = pagingItems.peek(j) as? ArticleFlowItem.Article ?: break
            if (ok(next.articleWithFeed)) group += next.articleWithFeed to j
            j++
        }
        me.ash.reader.brief.list.PinboardRow(look, group.map { (a, at) ->
            a.article.id to @androidx.compose.runtime.Composable { m: Modifier, r: Float ->
                me.ash.reader.brief.list.PictureTile(
                    look = look, title = a.article.title, feedName = a.feed.name, picture = picture(a.article),
                    isUnread = diffMap[a.article.id]?.isUnread ?: a.article.isUnread,
                    onClick = { onClick(a, at) }, modifier = m, ratio = r,
                )
            }
        }) // Brief You
        return false
    } // Brief You
    if (position % 2 == 1) return false
    var partnerIndex = index + 1
    var partner: ArticleWithFeed? = null
    while (partnerIndex < pagingItems.itemCount) {
        val next = pagingItems.peek(partnerIndex) as? ArticleFlowItem.Article ?: break
        if (ok(next.articleWithFeed)) { partner = next.articleWithFeed; break }
        partnerIndex++
    }
    @androidx.compose.runtime.Composable
    fun tile(a: ArticleWithFeed, at: Int, m: Modifier) = me.ash.reader.brief.list.PictureTile(
        look = look, title = a.article.title, feedName = a.feed.name, picture = picture(a.article),
        isUnread = diffMap[a.article.id]?.isUnread ?: a.article.isUnread,
        onClick = { onClick(a, at) }, modifier = m,
    )
    val p = partner
    val pAt = partnerIndex
    val right: (@androidx.compose.runtime.Composable (Modifier) -> Unit)? =
        if (p != null) { { m: Modifier -> tile(p, pAt, m) } } else null
    me.ash.reader.brief.list.PictureRow(look, left = { m -> tile(articleWithFeed, index, m) }, right = right)
    return false
}
