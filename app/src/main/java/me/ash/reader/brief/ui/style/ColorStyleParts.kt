package me.ash.reader.brief.ui.style

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Brightness1
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import me.ash.reader.brief.ui.isLedeColour
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.infrastructure.preference.CustomPrimaryColorPreference
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.infrastructure.preference.ThemeIndexPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.checkColorHex

/*
 * Lede: Color & Style's new sections (from the mockups, joined with Read You's colour choices):
 * Design style as two cards with a small picture each, the article display mode, the theme mode with
 * AMOLED, and a grid of named colours. All of them write the same settings as before.
 */

/** Style: the design style and the article display mode, each a slider (the same design as the glass settings). */
@Composable
fun StyleSliders() {
    val context = LocalContext.current
    BriefStyle.init(context)
    BriefLook.init(context)
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(me.ash.reader.R.string.style))
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        DesignStylePicker()
        // Classic Material 3 has no cards look, so the slider has two stops there.
        val modes = ListMode.entries.filter { it != ListMode.Cards || BriefStyle.design != DesignStyle.Classic }
        LookChoiceSlider(
            icon = Icons.Outlined.ViewAgenda,
            label = "Article display mode",
            options = modes.map { stringResource(it.title) },
            index = modes.indexOf(BriefLook.mode).coerceAtLeast(0),
            caption = stringResource(BriefLook.mode.desc),
        ) { BriefLook.setMode(context, modes[it]) }
    }
    Spacer(Modifier.height(24.dp))
}

/**
 * Theme mode in one card: "Use system theme" (on by default); turn it off to pick Light, Dark or AMOLED
 * black. Lede (owner, 9 Dec): the day and night looks (Normal / Warm / Gray by day, Dark / AMOLED at
 * night) are a hidden option: hold the "Use system theme" row to show or hide them. The View menus keep
 * their own copies of these choices.
 */
