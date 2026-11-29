package me.ash.reader.brief.reading

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.list.BriefListViewModel
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.home.reading.Metadata

/**
 * Lede: turning between articles like pages (Smart RSS). While the article is dragged sideways the
 * next (or previous) one is drawn right beside it, so both move together. Let go and the page turn
 * finishes with the finger's speed (or springs back), and only then does the new article take its
 * place, already where it belongs, so nothing jumps.
 */
@Composable
fun ArticlePageTurn(
    next: ReaderState.PrefetchResult?,
    previous: ReaderState.PrefetchResult?,
    topPadding: Dp,
    onLoadArticle: (String, Int) -> Unit,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    val g = LedeGestures
    val nextPreview by produceState<ArticleWithFeed?>(null, next?.articleId) {
        value = next?.articleId?.let { briefViewModel.previewArticle(it) }
    }
    val previousPreview by produceState<ArticleWithFeed?>(null, previous?.articleId) {
        value = previous?.articleId?.let { briefViewModel.previewArticle(it) }
    }
    val latestNext by rememberUpdatedState(next)
    val latestPrevious by rememberUpdatedState(previous)
    val load by rememberUpdatedState(onLoadArticle)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val side by remember { derivedStateOf { if (g.pageX < -0.5f) 1 else if (g.pageX > 0.5f) -1 else 0 } }
        if (side == 1) nextPreview?.let { PeekPage(it, topPadding, Modifier.graphicsLayer { translationX = g.pageX + width }) }
        if (side == -1) previousPreview?.let { PeekPage(it, topPadding, Modifier.graphicsLayer { translationX = g.pageX - width }) }

        LaunchedEffect(width) {
            snapshotFlow { g.pageRequest }.filterNotNull().collect { request ->
                val towardsNext: Boolean? = when (request) {
                    is LedeGestures.PageRequest.Release -> request.turn
                    is LedeGestures.PageRequest.Turn -> request.next.takeIf { g.canSwipe(it) }
                }
                val velocity = (request as? LedeGestures.PageRequest.Release)?.velocity ?: 0f
                val destination = if (towardsNext == true) latestNext else if (towardsNext == false) latestPrevious else null
                if (towardsNext == null || destination == null) {
                    animate(g.pageX, 0f, velocity, spring(dampingRatio = 0.9f, stiffness = 500f)) { x, _ -> g.pageX = x }
                } else {
                    animate(g.pageX, if (towardsNext) -width else width, velocity, spring(dampingRatio = 1f, stiffness = 420f)) { x, _ -> g.pageX = x }
                    val before = g.currentArticle
                    g.instantChange = true
                    load(destination.articleId, destination.index)
                    withTimeoutOrNull(1500) { snapshotFlow { g.currentArticle }.first { it != before } }
                    g.pageX = 0f
                }
                g.pageRequest = null
            }
        }
    }
}

/** The next or previous article's top, as it will look when it opens. */
@Composable
private fun PeekPage(article: ArticleWithFeed, topPadding: Dp, modifier: Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        androidx.compose.runtime.CompositionLocalProvider(LocalArticleFeedIcon provides article.feed.icon) {
        Column(Modifier.padding(top = topPadding).briefHeadlinePadding()) {
            Metadata(
                feedName = article.feed.name,
                title = article.article.title,
                publishedDate = article.article.date,
                author = article.article.author,
            )
            // The start of its text, in the reading font, so the page looks like the article it
            // turns into (the full article takes its place where it stands).
            val body = remember(article.article.id) {
                val html = article.article.rawDescription
                androidx.core.text.HtmlCompat.fromHtml(html, androidx.core.text.HtmlCompat.FROM_HTML_MODE_COMPACT)
                    .toString().replace('\uFFFC', ' ').trim().take(1800)
            }
            if (body.isNotBlank()) {
                val context = androidx.compose.ui.platform.LocalContext.current
                Text(
                    body,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = me.ash.reader.infrastructure.preference.LocalReadingFonts.current.asFontFamily(context),
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}
}
