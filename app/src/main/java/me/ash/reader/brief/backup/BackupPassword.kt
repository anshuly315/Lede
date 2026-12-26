package me.ash.reader.brief.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.ui.LedeActionCard
import me.ash.reader.brief.ui.LedeValuePill
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.ui.component.base.RYDialog

/**
 * Lede (owner, 26 Dec: "optional backup password would be good"): Backup & move › Everything, under Automatic backup.
 * Off until a password is set ([BackupLock]). On: a tap offers to change it or to turn it off.
 */
@Composable
fun BackupPasswordCard() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(BackupLock.isOn(context)) }
    var setting by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    val open = { if (on) asking = true else setting = true }
    LedeActionCard(
        icon = Icons.Outlined.Lock,
        title = stringResource(R.string.lede_t_backup_password),
        desc = stringResource(R.string.lede_t_backup_password_desc),
        tint = MaterialTheme.colorScheme.tertiary,
        onClick = open,
    ) { LedeValuePill(stringResource(if (on) R.string.lede_t_on else R.string.lede_t_off), open) }
    SetBackupPasswordDialog(visible = setting, onSet = { BackupLock.set(context, it); on = true; setting = false }, onDismiss = { setting = false })
    RYDialog(
        visible = asking,
        title = { Text(stringResource(R.string.lede_t_backup_password_is_on)) },
        text = { Text(stringResource(R.string.lede_t_backup_password_is_on_text)) },
        confirmButton = { TextButton(onClick = { asking = false; setting = true }) { Text(stringResource(R.string.lede_t_backup_password_change)) } },
        dismissButton = { TextButton(onClick = { BackupLock.set(context, null); on = false; asking = false }) { Text(stringResource(R.string.lede_t_backup_password_turn_off)) } },
        onDismissRequest = { asking = false },
    )
}

/** Twice the same, at least [BackupLock.MIN] characters, and the warning that nobody can bring a forgotten one back. */
@Composable
fun SetBackupPasswordDialog(visible: Boolean, onSet: (String) -> Unit, onDismiss: () -> Unit) {
    var first by remember(visible) { mutableStateOf("") }
    var again by remember(visible) { mutableStateOf("") }
    var show by remember(visible) { mutableStateOf(false) }
    val short = first.isNotEmpty() && first.length < BackupLock.MIN
    val differ = again.isNotEmpty() && again != first
    RYDialog(
        visible = visible,
        title = { Text(stringResource(R.string.lede_t_backup_password_set)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.lede_t_backup_password_text))
                PasswordField(first, { first = it }, stringResource(R.string.lede_t_backup_password_field), show, { show = !show }, if (short) stringResource(R.string.lede_t_backup_password_short) else null)
                PasswordField(again, { again = it }, stringResource(R.string.lede_t_backup_password_again), show, null, if (differ) stringResource(R.string.lede_t_backup_password_differ) else null)
                Text(stringResource(R.string.lede_t_backup_password_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSet(first) }, enabled = first.length >= BackupLock.MIN && again == first) { Text(stringResource(R.string.lede_t_backup_password_do_set)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        onDismissRequest = onDismiss,
    )
}

/** A backup behind a password is being restored on a phone that doesn't keep it: asks. [wrong]: the one just tried isn't it. */
@Composable
fun BackupPasswordAsk(visible: Boolean, wrong: Boolean, onPassword: (String) -> Unit, onDismiss: () -> Unit) {
    var typed by remember(visible) { mutableStateOf("") }
    var show by remember(visible) { mutableStateOf(false) }
    RYDialog(
        visible = visible,
        title = { Text(stringResource(R.string.lede_t_backup_has_password)) },
        text = {
            PasswordField(typed, { typed = it }, stringResource(R.string.lede_t_backup_password_field), show, { show = !show }, if (wrong) stringResource(R.string.lede_t_backup_wrong_password) else null)
        },
        confirmButton = { TextButton(onClick = { onPassword(typed) }, enabled = typed.isNotEmpty()) { Text(stringResource(R.string.lede_t_backup_open)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        onDismissRequest = onDismiss,
    )
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, show: Boolean, onEye: (() -> Unit)?, fault: String?) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = fault != null,
        supportingText = fault?.let { { Text(it) } },
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        trailingIcon = onEye?.let { eye ->
            { IconButton(onClick = eye) { Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = stringResource(R.string.lede_t_show_hide_password)) } }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
