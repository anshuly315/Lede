package me.ash.reader.ui.page.home.reading


import me.ash.reader.brief.ui.isNoConnection
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.automirrored.outlined.Article

import androidx.compose.material.icons.outlined.AutoAwesome

// Brief You
import me.ash.reader.brief.reading.BriefNextArticle
import me.ash.reader.brief.reading.BriefReadingBar
import me.ash.reader.brief.reading.BriefReadingSheets
import me.ash.reader.brief.reading.BriefTopBar
import me.ash.reader.brief.reading.BriefTrackReadingProgress
import me.ash.reader.brief.reading.ImageData
import me.ash.reader.brief.reading.ReaderImageViewer
import me.ash.reader.brief.reading.briefNewspaper // Brief You
import me.ash.reader.brief.reading.briefTimeLeft
import me.ash.reader.brief.reading.rememberBriefReadingState

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding // Brief You (Lede)
import androidx.compose.foundation.layout.asPaddingValues // Brief You (Lede)
import androidx.compose.foundation.layout.statusBars // Brief You (Lede)
import androidx.compose.foundation.layout.navigationBars // Brief You (Lede)
import androidx.compose.foundation.layout.WindowInsets // Brief You (Lede)
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState // Brief You
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp // Brief You (Lede)
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.conflate
import me.ash.reader.R
import me.ash.reader.infrastructure.android.TextToSpeechManager
import me.ash.reader.infrastructure.preference.LocalPullToSwitchArticle
import me.ash.reader.infrastructure.preference.LocalReadingAutoHideToolbar
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.home.reading.tts.TtsButton
import me.ash.reader.brief.ui.openOrSay
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import me.ash.reader.brief.ai.AiTitles
import me.ash.reader.brief.ai.ArticleSummaryBox
import me.ash.reader.brief.ai.LocalTranslation
import me.ash.reader.brief.ai.SummaryBox
import me.ash.reader.brief.ai.TranslationBanner
import me.ash.reader.brief.ai.TranslationState
import me.ash.reader.brief.documents.DocumentPlace
import me.ash.reader.brief.documents.documentShown
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.player.ArticleMediaCard
import me.ash.reader.brief.player.LocalArticleExtras
import me.ash.reader.brief.reading.ArticleButtons
import me.ash.reader.brief.reading.ArticlePageTurn
import me.ash.reader.brief.reading.BriefReadAloudButton
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.reading.LocalArticleFeedIcon
import me.ash.reader.brief.reading.OnlyHeadline
import me.ash.reader.brief.reading.OpenMode
import me.ash.reader.brief.reading.SitePageView
import me.ash.reader.brief.readlater.LinkOnlyCard
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.PullAction
import me.ash.reader.brief.ui.SwipeActionChip
import me.ash.reader.brief.ui.glass.BriefGlass
import me.ash.reader.brief.ui.glass.GlassStill
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.brief.webview.YouTubePlayerCard
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.ReadingRendererPreference

