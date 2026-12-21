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
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "In a list", // Lede (owner, 21 Dec, note 17): groups by where the gesture is made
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

                    // Lede (owner, 20 Dec, settings clean-up): Sort unread articles is a list setting, set on List defaults only.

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
                    } // list group
                    Spacer(modifier = Modifier.height(24.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "On the Feeds page")
                    me.ash.reader.brief.ui.SettingGroup {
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
                        text = "In an article", // Lede
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    // Lede (owner, 12 Dec): each sideways swipe has its own action; Nothing turns it off.
                    SettingItem(
                        title = "Swipe left",
                        desc = me.ash.reader.brief.ui.LedeGestures.swipeLeft.let { if (it == me.ash.reader.brief.ui.PullAction.Article) "Next article" else it.label },
                        onClick = { ledePullDialog = "left" },
                    ) {}
                    SettingItem(
                        title = "Swipe right",
                        desc = me.ash.reader.brief.ui.LedeGestures.swipeRight.let { if (it == me.ash.reader.brief.ui.PullAction.Article) "Previous article" else it.label },
                        onClick = { ledePullDialog = "right" },
                    ) {}
                    // Lede (owner, 13 Dec): Day ↔ Night without a button in the reading bar.
                    SettingItem(
                        title = "Two-finger swipe down",
                        desc = "Switch between Day and Night while reading",
                        onClick = { me.ash.reader.brief.ui.LedeGestures.let { it.setTwoFingerTheme(context, !it.twoFingerTheme) } },
                    ) {
                        RYSwitch(activated = me.ash.reader.brief.ui.LedeGestures.twoFingerTheme) {
                            me.ash.reader.brief.ui.LedeGestures.let { it.setTwoFingerTheme(context, !it.twoFingerTheme) }
                        }
                    }
                    // Lede (owner, 17-19 Dec): pinch on the article for text size (the menu's size row is gone).
                    me.ash.reader.brief.ui.LedeButtons.init(context)
                    SettingItem(
                        title = "Pinch to change text size",
                        desc = "Two fingers apart for bigger text, together for smaller",
                        onClick = { me.ash.reader.brief.ui.LedeButtons.let { it.setPinchText(context, !it.pinchText) } },
                    ) {
                        RYSwitch(activated = me.ash.reader.brief.ui.LedeButtons.pinchText) {
                            me.ash.reader.brief.ui.LedeButtons.let { it.setPinchText(context, !it.pinchText) }
                        }
                    }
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
                            desc = me.ash.reader.brief.ui.LedeGestures.pullDown.label,
                            onClick = { ledePullDialog = "down" },
                        ) {}
                        SettingItem(
                            title = "Pull up at the end",
                            desc = me.ash.reader.brief.ui.LedeGestures.pullUp.label,
                            onClick = { ledePullDialog = "up" },
                        ) {}
                    }
                    // Lede: "Reopen the last article" is in Hidden settings now
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede: YouTube, audio and video, external links and sharing are in Hidden settings now
                    // Lede (owner, 7 Dec): Triage's settings are on the Start & Feeds page
                }
                item { me.ash.reader.brief.ui.HapticsSettingsSection() } // Lede (owner, 21 Dec, note 17): Haptics last, after the gestures
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    // Lede: what each swipe and pull does (12 Dec: changing article is for the swipes only).
    run {
        val g = me.ash.reader.brief.ui.LedeGestures
        val which = ledePullDialog
        val sideways = which == "left" || which == "right"
        val choices = if (sideways) me.ash.reader.brief.ui.PullAction.entries else me.ash.reader.brief.ui.PullAction.forPulls
        val current = when (which) { "left" -> g.swipeLeft; "right" -> g.swipeRight; "down" -> g.pullDown; else -> g.pullUp }
        RadioDialog(
            visible = which != null,
            title = when (which) { "left" -> "Swipe left"; "right" -> "Swipe right"; "down" -> "Pull down at the top"; else -> "Pull up at the end" },
            options = choices.map { a ->
                RadioDialogOption(
                    text = if (a == me.ash.reader.brief.ui.PullAction.Article) (if (which == "left") "Next article" else "Previous article") else a.label,
                    selected = a == current,
                ) {
                    when (which) {
                        "left" -> g.setSwipeLeft(context, a)
                        "right" -> g.setSwipeRight(context, a)
                        "down" -> g.setPullDown(context, a)
                        else -> g.setPullUp(context, a)
                    }
                }
            },
        ) { ledePullDialog = null }
    }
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
