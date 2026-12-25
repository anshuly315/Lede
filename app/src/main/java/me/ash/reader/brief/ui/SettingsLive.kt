package me.ash.reader.brief.ui

import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import me.ash.reader.brief.ai.ModelSize
import me.ash.reader.brief.backup.AutoBackup
import me.ash.reader.brief.backup.OnlineCopy
import me.ash.reader.brief.backup.cloud.CloudBackup
import me.ash.reader.brief.notifications.AlertWhen
import me.ash.reader.brief.notifications.LedeAlerts
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.preference.LocalSyncInterval
import me.ash.reader.infrastructure.preference.LocalSyncOnlyOnWiFi
import me.ash.reader.infrastructure.preference.SyncIntervalPreference
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ai.OnlineProvider
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 12 Dec, ideas board 7a): the live values shown under a few rows of the settings home, where
 * the app really knows them: how and when the feeds refresh, which AI is ready, the last backup, and how
 * notifications arrive. Read off the main thread when the settings home opens; null where nothing is known.
 */
class SettingsLive(
    val refresh: String? = null,
    val ai: String? = null,
    val backup: String? = null,
    val alerts: String? = null,
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsLiveEntryPoint {
    fun accountService(): AccountService
}

@Composable
fun rememberSettingsLive(): SettingsLive {
    val context = LocalContext.current
    val interval = LocalSyncInterval.current
    val wifiOnly = LocalSyncOnlyOnWiFi.current.value
    val live by produceState(SettingsLive(), interval, wifiOnly) {
        value = withContext(Dispatchers.IO) { runCatching { readLive(context, interval, wifiOnly) }.getOrDefault(SettingsLive()) }
    }
    return live
}

private fun ago(t: Long): String =
    DateUtils.getRelativeTimeSpanString(t, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()

private suspend fun readLive(context: Context, interval: SyncIntervalPreference, wifiOnly: Boolean): SettingsLive {
    val app = context.applicationContext
    // Refresh: "Every 2 hours on Wi-Fi · 8 min. ago"
    // Read with a time limit: the account flow waits for an account, which the settings never lack, but just in case.
    val last = runCatching {
        kotlinx.coroutines.withTimeoutOrNull(2000) {
            EntryPointAccessors.fromApplication(app, SettingsLiveEntryPoint::class.java).accountService().currentAccountFlow.first { it != null }
        }?.updateAt
    }.getOrNull()
    val how = if (interval == SyncIntervalPreference.Manually) interval.toDesc(context) else interval.toDesc(context) + if (wifiOnly) " on Wi-Fi" else ""
    val refresh = listOfNotNull(how, last?.let { "last " + ago(it.time).replaceFirstChar { c -> c.lowercase() } }).joinToString(" · ")

    // AI: the on-device model when one is downloaded, else the online service when it is set up.
    val model = File(app.filesDir, "models/summary-model.litertlm")
    val onlinePrefs = app.ledePrefs("brief_online_ai")
    val ai = when {
        model.isFile && model.length() > 0 ->
            listOfNotNull(ModelSize.ofFile(model.length())?.modelName, "on device", "ready", Formatter.formatShortFileSize(context, model.length())).joinToString(" · ")
        onlinePrefs.getBoolean("enabled", false) ->
            "Online AI · " + (runCatching { OnlineProvider.valueOf(onlinePrefs.getString("provider", null) ?: "").label }.getOrNull() ?: "on")
        else -> "No model yet"
    }

    // Backup: where the last automatic backup went, and when.
    val backup = AutoBackup.last(context)?.let { (t, _) ->
        val where = CloudBackup.connected(context).firstOrNull()?.title ?: if (AutoBackup.folder(context) != null) "Folder" else null
        listOfNotNull(where, DateUtils.getRelativeDateTimeString(context, t, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0).toString()).joinToString(" · ")
    } ?: OnlineCopy.last(context)?.let { (t, _) -> "Android backup · " + DateUtils.getRelativeDateTimeString(context, t, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0) }
        ?: if (AutoBackup.frequency(context) == AutoBackup.Frequency.Off) "Automatic backup off" else null

    // Notifications: how they arrive.
    val alerts = when (LedeAlerts.mode(context)) {
        AlertWhen.Now -> "Right away"
        AlertWhen.Digest -> "Digest at " + LedeAlerts.times(context).joinToString(", ") { LedeAlerts.label(it) }
        AlertWhen.Watched -> "Only watched words"
    }
    return SettingsLive(refresh = refresh, ai = ai, backup = backup, alerts = alerts)
}

/** The live value line under a settings home row: small, in the app colour (ink in E-ink); two lines when it needs them. */
@Composable
fun SettingsLiveLine(text: String?, modifier: Modifier = Modifier) {
    if (text.isNullOrBlank()) return
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (BriefStyle.paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(top = 2.dp),
    )
}
