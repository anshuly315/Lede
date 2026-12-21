package me.ash.reader.ui.page.home.flow

// Brief You
import androidx.compose.foundation.layout.wrapContentWidth
import me.ash.reader.brief.ui.barScrolled
import me.ash.reader.brief.ui.popOutBlur
import me.ash.reader.brief.list.startTriage
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.MoreVert // Brief You (Lede)
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close // Lede (12 Dec)
import androidx.compose.material.icons.outlined.AutoAwesome // Lede (12 Dec)
import androidx.compose.material.icons.outlined.Style // Lede (19 Dec)
import me.ash.reader.brief.list.BriefFlowFab
import me.ash.reader.brief.list.BriefFlowOverlays
import me.ash.reader.brief.list.briefPullToLoadInsets
import me.ash.reader.brief.list.briefPullToLoadPadding
import me.ash.reader.brief.list.rememberBriefFlowState
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import me.ash.reader.brief.ui.SharedFilterBarSlot
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.brief.ui.TopBarAction
import me.ash.reader.brief.ui.TopBarButtonGroup
import me.ash.reader.brief.ui.barTitle // Lede: design system type role
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import me.ash.reader.brief.ui.style.pinchToResizeList // Lede
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos // Brief You
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first // Brief You
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.data.PagerData
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDateStickyHeader
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTonalElevation
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarPadding
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarStyle
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalFlowTopBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalSettings
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.PullToLoadNextFeedPreference
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYExtensibleVisibility
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.scrollbar.VerticalScrollIndicatorFactory
import me.ash.reader.ui.component.scrollbar.drawVerticalScrollIndicator
import me.ash.reader.ui.component.scrollbar.scrollIndicator
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.motion.Direction
import me.ash.reader.ui.motion.sharedXAxisTransitionSlow
import me.ash.reader.ui.motion.sharedYAxisTransitionExpressive
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.home.reading.PullToLoadDefaults
import me.ash.reader.ui.page.home.reading.PullToLoadDefaults.ContentOffsetMultiple
import me.ash.reader.ui.page.home.reading.PullToLoadState
import me.ash.reader.ui.page.home.reading.pullToLoad
import me.ash.reader.ui.page.home.reading.rememberPullToLoadState

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterialApi::class,
)
@Composable
fun FlowPage(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    isTwoPane: Boolean,
    /** False while the list is hidden (an article is open), so the filter bar slides away. */ // Brief You
    showFilterBar: Boolean = true,
    viewModel: ArticleListReaderViewModel,
    onNavigateUp: () -> Unit,
    navigateToArticle: (String, Int) -> Unit,
    onNavigateToAiSettings: () -> Unit = {}, // Lede (12 Dec): the gist card's Set up AI
    ledeAutoOpenFirst: ((String) -> Boolean)? = null, // Lede (adaptive UI): two panes open the list's first story; asked once per list
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val articleListTonalElevation = LocalFlowArticleListTonalElevation.current
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListDateStickyHeader = LocalFlowArticleListDateStickyHeader.current
    val topBarTonalElevation = LocalFlowTopBarTonalElevation.current
    val filterBarStyle = LocalFlowFilterBarStyle.current
    val filterBarPadding = LocalFlowFilterBarPadding.current
    val filterBarTonalElevation = LocalFlowFilterBarTonalElevation.current
    val sharedContent = LocalSharedContent.current
    val markAsReadOnScroll = LocalMarkAsReadOnScroll.current.value
    val context = LocalContext.current

    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current

    val settings = LocalSettings.current
    val pullToSwitchFeed = settings.pullToSwitchFeed

    val flowUiState = viewModel.flowUiState.collectAsStateValue()
    if (flowUiState == null) return

    val pagerData: PagerData = flowUiState.pagerData

    val filterUiState = pagerData.filterState
    // Brief You (Lede): this list's own look (View menu); the Show filter starts at Everything for each list.
    val ledeListKey = me.ash.reader.brief.list.ListLook.keyOf(filterUiState.feed?.id, filterUiState.group?.id)
    LaunchedEffect(ledeListKey) { me.ash.reader.brief.list.ListLook.show = me.ash.reader.brief.list.ShowFilter.Everything }
    var ledeViewOpen by remember { mutableStateOf(false) } // Brief You (Lede)

    val listState = rememberSaveable(pagerData, saver = LazyListState.Saver) { LazyListState(0, 0) }
    me.ash.reader.brief.ui.glass.GlassScrollReport(listState) // Lede (owner, 14 Dec): the glass bar frosts more once scrolled
    me.ash.reader.brief.list.ListVideoAutoplay(listState) // Lede (12 Dec): videos start by themselves when the list settles (setting, off by default)
    // Brief You: Nightly stutter log: the list's first row moving by itself (not scrolled by a finger).
    if (me.ash.reader.brief.perf.PerfLog.enabled) { // Brief You
        LaunchedEffect(listState) { // Brief You
            var last = -1 // Brief You
            androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }.collect { (row, scrolling) -> // Brief You
                if (last == -1) me.ash.reader.brief.perf.PerfLog.note("list: shown at row $row") // Brief You
                else if (!scrolling && kotlin.math.abs(row - last) >= 3) me.ash.reader.brief.perf.PerfLog.note("list: moved by itself from row $last to $row") // Brief You
                last = row // Brief You
            } // Brief You
        } // Brief You
    } // Brief You

    val isTopBarElevated = topBarTonalElevation.value > 0
    val scrolledTopBarContainerColor =
        with(MaterialTheme.colorScheme) { if (isTopBarElevated && surface != androidx.compose.ui.graphics.Color.Black) surfaceContainer else surface } // Lede: black on AMOLED

    val titleText =
        when {
            filterUiState.group != null -> filterUiState.group.name
            filterUiState.feed != null -> filterUiState.feed.name
            else -> filterUiState.filter.toName()
        }
    // Lede (owner, 14 Dec, as Brief You): "1,442 unread in 15 feeds" under the big title (not for Starred).
    val ledeUnread = if (filterUiState.filter.isStarred()) null else me.ash.reader.brief.list.rememberUnreadLine(filterUiState.group, filterUiState.feed)

    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var markAsRead by remember { mutableStateOf(false) }
    var onSearch by rememberSaveable { mutableStateOf(false) }
    val brief = rememberBriefFlowState(filterUiState) // Brief You
    // Lede (owner, 18-19 Dec): where the Mark as read and AI buttons sit, and their pop-outs (FloatingButtons.kt).
    me.ash.reader.brief.ui.LedeButtons.init(context)
    val ledeButtons = me.ash.reader.brief.ui.LedeButtons
    val briefListViewModel: me.ash.reader.brief.list.BriefListViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    var markReadPopOpen by remember { mutableStateOf(false) }
    var aiPopOpen by remember { mutableStateOf(false) }
    LaunchedEffect(filterUiState.copy(searchContent = null)) { markReadPopOpen = false; aiPopOpen = false }
    // The AI button shows where the spark did: on Unread lists (the gist card and Triage work there), not while searching.
    val aiShown = filterUiState.filter.isUnread() && !onSearch && ledeButtons.showAi // Lede (21 Dec, note 9): can be switched off
    // Lede (owner, 19 Dec, choice B): in a docked strip (Classic, E-ink, edge to edge) "By the bar" puts the ✦ beside the title.
    val barDocked = me.ash.reader.brief.ui.barIsDocked()
    val aiByTitle = ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Title || (ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Bar && barDocked)
    // Lede (owner, 21 Dec, note 11): Split opens in the title row when the ✦ is there, else as the pop-out; Hold taps like Card.
    val aiPops = ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.PopOut || ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.Split
    val aiOpen = if (aiPops) aiPopOpen else brief.gistCardOpen
    val onAiTap: () -> Unit = remember(brief, listState) { {
        if (ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.PopOut || ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.Split) {
            markReadPopOpen = false
            aiPopOpen = !aiPopOpen
        } else if (brief.gistCardOpen) brief.gistCardOpen = false
        else scope.launch {
            if (listState.firstVisibleItemIndex != 0) listState.animateScrollToItem(0)
            brief.gistCardOpen = true
        }
    } } // remembered, so the bar's spec stays equal between frames
    var currentPullToLoadState: PullToLoadState? by remember { mutableStateOf(null) }
    var currentLoadAction: LoadAction? by remember { mutableStateOf(null) }

    val settleSpec = remember(me.ash.reader.brief.ui.style.LedeMotion.bouncy) { spring<Float>(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(Spring.DampingRatioLowBouncy)) } // Lede (polish 10): no bounce in Classic and E-ink

    val lastVisibleIndex =
        remember(listState) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .filterNotNull()
        }

    val onToggleStarred: (ArticleWithFeed) -> Unit = remember {
        { article ->
            viewModel.updateStarredStatus(
                articleId = article.article.id,
                isStarred = !article.article.isStarred,
            )
        }
    }

    val onToggleRead: (ArticleWithFeed) -> Unit = remember {
        { articleWithFeed -> viewModel.diffMapHolder.updateDiff(articleWithFeed) }
    }

    val sortByEarliest =
        filterUiState.filter.isUnread() &&
            LocalSortUnreadArticles.current == SortUnreadArticlesPreference.Earliest

    val onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? =
        remember(sortByEarliest) {
            {
                viewModel.markAsReadFromListByDate(
                    date = it.article.date,
                    isBefore = sortByEarliest,
                )
            }
        }

    val onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? =
        remember(sortByEarliest) {
            {
                viewModel.markAsReadFromListByDate(
                    date = it.article.date,
                    isBefore = !sortByEarliest,
                )
            }
        }

    val onShare: ((ArticleWithFeed) -> Unit)? = remember {
        { articleWithFeed ->
            with(articleWithFeed.article) { sharedContent.share(context, title, link) }
        }
    }

    // Brief You: the row tap, made once. Made inside the list's item builder, it was a new one every
    // time the page recomposed, so every row on screen was rebuilt (behind an open article too).
    me.ash.reader.brief.reading.OpenMode.init(context) // Lede (21 Dec): how stories open
    val latestArticleClick =
        androidx.compose.runtime.rememberUpdatedState { articleWithFeed: ArticleWithFeed, index: Int -> // Brief You
            // Lede (owner, 21 Dec, board 4 item 2): a saved link whose page couldn't be loaded opens as the page.
            // Lede (owner, 21 Dec): a link-only saved page now opens in the reader, which loads it in a hidden browser view.
            if (me.ash.reader.brief.reading.OpenMode.of(articleWithFeed.feed) == me.ash.reader.brief.reading.OpenMode.Mode.Browser) { // Brief You; Lede (21 Dec): the app's or the feed's open mode
                viewModel.diffMapHolder.updateDiff(articleWithFeed, isUnread = false) // Brief You
                // Lede (owner, 21 Dec): a saved link opens over Lede (an in-app browser tab), not in a separate browser app.
                context.openURL(articleWithFeed.article.link, openLink, openLinkSpecificBrowser) // Brief You
            } else { // Brief You
                me.ash.reader.brief.perf.PerfLog.note("list: article opened from row ${listState.firstVisibleItemIndex}") // Brief You: Nightly stutter log
                me.ash.reader.brief.perf.PerfLog.action("Open an article", windowMs = 3_000) // Brief You: Nightly stutter log
                navigateToArticle(articleWithFeed.article.id, index) // Brief You
            } // Brief You
        } // Brief You
    val onArticleClick: (ArticleWithFeed, Int) -> Unit = // Brief You
        remember { { articleWithFeed, index -> latestArticleClick.value(articleWithFeed, index) } } // Brief You
    // Brief You: a pressed row's article is prepared for opening (see ArticlePress).
    androidx.compose.runtime.DisposableEffect(viewModel) { // Brief You
        val prepare: (ArticleWithFeed) -> Unit = { viewModel.prepareArticle(it) } // Brief You
        me.ash.reader.brief.reading.ArticlePress.onPress = prepare // Brief You
        onDispose { if (me.ash.reader.brief.reading.ArticlePress.onPress === prepare) me.ash.reader.brief.reading.ArticlePress.onPress = null } // Brief You
    } // Brief You

    LaunchedEffect(onSearch) {
        if (!onSearch) {
            keyboardController?.hide()
            viewModel.inputSearchContent(null)
        }
    }

    val topAppBarState = rememberTopAppBarState()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)

    val scrollAppBarToCollapsed =
        remember(topAppBarState) {
            {
                scope.launch {
                    val initial = topAppBarState.heightOffset
                    val target = topAppBarState.heightOffsetLimit
                    if (initial != target)
                        animate(
                            initialValue = initial,
                            targetValue = target,
                            initialVelocity = 0f,
                            animationSpec = settleSpec,
                        ) { value, _ ->
                            topAppBarState.heightOffset = value
                        }
                }
            }
        }

    val snapAppBarToCollapsed =
        remember(topAppBarState) {
            {
                scope.launch {
                    val initial = topAppBarState.heightOffset
                    val target = topAppBarState.heightOffsetLimit
                    if (initial != target) {
                        topAppBarState.heightOffset = target
                    }
                }
            }
        }

    val readerState = viewModel.readerStateStateFlow.collectAsStateValue()

    var pagingItems: LazyPagingItems<ArticleFlowItem>? by remember { mutableStateOf(null) }

    if (isTwoPane) {
        LaunchedEffect(readerState) {
            if (readerState.articleId != null) {
                val articleId = readerState.articleId

                val itemList = pagingItems?.itemSnapshotList

                val index =
                    itemList?.indexOfFirst {
                        it is ArticleFlowItem.Article && it.articleWithFeed.article.id == articleId
                    } ?: -1

                if (index != -1) {
                    scrollAppBarToCollapsed()
                    listState.animateScrollToItem(me.ash.reader.brief.list.lazyIndexOf(itemList.orEmpty(), index, articleListDateStickyHeader.value), scrollOffset = -200) // Brief You: the list's own row
                }
            }
        }
    } else {
        LaunchedEffect(Unit) {
            if (readerState.articleId != null) {
                val articleId = readerState.articleId

                val itemList = pagingItems?.itemSnapshotList

                val index =
                    itemList?.indexOfFirst {
                        it is ArticleFlowItem.Article && it.articleWithFeed.article.id == articleId
                    } ?: -1

                // Brief You: coming back from an article, leave the list where it was if that
                // article's row is still on screen; only jump when it isn't (e.g. after swiping
                // through several articles in the reader).
                if (listState.layoutInfo.totalItemsCount == 0) withFrameNanos {}
                val layout = listState.layoutInfo
                val onScreen =
                    layout.visibleItemsInfo.any {
                        it.key == articleId && // Brief You: by its key (the row numbers differ, see lazyIndexOf)
                            it.offset >= layout.viewportStartOffset &&
                            it.offset + it.size <= layout.viewportEndOffset
                    }
                if (index != -1 && !onScreen) {
                    snapAppBarToCollapsed()
                    listState.requestScrollToItem(me.ash.reader.brief.list.lazyIndexOf(itemList.orEmpty(), index, articleListDateStickyHeader.value), scrollOffset = -400) // Brief You: the list's own row
                }
            }
        }
    }

    val isSyncing = viewModel.isSyncingFlow.collectAsStateValue()

    me.ash.reader.brief.list.ListThemed(ledeListKey) { // Brief You (Lede): the list's own theme, and its key for the rows
    Box(modifier = Modifier.fillMaxSize()) {
        RYScaffold(
            modifier = Modifier.popOutBlur(), // Lede (19 Dec): the page blurs behind a pop-out
            softWhere = me.ash.reader.brief.ui.SoftWhere.App, // Lede (owner, 10 Dec): Whole app only
            // Lede (adaptive UI, phase 3): the story list uses the whole width (two columns on Medium and, alone, on wide windows).
            // Lede (phone test, 9 Dec): a list alone that stays in one column (E-ink, or two columns off) is capped and centred, not 1100 dp wide.
            contentMaxWidth = if (me.ash.reader.brief.ui.adaptive.LedeWideList.alone && me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isExpanded &&
                (me.ash.reader.brief.eink.PaperList.on || !me.ash.reader.brief.ui.adaptive.LedeAdaptivePrefs.twoColumns)) me.ash.reader.brief.ui.adaptive.LedeWidth.Form + 80.dp else null, // Lede
            containerTonalElevation = articleListTonalElevation.value.dp,
            topBar = {
                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme,
                    typography =
                        MaterialTheme.typography.copy(
                            headlineMedium = MaterialTheme.typography.displaySmall,
                            titleLarge = MaterialTheme.typography.barTitle, // Brief You (Lede): the collapsed bar title role, 18 sp Medium
                        ),
                ) {
                    val ledeShowUnread = !onSearch // Lede (owner, 14 Dec): the unread line goes while searching
                    LedeListTopBar( // Lede (owner, 21 Dec): the small bar in Classic and E-ink
                        plain = me.ash.reader.brief.ui.plainTitles,
                        modifier =
                            Modifier.clickable(
                                onClick = {
                                    scope.launch {
                                        if (listState.firstVisibleItemIndex != 0) {
                                            listState.animateScrollToItem(0)
                                        }
                                    }
                                },
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ),
                        title = {
                            val textStyle = LocalTextStyle.current
                            val color = LocalContentColor.current
                            // Lede (owner, 19 Dec): the AI button can sit right after the title (Unread, a folder or a feed).
                            val titleAi = aiShown && aiByTitle
                            // Lede (owner, 21 Dec, AI button mock-up A): the button no longer follows the title's width. It
                            // keeps one spot at the right end, level with the middle of the title's first line (measured
                            // from the text itself); in the small, folded title it sits in the middle as before.
                            val bigTitle = textStyle.fontSize.value > 18f
                            val firstLineMid = remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
                            androidx.compose.foundation.layout.Row(verticalAlignment = if (titleAi && bigTitle) Alignment.Top else Alignment.CenterVertically) {
                            Box(Modifier.weight(1f, fill = titleAi)) {
                            me.ash.reader.brief.motion.MorphingText(titleText) { titleText -> // Brief You (Lede, 9 Dec): the title melts into the next one
                            if (textStyle.fontSize.value > 18f) {
                                // One word (like "Entertainment") never breaks in the middle: it // Brief You
                                // stays on one line and shrinks further. Several words may wrap
                                // onto two lines, between words.
                                val oneWord = !titleText.trim().contains(' ')
                                androidx.compose.foundation.layout.Column { // Lede (owner, 14 Dec): the title, then the unread line
                                // Lede (owner, 21 Dec, note 29): a long name is cut after a whole word, measured at the smallest size.
                                me.ash.reader.brief.ui.WordCutBox(
                                    titleText,
                                    textStyle.copy(fontFamily = GoogleSansWideFontFamily, fontWeight = FontWeight.SemiBold, fontSize = if (oneWord) 20.sp else 28.sp),
                                    if (oneWord) 1 else 2,
                                    Modifier.padding(start = 8.dp, end = if (titleAi) 10.dp else 24.dp), // Lede: the ✦ follows the title
                                ) { shownTitle ->
                                BasicText(
                                    text = shownTitle,
                                    maxLines = if (oneWord) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    // Wide expressive heading for All, Unread, Starred and for
                                    // group and feed names. Long names shrink or wrap (2 lines).
                                    style =
                                        textStyle.copy(
                                            fontFamily = GoogleSansWideFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    color = { color },
                                    onTextLayout = { l -> if (l.lineCount > 0) firstLineMid.floatValue = (l.getLineTop(0) + l.getLineBottom(0)) / 2f },
                                    autoSize =
                                        TextAutoSize.StepBased(
                                            minFontSize = if (oneWord) 20.sp else 28.sp,
                                            maxFontSize = textStyle.fontSize,
                                        ),
                                )
                                } // Lede: WordCutBox
                                if (ledeShowUnread && ledeUnread != null) me.ash.reader.brief.list.UnreadLine(
                                    ledeUnread,
                                    showFeeds = filterUiState.feed == null,
                                    // Lede (owner, 21 Dec): keeps its full width while the ✦ is split into Gist | Triage beside the
                                    // title (it was cut to "233 unread in 10"); it sits below the buttons, so nothing overlaps.
                                    modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).padding(start = 8.dp, end = 24.dp, top = 2.dp),
                                )
                                } // Lede: Column
                            } else {
                                // Lede (owner, 21 Dec): the folded bar's title is cut after a whole word too, with a little
                                // room before the AI button.
                                // Lede (owner, 21 Dec, mock-ups B and D): Classic and E-ink keep the title in the bar, in the
                                // normal font (a serif in E-ink), with the unread line under it.
                                val plain = me.ash.reader.brief.ui.plainTitles
                                val smallStyle = when {
                                    plain && me.ash.reader.brief.ui.style.BriefStyle.paper -> textStyle.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
                                    plain -> textStyle.copy(fontSize = 20.sp)
                                    else -> textStyle
                                }
                                androidx.compose.foundation.layout.Column {
                                me.ash.reader.brief.ui.WordCutBox(titleText, smallStyle, 1, Modifier.padding(end = if (titleAi) 8.dp else 0.dp)) { shownTitle ->
                                    Text(
                                        text = shownTitle,
                                        style = smallStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (plain && ledeShowUnread && ledeUnread != null) me.ash.reader.brief.list.UnreadLine(
                                    ledeUnread,
                                    showFeeds = false, // Lede: "1,235 unread" fits beside the buttons
                                    modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true),
                                )
                                }
                            }
                            } // Brief You (Lede): MorphingText
                            } // Lede: the title's Box
                            if (titleAi) {
                                androidx.compose.foundation.layout.Column {
                                    if (bigTitle) {
                                        val density = androidx.compose.ui.platform.LocalDensity.current
                                        val mid = firstLineMid.floatValue
                                        Spacer(Modifier.height(with(density) { if (mid > 0f) (mid - 15.dp.toPx()).coerceAtLeast(0f).toDp() else 0.dp }))
                                    }
                                    val split = ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.Split
                                    if (split && aiPopOpen) {
                                        // Lede (note 11, B): the ✦ widened into Gist | Triage; Back, or five seconds, folds it again.
                                        androidx.activity.compose.BackHandler { aiPopOpen = false }
                                        androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(5000); aiPopOpen = false }
                                        me.ash.reader.brief.ui.TitleAiSplit(
                                            onGist = {
                                                aiPopOpen = false
                                                scope.launch {
                                                    if (listState.firstVisibleItemIndex != 0) listState.animateScrollToItem(0)
                                                    brief.gistCardOpen = true
                                                }
                                            },
                                            onTriage = { aiPopOpen = false; brief.startTriage(briefListViewModel) },
                                        )
                                    } else me.ash.reader.brief.ui.TitleAiButton(
                                        open = aiOpen && !split,
                                        description = if (aiOpen) "Close the gist" else stringResource(R.string.flow_fab_gist),
                                        // Lede (note 11, D): a hold starts Triage.
                                        onLongClick = if (ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.Hold) ({ brief.startTriage(briefListViewModel) }) else null,
                                        onClick = onAiTap,
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                            }
                            } // Lede: the title's Row
                        },
                        expandedHeight = if (me.ash.reader.brief.ui.plainTitles || me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isShort || me.ash.reader.brief.ui.adaptive.LocalDeskLines.current) 64.dp else if (ledeShowUnread && ledeUnread != null) 204.dp else 172.dp, // Lede (owner, 14 Dec): room for the unread line // Lede (phone test, 10 Dec): a phone on its side keeps the slim bar, the stories start at once
                        scrollBehavior = scrollBehavior,
                        // Material 3 Expressive: tonal buttons, the actions connected into one // Brief You
                        // pill. An action that is on (marking as read, searching) is filled.
                        navigationIcon = {
                            TonalCircleButton(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                description = stringResource(R.string.back),
                            ) {
                                onSearch = false
                                onNavigateUp()
                            }
                        },
                        actions = {
                            TopBarButtonGroup( // Brief You
                                buildList {
                                    if (ledeButtons.showMarkRead && !filterUiState.filter.isStarred() && ledeButtons.markRead == me.ash.reader.brief.ui.MarkReadSpot.TopBar) { // Lede (19 Dec): unless it floats
                                        add(
                                            TopBarAction(
                                                icon = Icons.Outlined.DoneAll,
                                                description = stringResource(R.string.mark_all_as_read),
                                                selected = markAsRead,
                                            ) {
                                                if (markAsRead) {
                                                    markAsRead = false
                                                } else {
                                                    scope
                                                        .launch {
                                                            if (listState.firstVisibleItemIndex != 0) {
                                                                listState.animateScrollToItem(0)
                                                            }
                                                        }
                                                        .invokeOnCompletion {
                                                            markAsRead = true
                                                            onSearch = false
                                                        }
                                                }
                                            }
                                        )
                                    }
                                    if (aiShown && ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.TopBar) add( // Lede (12 Dec): the spark opens the gist card; ✕ while open. 19 Dec: or its pop-out, and only while it sits here
                                        TopBarAction(
                                            icon = if (aiOpen) Icons.Outlined.Close else Icons.Outlined.AutoAwesome,
                                            description = if (aiOpen) "Close the gist" else stringResource(R.string.flow_fab_gist),
                                            selected = aiOpen,
                                            onClick = onAiTap,
                                        )
                                    )
                                    if (ledeButtons.showSearch || onSearch) add( // Lede (21 Dec, note 9): can be switched off
                                        TopBarAction(
                                            icon = Icons.Outlined.Search,
                                            description = stringResource(R.string.search),
                                            selected = onSearch,
                                        ) {
                                            if (onSearch) {
                                                onSearch = false
                                            } else {
                                                scope
                                                    .launch {
                                                        if (listState.firstVisibleItemIndex != 0) {
                                                            listState.animateScrollToItem(0)
                                                        }
                                                    }
                                                    .invokeOnCompletion {
                                                        scope.launch {
                                                            onSearch = true
                                                            markAsRead = false
                                                            delay(100)
                                                            focusRequester.requestFocus()
                                                        }
                                                    }
                                            }
                                        }
                                    )
                                    add( // Brief You (Lede): the View menu (Style / Layout)
                                        TopBarAction(
                                            icon = Icons.Outlined.MoreVert,
                                            description = "View",
                                            selected = ledeViewOpen,
                                        ) { ledeViewOpen = true }
                                    )
                                }
                            )
                        },
                        colors =
                            me.ash.reader.brief.ui.LocalSoftBar.current?.let { soft -> // Lede (owner, 10 Dec): the bar sits in the soft background
                                TopAppBarDefaults.topAppBarColors(containerColor = me.ash.reader.brief.ui.softBarRest, scrolledContainerColor = soft.barScrolled())
                            } ?: TopAppBarDefaults.topAppBarColors(
                                scrolledContainerColor = scrolledTopBarContainerColor
                            ),
                    )
                }
            },
            content = {
                RYExtensibleVisibility(modifier = Modifier.zIndex(1f), visible = onSearch) {
                    BackHandler(onSearch) { onSearch = false }
                    SearchBar(
                        value = filterUiState.searchContent ?: "",
                        placeholder =
                            when {
                                filterUiState.group != null ->
                                    stringResource(
                                        R.string.search_for_in,
                                        filterUiState.filter.toName(),
                                        filterUiState.group.name,
                                    )

                                filterUiState.feed != null ->
                                    stringResource(
                                        R.string.search_for_in,
                                        filterUiState.filter.toName(),
                                        filterUiState.feed.name,
                                    )

                                else ->
                                    stringResource(
                                        R.string.search_for,
                                        filterUiState.filter.toName(),
                                    )
                            },
                        focusRequester = focusRequester,
                        onValueChange = { viewModel.inputSearchContent(it) },
                        onClose = {
                            onSearch = false
                            viewModel.inputSearchContent(null)
                        },
                    )
                }

                RYExtensibleVisibility(markAsRead) {
                    BackHandler(markAsRead) { markAsRead = false }

                    MarkAsReadBar {
                        markAsRead = false
                        viewModel.updateReadStatus(
                            groupId = filterUiState.group?.id,
                            feedId = filterUiState.feed?.id,
                            articleId = null,
                            conditions = it,
                            isUnread = false,
                        )
                    }
                }
                val contentTransitionVertical =
                    sharedYAxisTransitionExpressive(direction = Direction.Forward)
                val contentTransitionBackward =
                    sharedXAxisTransitionSlow(direction = Direction.Backward)
                val contentTransitionForward =
                    sharedXAxisTransitionSlow(direction = Direction.Forward)
                AnimatedContent(
                    targetState = flowUiState,
                    contentKey = { it.pagerData.filterState.copy(searchContent = null) },
                    transitionSpec = {
                        val targetFilter = targetState.pagerData.filterState
                        val initialFilter = initialState.pagerData.filterState

                        if (targetFilter.filter.index > initialFilter.filter.index) {
                            contentTransitionForward
                        } else if (targetFilter.filter.index < initialFilter.filter.index) {
                            contentTransitionBackward
                        } else if (
                            targetFilter.group != initialFilter.group ||
                                targetFilter.feed != initialFilter.feed
                        ) {
                            contentTransitionVertical
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                ) { flowUiState ->
                    val pager = flowUiState.pagerData.pager
                    val filterState = flowUiState.pagerData.filterState
                    val pagingItems = pager.collectAsLazyPagingItems().also { pagingItems = it }
                    me.ash.reader.brief.list.AutoCardsCheck(filterState.feed?.id, pagingItems) // Brief You (Lede): podcast and video feeds start as Cards
                    // Brief You: the first articles of the list tidied ahead, so the first taps open at once.
                    LaunchedEffect(pagingItems) { // Brief You
                        // The first three articles, skipping the date headings between them. // Brief You
                        val first = snapshotFlow { (0 until minOf(10, pagingItems.itemCount)).mapNotNull { (pagingItems.peek(it) as? ArticleFlowItem.Article)?.articleWithFeed }.take(3) } // Brief You
                            .first { it.size == 3 || (it.isNotEmpty() && pagingItems.itemCount <= 10) } // Brief You
                        kotlinx.coroutines.delay(600) // Brief You: after the list's opening slide
                        me.ash.reader.brief.reading.FeedContent.prepareAhead(first) // Brief You
                    } // Brief You
                    // Lede (adaptive UI): in two panes, the list's first story opens on the right when the list is first
                    // shown (and when its feed or filter changes), so that side isn't empty; never after Back closed one.
                    if (ledeAutoOpenFirst != null) LaunchedEffect(pagingItems) { // Lede
                        val ledeFirst = snapshotFlow { (0 until minOf(10, pagingItems.itemCount)).firstNotNullOfOrNull { i -> (pagingItems.peek(i) as? ArticleFlowItem.Article)?.let { i to it.articleWithFeed } } } // Lede
                            .filterNotNull().first() // Lede
                        val ledeKey = "${filterState.feed?.id}|${filterState.group?.id}|${filterState.filter}" // Lede
                        if (!ledeFirst.second.feed.isBrowser && ledeAutoOpenFirst(ledeKey)) navigateToArticle(ledeFirst.second.article.id, ledeFirst.first) // Lede
                    } // Lede
                    if (me.ash.reader.brief.perf.PerfLog.enabled) { // Brief You: Nightly stutter log
                        LaunchedEffect(pagingItems) { // Brief You
                            snapshotFlow { pagingItems.itemCount to pagingItems.loadState.refresh.javaClass.simpleName } // Brief You
                                .collect { (rows, refresh) -> me.ash.reader.brief.perf.PerfLog.note("list: $rows rows, $refresh") } // Brief You
                        } // Brief You
                    } // Brief You

                    if (markAsReadOnScroll && filterState.filter.isUnread()) {
                        val briefSeen = me.ash.reader.brief.list.rememberSeenArticles(listState, pager) // Brief You
                        LaunchedEffect(listState.isScrollInProgress) {
                            if (!listState.isScrollInProgress) {
                                val firstItemKey =
                                    listState.layoutInfo.visibleItemsInfo
                                        .firstOrNull { it.contentType == CONTENT_TYPE_ARTICLE }
                                        ?.key
                                val items = mutableListOf<ArticleWithFeed>()
                                var found = false
                                val itemCount = pagingItems.itemCount
                                for (index in 0 until itemCount) {
                                    pagingItems.peek(index).let {
                                        if (it is ArticleFlowItem.Article) {
                                            if (it.articleWithFeed.article.id == firstItemKey) {
                                                found = true
                                                break
                                            }
                                            // Brief You: only articles that were on screen (#1274)
                                            if (it.articleWithFeed.article.id in briefSeen) items.add(it.articleWithFeed)
                                        }
                                    }
                                }
                                if (items.isNotEmpty() && found) {
                                    viewModel.diffMapHolder.updateDiff(
                                        articleWithFeed = items.toTypedArray(),
                                        isUnread = false,
                                    )
                                }
                            }
                        }
                    }

                    if (settings.flowArticleListDateStickyHeader.value) {
                        LaunchedEffect(lastVisibleIndex) {
                            lastVisibleIndex.collect {
                                if (it in (pagingItems.itemCount - 25..pagingItems.itemCount - 1)) {
                                    pagingItems.get(it)
                                }
                            }
                        }
                    }

                    val listState = remember(pager) { listState }
                    val swipeEnabled: () -> Boolean = remember(listState) { { listState.isScrollInProgress } } // Brief You: made once

                    val isSyncing by rememberUpdatedState(isSyncing)

                    LaunchedEffect(pagingItems) {
                        snapshotFlow { pagingItems.loadState.isIdle }
                            .collect {
                                if (isSyncing) {
                                    listState.scrollToItem(0)
                                }
                            }
                    }

                    val loadAction =
                        remember(pager, flowUiState, pullToSwitchFeed) {
                                when (pullToSwitchFeed) {
                                    PullToLoadNextFeedPreference.None -> null
                                    else -> {
                                        when {
                                            flowUiState.nextFilterState != null ->
                                                LoadAction.NextFeed.fromFilterState(
                                                    flowUiState.nextFilterState
                                                )

                                            filterState.filter.isUnread() &&
                                                pullToSwitchFeed ==
                                                    PullToLoadNextFeedPreference
                                                        .MarkAsReadAndLoadNextFeed ->
                                                LoadAction.MarkAllAsRead

                                            else -> null
                                        }
                                    }
                                }
                            }
                            .also { currentLoadAction = it }

                    val onLoadNext: (() -> Unit)? =
                        when (loadAction) {
                            is LoadAction.NextFeed -> viewModel::loadNextFeedOrGroup
                            LoadAction.MarkAllAsRead -> {
                                {
                                    // Brief You: inbox zero, only when something was still unread
                                    brief.markAllAsRead(pagingItems.itemSnapshotList.items, viewModel.diffMapHolder) { viewModel.markAllAsRead() }
                                    currentPullToLoadState?.animateDistanceTo(
                                        targetValue = 0f,
                                        animationSpec = settleSpec,
                                    )
                                }
                            }

                            else -> null
                        }

                    val onPullToSync: (() -> Unit)? =
                        if (isSyncing) null
                        else {
                            {
                                viewModel.sync()
                                currentPullToLoadState?.animateDistanceTo(
                                    targetValue = 0f,
                                    animationSpec = settleSpec,
                                )
                            }
                        }

                    val pullToLoadState =
                        rememberPullToLoadState(
                                key = pager,
                                onLoadNext = onLoadNext,
                                onLoadPrevious = onPullToSync,
                                loadThreshold = PullToLoadDefaults.loadThreshold(.1f),
                            )
                            .also { currentPullToLoadState = it }

                    Box(modifier = Modifier.fillMaxSize().then(me.ash.reader.brief.ui.glass.rememberGlassSource()).pinchToResizeList()) { // Brief You: what the glass bar refracts
                        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) { // Lede (12 Dec): the gist card pushes the list down
                        me.ash.reader.brief.list.BriefGistCard(brief, filterUiState, onNavigateToAiSettings, pagingItems = pagingItems, viewModel = viewModel)
                        LazyColumn(
                            modifier =
                                Modifier.nestedScroll(brief.listScroll) // Brief You
                                    .pullToLoad(
                                        state = pullToLoadState,
                                        enabled = true,
                                        contentOffsetY = { fraction ->
                                            if (fraction > 0f) {
                                                (fraction * ContentOffsetMultiple * 1.5f)
                                                    .dp
                                                    .roundToPx()
                                            } else {
                                                (fraction * ContentOffsetMultiple * 2f)
                                                    .dp
                                                    .roundToPx()
                                            }
                                        },
                                        onScroll = {
                                            if (it < -10f) {
                                                markAsRead = false
                                            }
                                        },
                                    )
                                    // Lede (owner, 22 Dec: "can't scroll in classic"): the plain bar has no scroll behaviour, and the
                                    // unattached one swallowed every swipe (its limit is never set without a bar).
                                    .then(if (me.ash.reader.brief.ui.plainTitles) Modifier else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection))
                                    .fillMaxSize(), // Brief You (Lede, #34): the draggable DateScroller replaces the drawn indicator
                            state = listState,
                        ) {
                            ArticleList(
                                pagingItems = pagingItems,
                                diffMap = viewModel.diffMapHolder.diffMap,
                                isShowFeedIcon = articleListFeedIcon.value,
                                isShowStickyHeader = articleListDateStickyHeader.value,
                                articleListTonalElevation = articleListTonalElevation.value,
                                isSwipeEnabled = swipeEnabled, // Brief You: made once (see onArticleClick)
                                listState = listState, // Brief You: the pinned day's line
                                groupSimilar = me.ash.reader.brief.ui.style.BriefLook.groupSimilar && (filterState.filter.isAll() || filterState.filter.isUnread()) && filterState.searchContent.isNullOrBlank(), // Lede
                                onClick = onArticleClick, // Brief You: made once
                                onToggleStarred = onToggleStarred,
                                onToggleRead = onToggleRead,
                                onMarkAboveAsRead = onMarkAboveAsRead,
                                onMarkBelowAsRead = onMarkBelowAsRead,
                                onShare = onShare,
                            )
                            item {
                                Spacer(modifier = Modifier.height(128.dp))
                                Spacer(
                                    modifier =
                                        Modifier.windowInsetsBottomHeight(
                                            WindowInsets.navigationBars
                                        )
                                )
                            }
                        }
                        } // Lede: the Column with the gist card
                        // Brief You (Lede, 9 Dec, #34): drag the thumb to fly through the days, with a date bubble.
                        me.ash.reader.brief.motion.DateScroller( // Brief You
                            state = listState,
                            dayAt = { at -> // Brief You
                                var d: String? = null
                                var n = at.coerceAtMost(pagingItems.itemCount - 1)
                                while (n >= 0 && d == null) { d = (pagingItems.peek(n) as? me.ash.reader.domain.model.article.ArticleFlowItem.Date)?.date; n-- }
                                d
                            }, // Brief You
                            modifier = Modifier.align(Alignment.TopEnd), // Brief You
                        ) // Brief You
                    }
                }
            },
            floatingActionButton = {}, // Lede (owner, 12 Dec): the AI gist / Triage pill gave way to the top bar's spark and the gist card (BriefFlowFab kept)
            floatingActionButtonPosition = FabPosition.Center,
            bottomBar = {
                // Brief You: one bar for the whole app (it stays in place between screens); hidden
                // under Triage.
                SharedFilterBarSlot(
                    enabled = showFilterBar && !brief.showTriage,
                    modifier =
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState("filterBar"),
                                animatedVisibilityScope = animatedVisibilityScope,
                            )
                        },
                    filter = filterUiState.filter,
                    filterBarStyle = filterBarStyle.value,
                    filterBarFilled = true,
                    filterBarPadding = filterBarPadding.dp,
                    filterBarTonalElevation = filterBarTonalElevation.value.dp,
                    ai = if (aiShown && ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Bar && !barDocked) me.ash.reader.brief.ui.BarAiButton(aiOpen, onAiTap) else null, // Lede (19 Dec)
                ) {
                    if (filterUiState.filter != it) {
                        me.ash.reader.brief.perf.PerfLog.action("List: switch filter") // Brief You: Nightly stutter log
                        viewModel.changeFilter(filterUiState.copy(filter = it))
                    } else {
                        scope.launch {
                            if (listState.firstVisibleItemIndex != 0) {
                                listState.animateScrollToItem(0)
                            }
                        }
                    }
                }
            },
        )
        currentPullToLoadState?.let {
            PullToSyncIndicator(pullToLoadState = it, isSyncing = isSyncing)
            PullToLoadIndicator(
                state = it,
                loadAction = currentLoadAction,
                bottomPadding = briefPullToLoadPadding(filterBarStyle.value), // Brief You
                modifier =
                    Modifier.windowInsetsPadding(briefPullToLoadInsets) // Brief You
                        .windowInsetsPadding(
                            WindowInsets.safeContent.only(WindowInsetsSides.Horizontal)
                        ),
            )
        }

        // Lede (owner, 18-19 Dec, after Smart RSS): Mark as read and the AI button can float in a bottom corner, and the
        // AI button can sit by the bottom bar. A tap blurs the page and pops the choices out above the button.
        val markReadFloats = ledeButtons.showMarkRead && ledeButtons.markRead != me.ash.reader.brief.ui.MarkReadSpot.TopBar && !filterUiState.filter.isStarred() && !onSearch
        val aiFloats = aiShown && (ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Left || ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Right)
        val floatingBottom = 96.dp // above the bottom bar, as the old floating button sat
        // The same call as the top bar's strip (7 days, 3 days, 1 day, all), so its rules and Undo are unchanged.
        val markReadAll: (me.ash.reader.domain.model.general.MarkAsReadConditions) -> Unit = { condition ->
            viewModel.updateReadStatus(groupId = filterUiState.group?.id, feedId = filterUiState.feed?.id, articleId = null, conditions = condition, isUnread = false)
        }
        val older = me.ash.reader.brief.list.rememberOlderCounts(markReadPopOpen && markReadFloats, filterUiState.group?.id, filterUiState.feed?.id)
        fun olderBadge(c: me.ash.reader.domain.model.general.MarkAsReadConditions, days: String) = older[c]?.let { if (it > 999) "999+" else it.toString() } ?: days
        me.ash.reader.brief.ui.PopOutMenu(
            open = markReadPopOpen && markReadFloats,
            alignEnd = ledeButtons.markRead != me.ash.reader.brief.ui.MarkReadSpot.Left,
            bottom = floatingBottom + 52.dp + 12.dp,
            items = listOf(
                me.ash.reader.brief.ui.PopItem("Older than 7 days", null, badge = olderBadge(me.ash.reader.domain.model.general.MarkAsReadConditions.SevenDays, "7")) { markReadAll(me.ash.reader.domain.model.general.MarkAsReadConditions.SevenDays) },
                me.ash.reader.brief.ui.PopItem("Older than 3 days", null, badge = olderBadge(me.ash.reader.domain.model.general.MarkAsReadConditions.ThreeDays, "3")) { markReadAll(me.ash.reader.domain.model.general.MarkAsReadConditions.ThreeDays) },
                me.ash.reader.brief.ui.PopItem("Older than 1 day", null, badge = olderBadge(me.ash.reader.domain.model.general.MarkAsReadConditions.OneDay, "1")) { markReadAll(me.ash.reader.domain.model.general.MarkAsReadConditions.OneDay) },
                me.ash.reader.brief.ui.PopItem(stringResource(R.string.mark_all_as_read), Icons.Outlined.DoneAll, primary = true) { markReadAll(me.ash.reader.domain.model.general.MarkAsReadConditions.All) },
            ),
            onDismiss = { markReadPopOpen = false },
        )
        // The AI pop-out rises from wherever the ✦ sits: a bottom corner, by the bar, or (top bar, title) from the bottom right.
        me.ash.reader.brief.ui.PopOutMenu(
            open = aiPopOpen && aiShown && (ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.PopOut || (ledeButtons.aiTap == me.ash.reader.brief.ui.AiTap.Split && !aiByTitle)),
            alignEnd = ledeButtons.ai != me.ash.reader.brief.ui.AiSpot.Left,
            bottom = if (aiFloats) floatingBottom + 52.dp + 12.dp else floatingBottom,
            items = listOf(
                me.ash.reader.brief.ui.PopItem(stringResource(R.string.triage), Icons.Outlined.Style) { brief.startTriage(briefListViewModel) },
                me.ash.reader.brief.ui.PopItem(stringResource(R.string.shortcut_gist), Icons.Outlined.AutoAwesome, primary = true) {
                    // The gist card first, so the AI waits for Write the gist (owner's rule, 13-14 Dec).
                    scope.launch {
                        if (listState.firstVisibleItemIndex != 0) listState.animateScrollToItem(0)
                        brief.gistCardOpen = true
                    }
                },
            ),
            onDismiss = { aiPopOpen = false },
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = markReadFloats && (!brief.fabHiddenByFinger || markReadPopOpen),
            modifier = Modifier
                .align(if (ledeButtons.markRead == me.ash.reader.brief.ui.MarkReadSpot.Left) Alignment.BottomStart else Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = floatingBottom),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.8f),
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.8f),
        ) {
            me.ash.reader.brief.ui.LedeFloatingButton(
                icon = Icons.Outlined.DoneAll,
                description = if (markReadPopOpen) "Close" else stringResource(R.string.mark_all_as_read),
                open = markReadPopOpen,
            ) { aiPopOpen = false; markReadPopOpen = !markReadPopOpen }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = aiFloats && (!brief.fabHiddenByFinger || aiOpen),
            modifier = Modifier
                .align(if (ledeButtons.ai == me.ash.reader.brief.ui.AiSpot.Left) Alignment.BottomStart else Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = floatingBottom),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.8f),
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.8f),
        ) {
            me.ash.reader.brief.ui.LedeFloatingButton(
                icon = Icons.Outlined.AutoAwesome,
                description = if (aiOpen) "Close the gist" else stringResource(R.string.flow_fab_gist),
                round = true,
                open = aiOpen,
                onClick = onAiTap,
            )
        }

        // Brief You: inbox zero, Triage and the AI gist sheet.
        BriefFlowOverlays(
            state = brief,
            viewModel = viewModel,
            filterUiState = filterUiState,
            titleText = titleText,
            isTwoPane = isTwoPane,
            openArticleId = readerState.articleId,
            pagingItems = pagingItems,
            navigateToArticle = navigateToArticle,
        )
        me.ash.reader.brief.list.ShowFilterPill() // Brief You (Lede): "Showing: With pictures ✕"
        if (ledeViewOpen) me.ash.reader.brief.list.ViewSheet(listKey = ledeListKey, listName = titleText) { ledeViewOpen = false } // Brief You (Lede)
    }
    } // Brief You (Lede): ListThemed
}

/**
 * Lede (owner, 21 Dec, title mock-ups B and D): Classic and E-ink use Material's small top bar (the title in the bar, the
 * unread line under it); Expressive keeps the large one. A large bar given the small bar's height still opened a tall
 * title area, so the small bar itself is used.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LedeListTopBar(
    plain: Boolean,
    modifier: Modifier,
    title: @Composable () -> Unit,
    expandedHeight: androidx.compose.ui.unit.Dp,
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
    colors: androidx.compose.material3.TopAppBarColors,
) {
    // The small bar stays in place (with the list's scroll behaviour it slid away completely).
    if (plain) androidx.compose.material3.TopAppBar(
        title = title, modifier = modifier, navigationIcon = navigationIcon, actions = actions,
        colors = colors, scrollBehavior = null,
    ) else androidx.compose.material3.LargeTopAppBar(
        title = title, modifier = modifier, navigationIcon = navigationIcon, actions = actions,
        expandedHeight = expandedHeight, colors = colors, scrollBehavior = scrollBehavior,
    )
}
