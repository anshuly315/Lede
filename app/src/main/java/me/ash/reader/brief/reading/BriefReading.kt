package me.ash.reader.brief.reading

import kotlinx.coroutines.flow.first
import me.ash.reader.brief.stats.ReadingStats
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import kotlin.math.ceil
import me.ash.reader.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.list.BriefListViewModel
import me.ash.reader.brief.ai.SummaryRequest
import me.ash.reader.brief.ai.SummarySheet
import me.ash.reader.brief.feeds.FeedAccent
import me.ash.reader.brief.readaloud.ReadAloudSpeedSheet
import me.ash.reader.brief.readaloud.TextToSpeechManager
import me.ash.reader.brief.readaloud.TtsButton
import me.ash.reader.brief.ui.LocalWebViewColorScheme
import me.ash.reader.brief.ui.animateColorScheme
import me.ash.reader.brief.ui.pictureColorScheme
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.home.reading.ReadingPage
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.adaptive.ReadingUiState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.ash.reader.brief.ai.AiActions
import me.ash.reader.brief.ai.LearnScreen
import me.ash.reader.brief.ai.SummaryBox
import me.ash.reader.brief.ai.TranslateLanguageSheet
import me.ash.reader.brief.ai.TranslationState
import me.ash.reader.brief.list.LedePaper
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.readaloud.LocalReadAloudActiveColor
import me.ash.reader.brief.readaloud.LocalReadAloudButtonSize
import me.ash.reader.brief.share.LocalNewspaperMaker
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.domain.model.article.ArticleWithFeed

/*
 * Brief You's additions to Read You's reading page (ReadingPage), kept here so Read You's file
 * only needs a few calls: the picture's colours, reading progress and time left, the quick text
 * sheet, the AI summary, read aloud (with pause, speed and the media notification), the next
 * article card and Brief You's reading bar.
 */

/**
 * The reading page in colours from the article's picture (like music apps with album art): the
 * whole page, bars and sheets included, uses a Material scheme made from the picture's main
 * colour. Articles without a picture (or with a grey one) keep the app's colours. The page opens
 * in the app's colours and fades into the picture's as soon as they're known; the article's web
 * view takes them straight away.
 */
@Composable
fun BriefReadingTheme(viewModel: ArticleListReaderViewModel, content: @Composable () -> Unit) {
    val context = LocalContext.current
    // Read on the main thread (collectAsStateValue reads on a background thread, so a new article
    // reached the colours a frame or more after the page).
    val readingUiState by viewModel.readingUiState.collectAsState()
    val readerState by viewModel.readerStateStateFlow.collectAsState()
    val article = readingUiState.articleWithFeed?.article
    val html = readerState.content.text
    val pictureUrl =
        remember(article?.id, article?.img, html) {
            FeedContent.listImage(article?.img, article?.link)?.takeIf { it.isNotBlank() }
                ?: html?.let { FeedContent.prepared(it).hero }
        }.takeIf { BriefStyle.pictureColors && !BriefStyle.paper } // Lede: off (and E-ink) keeps the app's colours
    // Known already (worked out when the row was pressed, or earlier): used from the first frame,
    // without fading to it. Only a colour that is still being worked out fades in when it arrives.
    val known = remember(pictureUrl) { pictureUrl?.let { FeedAccent.knownPictureColor(it) } }
    val instant = known?.first == true
    var seed by remember(pictureUrl) { mutableStateOf(known?.second?.let { Color(it) }) }
    LaunchedEffect(pictureUrl) {
        PerfLog.note( // Nightly stutter log
            when {
                pictureUrl == null -> "reading colours: no picture (app colours; article ${if (article == null) "not there yet" else "there"}, text ${html?.length ?: "not there yet"})"
                instant -> "reading colours: picture colour known, used at once"
                else -> "reading colours: picture colour not known yet, will fade in"
            }
        )
        if (pictureUrl == null || instant) return@LaunchedEffect
        seed = FeedAccent.pictureColor(context, pictureUrl)?.let { Color(it) }
    }
    val isDark = LocalDarkTheme.current.isDarkTheme()
    val isAmoled = isDark && LocalAmoledDarkTheme.current.value
    val pictureSeed = seed
    // Lede: the article's day look (Warm / Gray): its feed's own (View menu), else the app's.
    val ledeFeed = readingUiState.articleWithFeed?.feed
    ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val ledeLookVersion = ListLook.version
    val articleTheme = ListLook.themeForArticle(ledeFeed?.id, ledeFeed?.groupId)
    LedePaper.reading = articleTheme
    val scheme =
        remember(pictureSeed, isDark, isAmoled, articleTheme) {
            pictureSeed?.let { pictureColorScheme(it, isDark, isAmoled) }
        }
    val appScheme = MaterialTheme.colorScheme
    val ownScheme = // Lede: the feed's own theme differs from the app's
        remember(articleTheme, LedePaper.untinted, isDark) {
            val base = LedePaper.untinted
            if (base == null || isDark || BriefStyle.paper || articleTheme == ListLook.theme(null)) null
            else with(LedePaper) { base.tinted(articleTheme) }
        }
    val target = scheme ?: ownScheme ?: appScheme
    // A picture colour arriving after the article was handed to its web view: the screen around
    // the article still fades into it, but the article itself keeps the colours it opened with.
    // Restyling it made the web view repaint the whole article (100-240 ms frames on long ones).
    val pageScheme = remember(article?.id, pictureUrl, isDark, isAmoled) { arrayOfNulls<ColorScheme>(1) }
    if (pageScheme[0] == null && html != null && pictureUrl != null && !instant && pictureSeed == null) {
        pageScheme[0] = target
        PerfLog.note("reading colours: article keeps the colours it opened with") // Nightly stutter log
    }
    CompositionLocalProvider(LocalWebViewColorScheme provides (pageScheme[0] ?: target)) {
        MaterialTheme(colorScheme = if (instant) target else animateColorScheme(target), content = content)
    }
}

