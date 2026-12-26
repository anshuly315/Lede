package me.ash.reader.brief.backup

import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.StarOutline
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Date
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.infrastructure.di.DefaultDispatcher
import me.ash.reader.infrastructure.di.IODispatcher
import me.ash.reader.infrastructure.di.MainDispatcher
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import me.ash.reader.ui.ext.toString
import me.ash.reader.ui.page.settings.SettingItem
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.platform.LocalResources
import dagger.hilt.android.qualifiers.ApplicationContext
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeBrand
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.LedeValuePill

/** Creates and restores Brief You's full backup file (used by [BackupSettingItems]). */
@HiltViewModel
class BackupViewModel
@Inject
constructor(
    @param:ApplicationContext private val appContext: Context,
    private val backupService: BackupService,
    private val rssService: me.ash.reader.domain.service.RssService,
    @param:IODispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    /** Builds the full backup file; [callback] gets its bytes on the main thread. */
    fun createBackup(accountId: Int, callback: (ByteArray) -> Unit) {
        viewModelScope.launch(defaultDispatcher) {
            val bytes = runCatching { backupService.create(accountId) }.getOrNull()
            withContext(mainDispatcher) { callback(bytes ?: ByteArray(0)) }
        }
    }

    /** One automatic-style backup into the chosen folder now; [callback] gets whether it worked. */
    fun backupNow(accountId: Int, callback: (Boolean) -> Unit) {
        applicationScope.launch(ioDispatcher) {
            val ok = AutoBackup.run(appContext, backupService, accountId)
            withContext(mainDispatcher) { callback(ok) }
        }
    }

    /** Lede (8 Dec): the starred articles as Markdown, CSV or JSON text; null when it could not be read. */
    fun exportStarred(accountId: Int, format: StarredExport.Format, callback: (String?, Int) -> Unit) {
        viewModelScope.launch(defaultDispatcher) {
            val rows = runCatching { backupService.starredRows(accountId) }.getOrNull()
            val text = rows?.let { StarredExport.build(it, format) }
            withContext(mainDispatcher) { callback(text, rows?.size ?: 0) }
        }
    }

    /** Lede (8 Dec): makes the online copy now (see [OnlineCopy]). */
    fun onlineCopyNow(accountId: Int, callback: (Boolean) -> Unit) {
        applicationScope.launch(ioDispatcher) {
            val ok = OnlineCopy.make(appContext, backupService, accountId)
            withContext(mainDispatcher) { callback(ok) }
        }
    }

    /** Lede (8 Dec): restores the copy Android brought back with the phone's backup. */
    fun restoreOnlineCopy(password: String? = null, callback: (Result<BackupService.RestoreResult>) -> Unit) {
        applicationScope.launch(ioDispatcher) {
            val result = runCatching {
                val bytes = OnlineCopy.file(appContext).inputStream().use { BackupService.readBackupFile(it) }
                backupService.restore(bytes, password = password).also { OnlineCopy.answered(appContext) }
            }
            refreshAfter(result)
            withContext(mainDispatcher) { callback(result) }
        }
    }

    /**
     * Lede (owner, 24 Dec: "one automatic refresh after a restore"): a restore brings the feeds but not their stories,
     * so until the next refresh the folders it brought were empty and the Unread view did not show them at all. One
     * refresh is started when the restore brought feeds; a restore that failed, or brought none, starts nothing.
     */
    private fun refreshAfter(result: Result<BackupService.RestoreResult>) {
        if (result.getOrNull()?.broughtFeeds == true) runCatching { rssService.get().doSyncOneTime() }
    }

    /** Restores a backup file; [callback] gets the result, or the error message, on the main thread. */
    fun restoreBackup(bytes: ByteArray, replaceLooks: Boolean = false, callback: (Result<BackupService.RestoreResult>) -> Unit) {
        // Not tied to the screen, so leaving the page can't stop a restore half way.
        applicationScope.launch(ioDispatcher) {
            val result = runCatching { backupService.restore(bytes, replaceLooks) }
            refreshAfter(result)
            withContext(mainDispatcher) { callback(result) }
        }
    }

    /** Lede (owner, 24 Dec: "Exact, with a switch"): whether this file can replace the looks; read off the main thread. */
    /** Lede (owner, 26 Dec): the ZIP inside a backup behind a password; null when [password] (or the one kept here) doesn't open it. */
    fun openBackup(bytes: ByteArray, password: String?, callback: (ByteArray?) -> Unit) {
        viewModelScope.launch(defaultDispatcher) {
            val plain = runCatching { BackupLock.plain(appContext, bytes, password) }.getOrNull()
            withContext(mainDispatcher) { callback(plain) }
        }
    }

    fun canReplaceLooks(bytes: ByteArray, callback: (Boolean) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            val can = backupService.canReplaceLooks(bytes)
            withContext(mainDispatcher) { callback(can) }
        }
    }
}

