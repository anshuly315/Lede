package me.ash.reader.brief.notifications

import me.ash.reader.ui.component.base.NamedRadioButton
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import me.ash.reader.R
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.foundation.shape.RoundedCornerShape
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 12 Dec, "Brief You ideas" phase 5): Settings → Notifications, a page of its own (it was
 * part of Start and feeds). WHEN (right away, a digest at set times, or only watched words), a live
 * preview of the next notification, a test, Android's settings, then the feeds by folder, each folder
 * with a bell for all its feeds (on, some, off) and each feed with its own.
 */
@OptIn(ExperimentalLayoutApi::class)
@Suppress("DEPRECATION") // RYScaffold, like every other settings page
@Composable
fun AlertsPage(onBack: () -> Unit, viewModel: NotificationsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val rows = viewModel.rows.collectAsStateValue()
    var mode by remember { mutableStateOf(LedeAlerts.mode(context)) }
    var times by remember { mutableStateOf(LedeAlerts.times(context)) }
    val preview = viewModel.preview.collectAsStateValue()
    LaunchedEffect(mode, rows) { viewModel.loadPreview(mode == AlertWhen.Watched) }

    var allowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val paper = BriefStyle.paper

    RYScaffold(
        containerColor = scheme.surface onLight scheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = scheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            SettingsLazyColumn { // Lede (26 Dec): scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = "Notifications", desc = "")
                    if (!allowed) {
                        Banner(
                            modifier = Modifier.padding(bottom = 12.dp),
                            title = "Notifications are off",
                            desc = "Android blocks Lede's notifications. Tap to allow them.",
                            backgroundColor = if (dark) Color(0xFF4A2620) else Color(0xFFFBE3DC),
                            icon = Icons.Outlined.NotificationsOff,
                        ) { openAndroidNotificationSettings(context) }
                    }
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "When")
                    SettingGroup {
                        AlertWhen.entries.forEach { w ->
                            SettingItem(
                                title = w.label,
                                desc = w.description,
                                autoIcon = false,
                                onClick = { mode = w; LedeAlerts.setMode(context, w) },
                            ) { NamedRadioButton(selected = mode == w, onClick = { mode = w; LedeAlerts.setMode(context, w) }) }
                        }
                    }
                    if (mode == AlertWhen.Digest) {
                        FlowRow(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            times.forEach { t ->
                                // Tap a time to remove it (one always stays).
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        if (times.size > 1) {
                                            times = times - t
                                            LedeAlerts.setTimes(context, times)
                                        }
                                    },
                                    label = { Text(LedeAlerts.label(t)) },
                                    trailingIcon = if (times.size > 1) ({ Icon(Icons.Outlined.Close, contentDescription = "Remove ${LedeAlerts.label(t)}", modifier = Modifier.size(16.dp)) }) else null,
                                )
                            }
                            InputChip(
                                selected = false,
                                onClick = {
                                    TimePickerDialog(context, { _, h, m ->
                                        times = (times + (h * 60 + m)).distinct().sorted()
                                        LedeAlerts.setTimes(context, times)
                                    }, 12, 0, DateFormat.is24HourFormat(context)).show()
                                },
                                label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add_a_time)) },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Next notification")
                    PreviewCard(preview, paper)
                    Spacer(Modifier.height(16.dp))
                    SettingGroup {
                        SettingItem(
                            title = "Send a test notification",
                            desc = "Shows the preview above as a notification",
                            icon = Icons.Outlined.Send,
                            enabled = allowed,
                            onClick = { viewModel.sendTest() },
                        ) {}
                        SettingItem(
                            title = "Android's notification settings",
                            desc = "Sound, vibration, lock screen",
                            icon = Icons.Outlined.Settings,
                            onClick = { openAndroidNotificationSettings(context) },
                        ) {}
                    }
                    Spacer(Modifier.height(16.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Feeds")
                }
                val byFolder = rows.orEmpty().groupBy { it.group }
                if (rows != null && byFolder.isEmpty()) item { Tips(text = "No feeds yet.") }
                byFolder.forEach { (folder, feeds) ->
                    item(key = "folder:$folder") {
                        val on = feeds.count { it.feed.isNotification }
                        SettingGroup(Modifier.padding(bottom = 12.dp)) {
                            SettingItem(
                                title = folder,
                                desc = when (on) {
                                    0 -> "Off"
                                    feeds.size -> if (feeds.size == 1) "1 feed notifies" else "All ${feeds.size} feeds notify" // Lede (12 Dec fixes): no "All 1 feeds"
                                    else -> "$on of ${feeds.size} feeds notify"
                                },
                                autoIcon = false,
                                onClick = { viewModel.setAll(feeds.map { it.feed }, on < feeds.size) },
                            ) {
                                IconButton(onClick = { viewModel.setAll(feeds.map { it.feed }, on < feeds.size) }) {
                                    Icon(
                                        when (on) { 0 -> Icons.Outlined.NotificationsOff; feeds.size -> Icons.Outlined.NotificationsActive; else -> Icons.Outlined.NotificationsNone },
                                        contentDescription = if (on < feeds.size) "Turn on for all of $folder" else "Turn off for all of $folder",
                                        tint = if (on > 0 && !paper) scheme.primary else scheme.onSurfaceVariant,
                                    )
                                }
                            }
                            feeds.forEach { row ->
                                SettingItem(
                                    title = row.feed.name,
                                    autoIcon = false,
                                    onClick = { viewModel.set(row.feed, !row.feed.isNotification) },
                                ) {
                                    IconButton(onClick = { viewModel.set(row.feed, !row.feed.isNotification) }) {
                                        Icon(
                                            if (row.feed.isNotification) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                                            contentDescription = if (row.feed.isNotification) "Notifies" else "Silent",
                                            tint = if (row.feed.isNotification && !paper) scheme.primary else scheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}

/** Lede (12 Dec): the next notification, drawn like one: the app's name, the title, the lines. */
@Composable
private fun PreviewCard(preview: Pair<String, List<String>>?, paper: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill(scheme.surfaceContainerHigh)
    Surface(
        color = fill,
        border = border,
        shape = RoundedCornerShape(Corner.Card),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (paper) scheme.onSurface else scheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede_now), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
            when {
                preview == null -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_working_it_out), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                preview.second.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_would_be_sent_now_no), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                else -> {
                    Text(preview.first, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    preview.second.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

internal fun openAndroidNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
