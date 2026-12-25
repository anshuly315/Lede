package me.ash.reader.brief.triage

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight

/*
 * Lede (owner, 24 Dec, pick 13): Triage's three settings (its look, what happens when auto-advance's time is up, and
 * the delay) sat on Startup & alerts between "On start" and Notifications, where nobody would look for them. They
 * have a page of their own now, opened from one row there (as Notifications is) and found by the settings search.
 */

/** The row on Startup & alerts that opens [TriageSettingsPage]. */
@Composable
fun TriageSettingsRow(onOpen: () -> Unit) {
    val context = LocalContext.current
    remember { TriageModes.init(context); true }
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.triage_settings_title),
            desc = TriageModes.current.label + " · " + stringResource(R.string.triage_auto_seconds, TriageAuto.seconds(context)),
            icon = Icons.Outlined.Style,
            onClick = onOpen,
        ) {}
    }
}

@Suppress("DEPRECATION") // RYScaffold, like every other settings page
@Composable
fun TriageSettingsPage(onBack: () -> Unit) {
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            SettingsLazyColumn { // Lede (26 Dec): scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = stringResource(R.string.triage_settings_title), desc = "")
                    Spacer(Modifier.height(8.dp))
                    TriageSettings(heading = false)
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}