private const val UPWARD = 1
private const val DOWNWARD = -1

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun ReadingPage(
    //    navController: NavHostController,
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {}, // Brief You
) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val hapticFeedback = LocalHapticFeedback.current
    val isPullToSwitchArticleEnabled = LocalPullToSwitchArticle.current.value
    // Brief You: read on the main thread, so a new article is on the page in the frame it is set
    // (collectAsStateValue reads on a background thread: a frame or more later).
    val readingUiState = viewModel.readingUiState.collectAsState().value // Brief You
    val readerState = viewModel.readerStateStateFlow.collectAsState().value // Brief You
    val boldCharacters = LocalReadingBoldCharacters.current
    val coroutineScope = rememberCoroutineScope()

    var isReaderScrollingDown by remember { mutableStateOf(false) }
    var showFullScreenImageViewer by remember { mutableStateOf(false) }
    val brief = rememberBriefReadingState(viewModel, readerState) // Brief You
    val translate = me.ash.reader.brief.ai.rememberTranslateController(brief.translation, { readerState.title }, { readerState.content.text }) // Brief You
    // Lede (25 Dec): what works on the story's words. A PDF turns from its pages to its words first, which the page has a
    // frame or two after the view model.
    val inWords: (() -> Unit) -> Unit = { run ->
        val before = readerState.content
        viewModel.withWords { if (viewModel.readerStateStateFlow.value.content === before) run() else coroutineScope.launch { repeat(2) { withFrameNanos { } }; run() } }
    }

    var currentImageData by remember { mutableStateOf(ImageData()) }
    // Lede: remember the open article, so "Reopen the last article" can bring it back on the next start.
    val ledeContext = LocalContext.current
    LaunchedEffect(readerState.articleId) {
        readerState.articleId?.let { LedeGestures.setLastArticle(ledeContext, it) }
    }

    val barsStay = me.ash.reader.brief.ui.barsStay() // Lede (audit, 25 Dec): keys and TalkBack need the buttons there
    val isShowToolBar =
        if (LocalReadingAutoHideToolbar.current.value) {
            readerState.articleId != null && (!isReaderScrollingDown || barsStay)
        } else {
            true
        }

    var showTopDivider by remember { mutableStateOf(false) }

    //    LaunchedEffect(readerState.listIndex) {
    //        readerState.listIndex?.let {
    //            navController.previousBackStackEntry?.savedStateHandle?.set("articleIndex", it)
    //        }
    //    }

    var bringToTop by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        content = { paddings ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (readerState.articleId != null) {
                    BriefTopBar( // Brief You: its own top bar
                        isShow = isShowToolBar,
                        isScrolled = showTopDivider,
                        title = readerState.title,
                        progress = { brief.progress }, // Brief You
                        timeLeft = DocumentPlace.at(remember(readerState.link, readerState.content) { documentShown(readerState.link, readerState.content) })?.let { (page, pages) -> stringResource(R.string.lede_t_document_page_n, page, pages) } ?: briefTimeLeft(brief, readerState), // Brief You
                        link = readerState.link?.let(PageStories::plainAddress),
                        onClick = { bringToTop = true },
                        navigationAction = navigationAction,
                        onNavButtonClick = onNavAction,
                        onNavigateToStylePage = { brief.showTextSheet = true }, // Brief You: quick text sheet
                        onSummarize = null, // Brief You: the AI button is in the reading bar
                        onTranslate = { inWords { translate.tap() } }, // Brief You
                        onTranslateLong = { inWords { brief.showTranslateSheet = true } }, // Brief You
                        onTranslateTo = { tag -> inWords { translate.start(tag) } }, // Brief You (Lede): a language from the menu
                        translateSelected = brief.translation.status != TranslationState.Status.Idle && brief.translation.showing, // Brief You
                        showTranslate = true, // Lede (owner, 6 Dec): Translate shows on every article; tap = your language, hold = English or another
                        pageShown = readingUiState.articleWithFeed?.takeIf { it.article.id == readerState.articleId }?.let { OpenMode.pageShown(it.article.id, it.feed) }, // Lede (21 Dec)
                        onTogglePage = readingUiState.articleWithFeed?.takeIf { it.article.id == readerState.articleId && it.article.link.startsWith("http") && !PageStories.isPaper(it.article.link) }?.let { a ->
                            { OpenMode.showing[a.article.id] = !OpenMode.pageShown(a.article.id, a.feed) }
                        },
                        onShareNewspaper = briefNewspaper(readingUiState.articleWithFeed, readerState.content.text), // Brief You
                        onLearn = { inWords { brief.showLearn = true } }, // Lede
                        readAloud = { BriefReadAloudButton(brief, viewModel, readerState) }, // Brief You (Lede): read aloud moved to the top bar
                    )
                }

                val isNextArticleAvailable = readerState.nextArticle != null
                val isPreviousArticleAvailable = readerState.previousArticle != null
                // Lede: the actions a pull on the article can do (Gestures → Article page).
                val ledeUri = LocalUriHandler.current
                // Lede (12 Dec): what a pull or a sideways swipe set to an action does. Changing article is
                // for the sideways swipes only (the page turn), so a pull never does it.
                val ledeShared = LocalSharedContent.current
                val ledeTts = viewModel.textToSpeechManager
                val ledeAccent = MaterialTheme.colorScheme.primary.toArgb()
                val ledeRun: (PullAction) -> (() -> Unit)? = { action ->
                    when (action) {
                        PullAction.Article, PullAction.Off -> null
                        PullAction.Star -> { { viewModel.updateStarredStatus(!readingUiState.isStarred) } }
                        PullAction.UnreadBack -> { { viewModel.updateReadStatus(true); onNavAction(NavigationAction.Close) } }
                        PullAction.Back -> { { onNavAction(NavigationAction.Close) } }
                        PullAction.Share -> readerState.link?.takeIf { it.isNotBlank() }?.let { url -> { ledeShared.share(context, readerState.title, url) } }
                        PullAction.Summary -> { { if (!SummaryBox.open(context, readerState.articleId)) brief.showSummary = true } } // Lede: a pull only opens it
                        PullAction.FullText -> { { viewModel.renderFullContent() } }
                        PullAction.Browser -> readerState.link?.takeIf { it.isNotBlank() }?.let { url -> { context.openOrSay { ledeUri.openUri(url) }; Unit } }
                        PullAction.Listen -> readerState.content.text?.let { {
                            // Lede: starts this article, or pauses / goes on if it is the one being read
                            when (ledeTts.stateFlow.value.takeIf { ledeTts.sourceKey == readerState.articleId }) {
                                is me.ash.reader.brief.readaloud.TextToSpeechManager.State.Reading -> ledeTts.pause()
                                is me.ash.reader.brief.readaloud.TextToSpeechManager.State.Paused -> ledeTts.resume()
                                else -> viewModel.withWords { html -> ledeTts.readHtml(html, readerState.title, readerState.articleId, ledeAccent) }
                            }
                        } }
                        PullAction.Translate -> { { inWords { translate.tap() } } }
                    }
                }
                val ledeCan: (PullAction) -> Boolean = { action -> ledeRun(action) != null }
                val ledePullIcon: (PullAction) -> ImageVector? = { action ->
                    me.ash.reader.brief.ui.gestureIcon(action)
                }
                val ledePullLabel: (PullAction, Boolean) -> String = { action, _ -> action.label } // Lede: under the pull icon
                // Lede: a sideways flick on the article (see RYWebView) opens the next or previous one.
                // Lede: the bar's next/previous and the card at the end cross-fade to the article (already
                // loaded beside the page when swiping is on).
                val turnOrLoad: (String, Int) -> Unit = { id, index ->
                    val g = LedeGestures
                    val towardsNext = when (id) { readerState.nextArticle?.articleId -> true; readerState.previousArticle?.articleId -> false; else -> null }
                    if (towardsNext != null && g.swipeAction(towardsNext) == PullAction.Article) viewModel.useNeighbour(id) // the side page's text: no wait
                    onLoadArticle(id, index)
                }
                SideEffect {
                    LedeGestures.currentArticle = readerState.articleId
                    LedeGestures.canSwipe = { next -> if (next) isNextArticleAvailable else isPreviousArticleAvailable }
                    LedeGestures.onGestureAction = { action -> ledeRun(action)?.invoke() } // Lede: a sideways swipe set to an action
                    LedeGestures.onSwipeArticle = { next ->
                        if (next && isNextArticleAvailable) readerState.nextArticle?.let { onLoadArticle(it.articleId, it.index) }
                        else if (!next && isPreviousArticleAvailable) readerState.previousArticle?.let { onLoadArticle(it.articleId, it.index) }
                    }
                }

                if (readerState.articleId != null) {
                    // Content
                    AnimatedContent(
                        targetState = readerState,
                        // Lede: only a new article or new text redraws the page; the < > neighbours found
                        // later (see refreshNeighbours) update the bar without reloading the article.
                        contentKey = { it.articleId to it.content },
                        transitionSpec = {
                            // Lede: how the article changes: a sideways swipe has already turned the page (no
                            // animation here); a pull up or down moves the pages up or down; the bar's button and
                            // the card at the end fade. The text arriving a moment later then only cross-fades.
                            // Lede (owner, 24 Dec, "loading marks" P1): fetching the full article keeps the picture and the
                            // headline where they are. The fetching page is simply there, over the old text fading away, so
                            // its shining lines show from the first moment; the text that arrives fades in over it. (Both
                            // used to slide up a fifth of the page after a blank beat, taking the headline with them.) The
                            // headline is the same in both pages, so through either change it does not flicker.
                            if (initialState.articleId == targetState.articleId &&
                                (initialState.content is ReaderState.Loading || targetState.content is ReaderState.Loading)) {
                                return@AnimatedContent if (targetState.content is ReaderState.Loading)
                                    EnterTransition.None togetherWith fadeOut(tween(160))
                                else fadeIn(tween(180)) togetherWith fadeOut(tween(90, delayMillis = 180))
                            }
                            val g = LedeGestures
                            if (initialState.articleId != targetState.articleId) {
                                val pulled = g.pullChange
                                g.pullChange = false
                                val turned = g.instantChange
                                g.instantChange = false
                                g.sidewaysArticle = if (!pulled) targetState.articleId else null
                                // The end of a page turn: the new article is already where it belongs.
                                if (turned) return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
                                // The bar's button and the card at the end (either way of switching): the page
                                // stays still and fades out, and the next article fades in rising a little from
                                // below.
                                // Brief You (Lede, owner 6 Dec): the bar's ‹ and › and the card at the end slide the
                                // articles sideways, the way the arrow points: Next comes in from the right while the
                                // current one leaves to the left; Previous the other way.
                                // Lede (owner, 21 Dec, article-buttons mock-up): the ↑ ↓ buttons change the story the way they
                                // point, quickly, as Folo does: the old story goes at once and the new one fades in, coming up
                                // from a little below (↓) or down from a little above (↑). Motion off: an instant change.
                                val ab = ArticleButtons
                                if (!pulled && (ab.verticalChange || ab.verticalTo == targetState.articleId) && (initialState.nextArticle?.articleId == targetState.articleId || initialState.previousArticle?.articleId == targetState.articleId)) {
                                    ab.verticalChange = false
                                    ab.verticalTo = targetState.articleId
                                    if (LedeMotion.factor <= 0f)
                                        return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
                                    val up = initialState.previousArticle?.articleId == targetState.articleId
                                    val rise = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                                    return@AnimatedContent (slideInVertically(rise) { h -> (h * 0.06f).toInt() * (if (up) -1 else 1) } +
                                        fadeIn(tween(240, easing = LinearOutSlowInEasing))) togetherWith fadeOut(tween(60))
                                }
                                if (!pulled) {
                                    val back = initialState.previousArticle?.articleId == targetState.articleId // Brief You
                                    val sign = if (back) -1 else 1 // Brief You
                                    val slide = tween<IntOffset>(340, easing = FastOutSlowInEasing) // Brief You
                                    return@AnimatedContent (androidx.compose.animation.slideInHorizontally(slide) { it * sign } + fadeIn(tween(LedeDuration.Quick))) togetherWith // Brief You
                                        (androidx.compose.animation.slideOutHorizontally(slide) { -it * sign / 3 } + fadeOut(tween(LedeDuration.Standard))) // Brief You
                                }
                            } else if (g.sidewaysArticle == targetState.articleId) {
                                return@AnimatedContent fadeIn(tween(LedeDuration.Quick)) togetherWith fadeOut(tween(90))
                            }
                            val direction =
                                when {
                                    initialState.nextArticle?.articleId == targetState.articleId ->
                                        UPWARD
                                    initialState.previousArticle?.articleId ==
                                        targetState.articleId -> DOWNWARD
                                    initialState.articleId == targetState.articleId -> {
                                        when (targetState.content) {
                                            is ReaderState.Description -> DOWNWARD
                                            else -> UPWARD
                                        }
                                    }

                                    else -> UPWARD
                                }
                            val exit = 100
                            val enter = exit * 2
                            (slideInVertically(
                                initialOffsetY = { (it * 0.2f * direction).toInt() },
                                animationSpec =
                                    spring(
                                        dampingRatio = .9f,
                                        stiffness = Spring.StiffnessLow,
                                        visibilityThreshold = IntOffset.VisibilityThreshold,
                                    ),
                            ) +
                                fadeIn(
                                    tween(
                                        delayMillis = exit,
                                        durationMillis = enter,
                                        easing = LinearOutSlowInEasing,
                                    )
                                )) togetherWith
                                (slideOutVertically(
                                    targetOffsetY = { (it * -0.2f * direction).toInt() },
                                    animationSpec =
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessLow,
                                            visibilityThreshold = IntOffset.VisibilityThreshold,
                                        ),
                                ) +
                                    fadeOut(
                                        tween(durationMillis = exit, easing = FastOutLinearInEasing)
                                    ))
                        },
                        label = "",
                    ) {
                        remember { it }
                            .run {
                                val state =
                                    rememberPullToLoadState(
                                        key = content,
                                        // Lede: what pulling up or down does is chosen in Gestures → Article page.
                                        // Lede (12 Dec): actions only; a pull no longer changes article.
                                        onLoadNext = ledeRun(LedeGestures.pullUp),
                                        onLoadPrevious = ledeRun(LedeGestures.pullDown),
                                    )

                                val listState =
                                    rememberSaveable(
                                        inputs = arrayOf(content),
                                        saver = LazyListState.Saver,
                                    ) {
                                        LazyListState()
                                    }

                                val scrollState = rememberScrollState()

                                val scope = rememberCoroutineScope()

                                LaunchedEffect(bringToTop) {
                                    if (bringToTop) {
                                        scope
                                            .launch {
                                                if (scrollState.value != 0) {
                                                    scrollState.animateScrollTo(0)
                                                } else if (listState.firstVisibleItemIndex != 0) {
                                                    listState.animateScrollToItem(0)
                                                }
                                            }
                                            .invokeOnCompletion { bringToTop = false }
                                    }
                                }

                                showTopDivider =
                                    snapshotFlow {
                                            scrollState.value >= 120 ||
                                                listState.firstVisibleItemIndex != 0
                                        }
                                        .collectAsStateValue(initial = false)

                                BriefTrackReadingProgress(brief, scrollState, listState) // Brief You
                                // Lede: the glass bar frosts a still copy of the page. The web view takes its own copies;
                                // with the native renderer nothing did, so the bar showed a stale or empty picture.
                                val glassView = LocalView.current
                                // Lede (25 Dec): the story is a PDF, or a notice with one, and its pages are shown, not its words.
                                val ledeDocument = remember(link, content) { documentShown(link, content) }
                                val nativeGlass = me.ash.reader.brief.ui.glass.glassActive() && BriefGlass.readingGlass &&
                                    (LocalReadingRenderer.current != ReadingRendererPreference.WebView || ledeDocument != null)
                                LaunchedEffect(readerState.articleId, nativeGlass) {
                                    if (!nativeGlass) return@LaunchedEffect
                                    launch {
                                        kotlinx.coroutines.delay(250); GlassStill.capture(glassView)
                                        kotlinx.coroutines.delay(700); GlassStill.capture(glassView)
                                    }
                                    androidx.compose.runtime.snapshotFlow {
                                        Triple(scrollState.value, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                                    }.conflate().collect {
                                        GlassStill.capture(glassView)
                                        kotlinx.coroutines.delay(90)
                                    }
                                }
                                // Lede: tapping AI opens the summary box under the headline; bring it into view.
                                LaunchedEffect(SummaryBox.openFor) {
                                    if (SummaryBox.openFor != null && SummaryBox.openFor == readerState.articleId) {
                                        if (scrollState.value != 0) scrollState.animateScrollTo(0)
                                        else if (listState.firstVisibleItemIndex != 0) listState.animateScrollToItem(0)
                                    }
                                }

                                CompositionLocalProvider(
                                    LocalTranslation provides brief.translation, // Brief You
                                    LocalArticleExtras provides brief.extras, // Brief You: its episode, video and comments link
                                    LocalArticleFeedIcon provides readingUiState.articleWithFeed?.feed?.icon, // Lede: the source line's icon
                                    LocalTextStyle provides
                                        LocalTextStyle.current.run {
                                            merge(
                                                lineHeight =
                                                    if (lineHeight.isSpecified)
                                                        (lineHeight.value *
                                                                LocalReadingTextLineHeight.current)
                                                            .sp
                                                    else TextUnit.Unspecified
                                            )
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize()
                                            .then(me.ash.reader.brief.ui.articleDragFollow(articleId)) // Lede: follows a sideways drag
                                            .then(me.ash.reader.brief.ui.glass.rememberGlassSource(reading = true)), // Brief You: what the glass bar refracts
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        // Lede (emulator, 21 Dec): the page keeps the picture of its own story; the next story's details arrive
                                        // first and swapped it on the page leaving.
                                        val ledeLive = readingUiState.articleWithFeed?.article?.takeIf { it.id == articleId }?.img
                                        val ledeKept = remember(articleId) { arrayOf<String?>(null) }
                                        if (ledeLive != null) ledeKept[0] = ledeLive
                                        val ledeOwnPicture = ledeKept[0]
                                        // Lede (owner, 21 Dec): a page saved from another app reads better in the web renderer (its own layout, tables,
                                        // embeds); stories from feeds keep the renderer picked in settings.
                                        val ledeSaved = readingUiState.articleWithFeed?.takeIf { it.article.id == articleId }?.feed?.url == ReadLater.SAVED_FEED_URL
                                        // Lede (owner, 21 Dec, mock-up "open-mode"): the site's own page instead of the reader, by the
                                        // app's or the feed's choice, or flipped from the ⋮ menu.
                                        val ledePage = readingUiState.articleWithFeed?.takeIf { it.article.id == articleId }
                                            ?.let { OpenMode.pageShown(it.article.id, it.feed) && it.article.link.startsWith("http") && !PageStories.isPaper(it.article.link) } == true
                                        SideEffect { if (readerState.articleId == articleId) OpenMode.pageNow = ledePage }
                                        if (ledePage) SitePageView(readingUiState.articleWithFeed!!.article.link, paddings)
                                        else CompositionLocalProvider(
                                            LocalReadingRenderer provides
                                                if (ledeSaved) ReadingRendererPreference.WebView else LocalReadingRenderer.current,
                                        ) {
                                        Content(
                                            modifier =
                                                Modifier.pullToLoad(
                                                    state = state,
                                                    onScroll = { f ->
                                                        if (abs(f) > 2f)
                                                            isReaderScrollingDown = f < 0f
                                                    },
                                                    enabled = isPullToSwitchArticleEnabled,
                                                    contentOffsetY = { 0 }, // Brief You (Lede): the article stays still, like Smart RSS
                                                ),
                                            contentPadding = paddings,
                                            content = (if (brief.translation.showing) brief.translation.htmlFor(LocalReadingRenderer.current == ReadingRendererPreference.WebView) else null) ?: content.text ?: "", // Brief You: the translation
                                            feedName = feedName,
                                            title = ((if (brief.translation.showing) brief.translation.title else null) ?: AiTitles.get(readerState.articleId) ?: title).toString(), // Brief You (Lede: a rewritten clickbait title)
                                            author = author,
                                            link = link,
                                            publishedDate = publishedDate,
                                            isLoading = content is ReaderState.Loading,
                                            scrollState = scrollState,
                                            listState = listState,
                                            onImageClick = { imgUrl, altText ->
                                                currentImageData = ImageData(imgUrl, altText)
                                                showFullScreenImageViewer = true
                                            },
                                            afterArticle = { if (LedeGestures.showUpNext) BriefNextArticle(if (readerState.articleId == articleId) readerState.nextArticle else nextArticle, viewModel, turnOrLoad) }, // Brief You; Lede: can be hidden
                                            afterHeadline = { // Brief You
                                                TranslationBanner(translate) // Brief You
                                                if (ledeDocument == null) LinkOnlyCard(readingUiState.articleWithFeed, onFetched = { readerState.articleId?.let { viewModel.initData(it) } }) // Lede (21 Dec): a saved link with no text says why
                                                if (ledeDocument == null) OnlyHeadline(readerState, readingUiState.articleWithFeed, plays = brief.extras?.mediaUrl != null || LedeYouTube.videoId(link) != null) { viewModel.renderFullContent() } // Lede (25 Dec)
                                                ArticleSummaryBox(readerState.articleId, readerState.title, readerState.content.text, onOpenSheet = { brief.askFirst = true; brief.showSummary = true }) // Lede: the summary under the headline; "Ask about it" opens straight to the question
                                                YouTubePlayerCard(link, picture = FeedContent.listImage(readingUiState.articleWithFeed?.article?.img, link)) // Lede: YouTube's player for YouTube feeds
                                                ArticleMediaCard(title.orEmpty(), feedName, FeedContent.listImage(readingUiState.articleWithFeed?.article?.img, link), feedIcon = readingUiState.articleWithFeed?.feed?.icon) // Brief You: its episode or video
                                            }, // Brief You
                                            fromPage = readingUiState.articleWithFeed?.takeIf { it.article.id == articleId }?.feed?.url?.let(WebFeed::isWeb) == true,
                                            document = ledeDocument,
                                            onDocumentMove = { f -> if (abs(f) > 2f) isReaderScrollingDown = f < 0f },
                                            // Lede (12 Dec): the list picture on top when the article has none of its own (not for episodes and videos, whose cards show it)
                                            listPicture = if (brief.extras?.mediaUrl == null && LedeYouTube.videoId(link) == null) FeedContent.listImage(ledeOwnPicture, link) else null, // Lede (emulator, 21 Dec): only this page's own picture; the next story's details arrive first and swapped it on the page leaving
                                        )
                                        }
                                        PullToLoadIndicator(
                                            modifier = Modifier.padding( // Brief You (Lede): from just under the top bar / above the article bar
                                                top = maxOf(paddings.calculateTopPadding(), WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp),
                                                bottom = maxOf(paddings.calculateBottomPadding(), WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 76.dp),
                                            ),
                                            state = state,
                                            canLoadPrevious = ledeCan(LedeGestures.pullDown),
                                            canLoadNext = ledeCan(LedeGestures.pullUp),
                                            pulledDownIcon = ledePullIcon(LedeGestures.pullDown),
                                            pulledUpIcon = ledePullIcon(LedeGestures.pullUp),
                                            pulledDownLabel = ledePullLabel(LedeGestures.pullDown, false), // Lede
                                            pulledUpLabel = ledePullLabel(LedeGestures.pullUp, true), // Lede
                                        )
                                    }
                                }
                            }
                    }
                }
                // Lede: the page turn: the next or previous article beside the one being dragged.
                if (readerState.articleId != null) {
                    ArticlePageTurn(
                        viewModel = viewModel,
                        next = readerState.nextArticle.takeIf { isNextArticleAvailable },
                        previous = readerState.previousArticle.takeIf { isPreviousArticleAvailable },
                        contentPadding = paddings,
                        onLoadArticle = onLoadArticle,
                    )
                }
                // Lede (12 Dec): the chip at the side while a swipe set to an action is dragged.
                if (readerState.articleId != null) SwipeActionChip()
                // Bottom Bar
                if (readerState.articleId != null) {
                    // Brief You: Brief You's reading bar (star, AI, next, read aloud, full content).
                    BriefReadingBar(brief, viewModel, readingUiState, readerState, isShowToolBar, turnOrLoad, onNavigateToAiSettings)
                }
            }
        },
    )
    BriefReadingSheets(brief, viewModel, readerState, onNavigateToStylePage) // Brief You
    if (showFullScreenImageViewer) {

        ReaderImageViewer(
            imageData = currentImageData,
            onDownloadImage = {
                viewModel.downloadImage(
                    it,
                    onSuccess = { context.showToast(localResources.getString(R.string.image_saved)) },
                    // Lede (audit, 26 Dec, F104): the failure was thrown on purpose here, which closed the app
                    onFailure = { context.showToast(localResources.getString(if (it.isNoConnection()) R.string.lede_t_picture_not_saved_offline else R.string.lede_t_picture_not_saved)) },
                )
            },
            onDismissRequest = { showFullScreenImageViewer = false },
        )
    }
}
