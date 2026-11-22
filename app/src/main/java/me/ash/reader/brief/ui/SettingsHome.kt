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
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.nav3.key.Route

/**
 * Lede: the settings home, flat (as on the reference canvas): no cards, each entry a row with a
 * coloured icon tile, its name and a line under it. The tiles take the theme's three accent colours
 * in turn, so the page follows the colour you pick.
 */
@Composable
fun FlatSettingsHome(
    onColorAndStyle: () -> Unit,
    onInteraction: () -> Unit,
    onAi: () -> Unit,
    onFilters: () -> Unit,
    onAccounts: () -> Unit,
    onTroubleshooting: () -> Unit,
    onTips: () -> Unit,
) {
    val backStack = LocalBackStack.current
    val c = MaterialTheme.colorScheme
    val tiles = listOf(c.primaryContainer to c.onPrimaryContainer, c.secondaryContainer to c.onSecondaryContainer, c.tertiaryContainer to c.onTertiaryContainer)
    var n = 0
    @Composable
    fun row(icon: ImageVector, title: String, desc: String, onClick: () -> Unit) {
        val (bg, fg) = tiles[n++ % tiles.size]
        HomeRow(icon, title, desc, bg, fg, onClick)
    }
    Column {
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_reading))
        row(Icons.Outlined.Palette, stringResource(R.string.color_and_style), stringResource(R.string.color_and_style_desc), onColorAndStyle)
        row(Icons.Outlined.TouchApp, stringResource(R.string.interaction), stringResource(R.string.interaction_desc), onInteraction)
        Spacer(Modifier.height(12.dp))
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_brief))
        row(Icons.Outlined.AutoAwesome, stringResource(R.string.ai_settings), stringResource(R.string.ai_settings_desc), onAi)
        row(Icons.Outlined.FilterAlt, stringResource(R.string.filters_settings), stringResource(R.string.filters_settings_desc), onFilters)
        row(Icons.Outlined.Insights, stringResource(R.string.stats_title), stringResource(R.string.stats_settings_desc)) {
            @Suppress("UNCHECKED_CAST")
            (backStack as? MutableList<Any>)?.add(Route.ReadingStats)
        }
        Spacer(Modifier.height(12.dp))
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.settings_section_app))
        row(Icons.Outlined.AccountCircle, stringResource(R.string.accounts), stringResource(R.string.accounts_desc), onAccounts)
        row(Icons.Outlined.BugReport, stringResource(R.string.troubleshooting), stringResource(R.string.troubleshooting_desc), onTroubleshooting)
        row(Icons.Outlined.TipsAndUpdates, stringResource(R.string.tips_and_support), stringResource(R.string.tips_and_support_desc), onTips)
    }
}

@Composable
private fun HomeRow(icon: ImageVector, title: String, desc: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
