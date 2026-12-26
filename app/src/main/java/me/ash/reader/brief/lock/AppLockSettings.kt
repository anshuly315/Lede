package me.ash.reader.brief.lock

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.ext.findActivity
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Settings › Startup & alerts › App lock. Switching it on or off asks the phone's own box once, so the lock is never
 * switched on where it can't be opened, and not switched off by somebody else.
 */
@Composable
fun AppLockSection() {
    val context = LocalContext.current
    val activity = context.findActivity()
    remember { AppLock.init(context); 0 }
    var picking by remember { mutableStateOf(false) }
    val needsScreenLock = stringResource(R.string.lede_t_lock_needs_screen_lock)
    val confirm = stringResource(R.string.lede_t_lock_confirm)
    val toggle = {
        if (!AppLock.canLock(context)) {
            if (AppLock.on) AppLock.setOn(context, false) else ledeToast(context, needsScreenLock, long = true)
        } else activity?.let { confirmItIsYou(it, confirm) { AppLock.setOn(context, !AppLock.on) } }
        Unit
    }
    Column {
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.lede_t_app_lock))
        SettingGroup {
            SettingItem(title = stringResource(R.string.lede_t_lock_lede), desc = stringResource(R.string.lede_t_lock_lede_desc), onClick = toggle) {
                RYSwitch(activated = AppLock.on) { toggle() }
            }
            if (AppLock.on) {
                SettingItem(title = stringResource(R.string.lede_t_lock_again), desc = stringResource(AppLock.again.label), onClick = { picking = true }) {}
                SettingItem(
                    title = stringResource(R.string.lede_t_lock_hide_headlines),
                    desc = stringResource(R.string.lede_t_lock_hide_headlines_desc),
                    onClick = { AppLock.setHideHeadlines(context, !AppLock.hideHeadlines) },
                ) { RYSwitch(activated = AppLock.hideHeadlines) { AppLock.setHideHeadlines(context, !AppLock.hideHeadlines) } }
            }
        }
        Text(
            stringResource(R.string.lede_t_lock_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
    RadioDialog(
        visible = picking,
        title = stringResource(R.string.lede_t_lock_again),
        options = AppLock.Again.entries.map { a -> RadioDialogOption(text = stringResource(a.label), selected = a == AppLock.again) { AppLock.setAgain(context, a) } },
    ) { picking = false }
}
