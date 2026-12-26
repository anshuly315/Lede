package me.ash.reader.brief.backup

import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.outlined.Download
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.backup.cloud.CloudBackup
import me.ash.reader.brief.ui.NumberSheet
import me.ash.reader.domain.service.AccountService
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.SettingItem
import androidx.compose.ui.platform.LocalResources
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.LedeValuePill

/**
 * Automatic backups: the same full backup file as "Back up everything", saved into a folder the
 * reader picks, daily or weekly (off by default), while the phone is charging. The newest [keep]
 * files are kept; older ones are deleted. The folder is written with the document picker's
 * permission, so no storage permission is needed and the files outlive the app.
 */
object AutoBackup {
    private const val PREFS = "auto_backup"
    private const val WORK = "auto_backup"
    internal const val NAME_PREFIX = "Lede-backup-"

    enum class Frequency { Off, Daily, Weekly }

    private fun prefs(context: Context) = context.ledePrefs(PREFS)

    fun frequency(context: Context): Frequency =
        prefs(context).getInt("frequency", 0).let { Frequency.values().getOrElse(it) { Frequency.Off } }

    fun folder(context: Context): Uri? = prefs(context).getString("folder", null)?.let(Uri::parse)

    fun keep(context: Context): Int = prefs(context).getInt("keep", 5)

    fun setKeep(context: Context, value: Int) = prefs(context).edit { putInt("keep", value) }

    fun setFrequency(context: Context, value: Frequency) {
        prefs(context).edit { putInt("frequency", value.ordinal) }
        schedule(context)
        SafetyNet.changes.intValue++ // Lede (20 Dec): the Safety net card and line read it again
    }

    fun setFolder(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        prefs(context).edit { putString("folder", uri.toString()) }
        schedule(context)
        SafetyNet.changes.intValue++
    }

    /** The last backup made here: when and how big, or null. */
    fun last(context: Context): Pair<Long, Long>? =
        prefs(context).let { p ->
            if (p.contains("last_time")) p.getLong("last_time", 0) to p.getLong("last_size", 0) else null
        }

    /** When the last attempt failed, if it is newer than the last good backup; else null. */
    fun failedAt(context: Context): Long? =
        prefs(context).let { p ->
            p.getLong("fail_time", 0).takeIf { it > 0 && it > p.getLong("last_time", 0) }
        }

    /** The folder's name for display ("Documents/BriefYou"). */
    fun folderLabel(uri: Uri): String =
        runCatching { DocumentsContract.getTreeDocumentId(uri).substringAfter(':') }.getOrNull()
            ?.ifBlank { null } ?: uri.lastPathSegment.orEmpty()

