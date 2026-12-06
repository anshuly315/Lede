package me.ash.reader.ui.page.settings.interaction

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article // Brief You
import androidx.compose.material.icons.outlined.Vibration // Brief You
import androidx.compose.material.icons.outlined.Style // Brief You
import androidx.compose.material.icons.outlined.Swipe // Brief You
import androidx.compose.material.icons.outlined.UnfoldMore // Brief You
import androidx.compose.material.icons.outlined.Newspaper // Brief You
import androidx.compose.material.icons.outlined.SwipeDown // Brief You
import androidx.compose.material.icons.outlined.SwipeUp // Brief You
import androidx.compose.material.icons.outlined.DoneAll // Brief You
import androidx.compose.material.icons.outlined.SwapVert // Brief You
import androidx.compose.material.icons.outlined.SwipeRight // Brief You
import androidx.compose.material.icons.outlined.SwipeLeft // Brief You
import androidx.compose.material.icons.outlined.ViewAgenda // Brief You
import androidx.compose.material.icons.outlined.FolderOff // Brief You
import androidx.compose.material.icons.outlined.FilterList // Brief You
import androidx.compose.material.icons.outlined.Explore // Brief You
import androidx.compose.material.icons.outlined.Dashboard // Brief You
import androidx.compose.material.icons.outlined.Home // Brief You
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
            // Brief You (Lede, owner, 6 Dec evening): the page as folds with icons and a summary of each
            // group's choices; it fills the screen and scrolls only when folds are open.
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 8.dp) {
                item { DisplayText(text = "Gestures", desc = "") } // Lede: named as in Settings
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Home, title = "Start",
                        summary = initialPage.toDesc(context) + " · " + initialFilter.toDesc(context) + (if (hideEmptyGroups.value) " · empty folders hidden" else ""),
                        keys = listOf(stringResource(R.string.initial_page), "Start page", stringResource(R.string.initial_filter), stringResource(R.string.hide_empty_groups)),
                    ) {
                        SettingItem(title = stringResource(R.string.initial_page), desc = initialPage.toDesc(context), icon = Icons.Outlined.Dashboard, onClick = { initialPageDialogVisible = true }) {}
                        SettingItem(title = "Start page", desc = me.ash.reader.brief.ui.LedeGestures.startPage.label, icon = Icons.Outlined.Explore, onClick = { ledeStartPageDialog = true }) {}
                        SettingItem(title = stringResource(R.string.initial_filter), desc = initialFilter.toDesc(context), icon = Icons.Outlined.FilterList, onClick = { initialFilterDialogVisible = true }) {}
                        SettingItem(title = stringResource(R.string.hide_empty_groups), icon = Icons.Outlined.FolderOff, onClick = { hideEmptyGroups.toggle(context, scope) }) {
                            RYSwitch(activated = hideEmptyGroups.value) { hideEmptyGroups.toggle(context, scope) }
                        }
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.ViewAgenda, title = "Lists",
                        summary = "Swipe right " + swipeToEndAction.desc + " · left " + swipeToStartAction.desc + (if (markAsReadOnScroll.value) " · read while scrolling" else ""),
                        keys = listOf(stringResource(R.string.swipe_to_start), stringResource(R.string.swipe_to_end), stringResource(R.string.sort_unread_articles), stringResource(R.string.mark_as_read_on_scroll), stringResource(R.string.pull_from_bottom)),
                    ) {
                        SettingItem(title = stringResource(R.string.swipe_to_start), desc = swipeToStartAction.desc, icon = Icons.Outlined.SwipeLeft, onClick = { swipeStartDialogVisible = true }) {}
                        SettingItem(title = stringResource(R.string.swipe_to_end), desc = swipeToEndAction.desc, icon = Icons.Outlined.SwipeRight, onClick = { swipeEndDialogVisible = true }) {}
                        SettingItem(title = stringResource(R.string.sort_unread_articles), desc = sortUnreadArticles.description(), icon = Icons.Outlined.SwapVert, onClick = { showSortUnreadArticlesDialog = true }) {}
                        SettingItem(title = stringResource(R.string.mark_as_read_on_scroll), icon = Icons.Outlined.DoneAll, onClick = { markAsReadOnScroll.toggle(context, scope) }) {
                            RYSwitch(activated = markAsReadOnScroll.value) { markAsReadOnScroll.toggle(context, scope) }
                        }
                        SettingItem(title = stringResource(R.string.pull_from_bottom), desc = pullToSwitchFeed.description(), icon = Icons.Outlined.SwipeUp, onClick = { showPullToLoadDialog = true })
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Newspaper, title = "Front page and Discover",
                        summary = (if (me.ash.reader.brief.ui.LedeGestures.hideBriefing) "Front page hidden" else "Front page: " + me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds.label) + " · " + (if (me.ash.reader.brief.ui.LedeGestures.hideForYou) "Discover hidden" else "Discover: " + me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds.label),
                        keys = listOf("Open Front page from Feeds", "Open Discover"),
                    ) {
                        SettingItem(title = "Open Front page from Feeds", desc = if (me.ash.reader.brief.ui.LedeGestures.hideBriefing) "Hidden (Advanced settings)" else me.ash.reader.brief.ui.LedeGestures.briefingFromFeeds.let { it.label + " · " + it.desc }, icon = Icons.Outlined.Newspaper, onClick = { ledeBriefingDialog = true }) {}
                        SettingItem(title = "Open Discover", desc = if (me.ash.reader.brief.ui.LedeGestures.hideForYou) "Hidden (Advanced settings)" else me.ash.reader.brief.ui.LedeGestures.forYouFromFeeds.let { it.label + " · " + it.desc }, icon = Icons.Outlined.Explore, onClick = { ledeForYouDialog = true }) {}
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.AutoMirrored.Outlined.Article, title = "Article page",
                        summary = (if (me.ash.reader.brief.ui.LedeGestures.swipeArticles) "Swipe sideways between articles" else "Pull up or down changes article") + if (pullToSwitchArticle.value) " · pulls on" else " · pulls off",
                        keys = listOf("Pull on the article", "Pull down at the top", "Pull up at the end", "Swipe between articles"),
                    ) {
                        SettingItem(title = "Pull on the article", desc = "Pull past the top or end of an article", icon = Icons.Outlined.UnfoldMore, onClick = { pullToSwitchArticle.toggle(context, scope) }) {
                            RYSwitch(activated = pullToSwitchArticle.value) { pullToSwitchArticle.toggle(context, scope) }
                        }
                        if (pullToSwitchArticle.value) {
                            SettingItem(title = "Pull down at the top", desc = me.ash.reader.brief.ui.LedeGestures.pullDown.label.replace("Previous / next article", "Previous article"), icon = Icons.Outlined.SwipeDown, onClick = { ledePullDialog = "down" }) {}
                            SettingItem(title = "Pull up at the end", desc = me.ash.reader.brief.ui.LedeGestures.pullUp.label.replace("Previous / next article", "Next article"), icon = Icons.Outlined.SwipeUp, onClick = { ledePullDialog = "up" }) {}
                        }
                        SettingItem(
                            title = "Swipe between articles",
                            desc = if (me.ash.reader.brief.ui.LedeGestures.swipeArticles) "Swipe sideways to change article" else "Off: pull up or down changes article",
                            icon = Icons.Outlined.Swipe,
                            onClick = { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) },
                        ) { RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.swipeArticles) { me.ash.reader.brief.ui.LedeGestures.setSwipeArticles(context, !me.ash.reader.brief.ui.LedeGestures.swipeArticles) } }
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(icon = Icons.Outlined.Style, title = "Triage", summary = "What happens after each card") {
                        me.ash.reader.brief.triage.TriageSettings() // Brief You: Triage's auto-advance
                    }
                }
                item {
                    me.ash.reader.brief.ui.LedeFold(
                        icon = Icons.Outlined.Vibration, title = "Haptics",
                        summary = me.ash.reader.brief.ui.LedeHaptics.strength.name + " · taps, ticks, swipes, holds",
                        keys = listOf("Haptics"),
                    ) { me.ash.reader.brief.ui.HapticsSettingsSection() } // Brief You (Lede): Haptics, Off / Light / Strong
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
