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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.CallToAction
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SwapVert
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
 * Lede: the settings home, in four short groups (Look & feel, Feeds, Reading & AI, Help) so it reads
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
    val live = rememberSettingsLive() // Lede (12 Dec, ideas board 7a): real values under a few rows
    // Lede (owner, 7 Dec): the settings home is the earlier list again (four short groups, a badge, a name and
    // a short line). The lines are short so none is cut off, and Advanced → Descriptions hides them all.
    val colorStyle = HomeEntry(Icons.Rounded.Palette, stringResource(R.string.color_and_style), "Design, colours, lists, reading", c(0xFF8E24AA, 0xFFCE93D8), onColorAndStyle, route = Route.ColorAndStyle)
    val gestures = HomeEntry(Icons.Rounded.TouchApp, "Gestures", "Swipes, pulls, haptics", c(0xFF00897B, 0xFF4DB6AC), onInteraction, route = Route.Interaction)
    val languages = HomeEntry(Icons.Rounded.Language, stringResource(R.string.languages), "App, AI and translation", c(0xFF3949AB, 0xFF9FA8DA), onLanguages, route = Route.Languages)
    val ai = HomeEntry(Icons.Rounded.AutoAwesome, stringResource(R.string.ai_settings), "Models, providers, actions", c(0xFFF4511E, 0xFFFFAB91), onAi, route = Route.AiModel, live = live.ai)
    val widgets = HomeEntry(Icons.Rounded.Widgets, "Widgets", "Home-screen widgets, day and night, colours", c(0xFF00838F, 0xFF80DEEA), onClick = { go(Route.Widgets) }, route = Route.Widgets) // Lede (10 Dec)
    val readAloud = HomeEntry(Icons.Rounded.RecordVoiceOver, "Read aloud", "Voices, speed, sleep timer", c(0xFFD81B60, 0xFFF48FB1), onClick = { go(Route.ReadAloud) }, route = Route.ReadAloud)
    val start = HomeEntry(Icons.Rounded.Notifications, stringResource(R.string.start_and_feeds), "On start, Triage, alerts", c(0xFFE53935, 0xFFEF9A9A), onClick = { go(Route.Notifications) }, route = Route.Notifications, live = live.alerts)
    val filters = HomeEntry(Icons.Rounded.FilterAlt, stringResource(R.string.filters_settings), "Keywords to hide or show", c(0xFFF9A825, 0xFFFFE082), onFilters, route = Route.Filters)
    val stats = HomeEntry(Icons.Rounded.Insights, stringResource(R.string.stats_title), "Your reading in numbers", c(0xFF43A047, 0xFFA5D6A7), onClick = { go(Route.ReadingStats) }, route = Route.ReadingStats)
    // Lede (owner, 12 Dec): Feeds & sync is split; this half keeps the route and the account page.
    val feeds = HomeEntry(Icons.Rounded.Sync, "Refresh & accounts", "How often, what is kept, accounts", c(0xFF1E88E5, 0xFF64B5F6), onAccounts, route = Route.Accounts, live = live.refresh)
    val backupMove = HomeEntry(Icons.Rounded.SwapVert, stringResource(R.string.backup_and_move), "Import, export, back up, online copy", c(0xFF0277BD, 0xFF81D4FA), onClick = { go(Route.BackupMove) }, route = Route.BackupMove, live = live.backup) // Lede (owner, 12 Dec)
    val help = HomeEntry(Icons.AutoMirrored.Rounded.HelpOutline, // Lede (owner, 9 Dec): a question in a circle, not a light bulb
         stringResource(R.string.tips_and_support), "Tour, updates, report a bug", c(0xFF546E7A, 0xFFB0BEC5), onTips, route = Route.TipsAndSupport)
    // Lede (owner, 19 Dec, settings board): the Feeds page and the bar with its buttons get entries of their own.
    val feedsPage = HomeEntry(Icons.Rounded.Home, stringResource(R.string.feeds_page), "Top card, title, layout", c(0xFF6D4C41, 0xFFBCAAA4), onClick = { go(Route.FeedsPageStyle) }, route = Route.FeedsPageStyle)
    val barButtons = HomeEntry(Icons.Rounded.CallToAction, "Bar & buttons", "Bottom bar, Mark as read and AI buttons", c(0xFF3949AB, 0xFF9FA8DA), onClick = { go(Route.BottomBar) }, route = Route.BottomBar)
    // Advanced shows only once it is unlocked (seven taps on the version in Help & about).
    val advanced = if (LedeAdvanced.unlocked) HomeEntry(Icons.Rounded.Tune, stringResource(R.string.hidden_settings), "Fine controls", c(0xFF5E35B1, 0xFFB39DDB), onClick = { go(Route.HiddenSettings) }, route = Route.HiddenSettings) else null
    if (LedeAdvanced.settingsLook == SettingsLook.Tiles) {
        // Lede (owner, 8 Dec): the 6 Dec tile style; since 12 Dec the top step of the settings pinch.
        // Lede (owner, 12 Dec): the groups in the new order: Look & feel, Feeds, Reading & AI, Help.
        Column(modifier.padding(top = 4.dp)) {
            // Lede (owner, 21 Dec, notes 21 and 22, settings home mock-up): Reading stats joins Reading & AI, Backup joins
            // Feeds, Help & info is last and alone. Short entries with nothing live to show share a row; anything with a
            // live line keeps the full width. Advanced (when unlocked) ends Look & feel.
            HomeGroup("Look & feel") {
                HomeTile(colorStyle, HomeTileSize.Full)
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    HomeTile(feedsPage, HomeTileSize.Half, Modifier.weight(1f))
                    HomeTile(barButtons, HomeTileSize.Half, Modifier.weight(1f))
                }
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    HomeTile(gestures, HomeTileSize.Half, Modifier.weight(1f))
                    HomeTile(widgets, HomeTileSize.Half, Modifier.weight(1f)) // Lede (10 Dec)
                }
                if (advanced != null) HomeTile(advanced, HomeTileSize.Full)
            }
            HomeGroup("Feeds") {
                HomeTile(feeds, HomeTileSize.Full)
                HomeTile(start, HomeTileSize.Full)
                HomeTile(backupMove, HomeTileSize.Full)
                HomeTile(filters, HomeTileSize.Full)
            }
            HomeGroup("Reading & AI") {
                HomeTile(ai, HomeTileSize.Full)
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    HomeTile(readAloud, HomeTileSize.Half, Modifier.weight(1f))
                    HomeTile(languages, HomeTileSize.Half, Modifier.weight(1f))
                }
                HomeTile(stats, HomeTileSize.Full)
            }
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp)) { me.ash.reader.brief.ui.SettingsFooter(onTips) } // Lede (owner, 21 Dec): Lede's card ends the page
            Spacer(Modifier.height(24.dp))
        }
        return
    }
    if (LedeAdvanced.settingsLook == SettingsLook.Flat) {
        // Lede (owner, 12 Dec): Flat: no group headings, no cards, no chevrons; the groups' rows one after another.
        Column(modifier.padding(top = 8.dp)) {
            listOfNotNull(colorStyle, feedsPage, barButtons, gestures, widgets, advanced, feeds, start, backupMove, filters, ai, readAloud, languages, stats)
                .forEach { FlatRow(it) }
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp)) { me.ash.reader.brief.ui.SettingsFooter(onTips) } // Lede (owner, 21 Dec): Lede's card ends the page
            Spacer(Modifier.height(24.dp))
        }
        return
    }
    // Lede (owner, 7 Dec): the settings home is the earlier list again (four short groups, a badge, a name and
    // a short line). The lines are short so none is cut off.
    Column(modifier.padding(top = 4.dp)) {
        // Lede (owner, 12 Dec): Look & feel, Feeds, Reading & AI, Help
        // Lede (owner, 19 Dec, settings board): Bar & buttons and Feeds page added; Statistics moves to You.
        // Lede (owner, 20 Dec, settings clean-up): how things look together (Feeds page joins them); what feeds do
        // together; backups beside your stats and help.
        // Lede (owner, 21 Dec, note 21): the same groups as the tiles; Help & info last and alone.
        HomeSection("Look & feel", listOfNotNull(colorStyle, feedsPage, barButtons, gestures, widgets, advanced)) // Lede (10 Dec): Widgets
        HomeSection("Feeds", listOf(feeds, start, backupMove, filters))
        HomeSection("Reading & AI", listOf(ai, readAloud, languages, stats))
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp)) { me.ash.reader.brief.ui.SettingsFooter(onTips) } // Lede (owner, 21 Dec): Lede's card ends the page
        Spacer(Modifier.height(24.dp))
    }
}