    /** Runs on its own while charging, once a day or a week; nothing when off or no folder. */
    fun schedule(context: Context) {
        val frequency = frequency(context)
        val manager = WorkManager.getInstance(context)
        val cloud = CloudBackup.anyConnected(context) // Lede: cloud services count as a place to back up to
        if (frequency == Frequency.Off || (folder(context) == null && !cloud)) {
            manager.cancelUniqueWork(WORK)
            return
        }
        val days = if (frequency == Frequency.Daily) 1L else 7L
        val request =
            PeriodicWorkRequestBuilder<AutoBackupWorker>(days, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresCharging(true)
                        .setRequiresBatteryNotLow(true)
                        .apply { if (cloud) setRequiredNetworkType(NetworkType.CONNECTED) }
                        .build()
                )
                .build()
        manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /**
     * Makes one backup into the folder and to every connected cloud service (Lede), then deletes the
     * oldest beyond [keep] in each. False when any of them failed; the backup still counts as made
     * when at least one place took it.
     */
    suspend fun run(context: Context, service: BackupService, accountId: Int): Boolean =
        withContext(Dispatchers.IO) {
            val tree = folder(context)
            val cloud = CloudBackup.anyConnected(context)
            if (tree == null && !cloud) {
                prefs(context).edit { putLong("fail_time", System.currentTimeMillis()) }
                return@withContext false
            }
            runCatching {
                    val bytes = service.create(accountId)
                    check(bytes.isNotEmpty())
                    val name =
                        NAME_PREFIX + SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(Date()) + BackupLock.ending(BackupLock.isSealed(bytes))
                    val folderOk =
                        tree == null ||
                            runCatching {
                                    val resolver = context.contentResolver
                                    val parent =
                                        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                                    val doc = DocumentsContract.createDocument(resolver, parent, BackupLock.kind(BackupLock.isSealed(bytes)), name)
                                    checkNotNull(doc)
                                    // Lede (audit, 26 Dec, F25): a file that broke off (the card full, the folder gone) is taken
                                    // away again: it counted as a backup, and an older, whole one was removed for it.
                                    runCatching { checkNotNull(resolver.openOutputStream(doc)).use { it.write(bytes) } }
                                        .onFailure { runCatching { DocumentsContract.deleteDocument(resolver, doc) } }
                                        .getOrThrow()
                                    prune(context, tree)
                                }
                                .isSuccess
                    val cloudOk = CloudBackup.uploadAll(context, name, bytes, NAME_PREFIX, keep(context))
                    val anyOk = (tree != null && folderOk) || CloudBackup.connected(context).any { CloudBackup.lastFailure(context, it) == null }
                    if (anyOk) prefs(context).edit {
                        putLong("last_time", System.currentTimeMillis())
                        putLong("last_size", bytes.size.toLong())
                    }
                    folderOk && cloudOk
                }
                .getOrDefault(false)
                .also { ok ->
                    // A failed run is remembered, so the settings can say so.
                    if (!ok) prefs(context).edit { putLong("fail_time", System.currentTimeMillis()) }
                }
        }

    private fun prune(context: Context, tree: Uri) {
        val resolver = context.contentResolver
        val children =
            DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val found = mutableListOf<Pair<String, String>>() // document id, name
        resolver
            .query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )
            ?.use { c -> while (c.moveToNext()) found += c.getString(0) to c.getString(1) }
        // The date is in the name, so the names sort by age.
        found
            .filter { it.second.startsWith(NAME_PREFIX) && BackupLock.isBackupName(it.second) }
            .sortedByDescending { it.second }
            .drop(keep(context).coerceAtLeast(1))
            .forEach {
                runCatching {
                    DocumentsContract.deleteDocument(
                        resolver,
                        DocumentsContract.buildDocumentUriUsingTree(tree, it.first),
                    )
                }
            }
    }
}

@HiltWorker
class AutoBackupWorker
@AssistedInject
constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val service: BackupService,
    private val accountService: AccountService,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ok = AutoBackup.run(applicationContext, service, accountService.getCurrentAccountId())
        return if (ok || runAttemptCount >= 2) Result.success() else Result.retry()
    }
}

private fun AutoBackup.Frequency.label(): Int =
    when (this) {
        AutoBackup.Frequency.Off -> R.string.auto_backup_off
        AutoBackup.Frequency.Daily -> R.string.auto_backup_daily
        AutoBackup.Frequency.Weekly -> R.string.auto_backup_weekly
    }

/**
 * The automatic backup rows, under "Back up everything" and "Restore from backup": how often, the
 * folder, how many to keep, and "Back up now" with the last one's time and size.
 */
