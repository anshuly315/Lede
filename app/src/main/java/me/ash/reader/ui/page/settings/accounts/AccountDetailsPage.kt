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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Add
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.LedeCardColumn
import me.ash.reader.brief.ui.LedeCardSection
import me.ash.reader.brief.ui.LedeFoldNote
import me.ash.reader.brief.ui.LedeValuePill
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.discover.RedditViewModel
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.offline.OfflineSettingsItem
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.settings.SyncStatusCard
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountDetailsPage(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    navigateToFeeds: () -> Unit,
    /** Lede (8 Dec): set where this page stands in for the accounts list (one account): shows "Add an account". */
    navigateToAddAccount: (() -> Unit)? = null,
    navigateToReddit: () -> Unit = {},
) {
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val accountCount = viewModel.accounts.collectAsStateValue(initial = emptyList()).size // Lede (8 Dec)
    val context = LocalContext.current
    val subreddits = hiltViewModel<RedditViewModel>().followed.collectAsStateValue()?.feeds?.isNotEmpty() == true // Lede (26 Dec)
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change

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
                // Lede (owner, 12 Dec): E-ink: an ink outline on paper (the Classic button underneath is already square).
                colors =
                    if (BriefStyle.paper) ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) else ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryFixedDim,
                        contentColor = MaterialTheme.colorScheme.onPrimaryFixedVariant,
                    ),
                border = if (BriefStyle.paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else null,
            ) {
                Text(stringResource(R.string.done))
            }
        },
        content = {
            // Lede (owner, 12 Dec): the card look (LedeActionCard): a heading and one line per section, one card per
            // setting with its action on the right. Same settings and actions as before.
            SettingsLazyColumn { // Lede (26 Dec): scrolls to a setting picked in the settings search
                item {
                    // Lede (round 8): was the account type ("Local"). With several accounts (8 Dec), which one this is.
                    DisplayText(text = "Refresh & accounts", // Lede (owner, 12 Dec): Feeds & sync split; backups are on Backup & move
                        desc = if (accountCount > 1) selectedAccount?.name.orEmpty() else "")
                    Spacer(modifier = Modifier.height(16.dp))
                    SyncStatusCard() // Lede (round 7): from Troubleshooting
                }
                // Lede (round 8): no Display / Name: Lede has one local account.
                if (selectedAccount != null) {
                    item { AccountConnection(account = selectedAccount) }
                }
                item {
                    fun toggle(pref: (Account) -> Unit) { selectedAccount?.let(pref) }
                    val wifi = { toggle { a -> a.id?.let { (!a.syncOnlyOnWiFi).put(it, viewModel) } } }
                    val charging = { toggle { a -> a.id?.let { (!a.syncOnlyWhenCharging).put(it, viewModel) } } }
                    val onStart = { toggle { a -> a.id?.let { (!a.syncOnStart).put(it, viewModel) } } }
                    LedeCardSection("Refresh in the background", "How often Lede checks your feeds when it is closed")
                    LedeCardColumn {
                        // Lede (round 7): "Last updated" is in the status card above.
                        LedeActionCard(
                            icon = Icons.Outlined.Schedule,
                            title = "Refresh every",
                            desc = "Checks for new articles on its own",
                            onClick = { syncIntervalDialogVisible = true },
                        ) { LedeValuePill(selectedAccount?.syncInterval?.toDesc(context).orEmpty()) { syncIntervalDialogVisible = true } }
                        LedeActionCard(
                            icon = Icons.Outlined.Wifi,
                            title = stringResource(R.string.only_on_wifi),
                            desc = "Saves mobile data",
                            onClick = wifi,
                        ) { RYSwitch(activated = selectedAccount?.syncOnlyOnWiFi?.value == true) { wifi() } }
                        LedeActionCard(
                            icon = Icons.Outlined.BatteryChargingFull,
                            title = stringResource(R.string.only_when_charging),
                            desc = "Saves battery",
                            onClick = charging,
                        ) { RYSwitch(activated = selectedAccount?.syncOnlyWhenCharging?.value == true) { charging() } }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LedeFoldNote(
                        "Why Android may refresh a little late",
                        "Android saves battery by holding background work until the phone is awake, charging or on Wi-Fi, so a refresh can come some minutes after its time. If refreshes come very late, set Lede's battery use to Unrestricted in the phone's app settings.",
                    )
                    LedeCardSection("When the app opens")
                    LedeCardColumn {
                        LedeActionCard(
                            icon = Icons.Outlined.Sync,
                            title = "Refresh when the app opens",
                            desc = "New articles are there when you start",
                            onClick = onStart,
                        ) { RYSwitch(activated = selectedAccount?.syncOnStart?.value == true) { onStart() } }
                    }
                    // Lede (round 8): what is kept on the phone, in its own section; the long tips are gone.
                    LedeCardSection("Articles on the phone", "What Lede keeps and downloads")
                    LedeCardColumn {
                        LedeActionCard(
                            icon = Icons.Outlined.Inventory2,
                            title = "Keep read articles",
                            desc = "Older read, unstarred articles are removed",
                            onClick = { keepArchivedDialogVisible = true },
                        ) { LedeValuePill(selectedAccount?.keepArchived?.toDesc(context).orEmpty()) { keepArchivedDialogVisible = true } }
                        OfflineSettingsItem() // Brief You
                    }
                    // Lede (owner, 26 Dec): for someone who follows subreddits; a server account's are read by the server.
                    if (selectedAccount?.type?.id == AccountType.Local.id && (subreddits || Redlisten.hasKey)) {
                        LedeCardSection("Reddit", "Read through Open RSS and Redlisten")
                        LedeCardColumn {
                            LedeActionCard(icon = Icons.Outlined.Forum, title = "Reddit", desc = stringResource(R.string.lede_t_reddit_row), onClick = navigateToReddit)
                        }
                    }
                    if (navigateToAddAccount != null) {
                        LedeCardSection("Accounts", "Read feeds from your own server or a reader service")
                        LedeCardColumn {
                            LedeActionCard(
                                icon = Icons.Outlined.Dns,
                                title = "Add an account",
                                desc = "Your own server (FreshRSS, Miniflux…) or a reader service",
                                onClick = navigateToAddAccount,
                            ) { LedeCardButton(Icons.Rounded.Add, "Add", navigateToAddAccount) }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    // Lede (round 8): apart from the rest, in red.
                    LedeCardColumn {
                        LedeActionCard(
                            icon = Icons.Outlined.DeleteSweep,
                            title = stringResource(R.string.clear_all_articles),
                            desc = "Keeps your feeds; removes every article",
                            tint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.showClearDialog() },
                        )
                        // Lede: "Delete account" only when there is another one to fall back on (8 Dec: servers
                        // and services are back); deleting the only account would remove every feed.
                        if (accountCount > 1) LedeActionCard(
                            icon = Icons.Outlined.PersonOff,
                            title = stringResource(R.string.delete_account),
                            desc = "Removes this account's feeds and articles from the phone",
                            tint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { viewModel.showDeleteDialog() },
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(48.dp))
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
                                localResources.getString(R.string.clear_all_articles_toast)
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
                            context.showToastLong(localResources.getString(R.string.delete_account_toast))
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

}
