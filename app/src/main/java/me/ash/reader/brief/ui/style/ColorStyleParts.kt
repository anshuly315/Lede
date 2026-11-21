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
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.ui.graphics.Color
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

@Composable
fun DesignStyleCards() {
    val context = LocalContext.current
    BriefStyle.init(context)
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(me.ash.reader.R.string.design_style))
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignStyle.entries.forEach { option ->
            val selected = BriefStyle.design == option
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                onClick = { BriefStyle.setDesign(context, option) },
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesignThumb(option)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(option.title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Text(stringResource(option.desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

/** A tiny drawing of the design: flat rows and a plain bar (Classic), or round cards and a floating pill. */
@Composable
private fun DesignThumb(option: DesignStyle) {
    val c = MaterialTheme.colorScheme
    val expressive = option == DesignStyle.Expressive
    Column(
        Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(if (expressive) 16.dp else 8.dp)).background(c.surfaceContainerLowest).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) {
            Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(if (expressive) 10.dp else 3.dp)).background(if (expressive) c.secondaryContainer else c.surfaceVariant))
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.fillMaxWidth(if (expressive) 0.7f else 1f).height(14.dp).align(if (expressive) Alignment.CenterHorizontally else Alignment.Start)
                .clip(if (expressive) CircleShape else RoundedCornerShape(0.dp)).background(if (expressive) c.primaryContainer else c.surfaceVariant),
        )
    }
}

@Composable
fun DisplayModeGroup() {
    val context = LocalContext.current
    BriefLook.init(context)
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Article display mode")
    SettingGroup {
        ListMode.entries.filter { it != ListMode.Cards || BriefStyle.design != DesignStyle.Classic }.forEach { option ->
            val icon = when (option) { ListMode.Text -> Icons.Outlined.ViewStream; ListMode.Magazine -> Icons.Outlined.ViewAgenda; ListMode.Cards -> Icons.Outlined.ViewModule }
            SettingItem(
                title = stringResource(option.title),
                desc = stringResource(option.desc),
                icon = icon,
                onClick = { BriefLook.setMode(context, option) },
            ) {
                if (BriefLook.mode == option) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
fun ThemeModeGroup() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkTheme = LocalDarkTheme.current
    val amoled = LocalAmoledDarkTheme.current
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Theme mode")
    SettingGroup {
        DarkThemePreference.values.forEach { option ->
            val icon = when (option) { DarkThemePreference.UseDeviceTheme -> Icons.Outlined.PhoneAndroid; DarkThemePreference.ON -> Icons.Outlined.DarkMode; else -> Icons.Outlined.LightMode }
            SettingItem(title = option.toDesc(context), icon = icon, onClick = { option.put(context, scope) }) {
                if (option == darkTheme) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    SettingGroup {
        SettingItem(title = stringResource(me.ash.reader.R.string.amoled_dark_theme), icon = Icons.Outlined.DarkMode, onClick = { (!amoled).put(context, scope) }) {
            RYSwitch(activated = amoled.value) { (!amoled).put(context, scope) }
        }
    }
    Spacer(Modifier.height(24.dp))
}

private val NamedColours = listOf(
    "Blue" to "2196F3", "Indigo" to "3F51B5", "Purple" to "9C27B0", "Pink" to "E91E63",
    "Red" to "F44336", "Orange" to "FF9800", "Yellow" to "FFEB3B", "Lime" to "CDDC39",
    "Green" to "4CAF50", "Teal" to "009688", "Cyan" to "00BCD4",
)

/** Fixed colours by name (they set the app's own colour), then Custom for any hex. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamedColourGrid(onCustom: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeIndex = LocalThemeIndex.current
    val custom = LocalCustomPrimaryColor.current
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Colours")
    Text(
        "Fixed colours, plus your own. The colour scheme style and contrast below apply to every choice.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 4,
    ) {
        NamedColours.forEach { (name, hex) ->
            val selected = themeIndex == 4 && custom.equals(hex, ignoreCase = true)
            ColourTile(name, Color(0xFF000000 or hex.toLong(16)), selected, Modifier.weight(1f)) {
                CustomPrimaryColorPreference.put(context, scope, hex)
                ThemeIndexPreference.put(context, scope, 4)
            }
        }
        val customSelected = themeIndex == 4 && NamedColours.none { it.second.equals(custom, ignoreCase = true) } && custom.isNotBlank()
        ColourTile("Custom", null, customSelected, Modifier.weight(1f), onClick = onCustom)
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun ColourTile(name: String, colour: Color?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.width(76.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        onClick = onClick,
    ) {
        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(colour ?: MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (colour == null) Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                else if (selected) Icon(Icons.Outlined.Check, null, tint = if (colour.luminance() > 0.6f) Color.Black else Color.White, modifier = Modifier.size(18.dp))
            }
            Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
