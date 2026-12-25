package me.ash.reader.brief.feeds.add

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.ash.reader.R
import me.ash.reader.brief.notifications.AlertWhen
import me.ash.reader.brief.notifications.LedeAlerts
import me.ash.reader.brief.notifications.openAndroidNotificationSettings

/**
 * Lede (owner, 25 Dec: "people who are following notices and notifications can do it too from the app"): being told of a
 * new notice is chosen where the page is followed, and Android's permission is asked for there.
 */
@Composable
internal fun rememberMayNotify(): Boolean {
    val context = LocalContext.current
    var may by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) may = NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return may
}

/** Asks Android to let Lede notify when it doesn't yet, then goes on, whatever the answer. */
@Composable
internal fun rememberNotifyAsk(): (then: () -> Unit) -> Unit {
    val context = LocalContext.current
    var next by remember { mutableStateOf<(() -> Unit)?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        val then = next
        next = null
        then?.invoke()
    }
    return { then ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            next = then
            runCatching { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }.onFailure { next = null; then() }
        } else then()
    }
}

/** The switch, with what will come of it said under it: when they come, or that Android blocks them. */
@Composable
internal fun TellMeRow(on: Boolean, mayNotify: Boolean, set: (Boolean) -> Unit) {
    val context = LocalContext.current
    val mode = remember { LedeAlerts.mode(context) }
    val desc = when (mode) {
        AlertWhen.Now -> stringResource(R.string.lede_t_web_tell_me_desc)
        AlertWhen.Digest -> stringResource(R.string.lede_t_web_tell_me_digest, LedeAlerts.times(context).joinToString(", ") { LedeAlerts.label(it) })
        AlertWhen.Watched -> stringResource(R.string.lede_t_web_tell_me_watched)
    }
    OptionRow(stringResource(R.string.lede_t_web_tell_me), desc, on, set)
    if (on && !mayNotify) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.lede_t_web_tell_me_blocked), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        TextButton(onClick = { openAndroidNotificationSettings(context) }) { Text(stringResource(R.string.lede_t_web_tell_me_allow)) }
    }
}

/** A choice with a switch: the whole row is one control, for a finger and for TalkBack. */
@Composable
internal fun OptionRow(title: String, desc: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = on, role = Role.Switch, onValueChange = set).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = null)
    }
}
