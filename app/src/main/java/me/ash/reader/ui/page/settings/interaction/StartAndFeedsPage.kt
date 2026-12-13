package me.ash.reader.ui.page.settings.interaction

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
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
import me.ash.reader.infrastructure.preference.LocalHideEmptyGroups
import me.ash.reader.infrastructure.preference.LocalInitialFilter
import me.ash.reader.infrastructure.preference.LocalInitialPage
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

/**
 * Lede (owner, 7 Dec): what the app opens on, the Feeds page and Triage, which used to sit on the
 * Gestures page among the swipes and pulls. They now head the "Start & notifications" page.
 */
@Composable
fun StartFeedsTriageSections() {
    val context = LocalContext.current
    me.ash.reader.brief.ui.LedeGestures.init(context)
    val initialPage = LocalInitialPage.current
    val initialFilter = LocalInitialFilter.current
    val hideEmptyGroups = LocalHideEmptyGroups.current
    val scope = rememberCoroutineScope()
    var initialPageDialogVisible by remember { mutableStateOf(false) }
    var ledeStartPageDialog by remember { mutableStateOf(false) }
    var initialFilterDialogVisible by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Column {
                    val feedsOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Feeds page layout", stringResource(R.string.always_expand), "Folder side line", "Soft row tint", "Saved folder look", "Watch & listen", "Trending on the Front page", "Trending: where it looks", "Hide Discover", "Hide Front page", "Podcast Index key", "Add feeds: order of More topics", "Add feeds: show suggested sites"))
                    // Lede (owner, 9 Dec): hold the words "On start" for the Feeds page, Front page, Discover and Add feeds options
                    me.ash.reader.brief.ui.RevealSubtitle(stringResource(R.string.on_start), open = feedsOpen.value, onToggle = { feedsOpen.value = !feedsOpen.value })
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
                    me.ash.reader.brief.ui.HoldOptions(feedsOpen.value, "Feeds page, Front page and Discover") {
                        me.ash.reader.brief.ui.style.FeedsPageHoldOptions()
                        me.ash.reader.brief.ui.style.AddFeedsHoldOptions()
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.feeds_page),
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    // Lede (owner, 12 Dec): Logo or Name at the top of the Feeds page, moved here from Advanced → Look
                    me.ash.reader.brief.ui.style.FeedsTitleSettings()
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
                    me.ash.reader.brief.triage.TriageSettings()
    }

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

}
