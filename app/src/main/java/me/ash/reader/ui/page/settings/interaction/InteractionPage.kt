package me.ash.reader.ui.page.settings.interaction

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.InitialFilterPreference
import me.ash.reader.infrastructure.preference.InitialPagePreference
import me.ash.reader.infrastructure.preference.LocalArticleListSwipeEndAction
import me.ash.reader.infrastructure.preference.LocalArticleListSwipeStartAction
import me.ash.reader.infrastructure.preference.LocalHideEmptyGroups
import me.ash.reader.infrastructure.preference.LocalInitialFilter
import me.ash.reader.infrastructure.preference.LocalInitialPage
import me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalPullToSwitchArticle
import me.ash.reader.infrastructure.preference.LocalSettings
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.infrastructure.preference.PullToLoadNextFeedPreference
import me.ash.reader.infrastructure.preference.SharedContentPreference
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.infrastructure.preference.SwipeEndActionPreference
import me.ash.reader.infrastructure.preference.SwipeStartActionPreference
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.getBrowserAppList
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

@Composable
fun InteractionPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    me.ash.reader.brief.ui.LedeGestures.init(context) // Lede
    var ledePullDialog by remember { mutableStateOf<String?>(null) } // Lede
    var ledeFabDialog by remember { mutableStateOf(false) } // Lede
    var ledeBriefingDialog by remember { mutableStateOf(false) } // Lede
    var ledeForYouDialog by remember { mutableStateOf(false) }
    val initialPage = LocalInitialPage.current
    val initialFilter = LocalInitialFilter.current
    val swipeToStartAction = LocalArticleListSwipeStartAction.current
    val swipeToEndAction = LocalArticleListSwipeEndAction.current
    val markAsReadOnScroll = LocalMarkAsReadOnScroll.current
    val hideEmptyGroups = LocalHideEmptyGroups.current
    val sortUnreadArticles = LocalSortUnreadArticles.current
    val pullToSwitchArticle = LocalPullToSwitchArticle.current
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val sharedContent = LocalSharedContent.current
    val settings = LocalSettings.current
    val pullToSwitchFeed = settings.pullToSwitchFeed

    val scope = rememberCoroutineScope()
    val isOpenLinkSpecificBrowserItemEnabled = remember(openLink) {
        openLink == OpenLinkPreference.SpecificBrowser
    }
    var initialPageDialogVisible by remember { mutableStateOf(false) }
    var initialFilterDialogVisible by remember { mutableStateOf(false) }
    var swipeStartDialogVisible by remember { mutableStateOf(false) }
    var swipeEndDialogVisible by remember { mutableStateOf(false) }
    var openLinkDialogVisible by remember { mutableStateOf(false) }
    var openLinkSpecificBrowserDialogVisible by remember { mutableStateOf(false) }
    var sharedContentDialogVisible by remember { mutableStateOf(false) }
    var showSortUnreadArticlesDialog by remember { mutableStateOf(false) }
    var showPullToLoadDialog by remember { mutableStateOf(false) }

    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack
            )
        },
        content = {
            me.ash.reader.brief.search.SettingsLazyColumn { // Brief You: scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = "Gestures", desc = "") // Lede: named as in Settings
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.on_start),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.initial_page),
                        desc = initialPage.toDesc(context),
                        onClick = {
                            initialPageDialogVisible = true
                        },
                    ) {}
                    SettingItem(
                        title = stringResource(R.string.initial_filter),
                        desc = initialFilter.toDesc(context),
                        onClick = {
                            initialFilterDialogVisible = true
                        },
                    ) {}
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.feeds_page),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.hide_empty_groups),
                        onClick = {
                            hideEmptyGroups.toggle(context, scope)
                        },
                    ) {
                        RYSwitch(activated = hideEmptyGroups.value) {
                            hideEmptyGroups.toggle(context, scope)
                        }
                    }
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.article_list),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.swipe_to_start),
                        desc = swipeToStartAction.desc,
                        onClick = {
                            swipeStartDialogVisible = true
                        },
                    ) {}
                    SettingItem(
                        title = stringResource(R.string.swipe_to_end),
                        desc = swipeToEndAction.desc,
                        onClick = {
                            swipeEndDialogVisible = true
                        },
                    ) {}

                    SettingItem(
                        title = stringResource(R.string.sort_unread_articles),
                        onClick = {
                            showSortUnreadArticlesDialog = true
                        },
                        desc = sortUnreadArticles.description()
                    ) {
                    }

                    SettingItem(
                        title = stringResource(R.string.mark_as_read_on_scroll),
                        onClick = {
                            markAsReadOnScroll.toggle(context, scope)
                        },
                    ) {
                        RYSwitch(activated = markAsReadOnScroll.value) {
                            markAsReadOnScroll.toggle(context, scope)
                        }
                    }

                    SettingItem(
                        title = stringResource(R.string.pull_from_bottom),
                        desc = pullToSwitchFeed.description(),
                        onClick = {
                            showPullToLoadDialog = true
                        },
                    )
                    // Lede: an optional floating "Mark as read" button on the list
                    SettingItem(
                        title = "Mark as read button",
                        desc = if (me.ash.reader.brief.ui.LedeGestures.markReadFab == me.ash.reader.brief.ui.MarkReadFab.Off) "Off"
                            else me.ash.reader.brief.ui.LedeGestures.markReadFab.label + " · marks everything in the list as read",
                        onClick = { ledeFabDialog = true },
                    ) {}
                    SettingItem( // Lede: Briefing from the end of the Feeds list
                        title = "Open Briefing from Feeds",
                        desc = if (me.ash.reader.brief.ui.LedeGestures.hideBriefing) "Hidden (Hidden settings)" else me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds.let { it.label + " · " + it.desc },
                        onClick = { ledeBriefingDialog = true },
                    ) {}
                    SettingItem( // Lede: For you from the Feeds page
                        title = "Open For you",
                        desc = if (me.ash.reader.brief.ui.LedeGestures.hideForYou) "Hidden (Hidden settings)" else me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds.let { it.label + " · " + it.desc },
                        onClick = { ledeForYouDialog = true },
                    ) {}
                    } // Brief You

                    Spacer(modifier = Modifier.height(24.dp))

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Article page", // Lede
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = "Pull on the article", // Lede: the switch for both pulls below
                        desc = "Pull past the top or the bottom of an article to do something",
                        onClick = { pullToSwitchArticle.toggle(context, scope) }) {
                        RYSwitch(activated = pullToSwitchArticle.value) {
                            pullToSwitchArticle.toggle(context, scope)
                        }
                    }
                    if (pullToSwitchArticle.value) {
                        SettingItem(
                            title = "Pull down at the top",
                            desc = me.ash.reader.brief.ui.LedeGestures.pullDown.label.replace("Previous / next article", "Previous article"),
                            onClick = { ledePullDialog = "down" },
                        ) {}
                        SettingItem(
                            title = "Pull up at the end",
                            desc = me.ash.reader.brief.ui.LedeGestures.pullUp.label.replace("Previous / next article", "Next article"),
                            onClick = { ledePullDialog = "up" },
                        ) {}
                    }
                    // Lede: swipe sideways between articles
                    SettingItem(
                        title = "Swipe between articles",
                        desc = "Flick left for the next article, right for the previous one (not on wide tables or carousels)",
                        onClick = { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) },
                    ) {
                        RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.swipeArticles) { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) }
                    }
                    // Lede: reopen the last article when the app starts
                    SettingItem(
                        title = "Reopen the last article",
                        desc = "If you left the app while reading, open that article again on the next start",
                        onClick = { me.ash.reader.brief.ui.LedeGestures.setRestoreLast(context, !me.ash.reader.brief.ui.LedeGestures.restoreLast) },
                    ) {
                        RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.restoreLast) { me.ash.reader.brief.ui.LedeGestures.setRestoreLast(context, !me.ash.reader.brief.ui.LedeGestures.restoreLast) }
                    }
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede: haptic feedback for the whole app
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Feel")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = "Haptic feedback",
                            desc = "A light vibration on taps, swipes and long presses",
                            onClick = { me.ash.reader.brief.ui.LedeGestures.setHaptics(context, !me.ash.reader.brief.ui.LedeGestures.haptics) },
                        ) {
                            RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.haptics) { me.ash.reader.brief.ui.LedeGestures.setHaptics(context, !me.ash.reader.brief.ui.LedeGestures.haptics) }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede: YouTube feeds
                    var ytPlayer by remember { mutableStateOf(me.ash.reader.brief.webview.LedeYouTube.player(context)) }
                    var ytCards by remember { mutableStateOf(me.ash.reader.brief.webview.LedeYouTube.cards(context)) }
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "YouTube")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = "Play YouTube in Lede",
                            desc = "Videos play inside the article with YouTube's own player. Off: they open in the YouTube app",
                            onClick = { ytPlayer = !ytPlayer; me.ash.reader.brief.webview.LedeYouTube.setPlayer(context, ytPlayer) },
                        ) {
                            RYSwitch(activated = ytPlayer) { ytPlayer = !ytPlayer; me.ash.reader.brief.webview.LedeYouTube.setPlayer(context, ytPlayer) }
                        }
                        SettingItem(
                            title = "Videos as cards",
                            desc = "YouTube videos show as big pictures in the article list",
                            onClick = { ytCards = !ytCards; me.ash.reader.brief.webview.LedeYouTube.setCards(context, ytCards) },
                        ) {
                            RYSwitch(activated = ytCards) { ytCards = !ytCards; me.ash.reader.brief.webview.LedeYouTube.setCards(context, ytCards) }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    me.ash.reader.brief.player.PlayerSettings() // Brief You: Audio and video (podcasts, read aloud)

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.external_links),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.initial_open_app),
                        desc = openLink.toDesc(context),
                        onClick = {
                            openLinkDialogVisible = true
                        },
                    ) {}
                    SettingItem(
                        title = stringResource(R.string.open_link_specific_browser),
                        desc = openLinkSpecificBrowser.toDesc(context),
                        enabled = isOpenLinkSpecificBrowserItemEnabled,
                        onClick = {

                            if (isOpenLinkSpecificBrowserItemEnabled) {
                                openLinkSpecificBrowserDialogVisible = true
                            }
                        },
                    ) {}
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.share),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    SettingItem(
                        title = stringResource(R.string.shared_content),
                        desc = sharedContent.toDesc(context),
                        onClick = {
                            sharedContentDialogVisible = true
                        },
                    ) {}
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                    me.ash.reader.brief.triage.TriageSettings() // Brief You: Triage's auto-advance
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    // Lede: what each pull does, and where the "Mark as read" button sits.
    RadioDialog(
        visible = ledePullDialog != null,
        title = if (ledePullDialog == "down") "Pull down at the top" else "Pull up at the end",
        options = me.ash.reader.brief.ui.PullAction.entries.map { a ->
            val current = if (ledePullDialog == "down") me.ash.reader.brief.ui.LedeGestures.pullDown else me.ash.reader.brief.ui.LedeGestures.pullUp
            RadioDialogOption(
                text = if (a == me.ash.reader.brief.ui.PullAction.Article) (if (ledePullDialog == "down") "Previous article" else "Next article") else a.label,
                selected = a == current,
            ) {
                if (ledePullDialog == "down") me.ash.reader.brief.ui.LedeGestures.setPullDown(context, a)
                else me.ash.reader.brief.ui.LedeGestures.setPullUp(context, a)
            }
        },
    ) { ledePullDialog = null }
    RadioDialog(
        visible = ledeFabDialog,
        title = "Mark as read button",
        options = me.ash.reader.brief.ui.MarkReadFab.entries.map { f ->
            RadioDialogOption(text = f.label, selected = f == me.ash.reader.brief.ui.LedeGestures.markReadFab) {
                me.ash.reader.brief.ui.LedeGestures.setMarkReadFab(context, f)
            }
        },
    ) { ledeFabDialog = false }
    RadioDialog(
        visible = ledeBriefingDialog,
        title = "Open Briefing from Feeds",
        options = me.ash.reader.brief.ui.BriefingFromFeeds.entries.map { b ->
            RadioDialogOption(text = b.label, selected = b == me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds) {
                me.ash.reader.brief.ui.LedeGestures.setBriefingFromFeeds(context, b)
            }
        },
    ) { ledeBriefingDialog = false }
    RadioDialog(
        visible = ledeForYouDialog,
        title = "Open For you",
        options = me.ash.reader.brief.ui.ForYouFromFeeds.entries.map { b ->
            RadioDialogOption(text = b.label, selected = b == me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds) {
                me.ash.reader.brief.ui.LedeGestures.setForYouFromFeeds(context, b)
            }
        },
    ) { ledeForYouDialog = false }

    RadioDialog(
        visible = initialPageDialogVisible,
        title = stringResource(R.string.initial_page),
        options = InitialPagePreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == initialPage,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        initialPageDialogVisible = false
    }

    RadioDialog(
        visible = initialFilterDialogVisible,
        title = stringResource(R.string.initial_filter),
        options = InitialFilterPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == initialFilter,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        initialFilterDialogVisible = false
    }

    RadioDialog(
        visible = swipeStartDialogVisible,
        title = stringResource(R.string.swipe_to_start),
        options = SwipeStartActionPreference.values.map {
            RadioDialogOption(
                text = it.desc,
                selected = it == swipeToStartAction,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        swipeStartDialogVisible = false
    }

    RadioDialog(
        visible = swipeEndDialogVisible,
        title = stringResource(R.string.swipe_to_end),
        options = SwipeEndActionPreference.values.map {
            RadioDialogOption(
                text = it.desc,
                selected = it == swipeToEndAction,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        swipeEndDialogVisible = false
    }


    RadioDialog(
        visible = openLinkDialogVisible,
        title = stringResource(R.string.initial_open_app),
        options = OpenLinkPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == openLink,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        openLinkDialogVisible = false
    }

    val browserList = remember(context) {
        context.getBrowserAppList()
    }

    RadioDialog(
        visible = openLinkSpecificBrowserDialogVisible,
        title = stringResource(R.string.open_link_specific_browser),
        options = browserList.map {
            RadioDialogOption(
                text = it.loadLabel(context.packageManager).toString(),
                selected = it.activityInfo.packageName == openLinkSpecificBrowser.packageName,
            ) {
                openLinkSpecificBrowser.copy(packageName = it.activityInfo.packageName)
                    .put(context, scope)
            }
        },
        onDismissRequest = {
            openLinkSpecificBrowserDialogVisible = false
        }
    )

    RadioDialog(
        visible = sharedContentDialogVisible,
        title = stringResource(R.string.shared_content),
        options = SharedContentPreference.values.map {
            RadioDialogOption(
                text = it.toDesc(context),
                selected = it == sharedContent,
            ) {
                it.put(context, scope)
            }
        },
    ) {
        sharedContentDialogVisible = false
    }

    RadioDialog(
        visible = showSortUnreadArticlesDialog,
        title = stringResource(R.string.sort_unread_articles),
        options = SortUnreadArticlesPreference.values.map {
            RadioDialogOption(
                text = it.description(),
                selected = it == sortUnreadArticles,
            ) {
                it.put(context, scope)
            }
        },
        onDismissRequest = {
            showSortUnreadArticlesDialog = false
        }
    )

    RadioDialog(
        visible = showPullToLoadDialog,
        title = stringResource(R.string.pull_from_bottom),
        options = PullToLoadNextFeedPreference.values.map {
            RadioDialogOption(
                text = it.description(),
                selected = it == pullToSwitchFeed,
            ) {
                it.put(context, scope)
            }
        },
        onDismissRequest = {
            showPullToLoadDialog = false
        }
    )
}