/** Brief You's state on the reading page. */
@Stable
class BriefReadingState internal constructor() {
    /** How far the article is scrolled, 0 to 1. */
    var progress by mutableFloatStateOf(0f)
        internal set

    /** The open article's episode, video and comments link, once loaded. */
    var extras by mutableStateOf<me.ash.reader.brief.media.ArticleExtras?>(null)
        internal set

    var showSummary by mutableStateOf(false)
    /** Lede: the sheet was opened from the box's "Ask about it": straight to the question box. */
    var askFirst by mutableStateOf(false)
    var showTextSheet by mutableStateOf(false)
    var showTranslateSheet by mutableStateOf(false)
    var showLearn by mutableStateOf(false) // Lede: Learn a language
    /** Lede: the AI action to run under the summary when the sheet was opened by Auto AI action. */
    var autoAction by mutableStateOf<me.ash.reader.brief.ai.AiAction?>(null)
    /** Lede: the article Auto AI action last ran for (so it runs once per article). */
    var autoDoneFor: String? = null

    /** Translating the article being read (see [TranslationState]). */
    val translation = TranslationState()
    internal var showSpeedSheet by mutableStateOf(false)
}

/**
 * Brief You's state for the article being read. Closing the article (going back, or opening
 * another one) stops it being read aloud; not when the screen is only being rebuilt (rotation,
 * theme change), and not when you leave the app. A new article starts unscrolled.
 */
@Composable
fun rememberBriefReadingState(
    viewModel: ArticleListReaderViewModel,
    readerState: ReaderState,
): BriefReadingState {
    val context = LocalContext.current
    val state = remember { BriefReadingState() }
    val tts = viewModel.textToSpeechManager
    val articleId = readerState.articleId
    // Lede (from Brief You 50b7750): read aloud carries on after the article is closed; the now playing
    // pill and the notification control it, and swiping the pill away stops it.
    // Full content on or off changes the text under a translation: start over from the original.
    LaunchedEffect(readerState.content.text) {
        val made = state.translation.source
        if (made != null && made != readerState.content.text) state.translation.reset()
    }
    LaunchedEffect(articleId) {
        state.progress = 0f
        state.translation.reset() // a new article starts in its own language
    }
    // The article's podcast episode, video and comments link (see ArticleMedia).
    LaunchedEffect(articleId) {
        state.extras = null
        if (articleId == null) return@LaunchedEffect
        val picture =
            kotlinx.coroutines.withTimeoutOrNull(2_000) {
                viewModel.readingUiState.first { it.articleWithFeed?.article?.id == articleId }
            }?.articleWithFeed?.article?.img
        state.extras = ArticleMedia.of(articleId, picture)
    }
    TrackReadingStats(articleId, readerState.feedName)
    return state
}

