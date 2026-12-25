package me.ash.reader.brief.settings

import androidx.compose.material.icons.outlined.Tune
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.work.WorkInfo
import java.text.DateFormat as JDateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.ash.reader.domain.data.Log
import me.ash.reader.domain.service.SyncWorker
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.toString
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.page.settings.troubleshooting.TroubleshootingViewModel
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.vector.ImageVector
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton
import me.ash.reader.brief.ui.SettingIconTile
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 6 Dec, round 7): the old Troubleshooting page's "Background refresh" and "Sync errors"
 * as one plain card at the top of Feeds & sync: when the feeds last refreshed, when they will next,
 * and, when a refresh failed, the errors (tap one to copy it). A Refresh button refreshes now.
 */
@Composable
fun SyncStatusCard(viewModel: TroubleshootingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val running = viewModel.workManager.getWorkInfosByTagFlow(SyncWorker.ONETIME_WORK_TAG).collectAsStateValue(emptyList())
    val periodic = viewModel.workManager.getWorkInfosByTagFlow(SyncWorker.PERIODIC_WORK_TAG).collectAsStateValue(emptyList())
    val logs = remember { mutableStateListOf<Log>() }
    LaunchedEffect(viewModel) { logs.clear(); logs.addAll(viewModel.getSyncLogs()) }

    val busy = running.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
    val failed = logs.isNotEmpty() || running.any { it.state == WorkInfo.State.FAILED }
    val time = JDateFormat.getTimeInstance(JDateFormat.SHORT)
    val last = viewModel.lastRefresh()
    val next = periodic.firstOrNull { it.state == WorkInfo.State.ENQUEUED }?.nextScheduleTimeMillis?.takeIf { it in 1 until Long.MAX_VALUE }

    val good = Color(0xFF1E7B3A)
    val bad = MaterialTheme.colorScheme.error
    // Lede (owner, 11 Dec): E-ink keeps to ink and paper: no tinted box, a 1 dp ink hairline and E-ink's card
    // corner; the icon in ink (its shape still tells a failure from a success). Other looks unchanged.
    val paper = BriefStyle.paper
    val ink = MaterialTheme.colorScheme.onSurface
    val tint = if (paper) ink else if (failed) bad else good
    val cardShape = if (paper) RoundedCornerShape(Corner.Card) else RoundedCornerShape(20.dp)
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(cardShape)
            .then(if (paper) Modifier.border(1.dp, ink, cardShape) else Modifier.background(tint.copy(alpha = 0.12f)))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (failed) Icons.Outlined.ErrorOutline else if (busy) Icons.Outlined.Sync else Icons.Outlined.CheckCircle, null, tint = tint, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    when {
                        busy -> "Refreshing now…"
                        failed -> "Some feeds didn't refresh"
                        last != null -> "Last refresh worked · ${time.format(last)}"
                        else -> "Not refreshed yet"
                    },
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    listOfNotNull(
                        next?.let { "Next refresh about ${time.format(Date(it))}" } ?: "Refreshes only when you ask",
                        if (logs.isNotEmpty()) "${logs.size} error${if (logs.size == 1) "" else "s"} below"
                        else if (failed || me.ash.reader.brief.app.SyncStatus.failed) androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_last_try_failed) // Lede (audit, 25 Dec)
                        else "no errors",
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { viewModel.refreshNow() }, enabled = !busy) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_refresh)) }
        }
        if (logs.isNotEmpty()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            logs.take(5).forEach { log ->
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(if (paper) RoundedCornerShape(Corner.Inner) else RoundedCornerShape(12.dp))
                        .clickable {
                            clipboard.setPrimaryClip(ClipData.newPlainText(log.fileName, log.content))
                            me.ash.reader.brief.motion.ledeToast(context, "Error copied")
                        }.padding(8.dp),
                ) {
                    // Lede (audit, 25 Dec): when and what in plain words; a tap still copies the whole report.
                    Text(syncErrorTime(log.fileName), style = MaterialTheme.typography.labelLarge)
                    Text(me.ash.reader.brief.ui.plainMessageOf(log.content), style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { viewModel.clearSyncLogs(); logs.clear() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_clear_errors)) }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

/** Lede (round 7): Back up / Restore settings, moved from Troubleshooting into Feeds & sync → Backup. */
@Composable
fun SettingsBackupItems(viewModel: TroubleshootingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.JSON)) { uri ->
        viewModel.exportPreferencesAsJSON(context) { bytes ->
            uri?.let { context.contentResolver.openOutputStream(it)?.use { out -> out.write(bytes) } }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { input ->
                viewModel.tryImport(context, input.readBytes())
                me.ash.reader.brief.motion.ledeToast(context, "Settings restored")
            }
        }
    }
    // Lede (owner, 12 Dec): Save and Load as two cards of Backup & move → Settings only (same actions).
    val save = { launchSettingsFile(context, exportLauncher) }
    val load = { importLauncher.launch(arrayOf(MimeType.ANY)) }
    LedeActionCard(
        icon = Icons.Outlined.Tune,
        title = "Save settings",
        desc = "Look, reading, AI and filters",
        tint = MaterialTheme.colorScheme.secondary,
        onClick = save,
    ) { LedeCardButton(Icons.Outlined.Download, "Save", save) }
    LedeActionCard(
        icon = Icons.Outlined.SettingsBackupRestore,
        title = "Load settings",
        desc = "Replaces your current settings",
        tint = MaterialTheme.colorScheme.secondary,
        onClick = load,
    ) { LedeCardButton(Icons.Outlined.UploadFile, "Load", load) }
}

