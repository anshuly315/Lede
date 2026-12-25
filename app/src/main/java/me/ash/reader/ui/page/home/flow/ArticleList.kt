package me.ash.reader.ui.page.home.flow

import me.ash.reader.brief.reading.shownSummary
import androidx.compose.foundation.background // Lede
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.remember // Brief You
import androidx.compose.ui.Modifier
import me.ash.reader.brief.motion.holdCapture // Lede (round 8)
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import me.ash.reader.domain.data.Diff
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.brief.list.passes // Brief You (Lede)
import me.ash.reader.brief.motion.ledeRowMotion // Brief You (Lede): wave in, layout morph
import androidx.compose.foundation.layout.Box // Lede
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.eink.PaperColumns
import me.ash.reader.brief.eink.PaperHero
import me.ash.reader.brief.eink.PaperList
import me.ash.reader.brief.eink.PaperRule
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.list.ListShapes
import me.ash.reader.brief.list.ListVideo
import me.ash.reader.brief.list.LocalFlipPicture
import me.ash.reader.brief.list.LocalListKey
import me.ash.reader.brief.list.LocalRowFeed
import me.ash.reader.brief.list.Look
import me.ash.reader.brief.list.PictureRow
import me.ash.reader.brief.list.PictureTile
import me.ash.reader.brief.list.PinboardRow
import me.ash.reader.brief.list.ShortTile
import me.ash.reader.brief.list.SimilarGroups
import me.ash.reader.brief.list.SimilarStrip
import me.ash.reader.brief.list.UnevenCardTile
import me.ash.reader.brief.list.UnevenColumns
import me.ash.reader.brief.list.UnevenTextTile
import me.ash.reader.brief.motion.HoldCapture
import me.ash.reader.brief.motion.PictureFlight
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.ui.adaptive.DeskGridRow
import me.ash.reader.brief.ui.adaptive.DeskLineRow
import me.ash.reader.brief.ui.adaptive.LedeAdaptivePrefs
import me.ash.reader.brief.ui.adaptive.LedeWideList
import me.ash.reader.brief.ui.adaptive.LocalDeskGrid
import me.ash.reader.brief.ui.adaptive.LocalDeskLines
import me.ash.reader.brief.ui.adaptive.LocalDeskOpenId
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.adaptive.StoryColumnsFilled
import me.ash.reader.brief.ui.adaptive.WidthClass
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.domain.model.article.Article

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
    listState: LazyListState? = null, // Brief You: for the pinned day's line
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
                    if (groups != null && articleWithFeed.article.id in groups.hidden) return@items // Lede: shown in a strip
                    LedeRow(articleWithFeed) { // Lede (9 Dec, 2D): a folder can show each feed's own look
                        ArticleRow(pagingItems, index, articleWithFeed, groups, diffMap, articleListTonalElevation, isSwipeEnabled, isMenuEnabled,
                            onClick, onToggleStarred, onToggleRead, onMarkAboveAsRead, onMarkBelowAsRead, onShare) // Lede (9 Dec): the row, moved below
                    }
                }

                is ArticleFlowItem.Date -> {
                    val hid = groups?.hidden ?: emptySet()
                    if (me.ash.reader.brief.list.dayEmpty(pagingItems, index, hid)) return@items // Lede (22 Dec): its stories are all in another day's strip
                    if (item.showSpacer) {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                    StickyHeader(item.date, isShowFeedIcon, articleListTonalElevation, me.ash.reader.brief.list.dayCount(pagingItems, index, hid)) // Brief You: with the day's count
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
                        LedeRow(articleWithFeed) { // Lede (9 Dec, 2D)
                            ArticleRow(pagingItems, index, articleWithFeed, groups, diffMap, articleListTonalElevation, isSwipeEnabled, isMenuEnabled,
                                onClick, onToggleStarred, onToggleRead, onMarkAboveAsRead, onMarkBelowAsRead, onShare) // Lede (9 Dec): the row, moved below
                        }
                    }
                }

                is ArticleFlowItem.Date -> {
                    if (groups != null && me.ash.reader.brief.list.dayEmpty(pagingItems, index, groups.hidden)) continue // Lede (22 Dec): all in another day's strip
                    if (item.showSpacer) {
                        item { Spacer(modifier = Modifier.height(32.dp)) }
                    }
                    stickyHeader(key = key(item), contentType = contentType(item)) {
                        val under = me.ash.reader.brief.list.rememberScrolledUnder(listState, key(item)) // Brief You: articles passing under it
                        StickyHeader(item.date, isShowFeedIcon, articleListTonalElevation, me.ash.reader.brief.list.dayCount(pagingItems, index, groups?.hidden ?: emptySet()), line = under) // Brief You: with the day's count, and a line while articles pass under it
                    }
                }

                else -> {}
            }
        }
    }
}