/** Lede (owner, 8 Dec): how the settings home is drawn; since 12 Dec it follows the pinch ladder (LedeAdvanced.settingsStep). */
enum class SettingsLook(val label: String) { List("List"), Tiles("Tiles"), Flat("Flat") }

private enum class HomeTileSize { Full, Half, Third }

@Composable
private fun HomeGroup(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    Column(Modifier.fillMaxWidth()) {
        if (title.isEmpty()) Spacer(Modifier.height(20.dp)) else Text(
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
private fun HomeTile(e: HomeEntry, size: HomeTileSize, modifier: Modifier = Modifier) = ChosenInk(e.chosen()) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    val expressive = style.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive
    val (fill0, border0) = lookCardFill()
    // Lede (owner, 7 Dec): Expressive as before: soft tonal tiles with big corners, no outline.
    // Lede (owner, 8 Dec): Classic is not cards too: a thin outline and no fill, so the two looks differ.
    val classicPlain = !expressive && !style.glass && !style.paper
    val fill = if (expressive && !style.glass) MaterialTheme.colorScheme.surfaceContainer else if (classicPlain) Color.Transparent else fill0
    val border = if (expressive && !style.glass) null else if (classicPlain) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else border0
    val shape = RoundedCornerShape(if (style.paper) 4.dp else if (expressive) 24.dp else 12.dp)
    androidx.compose.material3.Surface(
        onClick = e.onClick,
        color = if (e.chosen()) MaterialTheme.colorScheme.primaryContainer else fill, // Lede (adaptive UI): the chosen tile
        border = border,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        val badge: @Composable () -> Unit = { HomeBadge(e) } // Lede (polish 5): the same badge as the rows
        if (size == HomeTileSize.Third) {
            Column(Modifier.padding(vertical = 14.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                badge()
                Spacer(Modifier.size(8.dp))
                Text(e.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            val half = size == HomeTileSize.Half
            Row(Modifier.heightIn(min = 68.dp).padding(horizontal = if (half) 12.dp else 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                badge()
                Spacer(Modifier.width(if (half) 10.dp else 12.dp))
                Column(Modifier.weight(1f)) {
                    // Lede (owner, 8 Dec): a half tile's name wraps to a second line ("Reading stats" was cut off).
                    Text(e.title, style = if (half) MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 18.sp) else MaterialTheme.typography.titleMedium, maxLines = if (half) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (size == HomeTileSize.Full && e.desc.isNotBlank() && LedeAdvanced.homeDescriptions) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) // Lede (owner, 7 Dec): a line only on full rows
                    if (size == HomeTileSize.Full) SettingsLiveLine(e.live)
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
    /**
     * Lede (owner, 12 Dec): the settings home's one pinch ladder, 0..3 (pinch out +1, in -1):
     * 0 = Compact header, Flat rows, no descriptions; 1 = Plain title header, Flat rows with descriptions;
     * 2 = Banner, grouped List with descriptions (the default); 3 = Banner, Tiles.
     */
    var settingsStep by androidx.compose.runtime.mutableIntStateOf(0); private set
    /** The settings home's look, from [settingsStep]. */
    val settingsLook: SettingsLook get() = when (settingsStep) { 0, 1 -> SettingsLook.Flat; 3 -> SettingsLook.Tiles; else -> SettingsLook.List }
    /** Whether the settings home shows the line under each entry (pages inside always show theirs). */
    val homeDescriptions: Boolean get() = settingsStep != 0
    const val STEPS = 4
    private var ready = false
    fun init(context: android.content.Context) {
        if (ready) return
        val prefs = context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE)
        unlocked = prefs.getBoolean("unlocked", false)
        settingsStep = if (prefs.contains("settingsStep")) prefs.getInt("settingsStep", 2).coerceIn(0, STEPS - 1) else {
            // Once, from the old Settings look (List / Tiles) and Settings header (Banner / Plain title / Compact) choices.
            val header = context.applicationContext.getSharedPreferences("lede_settings_header", android.content.Context.MODE_PRIVATE).getString("style", null)
            val step = when {
                prefs.getInt("settingsLook", 0) == 1 -> 3
                header == SettingsHeaderStyle.Compact.name -> 0
                header == SettingsHeaderStyle.Plain.name -> 1
                else -> 0 // Lede (owner, 23 Dec): Settings starts in the Compact view
            }
            prefs.edit().putInt("settingsStep", step).apply()
            if (step == 0 && header == null) { SettingsHeaderPrefs.init(context); SettingsHeaderPrefs.set(context, SettingsHeaderStyle.Compact) }
            step
        }
        ready = true
    }
    /** Moves the settings home to [step] (clamped) and sets the header that goes with it. */
    fun setSettingsStep(context: android.content.Context, step: Int) {
        init(context)
        settingsStep = step.coerceIn(0, STEPS - 1)
        context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE).edit().putInt("settingsStep", settingsStep).apply()
        SettingsHeaderPrefs.init(context)
        SettingsHeaderPrefs.set(context, when (settingsStep) { 0 -> SettingsHeaderStyle.Compact; 1 -> SettingsHeaderStyle.Plain; else -> SettingsHeaderStyle.Banner })
    }
    fun set(context: android.content.Context, on: Boolean) {
        unlocked = on
        context.applicationContext.getSharedPreferences("lede_advanced", android.content.Context.MODE_PRIVATE).edit().putBoolean("unlocked", on).apply()
    }
}

private class HomeEntry(val icon: ImageVector, val title: String, val desc: String, val tint: Color, val onClick: () -> Unit, val route: Any? = null, val live: String? = null) // Lede (adaptive UI): route, for the row chosen in Settings in two panes

/** Lede (adaptive UI, phase 3): the settings page open beside the settings home (Settings in two panes), or null. */
val LocalSettingsSelected = androidx.compose.runtime.compositionLocalOf<Any?> { null }

/**
 * Lede (round 8 review, 21 Dec): the chosen entry beside its page sits on primaryContainer; its grey line
 * measured 2.45:1 there. Text and icons on it take one ink that reaches 4.5:1.
 */
@Composable
private fun ChosenInk(on: Boolean, content: @Composable () -> Unit) {
    if (!on) { content(); return }
    val s = MaterialTheme.colorScheme
    val ink = readableOn(s.onPrimaryContainer, s.primaryContainer, 4.5f)
    MaterialTheme(colorScheme = s.copy(onSurface = ink, onSurfaceVariant = ink, primary = ink)) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides ink) { content() }
    }
}

@Composable
private fun HomeEntry.chosen(): Boolean = route != null && route == LocalSettingsSelected.current

@Composable
private fun HomeSection(title: String, entries: List<HomeEntry>) {
    val style = me.ash.reader.brief.ui.style.BriefStyle
    val colours = MaterialTheme.colorScheme
    val expressive = style.design == me.ash.reader.brief.ui.style.DesignStyle.Expressive
    if (title.isEmpty()) Spacer(Modifier.height(20.dp)) else Text(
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

/**
 * Lede (polish 5, 19 Dec): one icon badge for Settings home's tiles and rows: the style's icon-tile corner
 * (a circle in Classic, 14 dp in Expressive, nearly square in E-ink), a light tint of the entry's colour, and
 * in E-ink no fill and an ink icon.
 */
@Composable
private fun HomeBadge(e: HomeEntry) {
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    // Lede (owner, 21 Dec, note 3, option B after Smart RSS): with the Compact or Title header, a bare outlined icon in
    // the entry's colour, no disc; the Banner header keeps the filled badges.
    if (SettingsHeaderPrefs.style != SettingsHeaderStyle.Banner) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(
                outlinedOf(e.icon), null,
                tint = if (paper) MaterialTheme.colorScheme.onSurface else readableOn(e.tint, MaterialTheme.colorScheme.surface, 3f),
                modifier = Modifier.size(24.dp),
            )
        }
        return
    }
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(Corner.IconTile))
            .background(if (paper) Color.Transparent else e.tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            e.icon, null,
            tint = if (paper) MaterialTheme.colorScheme.onSurface else readableOn(e.tint, MaterialTheme.colorScheme.surfaceContainer, 3f), // Lede (8 Dec): yellow and green icons were faint on tinted cards
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun HomeRow(e: HomeEntry, badge: Boolean) = ChosenInk(e.chosen()) {
    Row(
        Modifier.fillMaxWidth().then(if (e.chosen()) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier).clickable(onClick = e.onClick).padding(horizontal = 16.dp, vertical = 12.dp), // Lede (adaptive UI): the chosen row, as ChoiceRow shows it
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (badge) {
            HomeBadge(e) // Lede (polish 5): the same badge as the tiles
        } else {
            // Lede (owner, 21 Dec, note 3): the List look had black filled icons; outlined, in the entry's colour.
            Icon(outlinedOf(e.icon), null, tint = if (me.ash.reader.brief.ui.style.BriefStyle.paper) MaterialTheme.colorScheme.onSurface else readableOn(e.tint, MaterialTheme.colorScheme.surface, 3f), modifier = Modifier.size(24.dp).padding(1.dp))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium)
            if (LedeAdvanced.homeDescriptions && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            SettingsLiveLine(e.live)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
    }
}

/** Lede (owner, 12 Dec): one row of the Flat settings home: a plain icon, the name and (from step 1) a line. */
@Composable
private fun FlatRow(e: HomeEntry) = ChosenInk(e.chosen()) {
    Row(
        Modifier.fillMaxWidth().then(if (e.chosen()) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
            .clickable(onClick = e.onClick).padding(horizontal = 24.dp, vertical = if (LedeAdvanced.homeDescriptions) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Lede (owner, 21 Dec, note 3): the Flat look too.
        Icon(outlinedOf(e.icon), null, tint = if (me.ash.reader.brief.ui.style.BriefStyle.paper) MaterialTheme.colorScheme.onSurface else readableOn(e.tint, MaterialTheme.colorScheme.surface, 3f), modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (LedeAdvanced.homeDescriptions && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            SettingsLiveLine(e.live)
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

/** Lede (owner, 21 Dec, note 3): the outlined twin of a settings-home icon (the rounded one when there is none). */
private fun outlinedOf(icon: ImageVector): ImageVector = when (icon.name.substringAfterLast('.')) {
    "Palette" -> Icons.Outlined.Palette
    "Home" -> Icons.Outlined.Home
    "CallToAction" -> Icons.Outlined.CallToAction
    "TouchApp" -> Icons.Outlined.TouchApp
    "Widgets" -> Icons.Outlined.Widgets
    "Tune" -> Icons.Outlined.Tune
    "Sync" -> Icons.Outlined.Sync
    "Notifications" -> Icons.Outlined.Notifications
    "SwapVert" -> Icons.Outlined.SwapVert
    "FilterAlt" -> Icons.Outlined.FilterAlt
    "AutoAwesome" -> Icons.Outlined.AutoAwesome
    "RecordVoiceOver" -> Icons.Outlined.RecordVoiceOver
    "Language" -> Icons.Outlined.Language
    "Insights" -> Icons.Outlined.Insights
    "HelpOutline" -> Icons.AutoMirrored.Outlined.HelpOutline
    else -> icon
}
