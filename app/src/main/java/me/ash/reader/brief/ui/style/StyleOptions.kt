package me.ash.reader.brief.ui.style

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
    val seed = MaterialTheme.colorScheme.primary
    me.ash.reader.ui.component.base.RadioDialog(
        visible = open,
        title = stringResource(R.string.color_scheme_style),
        options = SchemeStyle.entries.map {
            me.ash.reader.ui.component.base.RadioDialogOption(
                text = stringResource(it.title),
                selected = BriefStyle.scheme == it,
                desc = stringResource(it.desc),
                leading = { SchemePreview(it, seed) },
            ) { BriefStyle.setScheme(context, it) }
        },
    ) { open = false }
}

/** Contrast: one slider row in the same design as the glass settings. */
@Composable
fun ContrastSlider() {
    val context = LocalContext.current
    BriefStyle.init(context)
    val levels = ContrastLevel.entries
    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp)) {
        LookChoiceSlider(
            icon = Icons.Outlined.Contrast,
            label = stringResource(R.string.contrast_level),
            options = levels.map { stringResource(it.title) },
            index = levels.indexOf(BriefStyle.contrast),
        ) { BriefStyle.setContrast(context, levels[it]) }
    }
}

/** An icon tile and three colour dots showing what this style makes of the current colour. */
@Composable
private fun SchemePreview(option: SchemeStyle, seed: androidx.compose.ui.graphics.Color) {
    val dark = MaterialTheme.colorScheme.background.red < 0.5f && MaterialTheme.colorScheme.background.green < 0.5f
    val scheme = androidx.compose.runtime.remember(option, seed, dark) {
        com.materialkolor.dynamicColorScheme(
            seedColor = seed,
            isDark = dark,
            isAmoled = false,
            style = option.style,
            specVersion = com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2025,
        )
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