@Composable
fun ThemeModeCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkTheme = LocalDarkTheme.current
    val amoled = LocalAmoledDarkTheme.current
    val system = darkTheme == DarkThemePreference.UseDeviceTheme
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    var scheduleShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // Lede (owner, 9 Dec): hold the words "Theme mode" for the day and night times
    if (BriefStyle.paper) Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Paper")
    else me.ash.reader.brief.ui.RevealSubtitle("Theme mode", open = scheduleShown, onToggle = { scheduleShown = !scheduleShown })
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
        color = lookCardColor(),
    ) {
        Column(Modifier.padding(bottom = if (!system || scheduleShown || BriefStyle.paper) 16.dp else 4.dp)) {
            SettingItem(
                title = "Use system theme",
                desc = if (system) "Follows your phone's light or dark setting" else "Off: choose below",
                icon = Icons.Outlined.PhoneAndroid,
                
                onClick = { toggleSystem(context, scope, system, systemDark) },
            ) {
                RYSwitch(activated = system) { toggleSystem(context, scope, system, systemDark) }
            }
            if (BriefStyle.paper) {
                // Lede: E-ink's four papers. With the system theme on, one for the day and one for the night.
                PaperChoices(system, darkTheme == DarkThemePreference.ON, amoled.value)
            } else {
                // Lede (owner, 9 Dec): system theme off: the simple choice again, Light, Dark or AMOLED black.
                androidx.compose.animation.AnimatedVisibility(visible = !system) {
                    ThemeTiles(
                        selected = when { darkTheme == DarkThemePreference.OFF -> 0; amoled.value -> 2; else -> 1 },
                    ) { i ->
                        when (i) {
                            0 -> DarkThemePreference.OFF.put(context, scope)
                            1 -> { DarkThemePreference.ON.put(context, scope); me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.OFF.put(context, scope) }
                            else -> { DarkThemePreference.ON.put(context, scope); me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.ON.put(context, scope) }
                        }
                    }
                }
                // Hidden until the row above is held: the look for the day and for the night.
                androidx.compose.animation.AnimatedVisibility(visible = scheduleShown) {
                    Column {
                        if (!system) Spacer(Modifier.height(8.dp))
                        DayNightLooksRow(system, darkTheme, amoled.value)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

/** Lede (9 Dec): Light, Dark and AMOLED black as three tiles, an icon over each name. */
@Composable
private fun ThemeTiles(selected: Int, onPick: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val options = listOf(
        "Light" to Icons.Outlined.LightMode,
        "Dark" to Icons.Outlined.DarkMode,
        "AMOLED black" to Icons.Outlined.Brightness1,
    )
    Row(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, (label, icon) ->
            val on = i == selected
            Surface(
                onClick = { me.ash.reader.brief.ui.LedeHaptics.tap(); onPick(i) },
                shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small),
                color = if (on) scheme.primaryContainer else scheme.surfaceContainerHighest,
                contentColor = if (on) scheme.onPrimaryContainer else scheme.onSurface,
                modifier = Modifier.weight(1f).height(84.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Icon(if (on) Icons.Outlined.CheckCircle else icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

/** Lede: the hidden "Day and night looks" row with its choices (shown by holding "Use system theme"). */
@Composable
private fun DayNightLooksRow(system: Boolean, darkTheme: DarkThemePreference, amoledOn: Boolean) {
    val context = LocalContext.current
    // Lede (owner, 8 Dec): with the system theme there was only light and dark; the look for each
    // shows here: Normal, Warm or Gray by day, Dark or AMOLED black at night.
    val showDay = system || darkTheme == DarkThemePreference.OFF
    val showNight = system || darkTheme != DarkThemePreference.OFF
    var looksOpen by remember { mutableStateOf(true) }
    me.ash.reader.brief.list.ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val looksVersion = me.ash.reader.brief.list.ListLook.version
    val dayName = me.ash.reader.brief.list.ListLook.theme(null).label
    val nightName = if (amoledOn) "AMOLED black" else "Dark"
    Column {
        SettingItem(
            title = "Day and night looks",
            desc = listOfNotNull(dayName.takeIf { showDay }?.let { "By day: $it" }, nightName.takeIf { showNight }?.let { "At night: $it" }).joinToString(" · "),
            icon = Icons.Outlined.Palette,
            onClick = { looksOpen = !looksOpen },
        ) {
            Icon(if (looksOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (looksOpen) "Hide" else "Show")
        }
        androidx.compose.animation.AnimatedVisibility(visible = looksOpen) { DayNightChoices(showDay, showNight) }
    }
}

@Composable
private fun DayNightChoices(day: Boolean, night: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val amoled = LocalAmoledDarkTheme.current
    me.ash.reader.brief.list.ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val lookVersion = me.ash.reader.brief.list.ListLook.version
    val dayLook = me.ash.reader.brief.list.ListLook.theme(null)
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
        if (day) {
            Text("By day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                me.ash.reader.brief.list.LedeTheme.entries.forEach { t ->
                    me.ash.reader.brief.ui.LedeFilterChip(
                        selected = dayLook == t,
                        onClick = { me.ash.reader.brief.list.ListLook.setTheme(context, null, t) },
                        label = { Text(t.label, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (night) {
            Text("At night", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = if (day) 8.dp else 0.dp, bottom = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Dark" to false, "AMOLED black" to true).forEach { (name, black) ->
                    me.ash.reader.brief.ui.LedeFilterChip(
                        selected = amoled.value == black,
                        onClick = { (if (black) me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.ON else me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.OFF).put(context, scope) },
                        label = { Text(name, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * Lede (owner, 5 Dec): the day look (Normal, Warm, Gray) and the night black (Dark, AMOLED black),
 * kept out of Colour & style and shown in Advanced settings. Off means Normal by day, Dark at night.
 */
@Composable
fun DayNightLooks() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val amoled = LocalAmoledDarkTheme.current
    me.ash.reader.brief.list.ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val lookVersion = me.ash.reader.brief.list.ListLook.version
    val day = me.ash.reader.brief.list.ListLook.theme(null)
    val amoledOn = me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.ON
    val amoledOff = me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.OFF
    var opened by remember { mutableStateOf(false) }
    val on = opened || amoled.value || day != me.ash.reader.brief.list.LedeTheme.Normal
    val toggle = {
        if (on) {
            opened = false
            me.ash.reader.brief.list.ListLook.setTheme(context, null, me.ash.reader.brief.list.LedeTheme.Normal)
            amoledOff.put(context, scope)
        } else opened = true
    }
    SettingGroup {
        SettingItem(
            title = "Day and night looks",
            desc = if (on) "Choose below" else "Off: Normal by day, Dark at night",
            icon = Icons.Outlined.Palette,
            onClick = { toggle() },
        ) { RYSwitch(activated = on) { toggle() } }
        if (on) Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("By day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                me.ash.reader.brief.list.LedeTheme.entries.forEach { t ->
                    me.ash.reader.brief.ui.LedeFilterChip(
                        selected = day == t,
                        onClick = { me.ash.reader.brief.list.ListLook.setTheme(context, null, t) },
                        label = { Text(t.label, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text("At night", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Dark" to false, "AMOLED black" to true).forEach { (name, black) ->
                    me.ash.reader.brief.ui.LedeFilterChip(
                        selected = amoled.value == black,
                        onClick = { (if (black) amoledOn else amoledOff).put(context, scope) },
                        label = { Text(name, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Lede: E-ink's papers: White or Sepia by day, Dark or Black at night. */
@Composable
private fun PaperChoices(system: Boolean, darkOn: Boolean, black: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val white = BriefStyle.paperWhite
    @Composable
    fun ChipRow(label: String?, options: List<Pair<String, Boolean>>, onPick: (Int) -> Unit) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, (name, selected) ->
                    me.ash.reader.brief.ui.LedeFilterChip(
                        selected = selected,
                        onClick = { onPick(i) },
                        label = { Text(name, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    val amoledOn = me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.ON
    val amoledOff = me.ash.reader.infrastructure.preference.AmoledDarkThemePreference.OFF
    if (system) {
        ChipRow("By day", listOf("White" to white, "Sepia" to !white)) { BriefStyle.setPaperWhite(context, it == 0) }
        Spacer(Modifier.height(4.dp))
        ChipRow("At night", listOf("Dark" to !black, "Black" to black)) { (if (it == 1) amoledOn else amoledOff).put(context, scope) }
    } else {
        ChipRow(null, listOf(
            "White" to (!darkOn && white), "Sepia" to (!darkOn && !white),
            "Dark" to (darkOn && !black), "Black" to (darkOn && black),
        )) { i ->
            if (i < 2) {
                DarkThemePreference.OFF.put(context, scope)
                BriefStyle.setPaperWhite(context, i == 0)
            } else {
                DarkThemePreference.ON.put(context, scope)
                (if (i == 3) amoledOn else amoledOff).put(context, scope)
            }
        }
    }
}

/**
 * Design style: two tiles, each a small drawing of that design, side by side. Tapping one picks it
 * (no dragging through the styles), and the page fades into the new look (see [designChangeFade]).
 */
@Composable
private fun DesignStylePicker() {
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card), color = lookCardColor(), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(me.ash.reader.R.string.design_style), style = MaterialTheme.typography.bodyLarge)
            }
            // Lede: three designs. E-ink is a whole look of its own (paper colours, hairlines, no glass); it keeps
            // Classic's flat shapes underneath, so picking it also sets the design to Classic.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<DesignStyle?>(DesignStyle.Classic, DesignStyle.Expressive, null).forEach { option ->
                    val selected = if (option == null) BriefStyle.paper else !BriefStyle.paper && BriefStyle.design == option
                    val border by androidx.compose.animation.animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "designBorder")
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
                        onClick = {
                            if (selected) return@Surface
                            if (option == null) {
                                if (BriefStyle.design != DesignStyle.Classic) BriefStyle.setDesign(context, DesignStyle.Classic)
                                BriefStyle.setPaper(context, true)
                            } else {
                                BriefStyle.setPaper(context, false)
                                if (BriefStyle.design != option) BriefStyle.setDesign(context, option)
                            }
                        },
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DesignThumb(option)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (option == null) stringResource(me.ash.reader.R.string.eink_look) else stringResource(option.title),
                                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            Text(if (BriefStyle.paper) stringResource(me.ash.reader.R.string.eink_look_desc) else stringResource(BriefStyle.design.desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A tiny drawing of the design: flat rows and a plain bar (Classic), round cards and a floating pill (Expressive), or paper with black rules (E-ink, null). */
@Composable
private fun DesignThumb(option: DesignStyle?) {
    val c = MaterialTheme.colorScheme
    if (option == null) {
        val ink = Color(0xFF1A1A1A)
        Column(
            Modifier.fillMaxWidth().height(72.dp).background(Color(0xFFF4F1EA)).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.7f).height(8.dp).background(ink))
            repeat(2) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.6f)))
                Box(Modifier.fillMaxWidth(0.85f).height(5.dp).background(ink.copy(alpha = 0.35f)))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(1.dp).background(ink))
        }
        return
    }
    val expressive = option == DesignStyle.Expressive
    Column(
        Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(if (expressive) 12.dp else 6.dp)).background(c.surfaceContainerHighest).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(3) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(if (expressive) 6.dp else 2.dp)).background(if (expressive) c.secondaryContainer else c.surfaceVariant))
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.fillMaxWidth(if (expressive) 0.65f else 1f).height(10.dp).align(if (expressive) Alignment.CenterHorizontally else Alignment.Start)
                .clip(if (expressive) CircleShape else RoundedCornerShape(0.dp)).background(if (expressive) c.primary else c.outlineVariant),
        )
    }
}

/** The page fades briefly when the design style changes, so the new shapes don't snap in. */
@Composable
fun Modifier.designChangeFade(): Modifier {
    val fade = remember { androidx.compose.animation.core.Animatable(1f) }
    var shown by remember { mutableStateOf(BriefStyle.design to BriefStyle.paper) }
    androidx.compose.runtime.LaunchedEffect(BriefStyle.design, BriefStyle.paper) {
        if (shown != (BriefStyle.design to BriefStyle.paper)) {
            shown = BriefStyle.design to BriefStyle.paper
            fade.snapTo(0.25f)
            fade.animateTo(1f, androidx.compose.animation.core.tween(380))
        }
    }
    return this.graphicsLayer { alpha = fade.value }
}

/** Cards in settings: the usual card colour in Expressive; none in Classic, whose settings are flat rows. */
@Composable
fun lookCardColor(): Color =
    if (BriefStyle.design == DesignStyle.Classic || BriefStyle.paper) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh

private fun toggleSystem(context: android.content.Context, scope: kotlinx.coroutines.CoroutineScope, system: Boolean, systemDark: Boolean) {
    if (system) (if (systemDark) DarkThemePreference.ON else DarkThemePreference.OFF).put(context, scope)
    else DarkThemePreference.UseDeviceTheme.put(context, scope)
}

// Lede: the Lede colour comes first (its own tile); then Blue, Purple and so on.
private val NamedColours = listOf(
    "Blue" to "2196F3", "Purple" to "9C27B0", "Pink" to "E91E63",
    "Red" to "F44336", "Orange" to "FF9800", "Yellow" to "FFEB3B", "Lime" to "CDDC39",
    "Green" to "4CAF50", "Cyan" to "00BCD4",
) // Lede: no Indigo (owner, 28 Nov): Lede and three colours, then one full row of six

/**
 * Fixed colours by name. Folded, one row of six: four colours, Custom, and an arrow that opens the
 * rest. A chosen colour that would be hidden takes the fourth place, so the choice always shows.
 */
@Composable
fun NamedColourGrid(onCustom: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeIndex = LocalThemeIndex.current
    val custom = LocalCustomPrimaryColor.current
    var expanded by remember { mutableStateOf(false) }
    val chosen = NamedColours.firstOrNull { themeIndex == 4 && custom.equals(it.second, ignoreCase = true) }
    val ledeSelected = themeIndex == 4 && custom.isLedeColour()
    val firstCount = 3
    val firstRow = NamedColours.take(firstCount).let { base -> if (chosen != null && chosen !in base) base.take(firstCount - 1) + chosen else base }
    val rest = NamedColours.filter { it !in firstRow }
    val customSelected = themeIndex == 4 && chosen == null && !ledeSelected

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Colours")
    Text(
        "Fixed colours, plus your own. The colour scheme style and contrast below apply to every choice.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
    @Composable
    fun tile(entry: Pair<String, String>, modifier: Modifier) {
        val (name, hex) = entry
        ColourTile(name, Color(0xFF000000 or hex.toLong(16)), chosen == entry, modifier) {
            CustomPrimaryColorPreference.put(context, scope, hex)
            ThemeIndexPreference.put(context, scope, 4)
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Lede: the brand colour first, drawn as the logo's navy, blue and orange together.
            ColourTile("Lede", Color(0xFF2D7FF9), ledeSelected, Modifier.weight(1f), lede = true) {
                CustomPrimaryColorPreference.put(context, scope, me.ash.reader.brief.ui.LEDE_COLOUR)
                ThemeIndexPreference.put(context, scope, 4)
            }
            firstRow.forEach { tile(it, Modifier.weight(1f)) }
            ColourTile("Custom", null, customSelected, Modifier.weight(1f), onClick = onCustom)
            ColourTile(if (expanded) "Less" else "More", null, false, Modifier.weight(1f), icon = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore) { expanded = !expanded }
        }
        if (expanded) {
            rest.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { tile(it, Modifier.weight(1f)) }
                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun ColourTile(name: String, colour: Color?, selected: Boolean, modifier: Modifier, icon: ImageVector = Icons.Outlined.Add, lede: Boolean = false, onClick: () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        onClick = onClick,
    ) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).then(
                    if (lede) Modifier.background(
                        androidx.compose.ui.graphics.Brush.sweepGradient(
                            0f to Color(0xFF0E244D), 0.33f to Color(0xFF0E244D),
                            0.33f to Color(0xFF2D7FF9), 0.66f to Color(0xFF2D7FF9),
                            0.66f to Color(0xFFF25200), 1f to Color(0xFFF25200),
                        )
                    ) else Modifier.background(colour ?: MaterialTheme.colorScheme.secondaryContainer)
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (colour == null) Icon(icon, null, modifier = Modifier.size(18.dp))
                else if (selected) Icon(Icons.Outlined.Check, null, tint = if (colour.luminance() > 0.6f) Color.Black else Color.White, modifier = Modifier.size(16.dp))
            }
            Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
