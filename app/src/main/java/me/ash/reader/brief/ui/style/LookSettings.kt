package me.ash.reader.brief.ui.style

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrandingWatermark
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.GridView
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.ui.LedeAdvanced
import me.ash.reader.brief.ui.SettingsLook
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.currentAccountId
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

/**
 * Lede (owner, 8 Dec): what the top of the Feeds page shows, the Lede logo or a name, and the box to
 * change that name (it used to be in Feeds & sync, then went away while "Anshul" still showed).
 */
@Composable
fun FeedsTitleSettings(viewModel: AccountViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val accountId = context.currentAccountId
    LaunchedEffect(accountId) { viewModel.initData(accountId) }
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val account = uiState.selectedAccount.collectAsStateValue(initial = null)
    var nameDialog by remember { mutableStateOf(false) }
    SettingItem(
        title = "Feeds page title",
        desc = if (BriefStyle.showLogo) "The Lede logo" else "Your name: " + (account?.name ?: ""),
        icon = Icons.Outlined.BrandingWatermark,
        onClick = { BriefStyle.setShowLogo(context, !BriefStyle.showLogo) },
    ) {}
    Row(Modifier.padding(start = 24.dp, end = 16.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = BriefStyle.showLogo, onClick = { BriefStyle.setShowLogo(context, true) }, label = { Text("Logo") })
        FilterChip(selected = !BriefStyle.showLogo, onClick = { BriefStyle.setShowLogo(context, false) }, label = { Text("Name") })
    }
    if (!BriefStyle.showLogo) {
        SettingItem(
            title = "Name",
            desc = account?.name ?: "",
            icon = Icons.Outlined.Badge,
            onClick = { nameDialog = true },
        ) {}
    }
    if (nameDialog) {
        val field = rememberTextFieldState(account?.name ?: "")
        TextFieldDialog(
            title = "Name",
            textFieldState = field,
            onDismissRequest = { nameDialog = false },
            onConfirm = {
                if (field.text.isNotBlank()) {
                    account?.id?.let { id -> viewModel.update(id) { copy(name = field.text.toString().trim()) } }
                    nameDialog = false
                }
            },
        )
    }
}

/** Lede (owner, 8 Dec): the settings home as a list (default) or as the 6 Dec tiles. */
@Composable
fun SettingsLookSetting() {
    val context = LocalContext.current
    LedeAdvanced.init(context)
    Column {
        SettingItem(
            title = "Settings look",
            desc = LedeAdvanced.settingsLook.label,
            icon = Icons.Outlined.GridView,
            onClick = {
                LedeAdvanced.setSettingsLook(context, if (LedeAdvanced.settingsLook == SettingsLook.List) SettingsLook.Tiles else SettingsLook.List)
            },
        ) {}
        Row(Modifier.padding(start = 24.dp, end = 16.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsLook.entries.forEach { look ->
                FilterChip(selected = LedeAdvanced.settingsLook == look, onClick = { LedeAdvanced.setSettingsLook(context, look) }, label = { Text(look.label) })
            }
        }
    }
}
