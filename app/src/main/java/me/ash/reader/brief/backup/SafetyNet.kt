package me.ash.reader.brief.backup

import me.ash.reader.ui.component.base.NamedRadioButton
import android.content.Context
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import java.io.File
import me.ash.reader.brief.backup.cloud.CloudBackup
import me.ash.reader.brief.ui.style.BriefStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.LedeIcon

/**
 * Lede (owner, 20 Dec, "Safety net"; board safety-net-mockup.png): nothing new runs in the background. A
 * gentle card on the Feeds page suggests switching on the automatic backup Lede already has, and Backup &
 * move says at the top whether the reader is covered. Prompted by a reset Nightly that had no backup.
 */
object SafetyNet {
    private const val PREFS = "safety_net"
    private const val HIDE_DAYS = 30L
    private const val STALE_DAYS = 21L

    /** Bumped when the backup set-up changes, so the card and the status line read it again. */
    val changes = mutableIntStateOf(0)

    private fun prefs(context: Context) = context.ledePrefs(PREFS)

    /** Automatic backup is on and has somewhere to go. */
    fun covered(context: Context): Boolean =
        AutoBackup.frequency(context) != AutoBackup.Frequency.Off &&
            (AutoBackup.folder(context) != null || CloudBackup.anyConnected(context))

    /** Pocket AI's model is on the phone (the same file GemmaSummarizer reads). */
    private fun hasModel(context: Context): Boolean =
        File(context.filesDir, "models/summary-model.litertlm").let { it.isFile && it.length() > 0 }

    /** The card shows while backup is off, once there is something worth keeping, and not after two "Not now"s. */
    fun showCard(context: Context, feedCount: Int): Boolean {
        if (covered(context)) return false
        if (feedCount < 10 && !hasModel(context)) return false
        val p = prefs(context)
        if (p.getInt("dismissed", 0) >= 2) return false
        return System.currentTimeMillis() >= p.getLong("hidden_until", 0)
    }

    fun notNow(context: Context) {
        prefs(context).edit {
            putInt("dismissed", prefs(context).getInt("dismissed", 0) + 1)
            putLong("hidden_until", System.currentTimeMillis() + HIDE_DAYS * DateUtils.DAY_IN_MILLIS)
        }
        changes.intValue++
    }

    /** Amber when there is no backup, it is off, or the last one is over three weeks old. */
    fun healthy(context: Context): Boolean {
        val last = AutoBackup.last(context)?.first ?: return false
        return covered(context) && System.currentTimeMillis() - last < STALE_DAYS * DateUtils.DAY_IN_MILLIS
    }
}

/** The card on the Feeds page (under the top card). */
@Composable
fun SafetyNetCard(accountId: Int?, feedCount: Int, /** Lede (24 Dec, pick 4): something else is asking for attention; the card waits its turn. */ wait: Boolean = false) {
    val context = LocalContext.current
    val v = SafetyNet.changes.intValue
    val show = remember(v, feedCount) { SafetyNet.showCard(context, feedCount) }
    if (!show || accountId == null || wait) return
    var sheet by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val corner = if (BriefStyle.paper) 2.dp else 16.dp
    // Lede (design round 2, 20 Dec, approved mock-up): one quiet outlined row under the top card, not a filled card.
    Surface(
        shape = RoundedCornerShape(corner),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (BriefStyle.paper) scheme.onSurface else scheme.outlineVariant),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Shield, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(LedeIcon.Row))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_keep_your_feeds_safe), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("No backup yet · $feedCount feeds", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = { sheet = true }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_turn_on)) }
            IconButton(onClick = { SafetyNet.notNow(context) }) {
                Icon(Icons.Outlined.Close, contentDescription = "Not now", tint = scheme.onSurfaceVariant, modifier = Modifier.size(LedeIcon.Small))
            }
        }
    }
    if (sheet) SafetyNetSheet(accountId) { sheet = false }
}

/** Two taps: how often (Weekly picked), then the phone's folder picker; the first backup is made at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SafetyNetSheet(accountId: Int, viewModel: BackupViewModel = hiltViewModel(), onDismiss: () -> Unit) {
    val context = LocalContext.current
    var weekly by remember { mutableStateOf(true) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            AutoBackup.setFolder(context, uri)
            AutoBackup.setFrequency(context, if (weekly) AutoBackup.Frequency.Weekly else AutoBackup.Frequency.Daily)
            SafetyNet.changes.intValue++
            onDismiss()
            viewModel.backupNow(accountId) { ok ->
                SafetyNet.changes.intValue++
                me.ash.reader.brief.motion.ledeToast(
                    context,
                    if (ok) "Backed up · " + AutoBackup.folderLabel(uri) else "Backup is on; the first copy will be made while charging",
                )
            }
        }
    val scheme = MaterialTheme.colorScheme
    SheetDepth.Track()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_automatic_backup), style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
            Text(
                "Everything in one file: feeds, folders, starred stories, settings and AI setup (not the AI model " +
                    "itself; it downloads again).",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
            listOf(true to "Weekly", false to "Daily").forEach { (isWeekly, label) ->
                Surface(
                    onClick = { weekly = isWeekly },
                    shape = RoundedCornerShape(if (BriefStyle.paper) 2.dp else 12.dp),
                    color = scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_while_the_phone_charges), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        NamedRadioButton(selected = weekly == isWeekly, label = label, onClick = { weekly = isWeekly })
                    }
                }
            }
            Text(
                "Next, pick a folder for the backup files (Downloads works). They stay there even if Lede is removed.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { picker.launch(null) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_choose_folder_and_turn_on)) }
            }
        }
    }
}

/** The line at the top of Backup & move: amber "No backup yet", or green "Backed up 2 days ago". */
@Composable
fun BackupHealthLine() {
    val context = LocalContext.current
    val v = SafetyNet.changes.intValue
    val healthy = remember(v) { SafetyNet.healthy(context) }
    val last = remember(v) { AutoBackup.last(context)?.first }
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val (title, line) =
        if (healthy && last != null) {
            val when_ = DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
            val freq = if (AutoBackup.frequency(context) == AutoBackup.Frequency.Daily) "Daily" else "Weekly"
            val where = AutoBackup.folder(context)?.let { AutoBackup.folderLabel(it) } ?: CloudBackup.connected(context).firstOrNull()?.title
            ("Backed up " + when_.replaceFirstChar { it.lowercase() }) to listOfNotNull(freq, where, "${AutoBackup.keep(context)} kept").joinToString(" · ")
        } else if (last != null) {
            "Last backup " + DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString().replaceFirstChar { it.lowercase() } to
                "Turn on automatic backup below so a fresh copy is made on its own."
        } else {
            "No backup yet" to "If this phone is reset, your feeds and setup are lost. Turn on automatic backup below."
        }
    val good = healthy && last != null
    // Lede (design round 2): an outlined note; only the icon carries the colour (it was a solid orange block).
    Surface(
        shape = RoundedCornerShape(if (paper) 2.dp else 16.dp),
        color = if (paper || !good) Color.Transparent else scheme.surfaceContainerLow,
        border = BorderStroke(if (paper && !good) 2.dp else 1.dp, if (paper) scheme.onSurface else if (good) scheme.outlineVariant else scheme.tertiary),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (good) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null, tint = if (paper) scheme.onSurface else if (good) scheme.primary else scheme.tertiary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}
