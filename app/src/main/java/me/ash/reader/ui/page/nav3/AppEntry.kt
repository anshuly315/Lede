package me.ash.reader.ui.page.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets // Lede (adaptive UI)
import androidx.compose.foundation.layout.only // Lede (adaptive UI)
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue // Lede (adaptive UI)
import androidx.compose.runtime.remember // Lede (adaptive UI)
import androidx.compose.runtime.setValue // Lede (adaptive UI)
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import me.ash.reader.brief.app.NavEntry // Brief You: every screen gets the back preview
// Brief You
import me.ash.reader.brief.ai.AiSettingsPage
import me.ash.reader.brief.app.BriefNavigationHost
import me.ash.reader.brief.app.backPreviewTransition
import me.ash.reader.brief.filters.FiltersPage
import me.ash.reader.brief.ui.rememberBackPreviewRunning
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.delay
import me.ash.reader.ui.motion.materialSharedAxisXIn
import me.ash.reader.ui.motion.materialSharedAxisXOut
import me.ash.reader.ui.page.adaptive.ArticleData
import me.ash.reader.ui.page.adaptive.ArticleListReaderPage
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.home.feeds.FeedsPage
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.ui.page.settings.SettingsPage
import me.ash.reader.ui.page.settings.accounts.AccountDetailsPage
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.settings.accounts.AccountsPage
import me.ash.reader.ui.page.settings.accounts.AddAccountsPage
import me.ash.reader.ui.page.settings.color.ColorAndStylePage
import me.ash.reader.ui.page.settings.color.DarkThemePage
import me.ash.reader.ui.page.settings.color.feeds.FeedsPageStylePage
import me.ash.reader.ui.page.settings.color.flow.FlowPageStylePage
import me.ash.reader.ui.page.settings.color.reading.BoldCharactersPage
import me.ash.reader.ui.page.settings.color.reading.ReadingImagePage
import me.ash.reader.ui.page.settings.color.reading.ReadingStylePage
import me.ash.reader.ui.page.settings.color.reading.ReadingTextPage
import me.ash.reader.ui.page.settings.color.reading.ReadingTitlePage
import me.ash.reader.ui.page.settings.color.reading.ReadingVideoPage
import me.ash.reader.ui.page.settings.interaction.InteractionPage
import me.ash.reader.ui.page.settings.languages.LanguagesPage
import me.ash.reader.ui.page.settings.tips.LicenseListPage
import me.ash.reader.ui.page.settings.tips.TipsAndSupportPage
import me.ash.reader.ui.page.settings.troubleshooting.TroubleshootingPage
import me.ash.reader.ui.page.startup.StartupPage
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import me.ash.reader.brief.app.LedeOverlay
import me.ash.reader.brief.app.LedeOverlayHost
import me.ash.reader.brief.backup.OnlineCopyRestorePrompt
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.foryou.ForYouFetcher
import me.ash.reader.brief.foryou.ForYouPage
import me.ash.reader.brief.intel.BriefingPage
import me.ash.reader.brief.looks.LedeFirstStart
import me.ash.reader.brief.reading.FullArticleChoice
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.tour.LedeTour
import me.ash.reader.brief.tour.WhatsNew
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.StartPage
import me.ash.reader.brief.ui.adaptive.DeskActions
import me.ash.reader.brief.ui.adaptive.DeskSidebarOverlay
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LedeRail
import me.ash.reader.brief.ui.adaptive.LedeRailInsets
import me.ash.reader.brief.ui.adaptive.LedeSettingsPanes
import me.ash.reader.brief.ui.adaptive.LedeSidebar
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.adaptive.SettingsNav
import me.ash.reader.brief.ui.adaptive.TabletLayout

private const val INITIAL_OFFSET_FACTOR = 0.10f

