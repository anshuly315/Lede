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
    val colorStyle = HomeEntry(Icons.Rounded.Palette, stringResource(R.string.color_and_style), "Design, colours, lists, bottom bar, reading page", c(0xFF8E24AA, 0xFFCE93D8), onColorAndStyle)
    val gestures = HomeEntry(Icons.Rounded.TouchApp, "Gestures", "Swipes, pulls, haptics", c(0xFF00897B, 0xFF4DB6AC), onInteraction)
    val languages = HomeEntry(Icons.Rounded.Language, stringResource(R.string.languages), "App, AI, translation", c(0xFF3949AB, 0xFF9FA8DA), onLanguages)
    val ai = HomeEntry(Icons.Rounded.AutoAwesome, stringResource(R.string.ai_settings), "On-device model, online providers, AI actions", c(0xFFF4511E, 0xFFFFAB91), onAi)
    val readAloud = HomeEntry(Icons.Rounded.RecordVoiceOver, "Read aloud", "Voices, language, speed, sleep timer", c(0xFFD81B60, 0xFFF48FB1)) { go(Route.ReadAloud) }
    val notifications = HomeEntry(Icons.Rounded.Notifications, "Notifications", "", c(0xFFE53935, 0xFFEF9A9A)) { go(Route.Notifications) } // Lede (from Brief You)
    val filters = HomeEntry(Icons.Rounded.FilterAlt, stringResource(R.string.filters_settings), "", c(0xFFF9A825, 0xFFFFE082), onFilters)
    val stats = HomeEntry(Icons.Rounded.Insights, stringResource(R.string.stats_title), "", c(0xFF43A047, 0xFFA5D6A7)) { go(Route.ReadingStats) }
    val feeds = HomeEntry(Icons.Rounded.Sync, "Feeds & sync", "Refresh, backup, import and export feeds", c(0xFF1E88E5, 0xFF64B5F6), onAccounts)
    val help = HomeEntry(Icons.Rounded.Lightbulb, stringResource(R.string.tips_and_support), "Tour, what's new, updates, report a bug", c(0xFF546E7A, 0xFFB0BEC5), onTips)
    val advanced = HomeEntry(Icons.Rounded.Tune, stringResource(R.string.hidden_settings), "Opening, lists, glass and other fine controls", c(0xFF5E35B1, 0xFFB39DDB)) { go(Route.HiddenSettings) }
    // Lede (owner, 6 Dec evening): the whole home on one page, as tiles: Color & style, AI, Read aloud,
    // Feeds & sync, Help & about and Advanced each a full row; Gestures and Languages side by side;
    // Notifications, Filters and Reading stats three in a row. The spare height goes between the groups.
    // Advanced shows only once it is unlocked (seven taps on the version in Help & about).
    LedeFillColumn(modifier, gap = 6.dp, maxExtraGap = 16.dp) { // Lede (owner, 7 Dec): relaxed; a little scrolling is fine
        HomeGroup("Look & feel") {
            HomeTile(colorStyle, HomeTileSize.Full)
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                HomeTile(gestures, HomeTileSize.Half, Modifier.weight(1f))
                HomeTile(languages, HomeTileSize.Half, Modifier.weight(1f))
            }
        }
        HomeGroup("Reading & AI") {
            HomeTile(ai, HomeTileSize.Full)
            HomeTile(readAloud, HomeTileSize.Full)
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                HomeTile(notifications, HomeTileSize.Third, Modifier.weight(1f))
                HomeTile(filters, HomeTileSize.Third, Modifier.weight(1f))
                HomeTile(stats, HomeTileSize.Third, Modifier.weight(1f))
            }
        }
        HomeGroup("Feeds") { HomeTile(feeds, HomeTileSize.Full) }
        HomeGroup("Help") {
            HomeTile(help, HomeTileSize.Full)
            if (LedeAdvanced.unlocked) HomeTile(advanced, HomeTileSize.Full)
        }
    }
}

private enum class HomeTileSize { Full, Half, Third }

@Composable
private fun HomeGroup(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    Column(Modifier.fillMaxWidth()) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
            color = if (style.paper) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 28.dp, end = 24.dp, top = 14.dp, bottom = 8.dp),
        )
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Lede: one entry of the settings home as a tile (the look follows the design, like the cards elsewhere). */
@Composable
private fun HomeTile(e: HomeEntry, size: HomeTileSize, modifier: Modifier = Modifier) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    val expressive = style.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive
    val (fill0, border0) = lookCardFill()
    // Lede (owner, 7 Dec): Expressive as before: soft tonal tiles with big corners, no outline.
    val fill = if (expressive && !style.glass) MaterialTheme.colorScheme.surfaceContainer else fill0
    val border = if (expressive && !style.glass) null else border0
    val shape = RoundedCornerShape(if (style.paper) 4.dp else if (expressive) 24.dp else 12.dp)
    androidx.compose.material3.Surface(
        onClick = e.onClick,
        color = fill,
        border = border,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        val badge: @Composable () -> Unit = {
            Box(
                Modifier.size(40.dp).clip(
                    if (expressive) RoundedCornerShape(13.dp) else androidx.compose.foundation.shape.CircleShape
                ).background(if (style.paper) Color.Transparent else e.tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(e.icon, null, tint = if (style.paper) MaterialTheme.colorScheme.onSurface else e.tint, modifier = Modifier.size(22.dp)) }
        }
        if (size == HomeTileSize.Third) {
            Column(Modifier.padding(vertical = 14.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                badge()
                Spacer(Modifier.size(8.dp))
                Text(e.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                badge()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (size == HomeTileSize.Full && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) // Lede (owner, 7 Dec): a line only on full rows
                }
                if (size == HomeTileSize.Full) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        }
    }
}

/**
 * Lede (owner, 6 Dec evening): Advanced settings are hidden until the version in Help & about is
 * tapped seven times, like Android's developer options; they can be hidden again from their own page,
 * and every change made there stays (prefs `lede_advanced`).
 */
object LedeAdvanced {
    var unlocked by androidx.compose.runtime.mutableStateOf(false); private set
    private var ready = false
    fun init(context: android.content.Context) {
        if (ready) return
        unlocked = context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE).getBoolean("unlocked", false)
        ready = true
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
            Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
