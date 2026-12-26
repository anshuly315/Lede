package me.ash.reader.brief.backup

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.PhoneAndroid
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.domain.service.AccountService
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.backup.cloud.CloudBackupRows
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton

/**
 * Lede (owner, 8 Dec): an online copy of the backup without any sign-in. When it is on, the newest
 * "Everything in one file" backup is kept inside the app's own storage (files/cloud_backup), which
 * Android's own backup copies to the phone's Google account (res/xml/data_extraction_rules.xml lets
 * `files/` through; the database stays out). On a new phone Android puts the file back when Lede is
 * installed, and Lede offers to restore it. The backup file never holds a password.
 *
 * What Lede cannot do: decide when Android uploads (usually overnight, on Wi-Fi, charging), or see
 * whether it has. Android allows 25 MB per app, so a copy over [MAX] is not kept.
 *
 * Under it, the cloud services that automatic backups can also go to (see [me.ash.reader.brief.backup.cloud.CloudBackup]).
 */
object OnlineCopy {
    private const val PREFS = "online_copy"
    private const val WORK = "online_copy"
    private const val MAX = 20L * 1024 * 1024

    private fun prefs(context: Context) = context.ledePrefs(PREFS)
    private fun dir(context: Context) = File(context.filesDir, "cloud_backup")
    fun file(context: Context) = File(dir(context), "lede-backup.zip")
    private fun maker(context: Context) = File(dir(context), "made_by")

    /** This installation's own mark, kept where Android's backup never looks, so a restored copy is told from one made here. */
    private fun installId(context: Context): String {
        val f = File(context.noBackupFilesDir, "install_id")
        return runCatching { f.readText().takeIf { it.isNotBlank() } }.getOrNull()
            ?: UUID.randomUUID().toString().also { id -> runCatching { f.writeText(id) } }
    }

    fun enabled(context: Context) = prefs(context).getBoolean("on", false)

    fun setEnabled(context: Context, on: Boolean) {
        prefs(context).edit { putBoolean("on", on) }
        if (on) {
            schedule(context)
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            // Off means nothing of the feeds is left for Android to upload.
            if (!fromEarlierInstall(context)) { file(context).delete(); maker(context).delete() }
            prefs(context).edit { remove("last_time"); remove("last_size") }
        }
    }

    /**
     * The daily refresh of the copy. Also called when the app opens: the switch comes back with a restored
     * phone (settings are part of Android's backup), the scheduled work does not.
     */
    fun schedule(context: Context) {
        if (!enabled(context)) return
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<OnlineCopyWorker>(1, TimeUnit.DAYS).build())
    }

    /** When the copy was last made here, and its size. */
    fun last(context: Context): Pair<Long, Long>? =
        prefs(context).let { p -> p.getLong("last_time", 0).takeIf { it > 0 }?.let { it to p.getLong("last_size", 0) } }

    /** Makes the copy now. False when the backup could not be made or is too large for Android's backup. */
    suspend fun make(context: Context, service: BackupService, accountId: Int): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = service.create(accountId)
                check(bytes.isNotEmpty() && bytes.size <= MAX)
                dir(context).mkdirs()
                val tmp = File(dir(context), "lede-backup.tmp")
                tmp.writeBytes(bytes)
                check(tmp.renameTo(file(context)) || run { file(context).delete(); tmp.renameTo(file(context)) })
                maker(context).writeText(installId(context))
                prefs(context).edit { putLong("last_time", System.currentTimeMillis()); putLong("last_size", bytes.size.toLong()) }
                true
            }.getOrDefault(false)
        }

    /** True when the copy in storage was made by an earlier installation, that is, Android brought it back. */
    fun fromEarlierInstall(context: Context): Boolean =
        file(context).let { it.exists() && it.length() > 0 } &&
            runCatching { maker(context).readText() }.getOrDefault("") != installId(context)

    /** The copy Android brought back, while it has not been restored or turned down. */
    fun waiting(context: Context): File? =
        file(context).takeIf { fromEarlierInstall(context) && runCatching { answeredMark(context).readText() }.getOrDefault("") != it.lastModified().toString() }

    /** Restored or turned down: not offered again (it stays in Feeds & sync until a new copy replaces it). */
    fun answered(context: Context) { runCatching { answeredMark(context).writeText(file(context).lastModified().toString()) } }

    /** Kept out of Android's backup, like [installId]: an answer given on the old phone must not hide the offer on the new one. */
    private fun answeredMark(context: Context) = File(context.noBackupFilesDir, "online_copy_answered")
}

