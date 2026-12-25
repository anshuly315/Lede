package me.ash.reader.brief.reading

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.home.reading.Content
import androidx.compose.runtime.DisposableEffect
import me.ash.reader.brief.ui.PullAction
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede: turning between articles like pages (Smart RSS). The articles either side of the open one
 * are loaded in full and drawn just off the screen, so the moment the page is dragged the next
 * (or previous) one is right beside it, complete, and both move together. Let go and the turn
 * finishes with the finger's speed (or springs back). The turned-to page stays on top, exactly as
 * it is, until the article page underneath has drawn it, then steps aside, so nothing jumps.
 */
@Composable
fun ArticlePageTurn(
    viewModel: ArticleListReaderViewModel,
    next: ReaderState.PrefetchResult?,
    previous: ReaderState.PrefetchResult?,
    contentPadding: PaddingValues,
    onLoadArticle: (String, Int) -> Unit,
) {
    val g = LedeGestures
    if (!g.swipeOn) return // Lede (12 Dec): also settles a swipe set to an action (no pages beside then)
    val latestNext by rememberUpdatedState(next)
    val latestPrevious by rememberUpdatedState(previous)
    val load by rememberUpdatedState(onLoadArticle)
    // Lede: leaving the article page mid-swipe leaves nothing moved or blocked for the next one.
    DisposableEffect(Unit) {
        onDispose { g.pageX = 0f; g.dragging = false; g.turning = false; g.actionSwipe = null; g.actionArmed = false; g.pendingAction = null }
    }
    // The page being handed over to the article page (shown on top until that has drawn it).
    var handover by remember { mutableStateOf<String?>(null) }

    // One more each way, so the page after the next is ready by the time the next one is reached.
    val toNext = g.swipeAction(true) == PullAction.Article // Lede: a swipe left turns to the next article
    val toPrevious = g.swipeAction(false) == PullAction.Article
    // Lede (audit, 25 Dec): moving with keys, the pages out of sight beside this one took the focus (their links and
    // buttons can be reached too) and it never came back. They are for swiping; a touch brings them back.
    val byKeyboard = me.ash.reader.brief.ui.byKeyboard()
    LaunchedEffect(next?.index, toNext) { if (toNext) next?.let { viewModel.preloadBeyond(it.index, 1, count = 3) } } // Lede: 4 ready ahead
    LaunchedEffect(previous?.index, toPrevious) { if (toPrevious) previous?.let { viewModel.preloadBeyond(it.index, -1, count = 2) } } // 3 behind
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val pages = listOfNotNull(previous?.articleId?.takeIf { toPrevious && !byKeyboard }, next?.articleId?.takeIf { toNext && !byKeyboard }, handover).distinct()
        for (id in pages) {
            key(id) {
                val side = when (id) {
                    handover -> 0
                    next?.articleId -> 1
                    else -> -1
                }
                FullPage(
                    viewModel = viewModel,
                    articleId = id,
                    contentPadding = contentPadding,
                    modifier = Modifier.graphicsLayer {
                        // Lede: a swipe set to an action moves only the article (the pages beside stay out of sight)
                        translationX = (if (g.actionSwipe != null && side != 0) 0f else g.pageX) + side * width
                    },
                )
            }
        }

        LaunchedEffect(width) {
            snapshotFlow { g.pageRequest }.filterNotNull().collect { request ->
                val towardsNext: Boolean? = when (request) {
                    is LedeGestures.PageRequest.Release -> request.turn
                    is LedeGestures.PageRequest.Turn -> request.next.takeIf { g.canSwipe(it) }
                }
                val velocity = (request as? LedeGestures.PageRequest.Release)?.velocity ?: 0f
                val destination = if (towardsNext == true) latestNext else if (towardsNext == false) latestPrevious else null
                g.pageRequest = null
                if (towardsNext == null || destination == null) {
                    animate(g.pageX, 0f, velocity, spring(dampingRatio = LedeMotion.bounce(0.9f), stiffness = 800f)) { x, _ -> g.pageX = x } // Lede (polish 10): no bounce in Classic and E-ink
                    g.actionSwipe = null // Lede: the action's chip goes with the page back in place
                    g.actionArmed = false
                    g.turning = false
                    g.pendingAction?.let { a -> g.pendingAction = null; g.onGestureAction?.invoke(a) } // Lede: a swipe set to an action
                } else {
                    animate(g.pageX, if (towardsNext) -width else width, velocity, spring(dampingRatio = 1f, stiffness = 900f)) { x, _ -> g.pageX = x } // Lede: quicker turn
                    // The turned-to page stays on top while the article page takes it (and moves with
                    // a new drag meanwhile, so swipes can follow one another straight away).
                    handover = destination.articleId
                    g.pageX = 0f
                    g.turning = false // Lede: the next swipe can start now, not after the article has loaded
                    val before = g.currentArticle
                    g.instantChange = true
                    viewModel.useNeighbour(destination.articleId)
                    load(destination.articleId, destination.index)
                    withTimeoutOrNull(500) { snapshotFlow { g.currentArticle }.first { it != before } }
                    launch { delay(350); if (handover == destination.articleId) handover = null } // the article page draws its text
                }
            }
        }
    }
}

/** Lede: true inside the pages drawn beside the article (they don't feed the glass bar). */
val LocalPageTurnNeighbour = androidx.compose.runtime.compositionLocalOf { false }

/** An article drawn in full, as its page will show it (its own scroll, starting at the top). */
@Composable
private fun FullPage(
    viewModel: ArticleListReaderViewModel,
    articleId: String,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    // Lede (25 Dec): its text may have to be fetched, from a slow site too. The headline stands there meanwhile, over the
    // same marks as on the article page; the page used to be empty.
    var fetching by remember(articleId) { mutableStateOf(false) }
    val loaded by produceState<Pair<ArticleWithFeed, ReaderState.ContentState?>?>(null, articleId) {
        val job = viewModel.neighbour(articleId)
        val soon = withTimeoutOrNull(300) { runCatching { job?.await() }.getOrNull() }
        if (soon == null) { fetching = true; value = viewModel.headlineOf(articleId) }
        (soon ?: runCatching { job?.await() }.getOrNull())?.let { value = it }
        fetching = false
    }
    val scrollState = rememberScrollState()
    val listState = remember(articleId) { LazyListState() }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        val item = loaded?.first ?: return@Surface
        val text = loaded?.second?.text ?: item.article.rawDescription
        CompositionLocalProvider(
            LocalPageTurnNeighbour provides true,
            LocalArticleFeedIcon provides item.feed.icon,
            LocalTextStyle provides LocalTextStyle.current.run {
                merge(
                    lineHeight = if (lineHeight.isSpecified) (lineHeight.value * LocalReadingTextLineHeight.current).sp else TextUnit.Unspecified
                )
            },
        ) {
            Content(
                content = text,
                feedName = item.feed.name,
                title = item.article.title,
                author = item.article.author,
                link = item.article.link,
                publishedDate = item.article.date,
                scrollState = scrollState,
                listState = listState,
                isLoading = fetching && FullArticleChoice.opensInFull(item),
                contentPadding = contentPadding,
                fromPage = WebFeed.isWeb(item.feed.url),
            )
        }
    }
}