@Composable
fun AutoBackupSettingItems(accountId: Int, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    var frequency by remember { mutableStateOf(AutoBackup.frequency(context)) }
    var folder by remember { mutableStateOf(AutoBackup.folder(context)) }
    var keep by remember { mutableStateOf(AutoBackup.keep(context)) }
    var last by remember { mutableStateOf(AutoBackup.last(context)) }
    var failedAt by remember { mutableStateOf(AutoBackup.failedAt(context)) }
    var running by remember { mutableStateOf(false) }
    var frequencyDialog by remember { mutableStateOf(false) }
    var keepSheet by remember { mutableStateOf(false) }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                AutoBackup.setFolder(context, uri)
                folder = uri
                if (frequency == AutoBackup.Frequency.Off) {
                    frequency = AutoBackup.Frequency.Weekly
                    AutoBackup.setFrequency(context, frequency)
                }
            } else if (AutoBackup.folder(context) == null && !CloudBackup.anyConnected(context)) {
                // Cancelled with no folder yet: nothing could run, so it goes back to Off.
                frequency = AutoBackup.Frequency.Off
                AutoBackup.setFrequency(context, frequency)
            }
        }

    // Lede (owner, 12 Dec): each row is a card of Backup & move → Everything; same actions as before.
    LedeActionCard(
        icon = Icons.Outlined.Schedule,
        title = stringResource(R.string.auto_backup_title),
        desc = "A fresh backup file on its own",
        tint = MaterialTheme.colorScheme.tertiary,
        onClick = { frequencyDialog = true },
    ) { LedeValuePill(stringResource(frequency.label())) { frequencyDialog = true } }
    if (frequency != AutoBackup.Frequency.Off) {
        LedeActionCard(
            icon = Icons.Outlined.FolderOpen,
            title = stringResource(R.string.auto_backup_folder),
            desc =
                (folder?.let { AutoBackup.folderLabel(it) } ?: stringResource(R.string.auto_backup_no_folder)) +
                    // Lede: the cloud services it also goes to (Advanced settings → Cloud backup)
                    CloudBackup.changes.intValue.let { _ ->
                        CloudBackup.connected(context).takeIf { it.isNotEmpty() }?.joinToString(prefix = " · also ") { it.title }.orEmpty()
                    },
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = { picker.launch(folder) },
        ) { LedeCardButton(Icons.Outlined.FolderOpen, "Choose folder", { picker.launch(folder) }) }
        LedeActionCard(
            icon = Icons.Outlined.Inventory2,
            title = stringResource(R.string.auto_backup_keep),
            desc = "Older backups are removed",
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = { keepSheet = true },
        ) { LedeValuePill(pluralStringResource(R.plurals.auto_backup_keep_n, keep, keep)) { keepSheet = true } }
        val backupNow = {
            if (folder == null && !CloudBackup.anyConnected(context)) picker.launch(null)
            else if (!running) {
                running = true
                viewModel.backupNow(accountId) { ok ->
                    running = false
                    last = AutoBackup.last(context)
                    failedAt = AutoBackup.failedAt(context)
                    context.showToast(
                        localResources.getString(if (ok) R.string.backup_saved else R.string.auto_backup_failed)
                    )
                }
            }
        }
        LedeActionCard(
            icon = Icons.Outlined.CloudUpload,
            title = stringResource(R.string.auto_backup_now),
            desc =
                failedAt?.let {
                    stringResource(
                        R.string.auto_backup_last_failed,
                        DateUtils.formatDateTime(
                            context,
                            it,
                            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
                        ),
                    )
                } ?: last?.let { (time, size) ->
                    DateUtils.formatDateTime(
                        context,
                        time,
                        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
                    ) + " · " + Formatter.formatShortFileSize(context, size)
                } ?: stringResource(R.string.auto_backup_none),
            tint = MaterialTheme.colorScheme.tertiary,
            onClick = backupNow,
        ) { LedeCardButton(Icons.Outlined.Download, "Back up now", backupNow, enabled = !running) }
    }

    RadioDialog(
        visible = frequencyDialog,
        title = stringResource(R.string.auto_backup_title),
        options =
            AutoBackup.Frequency.values().map {
                RadioDialogOption(text = stringResource(it.label()), selected = it == frequency) {
                    frequency = it
                    AutoBackup.setFrequency(context, it)
                    // On with no folder yet: pick one now.
                    if (it != AutoBackup.Frequency.Off && AutoBackup.folder(context) == null && !CloudBackup.anyConnected(context)) {
                        picker.launch(null)
                    }
                }
            },
    ) {
        frequencyDialog = false
    }
    if (keepSheet) {
        NumberSheet(
            title = stringResource(R.string.auto_backup_keep),
            value = keep.toFloat(),
            range = 1f..30f,
            step = 1f,
            default = 5f,
            onSave = {
                keep = it.toInt()
                AutoBackup.setKeep(context, keep)
            },
            onDismiss = { keepSheet = false },
        )
    }
}
