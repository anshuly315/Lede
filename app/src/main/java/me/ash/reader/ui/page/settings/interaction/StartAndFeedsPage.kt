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
import androidx.compose.foundation.layout.Column
import me.ash.reader.brief.triage.TriageSettingsRow
import me.ash.reader.brief.ui.HoldOptions
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.RevealSubtitle
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.StartPage
import me.ash.reader.brief.ui.style.AddFeedsHoldOptions

/**
 * Lede (owner, 7 Dec): what the app opens on, the Feeds page and Triage, which used to sit on the
 * Gestures page among the swipes and pulls. They now head the "Start & notifications" page.
 */
@Composable
fun StartFeedsTriageSections(onOpenTriage: () -> Unit = {}) {
    val context = LocalContext.current
    LedeGestures.init(context)
    val initialPage = LocalInitialPage.current
    val initialFilter = LocalInitialFilter.current
    val hideEmptyGroups = LocalHideEmptyGroups.current
    val scope = rememberCoroutineScope()
    var initialPageDialogVisible by remember { mutableStateOf(false) }
    var ledeStartPageDialog by remember { mutableStateOf(false) }
    var initialFilterDialogVisible by remember { mutableStateOf(false) }

    Column {
                    val feedsOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("Add feeds: order of More topics", "Add feeds: show suggested sites"))
                    // Lede (owner, 9 Dec): hold the words "On start" for the Feeds page, Front page, Discover and Add feeds options
                    RevealSubtitle(stringResource(R.string.on_start), open = feedsOpen.value, onToggle = { feedsOpen.value = !feedsOpen.value })
                    SettingGroup { // Brief You: the section as one joined card
                    // Lede (owner, 24 Dec, pick 12): these two were "Startup page" and "Start page", one under the other.
                    // The first to be decided comes first: which page Lede opens on, then how Feeds itself opens.
                    SettingItem( // Brief You (Lede): Discover or the Front page as the start page
                        title = stringResource(R.string.open_lede_on),
                        desc = LedeGestures.startPage.label,
                        onClick = { ledeStartPageDialog = true },
                    ) {}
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
                    // Lede (owner, 19 Dec, settings board): the Feeds page's hidden options moved to Settings → Feeds page.
                    HoldOptions(feedsOpen.value, "Add feeds") {
                        AddFeedsHoldOptions()
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    // Lede (owner, 19 Dec, settings board): the Feeds page title and Hide empty folders moved to Settings → Feeds page.
                    TriageSettingsRow(onOpenTriage) // Lede (owner, 24 Dec, pick 13): its three settings have their own page
    }

    RadioDialog( // Brief You (Lede)
        visible = ledeStartPageDialog,
        title = stringResource(R.string.open_lede_on),
        options = StartPage.entries.map { p ->
            RadioDialogOption(text = p.label, selected = p == LedeGestures.startPage) {
                LedeGestures.setStartPage(context, p)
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