@OptIn(
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
)
@Composable
fun AppEntry(backStack: NavBackStack<NavKey>) {
    val subscribeViewModel = hiltViewModel<SubscribeViewModel>()

    val appContext = LocalContext.current
    // Lede: an article screen closed straight off the back stack (see the Reading entry below).
    val ledePanesStale = remember { booleanArrayOf(false) }
    val onBack: () -> Unit = {
        // Lede: leaving an article on purpose means it is not reopened on the next start.
        if (backStack.lastOrNull() is Route.Reading) LedeGestures.setLastArticle(appContext, null)
        if ((backStack.lastOrNull() as? Route.Reading)?.articleId != null) ledePanesStale[0] = true // Lede
        LedeOverlay.articleFromPage = false // Brief You (Lede)
        if (backStack.size == 1) backStack[0] = Route.Feeds else backStack.removeLastOrNull()
    }
    // Lede: "speech settings" buttons open Lede's Read aloud page, not Android's.
    DisposableEffect(backStack) {
        me.ash.reader.brief.readaloud.openReadAloudSettings = { backStack.add(Route.ReadAloud) }
        me.ash.reader.brief.list.openSettingsPage = { route, title -> SettingsSearch.target = title; backStack.add(route) } // Brief You (Lede): View menu rows
        onDispose {
            me.ash.reader.brief.readaloud.openReadAloudSettings = null
            me.ash.reader.brief.list.openSettingsPage = null // Brief You (Lede)
        }
    }
    // Lede: haptic feedback on or off for the whole app, and reopening the last article on start.
    LedeGestures.init(appContext)
    val rootView = LocalView.current
    SideEffect { rootView.rootView.isHapticFeedbackEnabled = LedeGestures.haptics }
    LaunchedEffect(Unit) {
        val last = LedeGestures.lastArticle(appContext)
        if (LedeGestures.restoreLast && last != null && backStack.lastOrNull() == Route.Feeds) {
            backStack.add(Route.Reading(last))
        }
        // Brief You (Lede): Discover or the Front page as the start page, laid over Feeds.
        val g = LedeGestures
        val startPage = when (g.startPage) {
            StartPage.Discover -> LedeOverlay.Page.Discover.takeIf { !g.hideForYou }
            StartPage.Front -> LedeOverlay.Page.Front.takeIf { !g.hideBriefing }
            else -> null
        }
        if (startPage != null && !LedeOverlay.startShown && backStack.none { it is Route.Reading && it.articleId != null }) {
            while (backStack.size > 1) backStack.removeLastOrNull()
            backStack[0] = Route.Feeds
            LedeOverlay.open(startPage)
        }
        LedeOverlay.startShown = true // Brief You (Lede): once per launch, not on rotation
    }

    // Lede: "Show me" in the what's-new tour opens its page from wherever the tour was opened
    // (Settings → What's new included): back to Feeds, then the page on top.
    LaunchedEffect(LedeTour.showMe) {
        val target = LedeTour.showMe ?: return@LaunchedEffect
        LedeTour.showMe = null
        val whatsNew = WhatsNew
        val overlay = target == LedeTour.Target.ForYou || target == LedeTour.Target.Briefing || target == LedeTour.Target.AddFeeds || target == LedeTour.Target.Subreddit // Lede: these live over Feeds
        // Lede (owner, 12 Dec): from Help & info's What's new, a settings page opens on top of Help & info,
        // so Back returns there with What's new open again (below). Discover and the Front page live over
        // Feeds, so they still go back to Feeds first.
        val keepStack = whatsNew.reopenAfterTry && !overlay
        if (!keepStack) {
            whatsNew.reopenAfterTry = false
            while (backStack.size > 1) backStack.removeLastOrNull()
            backStack[0] = Route.Feeds
        }
        when (target) {
            LedeTour.Target.ForYou -> LedeOverlay.open(LedeOverlay.Page.Discover)
            LedeTour.Target.Briefing -> LedeOverlay.open(LedeOverlay.Page.Front)
            // Lede (9 Dec): What's new's Try it on a setting opens its page over Feeds; Back returns to Feeds.
            LedeTour.Target.AddAccount -> backStack.add(Route.AddAccounts)
            LedeTour.Target.ColorAndStyle -> backStack.add(Route.ColorAndStyle)
            LedeTour.Target.HelpAndInfo -> backStack.add(Route.TipsAndSupport)
            LedeTour.Target.AddFeeds -> subscribeViewModel.showDrawer(me.ash.reader.brief.feeds.WebPages.EXAMPLE)
            LedeTour.Target.Subreddit -> subscribeViewModel.showDrawer(community = "r/space") // Lede (26 Dec)
        }
        if (keepStack) whatsNew.returnDepth = backStack.size
    }
    // Lede (owner, 12 Dec): Back from the page What's new's Try it opened (stack shorter than with that page on
    // top) opens What's new again, over Help & info.
    LaunchedEffect(backStack.size) {
        val whatsNew = WhatsNew
        if (whatsNew.reopenAfterTry && whatsNew.returnDepth > 0 && backStack.size < whatsNew.returnDepth) {
            whatsNew.open() // clears reopenAfterTry and returnDepth
        }
    }

    // Lede (adaptive UI): with no story open, the story list shows on its own, full width, even on Expanded
    // windows (one pane), instead of beside an empty right side; a story opens the second pane.
    var ledeNoStoryShown by remember { androidx.compose.runtime.mutableStateOf(true) } // Lede
    val ledeListAlone = ledeNoStoryShown && !LedeListAlone.opening && LocalLedeWindow.current.isExpanded // Lede
    val scaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo())
        .copy(defaultPanePreferredWidth = if (me.ash.reader.brief.ui.adaptive.ledeDeskLayout() == TabletLayout.ThreePanes) LedeWidth.ListPaneNarrow else me.ash.reader.brief.ui.adaptive.listPaneWidth(LocalLedeWindow.current)) // Lede (owner, 9 Dec): Three panes, a 340 dp list beside the sidebar // Lede (adaptive UI, phase 3): the list beside an article is 400 dp (440 from 1200 dp)
        .let { if (ledeListAlone && it.maxHorizontalPartitions > 1) it.copy(maxHorizontalPartitions = 1) else it } // Lede
        // Lede (phone test, 9 Dec): under 840 dp (a foldable held upright, a small tablet) a story beside a 400 dp
        // list was only about 300 dp wide, its picture cut off: one pane there, the story full width, as on a phone.
        .let { if (!LocalLedeWindow.current.isExpanded && it.maxHorizontalPartitions > 1) it.copy(maxHorizontalPartitions = 1) else it } // Lede

    val navigator =
        rememberListDetailPaneScaffoldNavigator<ArticleData>(
            scaffoldDirective = scaffoldDirective,
            isDestinationHistoryAware = false,
        )
    val ledeNoStory = navigator.currentDestination?.pane != ListDetailPaneScaffoldRole.Detail // Lede
    val ledeDeskNow = me.ash.reader.brief.ui.adaptive.ledeDeskLayout() // Lede (owner, 9 Dec): the cards and List above show no side-by-side panes
    SideEffect { LedeListAlone.active = ledeListAlone; (!ledeListAlone && scaffoldDirective.maxHorizontalPartitions > 1 && ledeDeskNow != TabletLayout.SidebarCards && ledeDeskNow != TabletLayout.ListAbove).let { if (LedeListAlone.twoPanes != it) LedeListAlone.twoPanes = it }; if (ledeNoStoryShown != ledeNoStory) ledeNoStoryShown = ledeNoStory } // Lede
    LaunchedEffect(ledeNoStory) { if (!ledeNoStory) LedeListAlone.opening = false } // Lede: the story has opened
    // Lede (phone test, 9 Dec): the navigator only moves its panes on a navigation, so a new directive (the list on
    // its own after Back, folding, turning a tablet) left the old panes on screen: a narrow list beside an empty side.
    // Seeking back by nothing moves them to the value the directive gives now.
    LaunchedEffect(navigator.scaffoldValue) { navigator.seekBack(BackNavigationBehavior.PopUntilScaffoldValueChange, 0f) } // Lede
    LaunchedEffect(LedeListAlone.opening) { // Lede (phone test, 9 Dec): a story that never opened doesn't leave the list narrow
        if (LedeListAlone.opening) { kotlinx.coroutines.delay(1500L); LedeListAlone.opening = false } // Lede
    } // Lede

    val backPreviewRunning = rememberBackPreviewRunning() // Brief You
    BriefNavigationHost(backStack) { // Brief You: back preview, shared filter bar
    // Lede: Discover's picture of the day fetched (and its image loaded) at start, so the page
    // slides in with it already there.
    val warmContext = LocalContext.current
    FullArticleChoice.init(warmContext) // Lede: articles opened in full stay in full
    LaunchedEffect(Unit) { ForYouFetcher.warmPicture(warmContext.applicationContext) }
    // Lede (adaptive UI, phase 3): on Expanded windows the navigation rail sits left of everything, so pages slide in beside it.
    val railShown = me.ash.reader.brief.ui.adaptive.ledeRailShown(onStartup = backStack.lastOrNull() == Route.Startup) // Lede
    // Lede (owner, 9 Dec): the tablet layouts (Three panes, Sidebar + cards, List above) have a sidebar in place of the rail.
    val ledeDesk = me.ash.reader.brief.ui.adaptive.ledeDeskLayout(onStartup = backStack.lastOrNull() == Route.Startup) // Lede
    val ledeDeskActions = remember(backStack) { DeskActions( // Lede
        openList = { LedeOverlay.close(); LedeOverlay.articleFromPage = false // Lede
            if (!(backStack.size == 2 && (backStack.lastOrNull() as? Route.Reading)?.articleId == null && backStack.lastOrNull() is Route.Reading)) { // Lede: the list already shows the new filter
                while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds; backStack.add(Route.Reading(null)) } }, // Lede
        toFeeds = { LedeOverlay.articleFromPage = false; while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds }, // Lede
        addFeeds = { while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds; subscribeViewModel.showDrawer() }, // Lede
    ) } // Lede
    var ledeDeskStarted by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) } // Lede
    LaunchedEffect(ledeDesk != null) { // Lede: the tablet layouts start in the story list, not the Feeds page
        if (ledeDesk != null && !ledeDeskStarted && backStack.size == 1 && backStack[0] == Route.Feeds && !LedeOverlay.isOpen) backStack.add(Route.Reading(null)) // Lede
        if (ledeDesk != null) ledeDeskStarted = true // Lede
    } // Lede
    Row(Modifier.fillMaxSize()) { // Lede
    if (ledeDesk != null) LedeSidebar(folded = me.ash.reader.brief.ui.adaptive.deskSidebarFolded(), actions = ledeDeskActions) else // Lede
    if (railShown) LedeRail(onFeeds = { // Lede
        LedeOverlay.articleFromPage = false // Lede
        while (backStack.size > 1) backStack.removeLastOrNull() // Lede
        backStack[0] = Route.Feeds // Lede
    }) // Lede
    Box( // Lede
        Modifier.weight(1f).fillMaxSize() // Lede
            .then(if (railShown || ledeDesk != null) Modifier.consumeWindowInsets(LedeRailInsets.only(WindowInsetsSides.Start)) else Modifier) // Lede: the rail took the start-side insets
    ) { // Lede
    // Lede: Discover and the Front page as pages laid over Feeds (see LedeOverlay).
    LedeOverlayHost(
        isFeedsOnTop = backStack.lastOrNull() == Route.Feeds,
        discover = { close -> ForYouPage(onBack = close, onOpenArticle = { LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede): Back returns to Discover
        front = { close -> BriefingPage(onBack = close, onOpenArticle = { LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede)
        settings = { close -> // Lede (owner, 8 Dec): Settings as a page from the left
            if (LocalLedeWindow.current.isExpanded) LedeSettingsPanes( // Lede (adaptive UI, phase 3): Settings in two panes on Expanded windows
                onClose = close, // Lede
                toFeeds = { close(); while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds }, // Lede
            ) { choose -> // Lede
                SettingsPage(asPage = true, onBack = close, navigateToAccounts = { choose(Route.Accounts) }, navigateToColorAndStyle = { choose(Route.ColorAndStyle) }, // Lede
                    navigateToInteraction = { choose(Route.Interaction) }, navigateToLanguages = { choose(Route.Languages) }, navigateToAiModel = { choose(Route.AiModel) }, // Lede
                    navigateToFilters = { choose(Route.Filters) }, navigateToRoute = { choose(it) }, navigateToTroubleshooting = { choose(Route.Troubleshooting) }, // Lede
                    navigateToTipsAndSupport = { choose(Route.TipsAndSupport) }) // Lede
            } else // Lede
            SettingsPage(
                asPage = true,
                onBack = close,
                navigateToAccounts = { backStack.add(Route.Accounts) },
                navigateToColorAndStyle = { backStack.add(Route.ColorAndStyle) },
                navigateToInteraction = { backStack.add(Route.Interaction) },
                navigateToLanguages = { backStack.add(Route.Languages) },
                navigateToAiModel = { backStack.add(Route.AiModel) },
                navigateToFilters = { backStack.add(Route.Filters) },
                navigateToRoute = { backStack.add(it) },
                navigateToTroubleshooting = { backStack.add(Route.Troubleshooting) },
                navigateToTipsAndSupport = { backStack.add(Route.TipsAndSupport) },
            )
        },
    ) {
    SharedTransitionLayout {
        NavDisplay(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
            backStack = backStack,
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            transitionSpec = {
                backPreviewTransition(backPreviewRunning, forward = true) ?: // Brief You
                materialSharedAxisXIn(
                    initialOffsetX = { (it * INITIAL_OFFSET_FACTOR).toInt() }
                ) togetherWith
                    materialSharedAxisXOut(
                        targetOffsetX = { -(it * INITIAL_OFFSET_FACTOR).toInt() }
                    )
            },
            popTransitionSpec = {
                backPreviewTransition(backPreviewRunning) ?: // Brief You
                materialSharedAxisXIn(
                    initialOffsetX = { -(it * INITIAL_OFFSET_FACTOR).toInt() }
                ) togetherWith
                    materialSharedAxisXOut(targetOffsetX = { (it * INITIAL_OFFSET_FACTOR).toInt() })
            },
            predictivePopTransitionSpec = {
                // Brief You: the back preview, Android's own back animation between screens.
                backPreviewTransition(running = { true }) ?:
                materialSharedAxisXIn(
                    initialOffsetX = { -(it * INITIAL_OFFSET_FACTOR).toInt() }
                ) togetherWith
                    materialSharedAxisXOut(targetOffsetX = { (it * INITIAL_OFFSET_FACTOR).toInt() })
            },
            onBack = { backStack.removeLastOrNull() },
            entryProvider = { key ->
                when (key) {
                    Route.Feeds -> {
                        NavEntry(key) {
                            FeedsPage(
                                subscribeViewModel = subscribeViewModel,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                navigateToSettings = { LedeOverlay.open(LedeOverlay.Page.Settings) }, // Lede (8 Dec): the same page, from the left
                                navigateToForYou = { LedeOverlay.open(LedeOverlay.Page.Discover) }, // Lede: over Feeds
                                navigateToBriefing = { LedeOverlay.open(LedeOverlay.Page.Front) }, // Lede: over Feeds
                                navigationToFlow = { backStack.add(Route.Reading(null)) },
                                navigateToArticle = { backStack.add(Route.Reading(it)) }, // Brief You (Lede): Saved card
                                navigateToAccountList = { backStack.add(Route.Accounts) },
                                navigateToAccountDetail = {
                                    backStack.add(Route.AccountDetails(it))
                                },
                                navigateToFilters = { backStack.add(Route.Filters) }, // Brief You
                            )
                        }
                    }
                    is Route.Reading -> {
                        NavEntry(key) {
                            val key = rememberSaveable(saver = Route.Reading.Saver) { key }

                            LaunchedEffect(key) {
                                if (key.articleId != null) {
                                    delay(50L)
                                    LedeListAlone.leave() // Lede: two panes first, then the story
                                    navigator.navigateTo(
                                        ListDetailPaneScaffoldRole.Detail,
                                        ArticleData(key.articleId),
                                    )
                                } else if (ledePanesStale[0]) {
                                    ledePanesStale[0] = false
                                    // Lede (phone test, 12 Dec): the list opened, but the pane navigator (shared by
                                    // every article screen) still showed the last story. An article opened from
                                    // Discover or the Front page closes with Back straight off its
                                    // screen, without the navigator stepping back to the list, so the next All /
                                    // Unread / Starred list opened on that old story, under the tab bar, with no
                                    // < > neighbours and no page swipes. Step it back to the list first.
                                    // (Only then: a list coming back from Settings keeps its open story.)
                                    val pop = BackNavigationBehavior.PopLatest
                                    while (navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail && navigator.canNavigateBack(pop)) {
                                        if (!navigator.navigateBack(pop)) break
                                    }
                                    if (navigator.currentDestination?.pane == ListDetailPaneScaffoldRole.Detail) {
                                        navigator.navigateTo(ListDetailPaneScaffoldRole.List)
                                    }
                                }
                            }

                            val viewModel = hiltViewModel<ArticleListReaderViewModel>()

                            ArticleListReaderPage(
                                scaffoldDirective = scaffoldDirective,
                                navigator = navigator,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                viewModel = viewModel,
                                onBack = onBack,
                                onNavigateToStylePage = { backStack.add(Route.ReadingPageStyle) },
                                onNavigateToAiSettings = { backStack.add(Route.AiModel) }, // Brief You
                            )
                        }
                    }
                    //                    is Route.Reading -> {
                    //                        NavEntry(key) {
                    //                            val articleId = key.articleId
                    //
                    //                            val readingViewModel: ReadingViewModel =
                    //                                hiltViewModel<
                    //                                    ReadingViewModel,
                    //                                    ReadingViewModel.ReadingViewModelFactory,
                    //                                > { factory ->
                    //                                    factory.create(articleId.toString(), null)
                    //                                }
                    //
                    //                            ReadingPage(
                    //                                readingViewModel = readingViewModel,
                    //                                onBack = onBack,
                    //                                onNavigateToStylePage = {
                    // backStack.add(Route.ReadingPageStyle) },
                    //                            )
                    //                        }
                    //                    }
                    Route.Startup -> {
                        NavEntry(key) {
                            DisposableEffect(Unit) {
                                LogoAnchor.away = true // the opening's mark has no logo to land on here
                                onDispose { WhatsNew.dismiss(); LogoAnchor.away = false } // the first-run tour stands in for What's new; What Lede can do, set as the tour ends, stays (seen on the emulator, 9 Dec: it was cleared here)
                            }
                            // Lede (startup v2, owner 14 Dec): the Night opening, Pick your style, then the tour in that
                            // style with "Where do your feeds live?" as a sheet over Welcome; it ends on Feeds.
                            LedeFirstStart(
                                // Brief You: the tour is left behind, so the back gesture on Feeds
                                // closes the app instead of opening the tour again.
                                onNavigateToFeeds = {
                                    backStack.add(Route.Feeds)
                                    backStack.remove(Route.Startup)
                                },
                            )
                        }
                    }
                    Route.Settings ->
                        NavEntry(key) {
                            SettingsPage(
                                onBack = onBack,
                                navigateToAccounts = { backStack.add(Route.Accounts) },
                                navigateToColorAndStyle = { backStack.add(Route.ColorAndStyle) },
                                navigateToInteraction = { backStack.add(Route.Interaction) },
                                navigateToLanguages = { backStack.add(Route.Languages) },
                                navigateToAiModel = { backStack.add(Route.AiModel) }, // Brief You
                                navigateToFilters = { backStack.add(Route.Filters) }, // Brief You
                                navigateToRoute = { backStack.add(it) }, // Brief You: from the settings search
                                navigateToTroubleshooting = {
                                    backStack.add(Route.Troubleshooting)
                                },
                                navigateToTipsAndSupport = { backStack.add(Route.TipsAndSupport) },
                            )
                        }
                    // Lede (adaptive UI, phase 3): the settings pages moved to brief/ui/adaptive/SettingsEntries.kt, unchanged, so Settings in two panes can use them too.
                    Route.Briefing -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = true)) { BriefingPage(onBack = onBack, onOpenArticle = { backStack.add(Route.Reading(it)) }) } // Lede
                    Route.ForYou -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = false)) { ForYouPage(onBack = onBack) } // Brief You
                    else -> me.ash.reader.brief.ui.adaptive.settingsEntry( // Lede
                        key, SettingsNav(add = { backStack.add(it) }, onBack = onBack, toFeeds = { backStack.add(Route.Feeds) }), // Lede
                        entry = { k, c -> NavEntry(k, content = c) }, // Lede
                    ) ?: NavEntry(key) { throw Exception("Unknown destination") }
                }
            },
        )
    }
    } // Lede: overlay host
    if (ledeDesk != null) DeskSidebarOverlay(ledeDeskActions) // Lede (owner, 9 Dec): the folded sidebar opened over the list
    } // Lede: rail's Box
    } // Lede: rail's Row
    } // Brief You
    // Lede (8 Dec): after a new phone or a fresh install, offers the backup Android brought back.
    OnlineCopyRestorePrompt()
}
