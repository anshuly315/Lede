package me.ash.reader.ui.page.settings.accounts

import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.SwapVert
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.KeepArchivedPreference
import me.ash.reader.infrastructure.preference.SyncBlockListPreference
import me.ash.reader.infrastructure.preference.SyncIntervalPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import me.ash.reader.ui.ext.toString
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.page.settings.accounts.connection.AccountConnection
import me.ash.reader.ui.theme.palette.onLight

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountDetailsPage(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    navigateToFeeds: () -> Unit,
    /** Lede (8 Dec): set where this page stands in for the accounts list (one account): shows "Add an account". */
    navigateToAddAccount: (() -> Unit)? = null,
) {
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val accountCount = viewModel.accounts.collectAsStateValue(initial = emptyList()).size // Lede (8 Dec)
    val context = LocalContext.current

    val selectedAccount = uiState.selectedAccount.collectAsStateValue(initial = null)

    var nameValue by remember { mutableStateOf(selectedAccount?.name) }
    var nameDialogVisible by remember { mutableStateOf(false) }
    var blockListValue by remember {
        mutableStateOf(
            SyncBlockListPreference.toString(
                selectedAccount?.syncBlockList ?: SyncBlockListPreference.default
            )
        )
    }
    var blockListDialogVisible by remember { mutableStateOf(false) }
    var syncIntervalDialogVisible by remember { mutableStateOf(false) }
    var keepArchivedDialogVisible by remember { mutableStateOf(false) }
    var exportOPMLModeDialogVisible by remember { mutableStateOf(false) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) {
            result ->
            viewModel.exportAsOPML(selectedAccount!!.id!!) { string ->
                result?.let { uri ->
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(string.toByteArray())
                    }
                }
            }
        }

    RYScaffold(
        containerColor =
            MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        actions = {
            val haptic = LocalHapticFeedback.current
            Button(
                modifier = Modifier.padding(end = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    navigateToFeeds()
                },
                shapes = ButtonDefaults.shapes(),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryFixedDim,
                        contentColor = MaterialTheme.colorScheme.onPrimaryFixedVariant,
                    ),
            ) {
                Text(stringResource(R.string.done))
            }
        },
        content = {
            LazyColumn {
                item {
                    // Lede (round 8): was the account type ("Local"). With several accounts (8 Dec), which one this is.
                    DisplayText(text = "Feeds & sync", desc = if (accountCount > 1) selectedAccount?.name.orEmpty() else "")
                    Spacer(modifier = Modifier.height(16.dp))
                    me.ash.reader.brief.settings.SyncStatusCard() // Lede (round 7): from Troubleshooting
                }
                // Lede (round 8): no Display / Name: Lede has one local account.
                if (selectedAccount != null) {
                    item { AccountConnection(account = selectedAccount) }
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Refresh",
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    // Lede (round 7): "Last updated" is in the status card above.

                    SettingItem(
                        title = "Refresh every",
                        desc = selectedAccount?.syncInterval?.toDesc(context),
                        onClick = { syncIntervalDialogVisible = true },
                    ) {}
                    SettingItem(
                        title = "Refresh when the app opens",
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnStart).put(it, viewModel)
                            }
                        },
                    ) {
                        RYSwitch(activated = selectedAccount?.syncOnStart?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnStart).put(it, viewModel)
                            }
                        }
                    }
                    SettingItem(
                        title = stringResource(R.string.only_on_wifi),
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyOnWiFi).put(it, viewModel)
                            }
                        },
                    ) {
                        RYSwitch(activated = selectedAccount?.syncOnlyOnWiFi?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyOnWiFi).put(it, viewModel)
                            }
                        }
                    }
                    SettingItem(
                        title = stringResource(R.string.only_when_charging),
                        onClick = {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyWhenCharging).put(it, viewModel)
                            }
                        },
                    ) {
                        RYSwitch(activated = selectedAccount?.syncOnlyWhenCharging?.value == true) {
                            selectedAccount?.id?.let {
                                (!selectedAccount.syncOnlyWhenCharging).put(it, viewModel)
                            }
                        }
                    }
                    } // Brief You
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede (round 8): what is kept on the phone, in its own section; the long tips are gone.
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Articles")
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = "Keep read articles",
                            desc = (selectedAccount?.keepArchived?.toDesc(context) ?: "") + " · older read, unstarred articles are removed",
                            onClick = { keepArchivedDialogVisible = true },
                        ) {}
                        me.ash.reader.brief.offline.OfflineSettingsItem() // Brief You
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Backup", // Lede (round 7): settings backup moved here from Troubleshooting
                    )
                    me.ash.reader.brief.ui.SettingGroup { // Brief You: the section as one joined card
                    selectedAccount?.id?.let { me.ash.reader.brief.backup.BackupSettingItems(it) } // Brief You (round 8: one card)
                    selectedAccount?.id?.let { me.ash.reader.brief.backup.AutoBackupSettingItems(it) } // Brief You
                    // Lede: import beside export (it was only in Add feeds); round 8: one row, two buttons
                    val ledeImportContext = LocalContext.current
                    val ledeSubscribe: me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
                    val ledeImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        uri?.let {
                            ledeImportContext.contentResolver.openInputStream(it)?.let { input ->
                                ledeSubscribe.importFromInputStream(input)
                                android.widget.Toast.makeText(ledeImportContext, "Importing feeds…", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    me.ash.reader.brief.settings.PillRow(
                        title = "Feeds only (OPML)",
                        icon = androidx.compose.material.icons.Icons.Outlined.SwapVert,
                        desc = "To move your feeds to or from another reader",
                        pills = listOf("Export" to { exportOPMLModeDialogVisible = true }, "Import" to { ledeImport.launch(arrayOf(me.ash.reader.ui.ext.MimeType.ANY)) }),
                    )
                    me.ash.reader.brief.settings.SettingsBackupItems()
                    selectedAccount?.id?.let { me.ash.reader.brief.backup.StarredExportItem(it) } // Lede (8 Dec)
                    } // Brief You
                    // Lede (owner, 8 Dec): an online copy; the phone's own Google backup first, Drive and WebDAV later.
                    selectedAccount?.id?.let { id ->
                        Spacer(modifier = Modifier.height(24.dp))
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Online copy")
                        me.ash.reader.brief.ui.SettingGroup { me.ash.reader.brief.backup.OnlineCopyItems(id) }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede (round 8): apart from the backups, in red.
                    me.ash.reader.brief.ui.SettingGroup {
                        SettingItem(
                            title = stringResource(R.string.clear_all_articles),
                            desc = "Keeps your feeds; removes every article",
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.showClearDialog() },
                        ) {}
                    // Lede: "Delete account" only when there is another one to fall back on (8 Dec: servers
                    // and services are back); deleting the only account would remove every feed.
                        if (accountCount > 1) SettingItem(
                            title = stringResource(R.string.delete_account),
                            desc = "Removes this account's feeds and articles from the phone",
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.showDeleteDialog() },
                        ) {}
                    } // Brief You
                    if (navigateToAddAccount != null) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Accounts")
                        me.ash.reader.brief.ui.SettingGroup {
                            SettingItem(
                                title = "Add an account",
                                desc = "Your own server (FreshRSS, Miniflux…) or a reader service",
                                icon = androidx.compose.material.icons.Icons.Outlined.Dns,
                                onClick = navigateToAddAccount,
                            ) {}
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(
                        modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
                    )
                }
            }
        },
    )

    if (nameDialogVisible) {
        val textFieldState = rememberTextFieldState(nameValue ?: "")
        TextFieldDialog(
            title = stringResource(R.string.name),
            textFieldState = textFieldState,
            onDismissRequest = { nameDialogVisible = false },
            onConfirm = {
                if (textFieldState.text.isNotBlank() == true) {
                    selectedAccount?.id?.let {
                        viewModel.update(it) { copy(name = textFieldState.text.toString()) }
                    }
                    nameDialogVisible = false
                }
            },
        )
    }

    RadioDialog(
        visible = syncIntervalDialogVisible,
        title = stringResource(R.string.sync_interval),
        options =
            SyncIntervalPreference.values.map {
                RadioDialogOption(
                    text = it.toDesc(context),
                    selected = it == selectedAccount?.syncInterval,
                ) {
                    selectedAccount?.id?.let { accountId -> it.put(accountId, viewModel) }
                }
            },
    ) {
        syncIntervalDialogVisible = false
    }

    RadioDialog(
        visible = keepArchivedDialogVisible,
        title = stringResource(R.string.keep_archived_articles),
        options =
            KeepArchivedPreference.values.map {
                RadioDialogOption(
                    text = it.toDesc(context),
                    selected = it == selectedAccount?.keepArchived,
                ) {
                    selectedAccount?.id?.let { accountId -> it.put(accountId, viewModel) }
                }
            },
    ) {
        keepArchivedDialogVisible = false
    }

    TextFieldDialog(
        visible = blockListDialogVisible,
        title = stringResource(R.string.block_list),
        value = blockListValue,
        singleLine = false,
        onValueChange = { blockListValue = it },
        onDismissRequest = { blockListDialogVisible = false },
        onConfirm = {
            selectedAccount?.id?.let {
                SyncBlockListPreference.put(it, viewModel, selectedAccount.syncBlockList)
                blockListDialogVisible = false
                context.showToast(selectedAccount.syncBlockList.toString())
            }
        },
    )

    RYDialog(
        visible = uiState.clearDialogVisible,
        onDismissRequest = { viewModel.hideClearDialog() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = stringResource(R.string.clear_all_articles),
            )
        },
        title = { Text(text = stringResource(R.string.clear_all_articles)) },
        text = { Text(text = stringResource(R.string.clear_all_articles_tips)) },
        confirmButton = {
            TextButton(
                onClick = {
                    selectedAccount?.let {
                        viewModel.clear(it) {
                            viewModel.hideClearDialog()
                            context.showToastLong(
                                context.getString(R.string.clear_all_articles_toast)
                            )
                        }
                    }
                }
            ) {
                Text(text = stringResource(R.string.clear))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.hideClearDialog() }) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )

    RYDialog(
        visible = uiState.deleteDialogVisible,
        onDismissRequest = { viewModel.hideDeleteDialog() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.PersonOff,
                contentDescription = stringResource(R.string.delete_account),
            )
        },
        title = { Text(text = stringResource(R.string.delete_account)) },
        text = { Text(text = stringResource(R.string.delete_account_tips)) },
        confirmButton = {
            TextButton(
                onClick = {
                    selectedAccount?.id?.let {
                        viewModel.delete(it) {
                            onBack()
                            context.showToastLong(context.getString(R.string.delete_account_toast))
                        }
                    }
                }
            ) {
                Text(text = stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.hideDeleteDialog() }) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )

    RYDialog(
        visible = exportOPMLModeDialogVisible,
        title = {
            Text(
                text = stringResource(R.string.export_as_opml),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            LazyColumn {
                item {
                    Text(text = stringResource(R.string.additional_info_desc_brief)) // Brief You: icons too
                    Spacer(modifier = Modifier.height(16.dp))
                }
                items(
                    listOf(
                        RadioDialogOption(
                            text = context.getString(R.string.include_additional_info),
                            selected = uiState.exportOPMLMode == ExportOPMLMode.ATTACH_INFO,
                        ) {
                            viewModel.changeExportOPMLMode(ExportOPMLMode.ATTACH_INFO)
                        },
                        RadioDialogOption(
                            text = context.getString(R.string.exclude),
                            selected = uiState.exportOPMLMode == ExportOPMLMode.NO_ATTACH,
                        ) {
                            viewModel.changeExportOPMLMode(ExportOPMLMode.NO_ATTACH)
                        },
                    )
                ) { option ->
                    Row(
                        modifier =
                            Modifier.fillMaxWidth().clip(CircleShape).clickable {
                                option.onClick()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option.selected, onClick = { option.onClick() })
                        Text(
                            modifier = Modifier.padding(start = 6.dp),
                            text = option.text,
                            style =
                                MaterialTheme.typography.bodyLarge
                                    .copy(baselineShift = BaselineShift.None)
                                    .merge(other = option.style),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    exportOPMLModeDialogVisible = false
                    subscriptionOPMLFileLauncher(context, launcher)
                }
            ) {
                Text(stringResource(R.string.export))
            }
        },
        dismissButton = {
            TextButton(onClick = { exportOPMLModeDialogVisible = false }) {
                Text(stringResource(R.string.cancel))
            }
        },
        onDismissRequest = { exportOPMLModeDialogVisible = false },
    )
}

private fun subscriptionOPMLFileLauncher(
    context: Context,
    launcher: ManagedActivityResultLauncher<String, Uri?>,
) {
    launcher.launch(
        "Lede-" + // Brief You (Lede): the file is named for the app
            "${context.getCurrentVersion()}-feeds-" +
            "${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.opml"
    )
}
