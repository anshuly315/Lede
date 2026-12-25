package me.ash.reader.ui.page.home.reading

import me.ash.reader.brief.reading.articleTwoFingerTheme
import me.ash.reader.brief.reading.articlePinchText
import me.ash.reader.brief.motion.stepIn // Brief You (Lede)
import me.ash.reader.brief.ui.articleFlick
import androidx.compose.foundation.ScrollState
import me.ash.reader.brief.reading.extractReferer // Brief You
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import java.util.Date
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.LocalReadingSubheadUpperCase
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.Reader
// Brief You: its own web view, and the article's picture, length and alignment.
import me.ash.reader.brief.reading.BriefArticleHero
import me.ash.reader.brief.reading.briefHeadlinePadding
import me.ash.reader.brief.reading.rememberBriefArticle
import me.ash.reader.brief.webview.RYWebView
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.ext.roundClick
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import me.ash.reader.brief.reading.FetchingBody
import me.ash.reader.brief.reading.HeadlineHeld
import me.ash.reader.brief.reading.LocalArticleFetching
import me.ash.reader.brief.documents.DocumentActivity
import me.ash.reader.brief.documents.DocumentStory
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.reading.Notice
import me.ash.reader.brief.reading.NoticeFacts
import me.ash.reader.brief.reading.NoticePapers
import me.ash.reader.brief.reading.ReaderHero
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Content(
    modifier: Modifier = Modifier,
    content: String,
    feedName: String,
    title: String,
    author: String? = null,
    link: String? = null,
    publishedDate: Date,
    scrollState: ScrollState,
    listState: LazyListState,
    isLoading: Boolean,
    contentPadding: PaddingValues = PaddingValues(),
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    afterArticle: (@Composable () -> Unit)? = null, // Brief You: the next article card
    afterHeadline: (@Composable () -> Unit)? = null, // Brief You: the translation banner
    listPicture: String? = null, // Lede: the story's list picture, shown on top when the article doesn't start with one
    /** Lede (25 Dec): the story comes from a page Lede reads as a feed. */
    fromPage: Boolean = false,
    /** Lede (25 Dec): the PDF whose pages are shown in place of the story's words (see [DocumentStory]). */
    document: String? = null,
    onDocumentMove: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val subheadUpperCase = LocalReadingSubheadUpperCase.current
    val renderer = LocalReadingRenderer.current

    val textContentWidth = LocalTextContentWidth.current
    val maxWidthModifier = Modifier.widthIn(max = textContentWidth)
    val uriHandler = LocalUriHandler.current
    // Lede (owner, 25 Dec, "show in appropriate layout for them"): a notice's facts and papers have a layout of their own, and
    // a notice whose list shows no picture gets none: the first one on its page is the site's own sign.
    val notice = androidx.compose.runtime.remember(content) { Notice.of(content) }
    val words = notice?.rest ?: content
    val quiet = (fromPage || notice != null || document != null) && listPicture.isNullOrBlank()
    val storyKey = link ?: title
    val heading = androidx.compose.runtime.remember(title, words, quiet, isLoading) {
        (if (isLoading) HeadlineHeld.headingFor(storyKey) else null) ?: if (quiet) Notice.heading(title, words) else title
    }
    val told = rememberBriefArticle(words) // Brief You: picture on top, actual length
    val brief = if (quiet) told.copy(hero = null, body = words, minutes = told.minutes.takeUnless { document != null }) else told
    // Lede (12 Dec): the list picture flies to the top as a story opens; when the article itself
    // doesn't start with a picture, that picture stays on top instead of vanishing.
    // Lede (owner, 21 Dec, note 28): when the article has the list picture further down (a captioned photo under the
    // headline), it moves to the top with its caption and shows once.
    // Lede (owner, 21 Dec): with the full article fetched, the page's first picture is often not the story's picture
    // (a logo, an author's portrait, a thin banner), and the top picture went thin, cropped or missing. The story's
    // list picture stays on top through both versions: a different first picture goes back into the text, and a
    // list picture the page only names (in a link or a hidden tag) without drawing it is shown on top.
    val FC = FeedContent
    // Lede (owner, 21 Dec): a saved page's list picture is only its share picture (sometimes an advert); the story's
    // own first picture wins there.
    val ownIsStory = brief.hero != null && (listPicture.isNullOrBlank() || FC.samePicture(brief.hero, listPicture) ||
        ReadLater.isSavedName(feedName))
    val textBody = if (brief.hero != null && !ownIsStory) words else brief.body
    val lifted = if (!ownIsStory) androidx.compose.runtime.remember(listPicture, textBody) { FC.liftListPicture(listPicture, textBody) } else null
    val fallback = if (!ownIsStory && lifted == null) androidx.compose.runtime.remember(listPicture, textBody) {
        FC.heroFallback(listPicture, textBody) ?: listPicture?.takeIf { it.isNotBlank() && !FC.drawsPicture(it, textBody) }
    } else null
    // Nothing better: the page's own first picture, as before.
    val keepOwn = !ownIsStory && lifted == null && fallback == null && brief.hero != null
    val hero = if (ownIsStory || keepOwn) brief.hero else lifted?.hero ?: fallback
    val articleBody = if (ownIsStory || keepOwn) brief.body else lifted?.body ?: textBody

    // Brief You (Lede, #27): how far the article has scrolled, for the picture's drift.
    val heroScroll: () -> Float =
        if (isLoading) { { 0f } } // Lede (24 Dec): the fetching page starts at its top, wherever the text had been scrolled to
        else if (renderer == ReadingRendererPreference.WebView) { { scrollState.value.toFloat() } } // Brief You
        else { { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 100000f } } // Brief You
    // Lede (owner, 21 Dec, design round 3, board 7): on a phone in Classic or E-ink the picture runs edge to edge from
    // the very top of the page, under the top bar's buttons; the bar is told, so it fades instead of covering it.
    ReaderHero.init(context)
    // Lede (owner, 21 Dec): Classic's "Top picture edge to edge" off keeps it inside the margins (E-ink always bleeds).
    val bleed = hero != null && me.ash.reader.brief.reading.editionLook() && // Lede (24 Dec): while fetching too, the picture stays
        (BriefStyle.paper || ReaderHero.edgeToEdge) &&
        LocalLedeWindow.current.isCompact && !LedeListAlone.twoPanes
    // Owner, 21 Dec: in E-ink the picture starts below the top bar (edge to edge still); the bar fading over a grey
    // picture looked wrong there. Classic keeps its buttons over the picture.
    ReaderHero.init(context)
    val under = bleed && !BriefStyle.paper && ReaderHero.behindBar
    if (under) DisposableEffect(Unit) {
        ReaderHero.enter()
        onDispose { ReaderHero.leave() }
    }
    val topGap = if (under) 0.dp else 64.dp
    // Lede (owner, 24 Dec, "loading marks" P1): the headline stays put while the full article is fetched. Each state of
    // a story is a page of its own, and a newly drawn headline slides in; the fetching page drawn over a story already
    // showing, and the page after it, leave that out (see [HeadlineHeld]). The reading time stays as it was too.
    val held = androidx.compose.runtime.remember(storyKey) { HeadlineHeld.stays(storyKey, isLoading) }
    DisposableEffect(storyKey, isLoading) {
        HeadlineHeld.enter(storyKey, isLoading)
        onDispose { HeadlineHeld.leave(storyKey, isLoading) }
    }
    if (!isLoading) androidx.compose.runtime.SideEffect { HeadlineHeld.noteMinutes(storyKey, brief.minutes); HeadlineHeld.noteHeading(storyKey, heading) }
    val headline =
        @Composable {
            Column(modifier = Modifier.then(maxWidthModifier)) { // Lede: the picture sits outside the text's side padding
            if (bleed) hero?.let { BriefArticleHero(it, title, onImageClick, scrolled = heroScroll, bleed = true) }
            Column(modifier = Modifier.briefHeadlinePadding()) { // Brief You
                if (!bleed) hero?.let { BriefArticleHero(it, title, onImageClick, scrolled = heroScroll) } // Brief You (Lede): the picture drifts as you read
                // Lede (owner, 21 Dec, later): no caption under the top picture; pictures inside the article keep theirs.
                DisableSelection {
                    Box(if (held) Modifier else Modifier.stepIn(0, title)) { // Brief You (Lede): the article arrives in steps
                    Metadata(
                        feedName = ReadLater.shownSource(feedName, link), // Lede: a saved page names its site
                        title = heading,
                        author = author,
                        publishedDate = publishedDate,
                        readingMinutes = if (isLoading) HeadlineHeld.minutesFor(storyKey) else brief.minutes, // Brief You
                        compact = quiet,
                        // Lede: tapping the headline does nothing; the original opens only from Open in browser.
                    )
                    } // Brief You (Lede): stepIn
                }
            }
            } // Lede: the outer column
        }

    if (isLoading) {
        // Brief You (Lede, #25): the article's shape shines while it loads. Lede (owner, 24 Dec, "loading marks" P1): the
        // picture and the headline stay where they were (laid out exactly as below), the rule under the headline travels,
        // and only the text's place is taken by shining lines. The cards between headline and text (translation, the
        // summary, a player) wait for the text: drawing them here would start their work a second time.
        androidx.compose.runtime.CompositionLocalProvider(LocalArticleFetching provides true) {
            Column(
                modifier = Modifier.padding(top = if (under) 0.dp else contentPadding.calculateTopPadding()).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.then(maxWidthModifier)) {
                    Spacer(modifier = Modifier.height(topGap))
                    headline()
                    FetchingBody(Modifier.padding(horizontal = me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding.current.dp).padding(top = 20.dp))
                }
            }
        }
    } else if (document != null) {
        DocumentStory(
            link = document, title = title, html = content, state = listState, contentPadding = contentPadding, onMove = onDocumentMove,
            modifier = modifier, headline = headline, afterHeadline = afterHeadline, afterArticle = afterArticle,
        )
    } else {
        val beside = Modifier.padding(horizontal = me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding.current.dp).padding(top = 14.dp)

        when (renderer) {
            ReadingRendererPreference.WebView -> {
                Column(
                    modifier =
                        modifier
                            .padding(top = if (under) 0.dp else contentPadding.calculateTopPadding())
                            .fillMaxSize() // Brief You: no scroll bar (progress is in the top bar)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().articleTwoFingerTheme().articlePinchText().articleFlick().verticalScroll(scrollState), // Lede: flick between articles
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(modifier = Modifier.then(maxWidthModifier)) {
                            // Top bar height
                            Spacer(modifier = Modifier.height(topGap))
                            // padding
                            headline()
                            afterHeadline?.invoke() // Brief You
                            NoticeFacts(notice?.facts.orEmpty(), beside)

                            if (articleBody.isNotBlank()) RYWebView(
                                modifier = Modifier.fillMaxSize().stepIn(1, title), // Brief You (Lede): the text steps in after the headline
                                content = articleBody, // Brief You (Lede, 21 Dec: without the lifted picture)
                                baseUrl = link, // Brief You
                                refererDomain = link.extractReferer(), // Brief You: a real address (#1347)
                                onImageClick = onImageClick,
                                scrolling = { scrollState.isScrollInProgress }, // Brief You: loading shapes hold still meanwhile
                            )
                            NoticePapers(notice?.papers.orEmpty(), title, beside)
                            afterArticle?.invoke() // Brief You
                            Spacer(modifier = Modifier.height(128.dp))
                            Spacer(
                                modifier = Modifier.height(contentPadding.calculateBottomPadding())
                            )
                        }
                    }
                }
            }

            ReadingRendererPreference.NativeComponent -> {
                SelectionContainer {
                    LazyColumn(
                        modifier = modifier.fillMaxSize().articleTwoFingerTheme().articlePinchText().articleFlick(), // Brief You: no scroll bar; Lede: flick between articles
                        state = listState,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item {
                            // Top bar height
                            Spacer(modifier = Modifier.height(topGap))
                            // padding
                            Spacer(modifier = Modifier.height(if (under) 0.dp else contentPadding.calculateTopPadding()))
                            headline()
                            afterHeadline?.invoke() // Brief You
                            NoticeFacts(notice?.facts.orEmpty(), beside.then(maxWidthModifier))
                        }

                        if (articleBody.isNotBlank()) Reader(
                            context = context,
                            subheadUpperCase = subheadUpperCase.value,
                            link = link ?: "",
                            content = articleBody, // Brief You (Lede, 21 Dec: without the lifted picture)
                            onImageClick = onImageClick,
                            onLinkClick = { if (!DocumentActivity.opens(context, it)) uriHandler.openUri(it) },
                        )

                        if (!notice?.papers.isNullOrEmpty()) item { NoticePapers(notice.papers, title, beside.then(maxWidthModifier)) }
                        afterArticle?.let { item { it() } } // Brief You

                        item {
                            Spacer(modifier = Modifier.height(128.dp))
                            Spacer(
                                modifier = Modifier.height(contentPadding.calculateBottomPadding())
                            )
                        }
                    }
                }
            }
        }
    }
}