/** Lede (9 Dec, 2D): the row with its feed's own look, when the folder shows each feed's look. */
@Composable
private fun LedeRow(articleWithFeed: ArticleWithFeed, content: @Composable () -> Unit) {
    val rowFeed = ListLook.rowFeed(LocalListKey.current, articleWithFeed.feed.id)
    CompositionLocalProvider(LocalRowFeed provides rowFeed, content = content)
}

/** One story's row (Lede, 9 Dec: moved here from both branches above, unchanged but for the rhythm's wide and flipped rows). */
@Composable
private fun androidx.compose.foundation.lazy.LazyItemScope.ArticleRow( // Lede: in a lazy item, for the row motion
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    index: Int,
    articleWithFeed: ArticleWithFeed,
    groups: SimilarGroups?,
    diffMap: Map<String, Diff>,
    articleListTonalElevation: Int,
    isSwipeEnabled: () -> Boolean,
    isMenuEnabled: Boolean,
    onClick: (ArticleWithFeed, Int) -> Unit,
    onToggleStarred: (ArticleWithFeed) -> Unit,
    onToggleRead: (ArticleWithFeed) -> Unit,
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)?,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)?,
    onShare: ((ArticleWithFeed) -> Unit)?,
) {
    val article = articleWithFeed.article // Brief You
    // Lede (adaptive UI, phase 3): one story as a cell of two columns on Medium windows, with its usual row look.
    val cell: @Composable (ArticleWithFeed, Int, Modifier) -> Unit = { a, at, m -> // Lede
        Column(m) { // Lede
            CompositionLocalProvider(LocalLeadStoryCard provides (groups?.members?.containsKey(a.article.id) == true)) { // Lede
                SwipeableArticleItem(articleWithFeed = a, isUnread = diffMap[a.article.id]?.isUnread ?: a.article.isUnread, // Lede
                    articleListTonalElevation = articleListTonalElevation, onClick = { onClick(it, at) }, isSwipeEnabled = isSwipeEnabled, // Lede
                    isMenuEnabled = isMenuEnabled, onToggleStarred = onToggleStarred, onToggleRead = onToggleRead, // Lede
                    onMarkAboveAsRead = if (at == 1) null else onMarkAboveAsRead, // Lede
                    onMarkBelowAsRead = if (at == pagingItems.itemCount - 1) null else onMarkBelowAsRead, onShare = onShare) // Lede
            } // Lede
            groups?.members?.get(a.article.id)?.let { SimilarStrip(it, onClick) } // Lede
        } // Lede
    } // Lede
    if (LocalDeskLines.current) { // Lede (owner, 9 Dec): List above, story below on tablets: one line for a story
        if (!ListLook.current().show.passes(article.id, article.link, article.img, articleWithFeed.feed.id, FeedContent.listImage(article.img, article.link) ?: LedeYouTube.thumbnail(article.link))) return // Lede
        DeskLineRow(article.title, articleWithFeed.feed.name, article.date, diffMap[article.id]?.isUnread ?: article.isUnread, // Lede
            selected = LocalDeskOpenId.current == article.id, onClick = { onClick(articleWithFeed, index) }) // Lede
        groups?.members?.get(article.id)?.let { SimilarStrip(it, onClick) } // Lede (25 Dec): its alike stories had no place here
        return // Lede
    } // Lede
    // Lede (round 8): the hold menu for stories drawn in groups (paired Shorts), as on a usual row.
    val hold: ((ArticleWithFeed, Int, HoldCapture) -> Unit)? =
        if (!isMenuEnabled) null else { a, at, cap ->
            val read = !(diffMap[a.article.id]?.isUnread ?: a.article.isUnread)
            me.ash.reader.brief.motion.openHoldMenu(cap, a.article.title, onTap = { onClick(a, at) }) { close ->
                ArticleItemMenuContent(
                    articleWithFeed = a, isStarred = a.article.isStarred, isRead = read,
                    onToggleStarred = onToggleStarred, onToggleRead = onToggleRead,
                    onMarkAboveAsRead = if (at == 1) null else onMarkAboveAsRead,
                    onMarkBelowAsRead = if (at == pagingItems.itemCount - 1) null else onMarkBelowAsRead,
                    onShare = onShare,
                ) { close() }
            }
        }
    // Lede (owner, 23 Dec): the newspaper list (E-ink always, Classic in its Text layout): a lead story, then rules.
    val newsMode = ListLook.current().let { it.mode to it.showImage }
    val news = PaperList.news(newsMode.first)
    val calmNews = PaperList.calm(newsMode.first)
    // Lede (25 Dec): the strip for stories drawn as tiles, named by its lead story if it has one. Tiles had none, so the alike
    // stories were in no list at all (seen on a tablet: 5 unread, one card).
    val strips: @Composable (List<ArticleWithFeed>) -> Unit = { row ->
        // One strip for the row: four leads made four strips, each a line of its own with one card in it.
        val leads = row.filter { groups?.members?.containsKey(it.article.id) == true }
        if (leads.isNotEmpty()) SimilarStrip(leads.flatMap { groups?.members?.get(it.article.id).orEmpty() }, onClick, lead = leads.singleOrNull()?.article?.title)
    }
    val plan = ledeListRow(pagingItems, index, articleWithFeed, diffMap, onClick, groups?.hidden, cell, hold, heroFirst = news, strips = strips) // Brief You (Lede): Show filter / Pictures pairs / uneven layouts (phase 3: and two columns)
    if (plan == ROW_DONE) return
    Column(ledeRowMotion(pagingItems, index)) { // Brief You (Lede): wave in, layout morph
    Box(if (LocalDeskOpenId.current == article.id) Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) else Modifier) { // Lede (owner, 10 Dec): the story open beside the list is marked (25 Dec: the story only, not its strip of alike ones)
    if (news && index == 1) { // Lede: the hero for the first story
        PaperHero(articleWithFeed, calm = calmNews, picture = !calmNews || newsMode.second) { onClick(articleWithFeed, index) }
    } else CompositionLocalProvider(
        LocalLeadStoryCard provides (groups?.members?.containsKey(article.id) == true || plan == ROW_WIDE), // Lede: the lead of similar stories is a card (9 Dec: and the rhythm's wide story)
        LocalFlipPicture provides (plan == ROW_FLIPPED), // Lede (9 Dec, 2B)
    ) {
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
    } // Lede: the open story's shading
    groups?.members?.get(article.id)?.let { SimilarStrip(it, onClick) } // Brief You (Lede): the sideways strip (owner, 9 Dec: always)
    if (news && index != 1) PaperRule(calmNews) // Lede: hairline rules
    } // Lede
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

// Lede (9 Dec): what [ledeListRow] tells the row to do.
private const val ROW_DONE = 0 // left out, or already drawn
private const val ROW_NORMAL = 1 // drawn the usual way
private const val ROW_WIDE = 2 // the Magazine rhythm's wide story: drawn as a card
private const val ROW_FLIPPED = 3 // the Magazine rhythm's row with the picture on the other side

/** Lede (9 Dec): each story's place in its run, for the list as it is now (cleared when anything that moves them changes). */
private object RunPositions {
    private var signature = ""
    private val positions = HashMap<String, Int>()
    fun forList(sig: String): HashMap<String, Int> {
        if (sig != signature) { signature = sig; positions.clear() }
        return positions
    }
}

/**
 * Lede (owner, 9 Dec): upright videos (YouTube Shorts) shown as video cards. Two or more in a row
 * are paired two to a row (the first of a pair draws both, the second draws nothing, as in the
 * Pictures layout); a Short on its own, or an odd one left over, is drawn the usual way, which for
 * a Short is the upright picture with the title beside it.
 */
@Composable
private fun ledeShortsRow(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    index: Int,
    articleWithFeed: ArticleWithFeed,
    diffMap: Map<String, Diff>,
    onClick: (ArticleWithFeed, Int) -> Unit,
    listKey: String?,
    look: Look,
    ok: (ArticleWithFeed) -> Boolean,
    picture: (Article) -> Any?,
    hold: ((ArticleWithFeed, Int, HoldCapture) -> Unit)? = null,
    strips: @Composable (List<ArticleWithFeed>) -> Unit = {}, // Lede (25 Dec)
    hidden: Set<String>? = null,
): Int {
    val context = LocalContext.current
    val cards = LedeYouTube.cards(context)
    fun isShort(a: ArticleWithFeed) = LedeYouTube.isShortLink(a.article.link) && picture(a.article) != null &&
        (cards && LedeYouTube.videoId(a.article.link) != null ||
            ListLook.rowMode(listKey, a.feed.id) == ListMode.Video) &&
        groupingOf(ListLook.rowMode(listKey, a.feed.id)) == Grouping.None
    if (!isShort(articleWithFeed)) return ROW_NORMAL
    // Where this Short sits in its run of Shorts (positions kept, as for the other groups).
    val cache = RunPositions.forList("shorts|$listKey|${look.show}|${me.ash.reader.brief.list.ListLook.mode(listKey)}|${me.ash.reader.brief.list.ListShapes.mixedFolder}|${pagingItems.itemCount}|${hidden.hashCode()}")
    var position = 0
    var i = index - 1
    while (i >= 0) {
        val prev = pagingItems.peek(i) as? ArticleFlowItem.Article ?: break
        if (ok(prev.articleWithFeed)) {
            if (!isShort(prev.articleWithFeed)) break
            val known = cache[prev.articleWithFeed.article.id]
            if (known != null) { position += known + 1; break }
            position++
        }
        i--
    }
    cache[articleWithFeed.article.id] = position
    if (position % 2 == 1) return ROW_DONE // drawn beside the Short before it
    var next: Pair<ArticleWithFeed, Int>? = null
    var j = index + 1
    while (j < pagingItems.itemCount) {
        val n = pagingItems.peek(j) as? ArticleFlowItem.Article ?: break
        if (ok(n.articleWithFeed)) { if (isShort(n.articleWithFeed)) next = n.articleWithFeed to j; break }
        j++
    }
    if (next == null) return ROW_NORMAL // on its own: the upright picture with the title beside it
    @Composable
    fun tile(a: ArticleWithFeed, at: Int, m: Modifier) {
        val cap = me.ash.reader.brief.motion.rememberHoldCapture() // Lede (round 8): a hold opens the story's menu
        ShortTile(
            look = look, title = a.article.title, feedName = a.feed.name, picture = picture(a.article)!!,
            lengthMs = me.ash.reader.brief.list.rememberVideoLength(a.article.id, a.article.img),
            isUnread = diffMap[a.article.id]?.isUnread ?: a.article.isUnread, onClick = { ListVideo.stop(); PictureFlight.launch(a.article.id); onClick(a, at) },
            modifier = m.holdCapture(cap),
            articleId = a.article.id, link = a.article.link, // Lede (12 Dec): plays in the list
            onLongClick = hold?.let { h -> { h(a, at, cap) } },
        )
    }
    val (b, bAt) = next
    PictureRow(look, left = { m -> tile(articleWithFeed, index, m) }, right = { m -> tile(b, bAt, m) })
    strips(listOf(articleWithFeed, b))
    return ROW_DONE
}

/** Lede (9 Dec): layouts that draw stories in groups. */
private enum class Grouping { None, Pairs, Pinboard, UnevenCards, UnevenText, Rhythm, Columns, Grid } // Lede (phase 3; Grid: Sidebar + cards, owner 9 Dec): Columns, two stories to a row on Medium windows

private fun groupingOf(mode: ListMode): Grouping {
    val u = ListShapes.effective // Lede (9 Dec): one choice, Advanced settings → Lists and Feeds page
    return when (mode) {
        ListMode.Pictures -> if (u.pictures) Grouping.Pinboard else Grouping.Pairs
        ListMode.Cards -> if (u.cards) Grouping.UnevenCards else Grouping.None
        ListMode.Text -> if (u.text) Grouping.UnevenText else Grouping.None
        ListMode.Magazine -> if (u.magazine) Grouping.Rhythm else Grouping.None
        else -> Grouping.None
    }
}

/**
 * Brief You (Lede): what a row does before it is drawn the usual way. Returns [ROW_DONE] when the row
 * is done: left out by the Show filter, or drawn here as part of a group: the Pictures layout pairs
 * the stories of each day two to a row (the first of a pair draws both, the second draws nothing);
 * Pinboard, uneven Cards and the Text pinboard take six at a time into two columns (Lede, 9 Dec).
 * The Magazine rhythm (9 Dec) goes in sixes too: a wide story, two rows, a pair, a flipped row.
 * A group is the run of stories of one day in the same layout (in a folder that shows each feed's
 * own look, a story in another layout ends the run).
 */
@Composable
private fun ledeListRow(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    index: Int,
    articleWithFeed: ArticleWithFeed,
    diffMap: Map<String, Diff>,
    onClick: (ArticleWithFeed, Int) -> Unit,
    hidden: Set<String>? = null, // Lede (phase 3): stories shown in a similar-stories strip
    cell: (@Composable (ArticleWithFeed, Int, Modifier) -> Unit)? = null, // Lede (phase 3)
    hold: ((ArticleWithFeed, Int, HoldCapture) -> Unit)? = null, // Lede (round 8)
    heroFirst: Boolean = false, // Lede (23 Dec): the list's first story is drawn as the lead, outside any group
    strips: @Composable (List<ArticleWithFeed>) -> Unit = {}, // Lede (25 Dec): alike stories of the tiles just drawn
): Int {
    val look = ListLook.current()
    val listKey = LocalListKey.current // Lede (9 Dec, 2D)
    val deskGrid = LocalDeskGrid.current // Lede (owner, 9 Dec): stories to a row in Sidebar + cards
    // Lede (adaptive UI, phase 3): two columns of stories in one pane on Medium windows (600–839 dp).
    // Lede (phone test, 9 Dec): also a list alone on a wide window, where one column ran 1100 dp wide.
    val columns = cell != null && (LocalLedeWindow.current.width == WidthClass.Medium || LedeWideList.alone) && // Lede
        LedeAdaptivePrefs.twoColumns && !PaperList.on || // Lede
        // Lede (owner, 23 Dec): E-ink on anything wider than a phone: newspaper columns under the lead story.
        cell != null && PaperList.on && !LocalLedeWindow.current.isCompact && LedeAdaptivePrefs.twoColumns
    fun picture(a: Article) =
        FeedContent.listImage(a.img, a.link) ?: LedeYouTube.thumbnail(a.link)
    fun ok(a: ArticleWithFeed) = look.show.passes(a.article.id, a.article.link, a.article.img, a.feed.id, picture(a.article)) &&
        !(hidden != null && a.article.id in hidden) // Lede (phase 3): a story in a strip takes no column (25 Dec: nor a tile's place; its whole row went missing)
    if (!ok(articleWithFeed)) return ROW_DONE
    if (heroFirst && index == 1) return ROW_NORMAL // Lede (23 Dec): the lead story
    fun groupOf(a: ArticleWithFeed) = groupingOf(ListLook.rowMode(listKey, a.feed.id))
        .let { if (columns && it == Grouping.None) Grouping.Columns else it } // Lede (phase 3)
        .let { if (deskGrid > 0) Grouping.Grid else it } // Lede (owner, 9 Dec): Sidebar + cards on tablets
    val grouping = groupOf(articleWithFeed)
    if (grouping == Grouping.None) return ledeShortsRow(pagingItems, index, articleWithFeed, diffMap, onClick, listKey, look, ::ok, ::picture, hold, strips, hidden) // Lede (owner, 9 Dec): Shorts that follow each other go two to a row
    // Where this story sits in its run: the day's stories that pass the filter, in the same layout.
    // Lede (9 Dec): positions are kept, so a row only walks back to the nearest row already worked out
    // instead of to the start of the day each time (long days scrolled slowly in Pictures).
    val cache = RunPositions.forList("$listKey|${look.show}|${me.ash.reader.brief.list.ListLook.mode(listKey)}|${me.ash.reader.brief.list.ListShapes.effective}|${me.ash.reader.brief.list.ListShapes.mixedFolder}|${pagingItems.itemCount}|$columns|$deskGrid|${hidden.hashCode()}") // Lede (phase 3): |columns (owner 9 Dec: |deskGrid)
    var position = 0
    var i = index - 1
    while (i >= 0) {
        if (heroFirst && i == 1) break // Lede (23 Dec): the lead story is not part of the run
        val prev = pagingItems.peek(i) as? ArticleFlowItem.Article ?: break
        if (ok(prev.articleWithFeed)) {
            if (groupOf(prev.articleWithFeed) != grouping) break
            val known = cache[prev.articleWithFeed.article.id]
            if (known != null) { position += known + 1; break }
            position++
        }
        i--
    }
    cache[articleWithFeed.article.id] = position
    /** The next [count] stories of the run after this one, with their places in the list. */
    fun following(count: Int): List<Pair<ArticleWithFeed, Int>> {
        val out = mutableListOf<Pair<ArticleWithFeed, Int>>()
        var j = index + 1
        while (j < pagingItems.itemCount && out.size < count) {
            val next = pagingItems.peek(j) as? ArticleFlowItem.Article ?: break
            if (ok(next.articleWithFeed)) { if (groupOf(next.articleWithFeed) != grouping) break; out += next.articleWithFeed to j }
            j++
        }
        return out
    }
    fun unread(a: ArticleWithFeed) = diffMap[a.article.id]?.isUnread ?: a.article.isUnread

    @Composable
    fun card(a: ArticleWithFeed, at: Int, m: Modifier, ratio: Float) = UnevenCardTile(
        look = look, title = a.article.title, feedName = a.feed.name, feedIconUrl = a.feed.icon, desc = a.article.shortDescription.shownSummary(),
        picture = picture(a.article), isUnread = unread(a), ratio = ratio, onClick = { onClick(a, at) }, onLongClick = null, modifier = m,
    )

    when (grouping) {
        Grouping.Rhythm -> when (position % 6) {
            0 -> return ROW_WIDE
            3 -> {
                val p = following(1).firstOrNull()
                val right: (@Composable (Modifier) -> Unit)? =
                    if (p != null) { { m: Modifier -> card(p.first, p.second, m, 1.5f) } } else null
                PictureRow(look, left = { m -> card(articleWithFeed, index, m, 1.5f) }, right = right)
                strips(listOfNotNull(articleWithFeed, p?.first))
                return ROW_DONE
            }
            4 -> return ROW_DONE // drawn beside the story before it
            5 -> return ROW_FLIPPED
            else -> return ROW_NORMAL
        }
        Grouping.Pinboard, Grouping.UnevenCards, Grouping.UnevenText -> {
            if (position % 6 != 0) return ROW_DONE
            val group = listOf(articleWithFeed to index) + following(5)
            when (grouping) {
                // Brief You (Lede, #26): the Pinboard look takes six stories at a time into its two columns.
                Grouping.Pinboard -> PinboardRow(look, group.map { (a, at) ->
                    a.article.id to @Composable { m: Modifier, r: Float ->
                        PictureTile(
                            look = look, title = a.article.title, feedName = a.feed.name, picture = picture(a.article),
                            isUnread = unread(a), onClick = { onClick(a, at) }, modifier = m, ratio = r,
                        )
                    }
                }) // Brief You
                // Lede (9 Dec, 2A): cards of different heights; a story without a picture is a text card.
                Grouping.UnevenCards -> UnevenColumns(look, group.map { (a, at) ->
                    val pic = picture(a.article) != null && look.showImage
                    val r = me.ash.reader.brief.list.unevenRatio(a.article.id)
                    me.ash.reader.brief.list.cardTileHeight(if (pic) r else null, a.article.title, a.article.shortDescription) to
                        @Composable { m: Modifier -> card(a, at, m, r) }
                })
                // Lede (9 Dec, 2C): text tiles, each as long as its story's opening lines.
                else -> UnevenColumns(look, group.map { (a, at) ->
                    me.ash.reader.brief.list.textTileHeight(a.article.title, if (look.showDesc) a.article.shortDescription else "") to
                        @Composable { m: Modifier ->
                            UnevenTextTile(
                                look = look, title = a.article.title, feedName = a.feed.name, feedIconUrl = a.feed.icon,
                                desc = a.article.shortDescription.shownSummary(), isUnread = unread(a), onClick = { onClick(a, at) }, onLongClick = null, modifier = m,
                            )
                        }
                })
            }
            strips(group.map { it.first })
            return ROW_DONE
        }
        Grouping.Grid -> { // Lede (owner, 9 Dec): Sidebar + cards, a grid of picture cards
            if (position % deskGrid != 0) return ROW_DONE // Lede: drawn in the row of the story before it
            val row = listOf(articleWithFeed to index) + following(deskGrid - 1) // Lede
            DeskGridRow(deskGrid, row.map { (a, at) -> @Composable { m: Modifier -> card(a, at, m, 16f / 10f) } }) // Lede
            strips(row.map { it.first })
            return ROW_DONE // Lede
        } // Lede
        Grouping.Columns -> { // Lede (phase 3): two columns of stories, each with its usual row look
            // Lede (owner, 21 Dec, grid mock-up B): six stories at a time are shared between the two columns by
            // height, so a tall video card no longer leaves the story beside it with a blank under it.
            if (position % 6 != 0) return ROW_DONE // Lede: drawn in the group of the story before it
            val group = listOf(articleWithFeed to index) + following(5) // Lede
            if (PaperList.on) { // Lede (owner, 23 Dec): E-ink: newspaper columns, read across, with rules
                PaperColumns(group.map { (a, at) -> @Composable { m: Modifier -> cell!!(a, at, m) } })
                return ROW_DONE
            }
            StoryColumnsFilled(group.map { (a, at) -> // Lede
                val pic = look.showImage && picture(a.article) != null
                val video = LedeYouTube.videoId(a.article.link) != null
                me.ash.reader.brief.list.cardTileHeight(if (video) 0.9f else if (pic) 1.6f else null, a.article.title, if (look.showDesc) a.article.shortDescription else "") to
                    @Composable { m: Modifier -> cell!!(a, at, m) }
            }) // Lede
            return ROW_DONE // Lede
        }
        else -> {}
    }
    // The Pictures layout: two to a row.
    if (position % 2 == 1) return ROW_DONE
    val p = following(1).firstOrNull()
    @Composable
    fun tile(a: ArticleWithFeed, at: Int, m: Modifier) = PictureTile(
        look = look, title = a.article.title, feedName = a.feed.name, picture = picture(a.article),
        isUnread = unread(a), onClick = { onClick(a, at) }, modifier = m,
    )
    val right: (@Composable (Modifier) -> Unit)? =
        if (p != null) { { m: Modifier -> tile(p.first, p.second, m) } } else null
    PictureRow(look, left = { m -> tile(articleWithFeed, index, m) }, right = right)
    strips(listOfNotNull(articleWithFeed, p?.first))
    return ROW_DONE
}
