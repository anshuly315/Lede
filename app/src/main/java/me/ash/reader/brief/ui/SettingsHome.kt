package me.ash.reader.brief.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.graphics.luminance
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.nav3.key.Route

/**
 * Lede: the settings home, one flat list (like Smart RSS): each entry a filled icon in its own
 * colour, its name and a line under it. Only what Lede has; online accounts, premium and cloud sync
 * are left out.
 */
@Composable
fun FlatSettingsHome(
    onColorAndStyle: () -> Unit,
    onInteraction: () -> Unit,
    onLanguages: () -> Unit,
    onAi: () -> Unit,
    onFilters: () -> Unit,
    onAccounts: () -> Unit,
    onTroubleshooting: () -> Unit,
    onTips: () -> Unit,
) {
    val backStack = LocalBackStack.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    fun c(light: Long, night: Long) = Color(if (dark) night else light)
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    Column(Modifier.padding(top = 4.dp)) {
        HomeRow(Icons.Rounded.Palette, stringResource(R.string.color_and_style), "Design, colours, lists, bottom bar, reading page", c(0xFF8E24AA, 0xFFCE93D8), onColorAndStyle)
        HomeRow(Icons.Rounded.TouchApp, "Gestures", "Swipes, pulls, opening links, haptics", c(0xFF00897B, 0xFF4DB6AC), onInteraction)
        HomeRow(Icons.Rounded.Language, stringResource(R.string.languages), "App, AI and translation language", c(0xFF3949AB, 0xFF9FA8DA), onLanguages)
        HomeRow(Icons.Rounded.AutoAwesome, stringResource(R.string.ai_settings), "On-device model, online providers, AI actions", c(0xFFF4511E, 0xFFFFAB91), onAi)
        HomeRow(Icons.Rounded.RecordVoiceOver, "Read aloud", "Engine, language, voice, speed, sleep timer", c(0xFFD81B60, 0xFFF48FB1)) { go(Route.ReadAloud) }
        HomeRow(Icons.Rounded.FilterAlt, stringResource(R.string.filters_settings), stringResource(R.string.filters_settings_desc), c(0xFFF9A825, 0xFFFFE082), onFilters)
        HomeRow(Icons.Rounded.Insights, stringResource(R.string.stats_title), stringResource(R.string.stats_settings_desc), c(0xFF43A047, 0xFFA5D6A7)) { go(Route.ReadingStats) }
        HomeRow(Icons.Rounded.Build, stringResource(R.string.troubleshooting), stringResource(R.string.troubleshooting_desc), c(0xFF6D4C41, 0xFFBCAAA4), onTroubleshooting)
        HomeRow(Icons.Rounded.Lightbulb, stringResource(R.string.tips_and_support), stringResource(R.string.tips_and_support_desc), c(0xFF546E7A, 0xFFB0BEC5), onTips)
        // Lede: the local account's settings, under a name that says what they are for
        HomeRow(Icons.Rounded.Sync, "Feeds & sync", "Refresh schedule, Wi-Fi only, keep old articles, export feeds", c(0xFF1E88E5, 0xFF64B5F6), onAccounts)
    }
}

@Composable
private fun HomeRow(icon: ImageVector, title: String, desc: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Lede: a round tonal button at the end of a settings row, for its action (choose a file, save). */
@Composable
fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    androidx.compose.material3.FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description)
    }
}
