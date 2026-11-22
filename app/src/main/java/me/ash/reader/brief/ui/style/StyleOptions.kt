package me.ash.reader.brief.ui.style

import android.os.Build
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

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.color_scheme_style))
    SettingGroup {
        SchemeStyle.entries.forEach { option ->
            SettingItem(
                autoIcon = false, // Brief You: a tick-mark choice
                icon = schemeIcon(option), // Lede: a picture on the left, as in the mockup
                title = stringResource(option.title),
                desc = stringResource(option.desc),
                onClick = { BriefStyle.setScheme(context, option) },
            ) {
                if (BriefStyle.scheme == option) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.contrast_level))
    ContrastSlider() // Lede: the three levels in one row, with a slider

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

/** Contrast: three small samples (each a little more contrast than the last) over one slider. */
@Composable
private fun ContrastSlider() {
    val context = LocalContext.current
    val levels = ContrastLevel.entries
    val index = levels.indexOf(BriefStyle.contrast)
    androidx.compose.material3.Surface(
        modifier = Modifier.padding(horizontal = 16.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                levels.forEachIndexed { i, level ->
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { BriefStyle.setContrast(context, level) },
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = androidx.compose.ui.Alignment.Center,
                        ) {
                            Text("Aa", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f + 0.225f * i))
                        }
                        Text(
                            stringResource(level.title),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (i == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            androidx.compose.material3.Slider(
                value = index.toFloat(),
                onValueChange = { BriefStyle.setContrast(context, levels[it.roundToInt().coerceIn(0, levels.lastIndex)]) },
                valueRange = 0f..levels.lastIndex.toFloat(),
                steps = levels.size - 2,
            )
        }
    }
}
