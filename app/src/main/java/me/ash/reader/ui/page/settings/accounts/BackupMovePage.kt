package me.ash.reader.ui.page.settings.accounts

import me.ash.reader.ui.component.base.NamedRadioButton
import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.LedeCardColumn
import me.ash.reader.brief.ui.LedeCardSection
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import java.util.Date
import me.ash.reader.R
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.currentAccountId
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.toString
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.backup.AutoBackupSettingItems
import me.ash.reader.brief.backup.BackupHealthLine
import me.ash.reader.brief.backup.BackupSettingItems
import me.ash.reader.brief.backup.OnlineCopyItems
import me.ash.reader.brief.backup.StarredExportItem
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.settings.SettingsBackupItems
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel

/**
 * Lede (owner, 12 Dec): Backup & move, the half of the old Feeds & sync page that moves things in
 * and out of the phone: the feed list (OPML), the whole backup, settings only, starred articles and
 * the online copies. Same items and actions as before; they work on the current account.
 */
@Composable
fun BackupMovePage(
    onBack: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val accountId = context.currentAccountId
    LaunchedEffect(accountId) { viewModel.initData(accountId) }
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val selectedAccount = uiState.selectedAccount.collectAsStateValue(initial = null)
    var exportOPMLModeDialogVisible by remember { mutableStateOf(false) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) {
            result ->
            selectedAccount?.id?.let { id ->
                viewModel.exportAsOPML(id) { string ->
                    result?.let { uri ->
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(string.toByteArray())
                        }
                    }
                }
            }
        }
    // Lede: import beside export (it was only in Add feeds)
    val subscribe: SubscribeViewModel = hiltViewModel()
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.let { input ->
                subscribe.importFromInputStream(input) { me.ash.reader.brief.motion.ledeToast(context, "That file isn't a feed list (OPML). A Lede backup goes in Restore from backup.") }
                me.ash.reader.brief.motion.ledeToast(context, "Importing feeds…")
            }
        }
    }
    val exportFeeds = { exportOPMLModeDialogVisible = true }
    val importFeeds = { importLauncher.launch(arrayOf(MimeType.ANY)) }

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
        content = {
            SettingsLazyColumn { // Lede (26 Dec): scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = "Backup & move", desc = "")
                    Spacer(modifier = Modifier.height(16.dp))
                    BackupHealthLine() // Lede (owner, 20 Dec, Safety net): covered or not
                }
                // Lede (owner, 12 Dec): the card look (LedeActionCard), one section per kind of file.
                item {
                    LedeCardSection("Feeds", "Move your feed list to or from another reader (OPML file)")
                    LedeCardColumn {
                        LedeActionCard(
                            icon = Icons.Outlined.SwapVert,
                            title = "Export feeds",
                            desc = "Save your feed list as an OPML file",
                            onClick = exportFeeds,
                        ) { LedeCardButton(Icons.Outlined.Download, "Export", exportFeeds) }
                        LedeActionCard(
                            icon = Icons.Outlined.SwapVert,
                            title = "Import feeds",
                            desc = "Add feeds from an OPML file",
                            onClick = importFeeds,
                        ) { LedeCardButton(Icons.Outlined.FolderOpen, "Import", importFeeds) }
                    }
                    selectedAccount?.id?.let { id ->
                        LedeCardSection("Everything", "Feeds, starred articles, settings and AI setup in one file")
                        LedeCardColumn {
                            BackupSettingItems(id)
                            AutoBackupSettingItems(id)
                            me.ash.reader.brief.backup.BackupPasswordCard() // Lede (owner, 26 Dec)
                        }
                    }
                    LedeCardSection("Settings only")
                    LedeCardColumn { SettingsBackupItems() }
                    selectedAccount?.id?.let { id ->
                        LedeCardSection("Starred articles")
                        LedeCardColumn { StarredExportItem(id) }
                        LedeCardSection("Online copy", "A copy that survives a lost or reset phone")
                        LedeCardColumn { OnlineCopyItems(id) }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(48.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )

    RYDialog(
        visible = exportOPMLModeDialogVisible,
        title = {
            Text(
                text = stringResource(R.string.export_as_opml),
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
                            text = localResources.getString(R.string.include_additional_info),
                            selected = uiState.exportOPMLMode == ExportOPMLMode.ATTACH_INFO,
                        ) {
                            viewModel.changeExportOPMLMode(ExportOPMLMode.ATTACH_INFO)
                        },
                        RadioDialogOption(
                            text = localResources.getString(R.string.exclude),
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
                        NamedRadioButton(selected = option.selected, label = option.text, onClick = { option.onClick() })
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