/**
 * "Back up everything" and "Restore from backup" on an account's page, with the restore
 * confirmation. Read You's AccountDetailsPage shows these with a single line.
 */
@Composable
fun BackupSettingItems(accountId: Int, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val scope = rememberCoroutineScope()
    var pendingRestore by remember { mutableStateOf<ByteArray?>(null) }
    // Lede (owner, 24 Dec: "Exact, with a switch"): off each time the dialog opens, and offered only for a backup
    // that says which settings it covers (made since then); an older one can only be added to what is here.
    var replaceLooks by remember { mutableStateOf(false) }
    var canReplace by remember { mutableStateOf(false) }
    // Lede (owner, 26 Dec): a backup behind a password this phone doesn't keep: asked for before anything else.
    var locked by remember { mutableStateOf<ByteArray?>(null) }
    var wrongPassword by remember { mutableStateOf(false) }
    LaunchedEffect(pendingRestore) {
        replaceLooks = false
        canReplace = false
        pendingRestore?.let { bytes -> viewModel.canReplaceLooks(bytes) { canReplace = it } }
    }

    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) {
            result ->
            result?.let { uri ->
                viewModel.createBackup(accountId) { bytes ->
                    scope.launch {
                        val ok =
                            bytes.isNotEmpty() &&
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                            context.contentResolver.openOutputStream(uri)?.use {
                                                it.write(bytes)
                                            } != null
                                        }
                                        .getOrDefault(false)
                                }
                        context.showToast(
                            localResources.getString(
                                if (ok) R.string.backup_saved else R.string.backup_failed
                            )
                        )
                    }
                }
            }
        }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                scope.launch {
                    val read =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                    context.contentResolver.openInputStream(it)?.use { s ->
                                        BackupService.readBackupFile(s)
                                    }
                                }
                                .getOrNull()
                        }
                    if (read != null && BackupLock.isSealed(read)) {
                        viewModel.openBackup(read, null) { plain ->
                            if (plain != null) pendingRestore = plain else { wrongPassword = false; locked = read }
                        }
                    } else pendingRestore = read
                }
            }
        }

    // Lede (owner, 12 Dec): Back up and Restore as two cards of Backup & move → Everything (same actions).
    val backUp = { backupLauncher.launch("Lede-backup-" + Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH) + BackupLock.ending(BackupLock.isOn(context))) }
    val restore = { restoreLauncher.launch(arrayOf(MimeType.ANY)) }
    LedeActionCard(
        icon = Icons.Outlined.Backup,
        title = stringResource(R.string.backup_everything),
        desc = "Save everything to one file",
        tint = MaterialTheme.colorScheme.tertiary,
        onClick = backUp,
    ) { LedeCardButton(Icons.Outlined.Download, "Back up", backUp) }
    LedeActionCard(
        icon = Icons.Outlined.SettingsBackupRestore,
        title = stringResource(R.string.restore_from_backup),
        desc = "Bring back a Lede backup file",
        tint = MaterialTheme.colorScheme.tertiary,
        onClick = restore,
    ) { LedeCardButton(Icons.Outlined.UploadFile, "Restore", restore) }

    BackupPasswordAsk(
        visible = locked != null,
        wrong = wrongPassword,
        onPassword = { typed ->
            locked?.let { sealed ->
                viewModel.openBackup(sealed, typed) { plain ->
                    if (plain != null) { locked = null; pendingRestore = plain } else wrongPassword = true
                }
            }
        },
        onDismiss = { locked = null },
    )

    RYDialog(
        visible = pendingRestore != null,
        // The standard dialog title, like every other dialog.
        title = { Text(text = stringResource(R.string.restore_from_backup)) },
        text = {
            Column {
                Text(text = stringResource(R.string.restore_confirm_text))
                if (canReplace) {
                    Row(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(value = replaceLooks, role = Role.Switch, onValueChange = { replaceLooks = it }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(text = stringResource(R.string.restore_replace_looks), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(text = stringResource(R.string.restore_replace_looks_desc), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(12.dp))
                        // The row is the switch for a screen reader; this one is its picture.
                        RYSwitch(modifier = Modifier.clearAndSetSemantics {}, activated = replaceLooks) { replaceLooks = !replaceLooks }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val bytes = pendingRestore
                    val exact = replaceLooks && canReplace
                    pendingRestore = null
                    if (bytes != null) {
                        viewModel.restoreBackup(bytes, exact) { result ->
                            result
                                .onSuccess { r -> context.showToastLong(restoreMessage(context, r)) }
                                .onFailure {
                                    context.showToastLong(
                                        localResources.getString(R.string.restore_failed, it.message ?: "")
                                    )
                                }
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.restore))
            }
        },
        dismissButton = {
            TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.cancel)) }
        },
        onDismissRequest = { pendingRestore = null },
    )
}