@HiltWorker
class OnlineCopyWorker
@AssistedInject
constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val service: BackupService,
    private val accountService: AccountService,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!OnlineCopy.enabled(applicationContext)) return Result.success()
        // A copy Android brought back is not written over before the owner has answered the offer.
        if (OnlineCopy.waiting(applicationContext) != null) return Result.success()
        OnlineCopy.make(applicationContext, service, accountService.getCurrentAccountId())
        return Result.success()
    }
}

private fun stamp(ms: Long) = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))

/** Feeds & sync → Backup → Online copy. */
@Composable
fun OnlineCopyItems(accountId: Int, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(OnlineCopy.enabled(context)) }
    var last by remember { mutableStateOf(OnlineCopy.last(context)) }
    var busy by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(OnlineCopy.waiting(context)) }
    var askRestore by remember { mutableStateOf(false) }
    fun copyNow() {
        busy = true
        viewModel.onlineCopyNow(accountId) { ok ->
            busy = false
            last = OnlineCopy.last(context)
            if (!ok) context.showToastLong("The copy could not be made (a backup over 20 MB is too large for Android's backup)")
        }
    }
    // Lede (owner, 12 Dec): each row is a card of Backup & move → Online copy; same actions as before.
    waiting?.let { f ->
        LedeActionCard(
            icon = Icons.Outlined.CloudDone,
            title = "A backup came back with this phone",
            desc = "Made ${stamp(f.lastModified())}. Tap to restore it.",
            onClick = { askRestore = true },
        ) { LedeCardButton(Icons.Outlined.UploadFile, "Restore", { askRestore = true }) }
    }
    val toggle = { on = !on; OnlineCopy.setEnabled(context, on); if (on) copyNow() else last = null }
    LedeActionCard(
        icon = Icons.Outlined.PhoneAndroid,
        title = "Phone's Google backup",
        desc = "Kept with your Google account and offered on a new phone. No sign-in",
        onClick = toggle,
    ) { RYSwitch(activated = on) { toggle() } }
    if (on) {
        LedeActionCard(
            icon = Icons.Outlined.CloudUpload,
            title = when {
                busy -> "Making the copy…"
                last != null -> "Copy made ${stamp(last!!.first)} · ${android.text.format.Formatter.formatShortFileSize(context, last!!.second)}"
                else -> "No copy yet"
            },
            desc = "Goes up overnight, on Wi-Fi and charging, if the phone's Google backup is on",
            onClick = { if (!busy) copyNow() },
        ) { LedeCardButton(Icons.Outlined.Sync, "Update", { copyNow() }, enabled = !busy) }
    }
    CloudBackupRows() // Lede (owner, 9 Dec; 12 Dec: Nextcloud / WebDAV only)
    OnlineCopyRestoreDialog(visible = askRestore, onDone = { askRestore = false; waiting = OnlineCopy.waiting(context) }, viewModel = viewModel)
}

/** The offer itself: restore the copy Android brought back, or leave it. */
@Composable
fun OnlineCopyRestoreDialog(visible: Boolean, onDone: () -> Unit, viewModel: BackupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val made = remember(visible) { OnlineCopy.file(context).lastModified() }
    // Lede (owner, 26 Dec): the copy may be behind a backup password, which a new phone doesn't have: it is asked for.
    var busy by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    fun restore(password: String?) {
        busy = true
        viewModel.restoreOnlineCopy(password) { result ->
            result.onSuccess { r -> context.showToastLong(restoreMessage(context, r)); onDone() }
                .onFailure {
                    if (it is BackupPasswordNeeded) { wrong = password != null; ask = true }
                    else { context.showToast("The backup could not be restored"); onDone() }
                }
        }
    }
    BackupPasswordAsk(visible = visible && ask, wrong = wrong, onPassword = { restore(it) }, onDismiss = onDone)
    RYDialog(
        visible = visible && !busy,
        title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_bring_back_your_feeds)) },
        text = { Text("A Lede backup from ${stamp(made)} came with this phone's Google backup. Restoring adds its feeds, starred articles, filters and settings.") },
        confirmButton = {
            TextButton(onClick = { restore(null) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_restore)) }
        },
        dismissButton = { TextButton(onClick = { OnlineCopy.answered(context); onDone() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_not_now)) } },
        onDismissRequest = onDone,
    )
}

/** Shown once after Android has brought a copy back (new phone, or Lede installed again); see AppEntry. */
@Composable
fun OnlineCopyRestorePrompt() {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = withContext(Dispatchers.IO) { OnlineCopy.schedule(context); OnlineCopy.waiting(context) != null } }
    if (visible) OnlineCopyRestoreDialog(visible = true, onDone = { visible = false })
}
