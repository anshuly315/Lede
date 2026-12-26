package me.ash.reader.brief.backup.cloud

import me.ash.reader.brief.accounts.HttpLoginWarning
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Dns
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
import androidx.compose.material3.Icon
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeCardButton

private fun CloudTarget.icon(): ImageVector = Icons.Outlined.Dns

/**
 * Lede (owner, 9 Dec): cloud backup under Feeds & sync → Online copy (in place of the "Later" rows
 * of the 8 Dec mock-up). Since 12 Dec only Nextcloud / WebDAV (the owner had Dropbox, OneDrive and
 * Google Drive removed). The card shows the last backup or the last failure; tapping connects, or
 * shows who is signed in with Disconnect. What is sent and when follows Automatic backups above.
 */
@Composable
fun CloudBackupRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    CloudBackup.changes.intValue // redraw when a service connects, disconnects or backs up
    var details by remember { mutableStateOf<CloudTarget?>(null) }
    var davDialog by remember { mutableStateOf(false) }

    fun connect(t: CloudTarget) {
        davDialog = true
    }

    CloudBackup.targets.forEach { t ->
        val on = t.isConnected(context)
        val desc =
            when {
                !on -> "Nextcloud, Koofr or any WebDAV server. Sends each automatic backup"
                else ->
                    CloudBackup.lastFailure(context, t)?.let { "Last backup failed. Tap for why" }
                        ?: CloudBackup.lastOk(context, t).takeIf { it > 0 }?.let {
                            "On · backed up " + DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                        }
                        ?: "On · sends the next automatic backup"
            }
        // Lede (owner, 12 Dec): one card per service; + connects, the tick opens who is signed in.
        val tap = { if (on) details = t else connect(t) }
        LedeActionCard(title = t.title, desc = desc, icon = t.icon(), onClick = tap) {
            LedeCardButton(if (on) Icons.Outlined.CloudDone else Icons.Rounded.Add, if (on) "Connected" else "Connect", tap)
        }
    }

    details?.let { t ->
        val failure = CloudBackup.lastFailure(context, t)
        val last = CloudBackup.lastOk(context, t)
        InWindowAlertDialog(
            onDismissRequest = { details = null },
            icon = { Icon(t.icon(), contentDescription = null) },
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
                        "Files go to the \"Lede\" folder in your files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { details = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_close)) } },
            dismissButton = {
                TextButton(onClick = {
                    details = null
                    scope.launch {
                        withContext(Dispatchers.IO) { runCatching { t.disconnect(context) } }
                        CloudSignIn.disconnected(context, t)
                    }
                }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_disconnect)) }
            },
        )
    }

    if (davDialog) {
        var url by remember { mutableStateOf(WebDavTarget.savedUrl(context)) }
        var user by remember { mutableStateOf(WebDavTarget.savedUser(context)) }
        var password by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val home = me.ash.reader.brief.accounts.rememberHomeNetwork() // Lede (audit, 25 Dec): a server at home needs Android's yes first
        InWindowAlertDialog(
            onDismissRequest = { if (!busy) davDialog = false },
            icon = { Icon(Icons.Outlined.Dns, contentDescription = null) },
            title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nextcloud_or_webdav)) },
            text = {
                Column {
                    Text(
                        "Your server's address, user name and an app password (Nextcloud: Settings → Security → Create new app password). Backups go to a \"Lede\" folder.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = url, onValueChange = { url = it }, singleLine = true,
                        label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_server_address)) }, placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_https_cloud_example_com)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                    HttpLoginWarning(url) // Lede (audit, 26 Dec, F61): as for every server account
                    OutlinedTextField(
                        value = user, onValueChange = { user = it }, singleLine = true,
                        label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_user_name)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    OutlinedTextField(
                        value = password, onValueChange = { password = it }, singleLine = true,
                        label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_app_password)) },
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
                        error = null
                        home.before(url, refused = { error = context.getString(me.ash.reader.R.string.lede_t_home_network_blocked) }) {
                            busy = true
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
                        }
                    },
                ) { Text(if (busy) "Checking…" else "Connect") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { davDialog = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
}
