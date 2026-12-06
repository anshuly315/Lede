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
import me.ash.reader.infrastructure.preference.LocalPullToSwitchArticle
import me.ash.reader.infrastructure.preference.LocalSettings
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.PullToLoadNextFeedPreference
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
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

@Composable
fun InteractionPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    me.ash.reader.brief.ui.LedeGestures.init(context) // Lede
    var ledePullDialog by remember { mutableStateOf<String?>(null) } // Lede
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
    val settings = LocalSettings.current
    val pullToSwitchFeed = settings.pullToSwitchFeed

    val scope = rememberCoroutineScope()
    var initialPageDialogVisible by remember { mutableStateOf(false) }
    var ledeStartPageDialog by remember { mutableStateOf(false) } // Brief You (Lede)
    var initialFilterDialogVisible by remember { mutableStateOf(false) }
    var swipeStartDialogVisible by remember { mutableStateOf(false) }
    var swipeEndDialogVisible by remember { mutableStateOf(false) }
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
                item { me.ash.reader.brief.ui.HapticsSettingsSection() } // Brief You (Lede): Haptics, Off / Light / Strong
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
                    SettingItem( // Brief You (Lede): Discover or the Front page as the start page
                        title = "Start page",
                        desc = me.ash.reader.brief.ui.LedeGestures.startPage.label,
                        onClick = { ledeStartPageDialog = true },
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
                    // Lede: the floating Mark as read button was dropped (the list's top bar has one)
                    SettingItem( // Lede: Briefing from the end of the Feeds list
                        title = "Open Front page from Feeds",
                        desc = if (me.ash.reader.brief.ui.LedeGestures.hideBriefing) "Hidden (Advanced settings)" else me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds.let { it.label + " · " + it.desc },
                        onClick = { ledeBriefingDialog = true },
                    ) {}
                    SettingItem( // Lede: For you from the Feeds page
                        title = "Open Discover",
                        desc = if (me.ash.reader.brief.ui.LedeGestures.hideForYou) "Hidden (Advanced settings)" else me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds.let { it.label + " · " + it.desc },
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
                        desc = "Pull past the top or end of an article",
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
                        // Lede: one way to change article at a time: sideways (pages turn sideways) or by
                        // pulling up and down (pages move up and down).
                        desc = if (me.ash.reader.brief.ui.LedeGestures.swipeArticles)
                            "Swipe sideways to change article"
                        else "Off: pull up or down changes article",
                        onClick = { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) },
                    ) {
                        RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.swipeArticles) { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) }
                    }
                    // Lede: "Reopen the last article" is in Hidden settings now
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede: YouTube, audio and video, external links and sharing are in Hidden settings now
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
        visible = ledeBriefingDialog,
        title = "Open Front page from Feeds",
        options = me.ash.reader.brief.ui.BriefingFromFeeds.entries.map { b ->
            RadioDialogOption(text = b.label, selected = b == me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds) {
                me.ash.reader.brief.ui.LedeGestures.setBriefingFromFeeds(context, b)
            }
        },
    ) { ledeBriefingDialog = false }
    RadioDialog(
        visible = ledeForYouDialog,
        title = "Open Discover",
        options = me.ash.reader.brief.ui.ForYouFromFeeds.entries.map { b ->
            RadioDialogOption(text = b.label, selected = b == me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds) {
                me.ash.reader.brief.ui.LedeGestures.setForYouFromFeeds(context, b)
            }
        },
    ) { ledeForYouDialog = false }

    RadioDialog( // Brief You (Lede)
        visible = ledeStartPageDialog,
        title = "Start page",
        options = me.ash.reader.brief.ui.StartPage.entries.map { p ->
            RadioDialogOption(text = p.label, selected = p == me.ash.reader.brief.ui.LedeGestures.startPage) {
                me.ash.reader.brief.ui.LedeGestures.setStartPage(context, p)
            }
        },
    ) { ledeStartPageDialog = false } // Brief You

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
