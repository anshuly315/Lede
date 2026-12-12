package me.ash.reader.brief.backup.cloud

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.AddToDrive
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.ui.ext.showToastLong
import me.ash.reader.ui.page.settings.SettingItem

private fun CloudTarget.icon(): ImageVector =
    when (this) {
        GoogleDriveTarget -> Icons.Outlined.AddToDrive
        OneDriveTarget -> Icons.Outlined.Cloud
        DropboxTarget -> Icons.Outlined.Inventory2
        else -> Icons.Outlined.Dns
    }

/**
 * Lede (owner, 9 Dec): the cloud services under Feeds & sync → Online copy, one row each (in place
 * of the "Later" rows of the 8 Dec mock-up). A row shows the last backup or the last failure;
 * tapping connects the service, or shows who is signed in with Disconnect. What is sent and when
 * follows Automatic backups above (the same file, the same number kept).
 */
@Composable
fun CloudBackupRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    CloudBackup.changes.intValue // redraw when a service connects, disconnects or backs up
    var details by remember { mutableStateOf<CloudTarget?>(null) }
    var needsSetup by remember { mutableStateOf<CloudTarget?>(null) }
    var davDialog by remember { mutableStateOf(false) }

    val googleSheet =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (!GoogleDriveTarget.finishSignIn(context, result.data)) context.showToastLong("Google Drive: not connected")
        }

    fun connect(t: CloudTarget) {
        when {
            !t.configured -> needsSetup = t
            t == GoogleDriveTarget ->
                GoogleDriveTarget.signIn(context, launch = { googleSheet.launch(it) }, onError = { context.showToastLong("Google Drive: $it") })
            t == DropboxTarget -> DropboxTarget.signIn(context)
            t == OneDriveTarget -> OneDriveTarget.signIn(context)
            else -> davDialog = true
        }
    }

    CloudBackup.targets.forEach { t ->
        val on = t.isConnected(context)
        val desc =
            when {
                !on && t == WebDavTarget -> "Nextcloud, Koofr or any WebDAV server. Sends each automatic backup"
                !t.configured -> "Needs a free app key first. Tap for how"
                !on -> "Sends each automatic backup. Tap to sign in"
                else ->
                    CloudBackup.lastFailure(context, t)?.let { "Last backup failed. Tap for why" }
                        ?: CloudBackup.lastOk(context, t).takeIf { it > 0 }?.let {
                            "On · backed up " + DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                        }
                        ?: "On · sends the next automatic backup"
            }
        // Lede (owner, 12 Dec): one card per service; + connects, the tick opens who is signed in.
        val tap = { if (on) details = t else connect(t) }
        me.ash.reader.brief.ui.LedeActionCard(title = t.title, desc = desc, icon = t.icon(), onClick = tap) {
            me.ash.reader.brief.ui.LedeCardButton(if (on) Icons.Outlined.CloudDone else Icons.Rounded.Add, if (on) "Connected" else "Connect", tap)
        }
    }

    details?.let { t ->
        val failure = CloudBackup.lastFailure(context, t)
        val last = CloudBackup.lastOk(context, t)
        AlertDialog(
            onDismissRequest = { details = null },
            icon = { androidx.compose.material3.Icon(t.icon(), contentDescription = null) },
            title = { Text(t.title) },
            text = {
                Column {
                    t.account(context)?.let { Text("Signed in as $it", style = MaterialTheme.typography.bodyMedium) }
                    Text(
                        if (last > 0) "Last backup: " + DateUtils.formatDateTime(context, last, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
                        else "No backup sent yet. The next automatic backup (or Back up now above) sends one.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    failure?.let { (_, why) ->
                        Text("The last try failed: $why", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    }
                    Text(
                        when (t) {
                            GoogleDriveTarget -> "Files go to the \"Lede backups\" folder in your Drive."
                            OneDriveTarget -> "Files go to Apps → Lede in your OneDrive."
                            DropboxTarget -> "Files go to Lede's folder under Apps in your Dropbox."
                            else -> "Files go to the \"Lede\" folder in your files."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { details = null }) { Text("Close") } },
            dismissButton = {
                TextButton(onClick = {
                    details = null
                    scope.launch {
                        withContext(Dispatchers.IO) { runCatching { t.disconnect(context) } }
                        CloudSignIn.disconnected(context, t)
                    }
                }) { Text("Disconnect") }
            },
        )
    }

    needsSetup?.let { t ->
        AlertDialog(
            onDismissRequest = { needsSetup = null },
            title = { Text(t.title) },
            text = {
                Text(
                    "Lede doesn't have its ${t.title} app key yet. It is made once, free, on the ${t.title} developer site (the steps are in docs/cloud-backup-setup.md in Lede's code), then added to the app in a new version.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { needsSetup = null }) { Text("OK") } },
        )
    }

    if (davDialog) {
        var url by remember { mutableStateOf(WebDavTarget.savedUrl(context)) }
        var user by remember { mutableStateOf(WebDavTarget.savedUser(context)) }
        var password by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) davDialog = false },
            icon = { androidx.compose.material3.Icon(Icons.Outlined.Dns, contentDescription = null) },
            title = { Text("Nextcloud or WebDAV") },
            text = {
                Column {
                    Text(
                        "Your server's address, user name and an app password (Nextcloud: Settings → Security → Create new app password). Backups go to a \"Lede\" folder.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = url, onValueChange = { url = it }, singleLine = true,
                        label = { Text("Server address") }, placeholder = { Text("https://cloud.example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                    OutlinedTextField(
                        value = user, onValueChange = { user = it }, singleLine = true,
                        label = { Text("User name") },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    OutlinedTextField(
                        value = password, onValueChange = { password = it }, singleLine = true,
                        label = { Text("App password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && url.isNotBlank() && user.isNotBlank() && password.isNotBlank(),
                    onClick = {
                        busy = true
                        error = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { WebDavTarget.connect(context, url, user, password) } }
                            busy = false
                            if (result.isSuccess) {
                                davDialog = false
                                CloudSignIn.connected(context, WebDavTarget)
                            } else {
                                error = "Couldn't connect: " + (result.exceptionOrNull()?.message ?: "unknown error")
                            }
                        }
                    },
                ) { Text(if (busy) "Checking…" else "Connect") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { davDialog = false }) { Text("Cancel") } },
        )
    }
}
