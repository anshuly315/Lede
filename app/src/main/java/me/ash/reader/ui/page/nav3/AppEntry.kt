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

private const val INITIAL_OFFSET_FACTOR = 0.10f

@OptIn(
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
)
@Composable
fun AppEntry(backStack: NavBackStack<NavKey>) {
    val subscribeViewModel = hiltViewModel<SubscribeViewModel>()

    val appContext = androidx.compose.ui.platform.LocalContext.current
    // Lede: an article screen closed straight off the back stack (see the Reading entry below).
    val ledePanesStale = remember { booleanArrayOf(false) }
    val onBack: () -> Unit = {
        // Lede: leaving an article on purpose means it is not reopened on the next start.
        if (backStack.lastOrNull() is Route.Reading) me.ash.reader.brief.ui.LedeGestures.setLastArticle(appContext, null)
        if ((backStack.lastOrNull() as? Route.Reading)?.articleId != null) ledePanesStale[0] = true // Lede
        me.ash.reader.brief.app.LedeOverlay.articleFromPage = false // Brief You (Lede)
        if (backStack.size == 1) backStack[0] = Route.Feeds else backStack.removeLastOrNull()
    }
    // Lede: "speech settings" buttons open Lede's Read aloud page, not Android's.
    androidx.compose.runtime.DisposableEffect(backStack) {
        me.ash.reader.brief.readaloud.openReadAloudSettings = { backStack.add(Route.ReadAloud) }
        me.ash.reader.brief.list.openSettingsPage = { route, title -> me.ash.reader.brief.search.SettingsSearch.target = title; backStack.add(route) } // Brief You (Lede): View menu rows
        onDispose {
            me.ash.reader.brief.readaloud.openReadAloudSettings = null
            me.ash.reader.brief.list.openSettingsPage = null // Brief You (Lede)
        }
    }
    // Lede: haptic feedback on or off for the whole app, and reopening the last article on start.
    me.ash.reader.brief.ui.LedeGestures.init(appContext)
    val rootView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect { rootView.rootView.isHapticFeedbackEnabled = me.ash.reader.brief.ui.LedeGestures.haptics }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val last = me.ash.reader.brief.ui.LedeGestures.lastArticle(appContext)
        if (me.ash.reader.brief.ui.LedeGestures.restoreLast && last != null && backStack.lastOrNull() == Route.Feeds) {
            backStack.add(Route.Reading(last))
        }
        // Brief You (Lede): Discover or the Front page as the start page, laid over Feeds.
        val g = me.ash.reader.brief.ui.LedeGestures
        val startPage = when (g.startPage) {
            me.ash.reader.brief.ui.StartPage.Discover -> me.ash.reader.brief.app.LedeOverlay.Page.Discover.takeIf { !g.hideForYou }
            me.ash.reader.brief.ui.StartPage.Front -> me.ash.reader.brief.app.LedeOverlay.Page.Front.takeIf { !g.hideBriefing }
            else -> null
        }
        if (startPage != null && !me.ash.reader.brief.app.LedeOverlay.startShown && backStack.none { it is Route.Reading && it.articleId != null }) {
            while (backStack.size > 1) backStack.removeLastOrNull()
            backStack[0] = Route.Feeds
            me.ash.reader.brief.app.LedeOverlay.open(startPage)
        }
        me.ash.reader.brief.app.LedeOverlay.startShown = true // Brief You (Lede): once per launch, not on rotation
    }

    // Lede: "Show me" in the what's-new tour opens its page from wherever the tour was opened
    // (Settings → What's new included): back to Feeds, then the page on top.
    androidx.compose.runtime.LaunchedEffect(me.ash.reader.brief.tour.LedeTour.showMe) {
        val target = me.ash.reader.brief.tour.LedeTour.showMe ?: return@LaunchedEffect
        me.ash.reader.brief.tour.LedeTour.showMe = null
        val whatsNew = me.ash.reader.brief.tour.WhatsNew
        val overlay = target == me.ash.reader.brief.tour.LedeTour.Target.ForYou || target == me.ash.reader.brief.tour.LedeTour.Target.Briefing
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
            me.ash.reader.brief.tour.LedeTour.Target.ForYou -> me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.Page.Discover)
            me.ash.reader.brief.tour.LedeTour.Target.Briefing -> me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.Page.Front)
            // Lede (9 Dec): What's new's Try it on a setting opens its page over Feeds; Back returns to Feeds.
            me.ash.reader.brief.tour.LedeTour.Target.AddAccount -> backStack.add(Route.AddAccounts)
            me.ash.reader.brief.tour.LedeTour.Target.ColorAndStyle -> backStack.add(Route.ColorAndStyle)
            me.ash.reader.brief.tour.LedeTour.Target.HelpAndInfo -> backStack.add(Route.TipsAndSupport)
        }
        if (keepStack) whatsNew.returnDepth = backStack.size
    }
    // Lede (owner, 12 Dec): Back from the page What's new's Try it opened (stack shorter than with that page on
    // top) opens What's new again, over Help & info.
    androidx.compose.runtime.LaunchedEffect(backStack.size) {
        val whatsNew = me.ash.reader.brief.tour.WhatsNew
        if (whatsNew.reopenAfterTry && whatsNew.returnDepth > 0 && backStack.size < whatsNew.returnDepth) {
            whatsNew.open() // clears reopenAfterTry and returnDepth
        }
    }

    // Lede (adaptive UI): with no story open, the story list shows on its own, full width, even on Expanded
    // windows (one pane), instead of beside an empty right side; a story opens the second pane.
    var ledeNoStoryShown by remember { androidx.compose.runtime.mutableStateOf(true) } // Lede
    val ledeListAlone = ledeNoStoryShown && !me.ash.reader.brief.ui.adaptive.LedeListAlone.opening && me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isExpanded // Lede
    val scaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo())
        .copy(defaultPanePreferredWidth = if (me.ash.reader.brief.ui.adaptive.ledeDeskLayout() == me.ash.reader.brief.ui.adaptive.TabletLayout.ThreePanes) me.ash.reader.brief.ui.adaptive.LedeWidth.ListPaneNarrow else me.ash.reader.brief.ui.adaptive.listPaneWidth(me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current)) // Lede (owner, 9 Dec): Three panes, a 340 dp list beside the sidebar // Lede (adaptive UI, phase 3): the list beside an article is 400 dp (440 from 1200 dp)
        .let { if (ledeListAlone && it.maxHorizontalPartitions > 1) it.copy(maxHorizontalPartitions = 1) else it } // Lede
        // Lede (phone test, 9 Dec): under 840 dp (a foldable held upright, a small tablet) a story beside a 400 dp
        // list was only about 300 dp wide, its picture cut off: one pane there, the story full width, as on a phone.
        .let { if (!me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isExpanded && it.maxHorizontalPartitions > 1) it.copy(maxHorizontalPartitions = 1) else it } // Lede

    val navigator =
        rememberListDetailPaneScaffoldNavigator<ArticleData>(
            scaffoldDirective = scaffoldDirective,
            isDestinationHistoryAware = false,
        )
    val ledeNoStory = navigator.currentDestination?.pane != ListDetailPaneScaffoldRole.Detail // Lede
    val ledeDeskNow = me.ash.reader.brief.ui.adaptive.ledeDeskLayout() // Lede (owner, 9 Dec): the cards and List above show no side-by-side panes
    androidx.compose.runtime.SideEffect { me.ash.reader.brief.ui.adaptive.LedeListAlone.active = ledeListAlone; (!ledeListAlone && scaffoldDirective.maxHorizontalPartitions > 1 && ledeDeskNow != me.ash.reader.brief.ui.adaptive.TabletLayout.SidebarCards && ledeDeskNow != me.ash.reader.brief.ui.adaptive.TabletLayout.ListAbove).let { if (me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes != it) me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes = it }; if (ledeNoStoryShown != ledeNoStory) ledeNoStoryShown = ledeNoStory } // Lede
    LaunchedEffect(ledeNoStory) { if (!ledeNoStory) me.ash.reader.brief.ui.adaptive.LedeListAlone.opening = false } // Lede: the story has opened
    // Lede (phone test, 9 Dec): the navigator only moves its panes on a navigation, so a new directive (the list on
    // its own after Back, folding, turning a tablet) left the old panes on screen: a narrow list beside an empty side.
    // Seeking back by nothing moves them to the value the directive gives now.
    LaunchedEffect(navigator.scaffoldValue) { navigator.seekBack(androidx.compose.material3.adaptive.navigation.BackNavigationBehavior.PopUntilScaffoldValueChange, 0f) } // Lede
    LaunchedEffect(me.ash.reader.brief.ui.adaptive.LedeListAlone.opening) { // Lede (phone test, 9 Dec): a story that never opened doesn't leave the list narrow
        if (me.ash.reader.brief.ui.adaptive.LedeListAlone.opening) { kotlinx.coroutines.delay(1500L); me.ash.reader.brief.ui.adaptive.LedeListAlone.opening = false } // Lede
    } // Lede

    val backPreviewRunning = rememberBackPreviewRunning() // Brief You
    BriefNavigationHost(backStack) { // Brief You: back preview, shared filter bar
    // Lede: Discover's picture of the day fetched (and its image loaded) at start, so the page
    // slides in with it already there.
    val warmContext = androidx.compose.ui.platform.LocalContext.current
    me.ash.reader.brief.reading.FullArticleChoice.init(warmContext) // Lede: articles opened in full stay in full
    androidx.compose.runtime.LaunchedEffect(Unit) { me.ash.reader.brief.foryou.ForYouFetcher.warmPicture(warmContext.applicationContext) }
    // Lede (adaptive UI, phase 3): on Expanded windows the navigation rail sits left of everything, so pages slide in beside it.
    val railShown = me.ash.reader.brief.ui.adaptive.ledeRailShown(onStartup = backStack.lastOrNull() == Route.Startup) // Lede
    // Lede (owner, 9 Dec): the tablet layouts (Three panes, Sidebar + cards, List above) have a sidebar in place of the rail.
    val ledeDesk = me.ash.reader.brief.ui.adaptive.ledeDeskLayout(onStartup = backStack.lastOrNull() == Route.Startup) // Lede
    val ledeDeskActions = remember(backStack) { me.ash.reader.brief.ui.adaptive.DeskActions( // Lede
        openList = { me.ash.reader.brief.app.LedeOverlay.close(); me.ash.reader.brief.app.LedeOverlay.articleFromPage = false // Lede
            if (!(backStack.size == 2 && (backStack.lastOrNull() as? Route.Reading)?.articleId == null && backStack.lastOrNull() is Route.Reading)) { // Lede: the list already shows the new filter
                while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds; backStack.add(Route.Reading(null)) } }, // Lede
        toFeeds = { me.ash.reader.brief.app.LedeOverlay.articleFromPage = false; while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds }, // Lede
        addFeeds = { while (backStack.size > 1) backStack.removeLastOrNull(); backStack[0] = Route.Feeds; subscribeViewModel.showDrawer() }, // Lede
    ) } // Lede
    var ledeDeskStarted by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) } // Lede
    LaunchedEffect(ledeDesk != null) { // Lede: the tablet layouts start in the story list, not the Feeds page
        if (ledeDesk != null && !ledeDeskStarted && backStack.size == 1 && backStack[0] == Route.Feeds && !me.ash.reader.brief.app.LedeOverlay.isOpen) backStack.add(Route.Reading(null)) // Lede
        if (ledeDesk != null) ledeDeskStarted = true // Lede
    } // Lede
    androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) { // Lede
    if (ledeDesk != null) me.ash.reader.brief.ui.adaptive.LedeSidebar(folded = me.ash.reader.brief.ui.adaptive.deskSidebarFolded(), actions = ledeDeskActions) else // Lede
    if (railShown) me.ash.reader.brief.ui.adaptive.LedeRail(onFeeds = { // Lede
        me.ash.reader.brief.app.LedeOverlay.articleFromPage = false // Lede
        while (backStack.size > 1) backStack.removeLastOrNull() // Lede
        backStack[0] = Route.Feeds // Lede
    }) // Lede
    androidx.compose.foundation.layout.Box( // Lede
        Modifier.weight(1f).fillMaxSize() // Lede
            .then(if (railShown || ledeDesk != null) Modifier.consumeWindowInsets(me.ash.reader.brief.ui.adaptive.LedeRailInsets.only(androidx.compose.foundation.layout.WindowInsetsSides.Start)) else Modifier) // Lede: the rail took the start-side insets
    ) { // Lede
    // Lede: Discover and the Front page as pages laid over Feeds (see LedeOverlay).
    me.ash.reader.brief.app.LedeOverlayHost(
        isFeedsOnTop = backStack.lastOrNull() == Route.Feeds,
        discover = { close -> me.ash.reader.brief.foryou.ForYouPage(onBack = close, onOpenArticle = { me.ash.reader.brief.app.LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede): Back returns to Discover
        front = { close -> me.ash.reader.brief.intel.BriefingPage(onBack = close, onOpenArticle = { me.ash.reader.brief.app.LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede)
        settings = { close -> // Lede (owner, 8 Dec): Settings as a page from the left
            if (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isExpanded) me.ash.reader.brief.ui.adaptive.LedeSettingsPanes( // Lede (adaptive UI, phase 3): Settings in two panes on Expanded windows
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
                                navigateToSettings = { me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.Page.Settings) }, // Lede (8 Dec): the same page, from the left
                                navigateToForYou = { me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.Page.Discover) }, // Lede: over Feeds
                                navigateToBriefing = { me.ash.reader.brief.app.LedeOverlay.open(me.ash.reader.brief.app.LedeOverlay.Page.Front) }, // Lede: over Feeds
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
                                    me.ash.reader.brief.ui.adaptive.LedeListAlone.leave() // Lede: two panes first, then the story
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
                                    val pop = androidx.compose.material3.adaptive.navigation.BackNavigationBehavior.PopLatest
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
                            // Lede (8 Dec): first, where the feeds are kept (this phone, your own server, a
                            // service); then the tour. A server account is signed in before the tour starts.
                            androidx.compose.runtime.DisposableEffect(Unit) {
                                me.ash.reader.brief.brand.LogoAnchor.away = true // the opening's mark has no logo to land on here
                                onDispose { me.ash.reader.brief.tour.WhatsNew.dismiss(); me.ash.reader.brief.brand.LogoAnchor.away = false } // the first-run tour stands in for What's new; What Lede can do, set as the tour ends, stays (seen on the emulator, 9 Dec: it was cleared here)
                            }
                            val placeChosen = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                            // Lede (owner, 12 Dec): then Pick your look; "Use <look>" plays that look's opening into the tour.
                            val lookPicked = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                            val playIntro = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                            val lookContext = androidx.compose.ui.platform.LocalContext.current
                            if (!placeChosen.value) me.ash.reader.brief.accounts.AccountChooserHost(
                                firstRun = true,
                                onLocal = { placeChosen.value = true },
                                onAdded = { placeChosen.value = true },
                            ) else if (!lookPicked.value) me.ash.reader.brief.looks.LookPicker(
                                onUse = { look ->
                                    me.ash.reader.brief.splash.OpeningPrefs.useLook(lookContext, look)
                                    playIntro.value = true
                                    lookPicked.value = true
                                },
                                // Skip keeps today's opening; the tour is drawn in Signal line.
                                onSkip = {
                                    me.ash.reader.brief.looks.LookPrefs.setTourLook(lookContext, me.ash.reader.brief.looks.StartupLook.Signal)
                                    lookPicked.value = true
                                },
                            ) else
                            // Brief You: the tour, with Read You's agreement on its last page
                            me.ash.reader.brief.tour.BriefFirstRun(
                                playIntro = playIntro.value,
                                // Brief You: the tour is left behind, so the back gesture on Feeds
                                // closes the app instead of opening the tour again.
                                onNavigateToFeeds = {
                                    backStack.add(Route.Feeds)
                                    backStack.remove(Route.Startup)
                                },
                                onNavigateToAi = { backStack.add(Route.AiModel) },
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
                    Route.Briefing -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = true)) { me.ash.reader.brief.intel.BriefingPage(onBack = onBack, onOpenArticle = { backStack.add(Route.Reading(it)) }) } // Lede
                    Route.ForYou -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = false)) { me.ash.reader.brief.foryou.ForYouPage(onBack = onBack) } // Brief You
                    else -> me.ash.reader.brief.ui.adaptive.settingsEntry( // Lede
                        key, me.ash.reader.brief.ui.adaptive.SettingsNav(add = { backStack.add(it) }, onBack = onBack, toFeeds = { backStack.add(Route.Feeds) }), // Lede
                        entry = { k, c -> NavEntry(k, content = c) }, // Lede
                    ) ?: NavEntry(key) { throw Exception("Unknown destination") }
                }
            },
        )
    }
    } // Lede: overlay host
    if (ledeDesk != null) me.ash.reader.brief.ui.adaptive.DeskSidebarOverlay(ledeDeskActions) // Lede (owner, 9 Dec): the folded sidebar opened over the list
    } // Lede: rail's Box
    } // Lede: rail's Row
    } // Brief You
    // Lede (8 Dec): after a new phone or a fresh install, offers the backup Android brought back.
    me.ash.reader.brief.backup.OnlineCopyRestorePrompt()
}
