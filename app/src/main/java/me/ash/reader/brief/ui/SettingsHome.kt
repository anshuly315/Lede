package me.ash.reader.brief.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.graphics.luminance
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.nav3.key.Route

/**
 * Lede: the settings home, in four short groups (Look & feel, Reading & AI, Feeds, Help) so it reads
 * at a glance. Each entry is a tinted icon badge, its name and a line under it. The groups follow
 * the look: joined tonal cards on Expressive (big outer corners, small ones between), a flat list
 * with hairlines on Classic, frosted cards with glass, and plain rules on e-ink.
 */
@Composable
fun FlatSettingsHome(
    modifier: Modifier = Modifier,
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
    val context = androidx.compose.ui.platform.LocalContext.current
    LedeAdvanced.init(context)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Lede: with another app colour than Lede's, the icons take shades around that colour (each keeps its
    // own brightness, its hue is set a step apart from the colour's), so the page matches the app.
    val themedIcons = !isLedeColour() && !me.ash.reader.brief.ui.style.BriefStyle.paper
    val baseHue = hueOf(MaterialTheme.colorScheme.primary)
    var iconIndex = 0
    fun c(light: Long, night: Long): Color {
        val own = Color(if (dark) night else light)
        val i = iconIndex++
        if (!themedIcons) return own
        val hsvOut = FloatArray(3)
        android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (own.red * 255).toInt(), (own.green * 255).toInt(), (own.blue * 255).toInt()), hsvOut)
        val step = if (i % 2 == 0) i / 2 * 14f else -(i + 1) / 2 * 14f
        return hsv(baseHue + step, hsvOut[1].coerceAtMost(0.75f), hsvOut[2])
    }
    @Suppress("UNCHECKED_CAST")
    fun go(route: Route) { (backStack as? MutableList<Any>)?.add(route) }
    // Lede (owner, 7 Dec): the settings home is the earlier list again (four short groups, a badge, a name and
    // a short line). The lines are short so none is cut off, and Advanced → Descriptions hides them all.
    Column(modifier.padding(top = 4.dp)) {
        HomeSection("Look & feel", listOf(
            HomeEntry(Icons.Rounded.Palette, stringResource(R.string.color_and_style), "Design, colours, lists, reading", c(0xFF8E24AA, 0xFFCE93D8), onColorAndStyle),
            HomeEntry(Icons.Rounded.TouchApp, "Gestures", "Swipes, pulls, haptics", c(0xFF00897B, 0xFF4DB6AC), onInteraction),
            HomeEntry(Icons.Rounded.Language, stringResource(R.string.languages), "App, AI and translation", c(0xFF3949AB, 0xFF9FA8DA), onLanguages),
        ))
        HomeSection("Reading & AI", listOf(
            HomeEntry(Icons.Rounded.AutoAwesome, stringResource(R.string.ai_settings), "Models, providers, actions", c(0xFFF4511E, 0xFFFFAB91), onAi),
            HomeEntry(Icons.Rounded.RecordVoiceOver, "Read aloud", "Voices, speed, sleep timer", c(0xFFD81B60, 0xFFF48FB1)) { go(Route.ReadAloud) },
            HomeEntry(Icons.Rounded.Notifications, "Start & notifications", "On start, Feeds page, Triage, alerts", c(0xFFE53935, 0xFFEF9A9A)) { go(Route.Notifications) },
            HomeEntry(Icons.Rounded.FilterAlt, stringResource(R.string.filters_settings), "Keywords to hide or show", c(0xFFF9A825, 0xFFFFE082), onFilters),
            HomeEntry(Icons.Rounded.Insights, stringResource(R.string.stats_title), "Your reading in numbers", c(0xFF43A047, 0xFFA5D6A7)) { go(Route.ReadingStats) },
        ))
        HomeSection("Feeds", listOf(
            HomeEntry(Icons.Rounded.Sync, "Feeds & sync", "Refresh, backup, import, export", c(0xFF1E88E5, 0xFF64B5F6), onAccounts),
        ))
        HomeSection("Help", listOf(
            HomeEntry(Icons.Rounded.Lightbulb, stringResource(R.string.tips_and_support), "Tour, updates, report a bug", c(0xFF546E7A, 0xFFB0BEC5), onTips),
            // Advanced shows only once it is unlocked (seven taps on the version in Help & about).
            *(if (LedeAdvanced.unlocked) arrayOf(HomeEntry(Icons.Rounded.Tune, stringResource(R.string.hidden_settings), "Fine controls", c(0xFF5E35B1, 0xFFB39DDB)) { go(Route.HiddenSettings) }) else emptyArray()),
        ))
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Lede (owner, 6 Dec evening): Advanced settings are hidden until the version in Help & about is
 * tapped seven times, like Android's developer options; they can be hidden again from their own page,
 * and every change made there stays (prefs `lede_advanced`).
 */
object LedeAdvanced {
    var unlocked by androidx.compose.runtime.mutableStateOf(false); private set
    /** Lede (owner, 7 Dec): the small grey lines under settings; Advanced → Descriptions switches them all off. */
    var descriptions by androidx.compose.runtime.mutableStateOf(true); private set
    private var ready = false
    fun init(context: android.content.Context) {
        if (ready) return
        val prefs = context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE)
        unlocked = prefs.getBoolean("unlocked", false)
        descriptions = prefs.getBoolean("descriptions", true)
        ready = true
    }
    fun setDescriptions(context: android.content.Context, on: Boolean) {
        descriptions = on
        context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE).edit().putBoolean("descriptions", on).apply()
    }
    fun set(context: android.content.Context, on: Boolean) {
        unlocked = on
        context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE).edit().putBoolean("unlocked", on).apply()
    }
}

