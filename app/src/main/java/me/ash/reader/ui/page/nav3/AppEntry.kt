package me.ash.reader.ui.page.nav3

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    val onBack: () -> Unit = {
        // Lede: leaving an article on purpose means it is not reopened on the next start.
        if (backStack.lastOrNull() is Route.Reading) me.ash.reader.brief.ui.LedeGestures.setLastArticle(appContext, null)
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
        val page = when (me.ash.reader.brief.tour.LedeTour.showMe) {
            me.ash.reader.brief.tour.LedeTour.Target.ForYou -> me.ash.reader.brief.app.LedeOverlay.Page.Discover
            me.ash.reader.brief.tour.LedeTour.Target.Briefing -> me.ash.reader.brief.app.LedeOverlay.Page.Front
            null -> return@LaunchedEffect
        }
        me.ash.reader.brief.tour.LedeTour.showMe = null
        while (backStack.size > 1) backStack.removeLastOrNull()
        backStack[0] = Route.Feeds
        me.ash.reader.brief.app.LedeOverlay.open(page)
    }

    val scaffoldDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo())

    val navigator =
        rememberListDetailPaneScaffoldNavigator<ArticleData>(
            scaffoldDirective = scaffoldDirective,
            isDestinationHistoryAware = false,
        )

    val backPreviewRunning = rememberBackPreviewRunning() // Brief You
    BriefNavigationHost(backStack) { // Brief You: back preview, shared filter bar
    // Lede: Discover's picture of the day fetched (and its image loaded) at start, so the page
    // slides in with it already there.
    val warmContext = androidx.compose.ui.platform.LocalContext.current
    me.ash.reader.brief.reading.FullArticleChoice.init(warmContext) // Lede: articles opened in full stay in full
    androidx.compose.runtime.LaunchedEffect(Unit) { me.ash.reader.brief.foryou.ForYouFetcher.warmPicture(warmContext.applicationContext) }
    // Lede: Discover and the Front page as pages laid over Feeds (see LedeOverlay).
    me.ash.reader.brief.app.LedeOverlayHost(
        isFeedsOnTop = backStack.lastOrNull() == Route.Feeds,
        discover = { close -> me.ash.reader.brief.foryou.ForYouPage(onBack = close, onOpenArticle = { me.ash.reader.brief.app.LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede): Back returns to Discover
        front = { close -> me.ash.reader.brief.intel.BriefingPage(onBack = close, onOpenArticle = { me.ash.reader.brief.app.LedeOverlay.articleFromPage = true; backStack.add(Route.Reading(it)) }) }, // Brief You (Lede)
        settings = { close -> // Lede (owner, 8 Dec): Settings as a page from the left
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
                                    navigator.navigateTo(
                                        ListDetailPaneScaffoldRole.Detail,
                                        ArticleData(key.articleId),
                                    )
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
                                onDispose { me.ash.reader.brief.tour.LedeTour.dismiss(); me.ash.reader.brief.brand.LogoAnchor.away = false } // the first-run tour stands in for What's new
                            }
                            val placeChosen = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                            if (!placeChosen.value) me.ash.reader.brief.accounts.AccountChooserHost(
                                firstRun = true,
                                onLocal = { placeChosen.value = true },
                                onAdded = { placeChosen.value = true },
                            ) else
                            // Brief You: the tour, with Read You's agreement on its last page
                            me.ash.reader.brief.tour.BriefFirstRun(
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
                    Route.Accounts ->
                        NavEntry(key) {
                            // Lede: with only the local account, "Feeds & sync" opens its settings directly.
                            val accountsVm = hiltViewModel<AccountViewModel>()
                            val accountList = accountsVm.accounts.collectAsStateValue(initial = null)
                            val only = accountList?.singleOrNull()
                            if (only != null) {
                                androidx.compose.runtime.LaunchedEffect(only.id) { only.id?.let { accountsVm.initData(it) } }
                                AccountDetailsPage(viewModel = accountsVm, onBack = onBack, navigateToFeeds = { backStack.add(Route.Feeds) }, navigateToAddAccount = { backStack.add(Route.AddAccounts) })
                            } else if (accountList != null) AccountsPage(
                                onBack = onBack,
                                navigateToAddAccount = { backStack.add(Route.AddAccounts) },
                                navigateToAccountDetails = {
                                    backStack.add(Route.AccountDetails(it))
                                },
                            )
                        }
                    is Route.AccountDetails ->
                        NavEntry(key) {
                            AccountDetailsPage(
                                viewModel =
                                    hiltViewModel<AccountViewModel>().also {
                                        it.initData(key.accountId)
                                    },
                                onBack = onBack,
                                navigateToFeeds = { backStack.add(Route.Feeds) },
                            )
                        }
                    Route.AddAccounts ->
                        NavEntry(key) {
                            AddAccountsPage(
                                onBack = onBack,
                                navigateToAccountDetails = {
                                    backStack.add(Route.AccountDetails(it))
                                },
                            )
                        }
                    Route.ColorAndStyle ->
                        NavEntry(key) {
                            ColorAndStylePage(
                                onBack = onBack,
                                navigateToDarkTheme = { backStack.add(Route.DarkTheme) },
                                navigateToFeedsPageStyle = { backStack.add(Route.FeedsPageStyle) },
                                navigateToFlowPageStyle = { backStack.add(Route.FlowPageStyle) },
                                navigateToBottomBar = { backStack.add(Route.BottomBar) }, // Brief You
                                navigateToReadingPageStyle = {
                                    backStack.add(Route.ReadingPageStyle)
                                },
                            )
                        }
                    Route.DarkTheme -> NavEntry(key) { DarkThemePage(onBack = onBack) }
                    Route.FeedsPageStyle -> NavEntry(key) { FeedsPageStylePage(onBack = onBack) }
                    Route.FlowPageStyle -> NavEntry(key) { FlowPageStylePage(onBack = onBack) }
                    Route.BottomBar -> NavEntry(key) { me.ash.reader.brief.ui.style.BottomBarPage(onBack = onBack) } // Brief You
                    Route.ReadingPageStyle ->
                        NavEntry(key) {
                            ReadingStylePage(
                                onBack = onBack,
                                navigateToReadingBoldCharacters = {
                                    backStack.add(Route.ReadingBoldCharacters)
                                },
                                navigateToReadingPageTitle = {
                                    backStack.add(Route.ReadingPageTitle)
                                },
                                navigateToReadingPageText = {
                                    backStack.add(Route.ReadingPageText)
                                },
                                navigateToReadingPageImage = {
                                    backStack.add(Route.ReadingPageImage)
                                },
                                navigateToReadingPageVideo = {
                                    backStack.add(Route.ReadingPageVideo)
                                },
                            )
                        }
                    Route.ReadingBoldCharacters ->
                        NavEntry(key) { BoldCharactersPage(onBack = onBack) }
                    Route.ReadingPageTitle -> NavEntry(key) { ReadingTitlePage(onBack = onBack) }
                    Route.ReadingPageText -> NavEntry(key) { ReadingTextPage(onBack = onBack) }
                    Route.ReadingPageImage -> NavEntry(key) { ReadingImagePage(onBack = onBack) }
                    Route.ReadingPageVideo -> NavEntry(key) { ReadingVideoPage(onBack = onBack) }
                    Route.Interaction -> NavEntry(key) { InteractionPage(onBack = onBack) }
                    Route.ReadAloud -> NavEntry(key) { me.ash.reader.brief.readaloud.ReadAloudSettingsPage(onBack = onBack) } // Lede
                    Route.Notifications -> NavEntry(key) { me.ash.reader.brief.notifications.NotificationsPage(onBack = onBack) } // Brief You (Lede)
                    Route.AiActions -> NavEntry(key) { me.ash.reader.brief.ai.AiActionsPage(onBack = onBack) } // Lede
                    Route.BriefingPrompts -> NavEntry(key) { AiSettingsPage(onBack = onBack, only = "prompts") } // Lede
                    Route.Glass -> NavEntry(key) { me.ash.reader.brief.ui.style.GlassPage(onBack = onBack) } // Lede
                    Route.Opening -> NavEntry(key) { me.ash.reader.brief.splash.OpeningPage(onBack = onBack) } // Lede
                    Route.HiddenSettings -> NavEntry(key) { me.ash.reader.brief.ui.style.HiddenSettingsPage(onBack = onBack) } // Lede
                    Route.SavedWords -> NavEntry(key) { me.ash.reader.brief.ai.SavedWordsPage(onBack = onBack) } // Lede
                    Route.Languages -> NavEntry(key) { LanguagesPage(onBack = onBack) }
                    Route.AiModel -> NavEntry(key) { AiSettingsPage(onBack = onBack) } // Brief You
                    Route.Filters -> NavEntry(key) { FiltersPage(onBack = onBack) } // Brief You
                    Route.Briefing -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = true)) { me.ash.reader.brief.intel.BriefingPage(onBack = onBack, onOpenArticle = { backStack.add(Route.Reading(it)) }) } // Lede
                    Route.ForYou -> NavEntry(key, metadata = me.ash.reader.brief.app.overlayPageTransitions(fromBottom = false)) { me.ash.reader.brief.foryou.ForYouPage(onBack = onBack) } // Brief You
                    Route.ReadingStats -> NavEntry(key) { me.ash.reader.brief.stats.ReadingStatsPage(onBack = onBack) } // Brief You
                    Route.Troubleshooting -> NavEntry(key) { TroubleshootingPage(onBack = onBack) }
                    Route.TipsAndSupport ->
                        NavEntry(key) {
                            TipsAndSupportPage(
                                onBack = onBack,
                                navigateToLicenseList = { backStack.add(Route.LicenseList) },
                                navigateToAiModel = { backStack.add(Route.AiModel) }, // Brief You
                                navigateToHidden = { backStack.add(Route.HiddenSettings) }, // Lede
                            )
                        }
                    Route.LicenseList -> NavEntry(key) { LicenseListPage(onBack = onBack) }
                    else -> NavEntry(key) { throw Exception("Unknown destination") }
                }
            },
        )
    }
    } // Lede: overlay host
    } // Brief You
    // Lede (8 Dec): after a new phone or a fresh install, offers the backup Android brought back.
    me.ash.reader.brief.backup.OnlineCopyRestorePrompt()
}