/** "Restored: subscriptions, filters…", plus what couldn't be restored, if anything. */
internal fun restoreMessage(
    context: Context,
    r: BackupService.RestoreResult,
): String {
    fun names(parts: List<BackupService.Part>) =
        parts.joinToString(", ") {
            context.getString(
                when (it) {
                    BackupService.Part.Subscriptions -> R.string.backup_part_subscriptions
                    BackupService.Part.Filters -> R.string.backup_part_filters
                    BackupService.Part.Starred -> R.string.backup_part_starred
                    BackupService.Part.Account -> R.string.backup_part_account
                    BackupService.Part.Settings -> R.string.backup_part_settings
                }
            )
        }
    return buildList {
            if (r.restored.isNotEmpty()) add(context.getString(R.string.restore_done, names(r.restored)))
            // Lede (review, 24 Dec): the looks are read once at start, so restored ones show after a reopen.
            if (BackupService.Part.Settings in r.restored) add(context.getString(R.string.restore_reopen))
            if (r.failed.isNotEmpty()) {
                add(context.getString(R.string.restore_partly_failed, names(r.failed)))
            }
        }
        .joinToString("\n")
}

/** Lede (owner, 8 Dec): Feeds & sync → Backup → Starred articles, as Markdown, CSV or JSON. */
@Composable
fun StarredExportItem(accountId: Int, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(StarredExport.Format.Markdown) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) { uri ->
            uri?.let {
                viewModel.exportStarred(accountId, format) { text, count ->
                    scope.launch {
                        val ok = text != null && withContext(Dispatchers.IO) {
                            runCatching { context.contentResolver.openOutputStream(uri)?.use { out -> out.write(text.toByteArray()) } != null }.getOrDefault(false)
                        }
                        context.showToast(if (ok) "$count starred ${if (count == 1) "article" else "articles"} saved" else localResources.getString(R.string.backup_failed))
                    }
                }
            }
        }
    // Lede (owner, 12 Dec): one card; the pill picks Markdown, CSV or JSON, the button saves the file.
    var formatMenu by remember { mutableStateOf(false) }
    val export = { launcher.launch("Lede-starred-${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.${format.ext}") }
    LedeActionCard(
        icon = Icons.Outlined.StarOutline,
        title = "Export starred articles",
        desc = "A list you can open in other apps",
        tint = LedeBrand.StarGold,
        onClick = export,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                LedeValuePill(format.label) { formatMenu = true }
                DropdownMenu(expanded = formatMenu, onDismissRequest = { formatMenu = false }) {
                    StarredExport.Format.entries.forEach { f ->
                        DropdownMenuItem(text = { Text(f.label) }, onClick = { format = f; formatMenu = false })
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
            LedeCardButton(Icons.Outlined.Download, "Export", export)
        }
    }
}