private class HomeEntry(val icon: ImageVector, val title: String, val desc: String, val tint: Color, val onClick: () -> Unit)

@Composable
private fun HomeSection(title: String, entries: List<HomeEntry>) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    val colours = MaterialTheme.colorScheme
    val expressive = style.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
        color = if (style.paper) colours.onSurface else colours.primary,
        modifier = Modifier.padding(start = 28.dp, end = 24.dp, top = 18.dp, bottom = 8.dp),
    )
    when {
        style.paper -> Column(Modifier.padding(horizontal = 16.dp)) {
            entries.forEachIndexed { i, e ->
                if (i > 0) androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = colours.onSurface.copy(alpha = 0.35f))
                HomeRow(e, badge = false)
            }
        }
        style.glass && expressive -> Column( // Lede: Classic stays a flat list even with glass on
            Modifier.padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(if (expressive) 24.dp else 14.dp))
                .background(colours.surfaceContainerHigh.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = if (colours.surface.luminance() < 0.5f) 0.10f else 0.45f), RoundedCornerShape(if (expressive) 24.dp else 14.dp)),
        ) {
            entries.forEachIndexed { i, e ->
                if (i > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 76.dp), thickness = 0.5.dp, color = colours.outlineVariant.copy(alpha = 0.5f))
                HomeRow(e, badge = true)
            }
        }
        expressive -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)) {
            entries.forEachIndexed { i, e ->
                val top = if (i == 0) 24.dp else 6.dp
                val bottom = if (i == entries.lastIndex) 24.dp else 6.dp
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(colours.surfaceContainer)) {
                    HomeRow(e, badge = true)
                }
            }
        }
        else -> Column {
            entries.forEachIndexed { i, e ->
                if (i > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 76.dp), thickness = 0.5.dp, color = colours.outlineVariant)
                HomeRow(e, badge = true)
            }
        }
    }
}

@Composable
private fun HomeRow(e: HomeEntry, badge: Boolean) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = e.onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (badge) {
            Box(
                Modifier.size(40.dp).clip(
                    if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive) RoundedCornerShape(14.dp) else androidx.compose.foundation.shape.CircleShape
                ).background(e.tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(e.icon, null, tint = e.tint, modifier = Modifier.size(22.dp)) }
        } else {
            Icon(e.icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp).padding(1.dp))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium)
            if (LedeAdvanced.descriptions && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
    }
}

/** Lede: a round tonal button at the end of a settings row, for its action (choose a file, save). */
@Composable
fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    androidx.compose.material3.FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = description)
    }
}