/**
 * Reading stats: the article counts as read once it's opened, and the time it's on screen (with
 * the app in front) is added up, written every few seconds and when the article closes.
 */
@Composable
private fun TrackReadingStats(articleId: String?, feedName: String) {
    if (articleId == null) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(articleId) {
        ReadingStats.articleOpened(context, articleId, feedName)
        var pending = 0L
        try {
            while (true) {
                kotlinx.coroutines.delay(1_000)
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    pending++
                }
                if (pending >= ReadingStats.FLUSH_SECONDS) {
                    ReadingStats.addReadingTime(context, pending)
                    pending = 0
                }
            }
        } finally {
            // The article closed (or another one opened): keep the last few seconds too.
            ReadingStats.addReadingTime(context, pending)
        }
    }
}

/** "4 min left" (or "Almost done") once the article is scrolled, for the top bar. */
@Composable
fun briefTimeLeft(state: BriefReadingState, readerState: ReaderState): String? {
    val totalMinutes =
        remember(readerState.content.text) {
            readerState.content.text?.let { FeedContent.prepared(it).minutes } ?: 1
        }
    val progress = state.progress
    if (progress < 0.01f) return null
    val left = ceil(totalMinutes * (1f - progress)).toInt()
    return if (left <= 0) stringResource(R.string.reading_almost_done)
    else stringResource(R.string.reading_time_left, left)
}

/** Follows how far the article is scrolled (exactly, unlike read aloud's position). */
@Composable
fun BriefTrackReadingProgress(
    state: BriefReadingState,
    scrollState: ScrollState,
    listState: LazyListState,
) {
    LaunchedEffect(scrollState, listState) {
        snapshotFlow {
                val max = scrollState.maxValue
                if (max in 1 until Int.MAX_VALUE) {
                    scrollState.value.toFloat() / max
                } else {
                    val info = listState.layoutInfo
                    val total = info.totalItemsCount
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    if (
                        total <= 1 ||
                            listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                    )
                        0f
                    else (last + 1).toFloat() / total
                }
            }
            .collect { state.progress = it.coerceIn(0f, 1f) }
    }
}

/**
 * At the end of an article: the next one in a card (tap it to go there), or "You're all caught
 * up". [next] is this article's own next one (not the page's, which changes while it slides away).
 */
@Composable
fun BriefNextArticle(
    next: ReaderState.PrefetchResult?,
    @Suppress("UNUSED_PARAMETER") viewModel: ArticleListReaderViewModel,
    onLoadArticle: (String, Int) -> Unit,
    briefViewModel: BriefListViewModel = hiltViewModel(),
) {
    NextArticleCard(
        nextId = next?.articleId,
        load = briefViewModel::previewArticle,
        onNext = { next?.let { (id, index) -> onLoadArticle(id, index) } },
    )
}

