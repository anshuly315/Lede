package me.ash.reader.brief.documents

import me.ash.reader.ui.page.adaptive.ReaderState
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.reading.Notice
import me.ash.reader.brief.reading.NoticeFacts
import me.ash.reader.brief.reading.NoticePapers
import me.ash.reader.brief.ui.articleFlick
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.ui.component.reader.LocalTextContentWidth

/** The document whose pages stand for the story at [link] in its [content], if there is one. */
fun documentShown(link: String?, content: ReaderState.ContentState): String? = when (content) {
    is ReaderState.Description -> Notice.documentOf(link, content.text)
    // A PDF's full text is its words; a notice's own page may still be little more than its paper.
    is ReaderState.FullContent -> if (link != null && PageStories.isPaper(link)) null else Notice.documentOf(link, content.text)
    else -> null
}

/** Where the reader is in the document of the open story, for the page's top bar ("Page 3 of 12"). */
object DocumentPlace {
    private var of by mutableStateOf<Pair<String, Pair<Int, Int>>?>(null)

    fun at(link: String?): Pair<Int, Int>? = of?.takeIf { it.first == link }?.second

    internal fun set(link: String, page: Int, pages: Int) { of = link to (page to pages) }

    internal fun clear(link: String) { if (of?.first == link) of = null }
}

/**
 * Lede (owner, 25 Dec: "if its a pdf, open as a pdf document viewer"): a story that is a document. Its headline and what
 * its list said of it, then the document's own pages; the next story's card after the last one.
 */
@Composable
fun DocumentStory(
    link: String,
    title: String,
    html: String,
    state: LazyListState,
    contentPadding: PaddingValues,
    onMove: (Float) -> Unit,
    modifier: Modifier = Modifier,
    headline: @Composable () -> Unit,
    afterHeadline: (@Composable () -> Unit)? = null,
    afterArticle: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val holder = rememberDocument(link, title)
    val pages = remember(state) { PagesState(state) }
    val notice = remember(html) { Notice.of(html) }
    val words = remember(html, link) { Notice.wordsBeside(html, link) }
    val open = holder.open
    LaunchedEffect(open, link) {
        if (open != null) snapshotFlow { if (state.firstVisibleItemIndex == 0) null else pages.page }.collect { page ->
            if (page == null) DocumentPlace.clear(link) else DocumentPlace.set(link, page + 1, open.document.shapes.size)
        }
    }
    DisposableEffect(link) { onDispose { DocumentPlace.clear(link) } }
    fun fullScreen(find: Boolean) = DocumentActivity.open(context, link, title, page = pages.page, find = find)
    DocumentPages(
        document = open?.document, state = pages, contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
        modifier = modifier.articleFlick(), dark = darkPages(), onMove = onMove,
        header = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = LocalTextContentWidth.current)) {
                    Spacer(Modifier.height(64.dp + contentPadding.calculateTopPadding()))
                    headline()
                    afterHeadline?.invoke()
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = LocalReadingTextHorizontalPadding.current.dp).padding(top = 12.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (words.isNotEmpty()) Text(words, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        NoticeFacts(notice?.facts.orEmpty())
                        // The document itself is right below.
                        NoticePapers(notice?.papers.orEmpty().filter { PageStories.plainAddress(it.link) != PageStories.plainAddress(link) }, title)
                        if (open == null) DocumentStatus(holder, Modifier.padding(vertical = 8.dp))
                        else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                pluralStringResource(R.plurals.lede_t_document_pages, open.document.shapes.size, open.document.shapes.size) + " · " + Formatter.formatShortFileSize(context, open.file.length()),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                            )
                            DocumentTools(holder, onFind = { fullScreen(true) }, onFullScreen = { fullScreen(false) })
                        }
                    }
                }
            }
        },
        footer = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = LocalTextContentWidth.current)) { afterArticle?.invoke() }
                Spacer(Modifier.height(128.dp))
            }
        },
    )
}
