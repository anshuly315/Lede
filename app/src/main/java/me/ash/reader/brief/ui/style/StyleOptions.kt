package me.ash.reader.brief.ui.style

import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.ignoresSchemeStyle
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Tonality
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Gradient
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Lens
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Brief You: the extra Color & Style sections, in the same joined-card design as the page's own:
 * colour-scheme style, contrast, and the glass switch.
 */
@Composable
fun StyleOptionsSections() {
    val context = LocalContext.current
    BriefStyle.init(context)
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.glass_effect))
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.glass_effect_title),
            desc =
                stringResource(
                    if (glassSupported) R.string.glass_effect_desc else R.string.glass_effect_unsupported
                ),
            onClick = { if (glassSupported) BriefStyle.setGlass(context, !BriefStyle.glass) },
        ) {
            RYSwitch(activated = BriefStyle.glass && glassSupported) {
                if (glassSupported) BriefStyle.setGlass(context, !BriefStyle.glass)
            }
        }
    }

    if (BriefStyle.glass && glassSupported) GlassCustomSections()
}

private fun schemeIcon(option: SchemeStyle): androidx.compose.ui.graphics.vector.ImageVector = when (option) {
    SchemeStyle.TonalSpot -> Icons.Outlined.Tonality
    SchemeStyle.Fidelity -> Icons.Outlined.Adjust
    SchemeStyle.Neutral -> Icons.Outlined.Contrast
    SchemeStyle.Vibrant -> Icons.Outlined.WaterDrop
    SchemeStyle.Expressive -> Icons.Outlined.Brush
    SchemeStyle.Content -> Icons.Outlined.Notes
    SchemeStyle.Rainbow -> Icons.Outlined.Gradient
    SchemeStyle.FruitSalad -> Icons.Outlined.Grain
    SchemeStyle.Monochrome -> Icons.Outlined.Lens
}

/** Colour scheme style: one row (like Basic fonts) that opens the list of styles. */
@Composable
fun SchemeStyleItem() {
    val context = LocalContext.current
    BriefStyle.init(context)
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    me.ash.reader.brief.ui.SettingGroup {
        SettingItem(
            title = stringResource(R.string.color_scheme_style),
            desc = stringResource(BriefStyle.scheme.title),
            icon = schemeIcon(BriefStyle.scheme),
            onClick = { open = true },
        ) {}
    }
    // Lede (9 Dec): previews come from the colour you picked, as the app builds it (they had used the
    // primary the current style had already made, so names and dots did not match what you got).
    val source = me.ash.reader.brief.ui.currentThemeColorSource()
    val ledeColour = source.ignoresSchemeStyle()
    me.ash.reader.ui.component.base.RadioDialog(
        visible = open,
        title = stringResource(R.string.color_scheme_style),
        options = SchemeStyle.entries.map {
            me.ash.reader.ui.component.base.RadioDialogOption(
                text = stringResource(it.title),
                selected = BriefStyle.scheme == it,
                desc = if (ledeColour && it == SchemeStyle.entries.first()) stringResource(R.string.scheme_style_lede_colour_note) else stringResource(it.desc),
                leading = { SchemePreview(it, source) },
            ) { BriefStyle.setScheme(context, it) }
        },
    ) { open = false }
}

/**
 * Lede: Contrast as one row with three small screens drawn in the current colours at each level
 * (the owner's pick, "E2"): tap the one you want; its name shows under the title.
 */
@Composable
fun ContrastSlider() {
    val context = LocalContext.current
    BriefStyle.init(context)
    val levels = ContrastLevel.entries
    val source = me.ash.reader.brief.ui.currentThemeColorSource() // Lede (9 Dec): from the colour you picked
    val dark = MaterialTheme.colorScheme.background.luminanceOf() < 0.5f
    val schemes = androidx.compose.runtime.remember(source, dark, BriefStyle.scheme) {
        levels.map { me.ash.reader.brief.ui.previewColorScheme(context, source, dark, BriefStyle.scheme.style, it.value) }
    }
    val selected = BriefStyle.contrast
    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp).searchHighlight(stringResource(R.string.contrast_level))) { // Lede (9 Dec): found by the settings search
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
            color = lookCardColor(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            androidx.compose.foundation.layout.Row(
                Modifier.padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(34.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { Icon(Icons.Outlined.Contrast, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp)) }
                androidx.compose.foundation.layout.Spacer(Modifier.width(12.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.contrast_level), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(stringResource(selected.title), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
                    levels.forEachIndexed { i, level ->
                        val on = level == selected
                        val sc = schemes[i]
                        val name = stringResource(level.title)
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .width(64.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                .border(if (on) me.ash.reader.brief.ui.SelectedLook.Ring else me.ash.reader.brief.ui.SelectedLook.Hairline, me.ash.reader.brief.ui.SelectedLook.ring(on), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)) // Lede (owner, 9 Dec): the shared ring; the tile is itself a preview, so no fill
                                .semantics { contentDescription = name; this.selected = on }
                                .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { BriefStyle.setContrast(context, level) }
                                .padding(4.dp)
                        ) {
                            // A tiny screen: a title line, two text lines and a button, in that level's colours.
                            androidx.compose.foundation.layout.Column(
                                Modifier.fillMaxWidth().height(44.dp)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(7.dp))
                                    .background(sc.surface).padding(horizontal = 6.dp, vertical = 5.dp)
                            ) {
                                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.75f).height(5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(sc.onSurface))
                                androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
                                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.95f).height(3.dp).clip(androidx.compose.foundation.shape.CircleShape).background(sc.onSurfaceVariant))
                                androidx.compose.foundation.layout.Spacer(Modifier.height(3.dp))
                                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.65f).height(3.dp).clip(androidx.compose.foundation.shape.CircleShape).background(sc.onSurfaceVariant))
                                androidx.compose.foundation.layout.Spacer(Modifier.height(5.dp))
                                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.55f).height(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(sc.primary))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.Color.luminanceOf(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** An icon tile and three colour dots showing what this style makes of the current colour. */
@Composable
private fun SchemePreview(option: SchemeStyle, source: me.ash.reader.brief.ui.ThemeColorSource) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminanceOf() < 0.5f
    val contrast = BriefStyle.contrast
    val scheme = androidx.compose.runtime.remember(option, source, dark, contrast) {
        me.ash.reader.brief.ui.previewColorScheme(context, source, dark, option.style, contrast.value)
    }
    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(scheme.primaryContainer),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) { Icon(schemeIcon(option), contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp)) }
        androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
        listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach {
            androidx.compose.foundation.layout.Box(Modifier.padding(end = 3.dp).size(14.dp).clip(androidx.compose.foundation.shape.CircleShape).background(it))
        }
    }
}