/** Brief You's reading bar, in place of Read You's bottom bar. */
@Composable
fun BriefReadingBar(
    state: BriefReadingState,
    viewModel: ArticleListReaderViewModel,
    readingUiState: ReadingUiState,
    readerState: ReaderState,
    isShow: Boolean,
    onLoadArticle: (String, Int) -> Unit,
    onNavigateToAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val coroutineScope = rememberCoroutineScope()
    // Opens links the way chosen in the settings ("open links in").
    val uriHandler = LocalUriHandler.current
    val boldCharacters = LocalReadingBoldCharacters.current
    val tts = viewModel.textToSpeechManager
    // The media notification takes the page's colour (from the article's picture when it has one).
    val pageAccent = (LocalWebViewColorScheme.current ?: MaterialTheme.colorScheme).primary.toArgb()
    val startReadAloud: () -> Unit = {
        readerState.content.text?.let { html ->
            tts.readHtml(html, readerState.title, readerState.articleId, pageAccent)
        }
    }
    BottomBar(
        isShow = isShow,
        isUnread = readingUiState.isUnread,
        isStarred = readingUiState.isStarred,
        isNextArticleAvailable = readerState.nextArticle != null,
        isPreviousArticleAvailable = readerState.previousArticle != null,
        isFullContent =
            readerState.content is ReaderState.FullContent ||
                readerState.content is ReaderState.Error,
        // Lede (owner, 24 Dec, loading marks A): the page button writes its lines while the full article is fetched, and
        // while a saved page is loaded again through the hidden browser.
        isFetching = readerState.articleId != null &&
            (readerState.content is ReaderState.Loading || me.ash.reader.brief.readlater.SavedReload.busy[readerState.articleId] == true),
        isBoldCharacters = boldCharacters.value,
        onUnread = {
            viewModel.updateReadStatus(it)
            // The long press on the star has no visible result, so say what it did.
            context.showToast(
                localResources.getString(
                    if (it) R.string.reading_marked_unread else R.string.reading_marked_read
                )
            )
        },
        onStarred = { viewModel.updateStarredStatus(it) },
        onNextArticle = { readerState.nextArticle?.let { (id, index) -> onLoadArticle(id, index) } },
        onPreviousArticle = {
            readerState.previousArticle?.let { (id, index) -> onLoadArticle(id, index) }
        },
        onOpenAiSettings = onNavigateToAiSettings,
        // Long press on full content: the article on its website, in the browser chosen in settings.
        onOpenInBrowser = {
            readerState.link
                ?.takeIf { it.isNotBlank() }
                ?.let { uriHandler.openUri(it) }
        },
        onFullContent = {
            if (it) viewModel.renderFullContent() else viewModel.renderDescriptionContent()
        },
        onBoldCharacters = { (!boldCharacters).put(context, coroutineScope) },
        onSummarize = { if (!SummaryBox.toggle(context, readerState.articleId)) state.showSummary = true }, // Lede: the box under the headline, like Smart RSS
        // The same button as the top bar's: tap to read, pause or go on.
        onReadAloud = {
            when (tts.stateFlow.value.takeIf { tts.sourceKey == readerState.articleId }) {
                is TextToSpeechManager.State.Reading -> tts.pause()
                is TextToSpeechManager.State.Paused -> tts.resume()
                TextToSpeechManager.State.Preparing -> Unit
                else -> startReadAloud()
            }
        },
        readAloudState = {
            val any = tts.stateFlow.collectAsStateValue()
            if (tts.sourceKey == readerState.articleId) any else TextToSpeechManager.State.Idle
        },
        onReadAloudStop = { tts.stop() },
        onReadAloudSpeed = { state.showSpeedSheet = true },
    )
}

/**
 * Lede (owner, 6 Dec): the article's read aloud button, now in the top bar left of Translate (it was in
 * the reading bar). Tap reads or pauses; while reading, a ring shows how far it has read and a long press
 * opens the speed; paused, a long press stops.
 */
@Composable
fun BriefReadAloudButton(
    state: BriefReadingState,
    viewModel: ArticleListReaderViewModel,
    readerState: ReaderState,
) {
    val context = LocalContext.current
    val tts = viewModel.textToSpeechManager
    val pageAccent = (LocalWebViewColorScheme.current ?: MaterialTheme.colorScheme).primary.toArgb()
    val startReadAloud: () -> Unit = {
        readerState.content.text?.let { html ->
            tts.readHtml(html, readerState.title, readerState.articleId, pageAccent)
        }
    }
    // Lede (owner, 21 Dec): the grey disc is the track of the progress ring, so it shows only while this article is
    // being read aloud (or paused); at rest the button is plain like the others in the bar.
    val ledeTts = tts.stateFlow.collectAsStateValue()
    val ledeActive = tts.sourceKey == readerState.articleId &&
        (ledeTts is TextToSpeechManager.State.Reading || ledeTts is TextToSpeechManager.State.Paused || ledeTts == TextToSpeechManager.State.Preparing)
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .size(40.dp)
            .clip(CircleShape)
            .then(if (ledeActive) Modifier.background(MaterialTheme.colorScheme.surfaceContainer) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalReadAloudActiveColor provides MaterialTheme.colorScheme.primary,
            LocalReadAloudButtonSize provides 40.dp,
        ) {
            // Only this article's reading: a summary being read aloud shows as not reading here,
            // and tapping starts the article instead.
            val ttsAny = tts.stateFlow.collectAsStateValue()
            val ttsState =
                if (ttsAny is TextToSpeechManager.State.Error || tts.sourceKey == readerState.articleId)
                    ttsAny
                else TextToSpeechManager.State.Idle
            TtsButton(
                onClick = {
                    when (it) {
                        TextToSpeechManager.State.Error ->
                            context.showToast("TextToSpeech initialization failed")
                        TextToSpeechManager.State.Idle -> startReadAloud()
                        is TextToSpeechManager.State.Reading -> tts.pause()
                        is TextToSpeechManager.State.Paused -> tts.resume()
                        TextToSpeechManager.State.Preparing -> {
                            /* no-op */
                        }
                    }
                },
                state = ttsState,
                onStop = { tts.stop() },
                onSpeed = { state.showSpeedSheet = true },
            )
                }
    }
}