/** Lede (round 8): a setting row whose actions are small pill buttons on the right or underneath. */
@Composable
fun PillRow(title: String, desc: String, pills: List<Pair<String, () -> Unit>>, primaryFirst: Boolean = false, big: Boolean = false, icon: ImageVector? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 24.dp, top = if (big) 16.dp else 12.dp, bottom = if (big) 16.dp else 12.dp)) { // Lede (owner, 7 Dec): an icon tile like the other rows
    if (icon != null) SettingIconTile(icon, title, Modifier.padding(end = 16.dp))
    Column(Modifier.weight(1f)) {
        Text(title, style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge, fontWeight = if (big) FontWeight.SemiBold else null)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        // Lede (8 Dec, seen on the phone): three pills did not fit and "JSON" broke into two lines. Pills now move to
        // a second line whole, and their words never break.
        // Lede (owner, 9 Dec): three or more pills share one line in equal widths (Markdown · CSV · JSON), with
        // slimmer side padding so none of them wraps or moves to a second line.
        // Lede (owner, 11 Dec): E-ink's pills are nearly square, like its other controls; other looks keep Material's pill.
        val pillShape = if (BriefStyle.paper) RoundedCornerShape(Corner.Inner) else ButtonDefaults.shape
        if (pills.size >= 3) Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val pad = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
            pills.forEachIndexed { i, (label, action) ->
                val m = Modifier.weight(1f)
                if (primaryFirst && i == 0) Button(onClick = action, modifier = m, shape = pillShape, contentPadding = pad) { Text(label, maxLines = 1, softWrap = false) }
                else FilledTonalButton(onClick = action, modifier = m, shape = pillShape, contentPadding = pad) { Text(label, maxLines = 1, softWrap = false) }
            }
        } else @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pills.forEachIndexed { i, (label, action) ->
                if (primaryFirst && i == 0) Button(onClick = action, shape = pillShape) { Text(label, maxLines = 1, softWrap = false) }
                else FilledTonalButton(onClick = action, shape = pillShape) { Text(label, maxLines = 1, softWrap = false) }
            }
        }
    }
    }
}

private fun launchSettingsFile(context: Context, launcher: ManagedActivityResultLauncher<String, Uri?>) {
    launcher.launch("Lede-${context.getCurrentVersion()}-settings-${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.json")
}

/** When an error was kept, from its file's name ("2026-12-25_08-45-36-629.log"): "Dec 25, 2026, 8:45 AM". */
internal fun syncErrorTime(fileName: String): String = runCatching {
    val at = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS", Locale.US).parse(fileName.removeSuffix(".log"))!!
    JDateFormat.getDateTimeInstance(JDateFormat.MEDIUM, JDateFormat.SHORT).format(at)
}.getOrDefault(fileName)