/** The reading page's sheets: AI summary, read aloud speed and the quick text settings. */
@Composable
fun BriefReadingSheets(
    state: BriefReadingState,
    viewModel: ArticleListReaderViewModel,
    readerState: ReaderState,
    onNavigateToStylePage: () -> Unit,
) {
    val summaryArticleId = readerState.articleId
    // Lede: Auto AI action. Once the article's text is in, open the summary (and run the chosen action).
    val autoContext = LocalContext.current
    val hasText = !readerState.content.text.isNullOrBlank()
    LaunchedEffect(summaryArticleId, hasText) {
        if (summaryArticleId == null || !hasText || state.autoDoneFor == summaryArticleId) return@LaunchedEffect
        state.autoDoneFor = summaryArticleId
        val auto = AiActions.autoAction(autoContext)
        if (auto.isEmpty()) return@LaunchedEffect
        AiActions.init(autoContext)
        state.autoAction = AiActions.list.value.firstOrNull { it.id == auto }
        state.showSummary = true
    }
    if (state.showSummary && summaryArticleId != null) {
        SummarySheet(
            requestKey = summaryArticleId,
            request =
                SummaryRequest.Article(
                    articleId = summaryArticleId,
                    title = readerState.title,
                    html = readerState.content.text ?: "",
                ),
            heading = if (state.askFirst) "Ask about this article" else stringResource(R.string.ai_summary),
            onDismissRequest = { state.showSummary = false; state.autoAction = null; state.askFirst = false },
            autoAction = state.autoAction,
            askFirst = state.askFirst,
        )
    }
    if (state.showTranslateSheet) {
        val translate =
            me.ash.reader.brief.ai.rememberTranslateController(state.translation, { readerState.title }, { readerState.content.text })
        TranslateLanguageSheet(translate) { state.showTranslateSheet = false }
    }
    if (state.showLearn) { // Lede
        LearnScreen(
            articleTitle = readerState.title,
            html = readerState.content.text ?: "",
            onDismiss = { state.showLearn = false },
        )
    }
    if (state.showSpeedSheet) {
        val speed = viewModel.textToSpeechManager.speed.collectAsStateValue()
        ReadAloudSpeedSheet(
            speed = speed,
            onSpeed = { viewModel.textToSpeechManager.setSpeed(it) },
            onDismiss = { state.showSpeedSheet = false },
        )
    }
    if (state.showTextSheet) {
        TextSettingsSheet(
            onDismiss = { state.showTextSheet = false },
            onAllSettings = {
                state.showTextSheet = false
                onNavigateToStylePage()
            },
        )
    }
}


/**
 * Read You's reading page in the picture's colours ([BriefReadingTheme]); same arguments as
 * ReadingPage, so the call in Read You's code only changes its name.
 */
@Composable
fun BriefReadingPage(
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
    onNavigateToAiSettings: () -> Unit = {},
) {
    BriefReadingTheme(viewModel) {
        ReadingPage(
            viewModel = viewModel,
            navigationAction = navigationAction,
            onLoadArticle = onLoadArticle,
            onNavAction = onNavAction,
            onNavigateToStylePage = onNavigateToStylePage,
            onNavigateToAiSettings = onNavigateToAiSettings,
        )
    }
}

/** Share's long press on the reading page: the article (as shown) as a newspaper. */
@Composable
fun briefNewspaper(
    item: ArticleWithFeed?,
    html: String?,
): (() -> Unit)? {
    val maker = LocalNewspaperMaker.current ?: return null
    if (item == null) return null
    return { maker.make(item, html) }
}
