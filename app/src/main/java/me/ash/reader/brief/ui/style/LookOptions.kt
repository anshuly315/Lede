package me.ash.reader.brief.ui.style

import androidx.compose.material.icons.outlined.ExpandMore

import androidx.compose.material.icons.outlined.ExpandLess

import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.BorderOuter
import androidx.compose.material.icons.outlined.Lens

import androidx.compose.material.icons.outlined.VerticalAlignBottom

import androidx.compose.material.icons.outlined.SwapHoriz

import androidx.compose.material.icons.outlined.Height

import androidx.compose.material.icons.outlined.Contrast

import androidx.compose.material.icons.outlined.Colorize

import androidx.compose.material.icons.outlined.AcUnit

import androidx.compose.material.icons.outlined.BlurOn

import androidx.compose.ui.draw.alpha

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefSlider
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Brief You: the list-look sections of the Flow page: view mode, density, and two sliders (the
 * picture size and the corner roundness) with a reset. The article list behind it changes as a
 * slider moves.
 */
@Composable
fun ListLookSections() {
    val context = LocalContext.current
    BriefLook.init(context)

    DisplayModeTiles() // Lede: how articles are shown, as three picture tiles

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.list_look_density))
    SettingGroup {
        ListDensity.entries.forEach { option ->
            SettingItem(autoIcon = false, title = stringResource(option.title), onClick = { BriefLook.setDensity(context, option) }) {
                if (BriefLook.density == option) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.list_look_pictures))
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        LookSlider(
            icon = Icons.Outlined.PhotoSizeSelectLarge,
            label = stringResource(R.string.list_look_image_size),
            value = BriefLook.imageSize,
            range = 48f..140f,
            steps = 22,
            onChange = { BriefLook.setImageSize(context, it) },
        )
        Spacer(Modifier.size(2.dp))
        LookSlider(
            icon = Icons.Outlined.RoundedCorner,
            label = stringResource(R.string.list_look_corners),
            value = BriefLook.corner,
            range = 0f..32f,
            steps = 15,
            onChange = { BriefLook.setCorner(context, it) },
        )
        Spacer(Modifier.size(2.dp))
        LookSlider(
            icon = Icons.Outlined.TextFields,
            label = stringResource(R.string.list_look_text_size),
            value = BriefLook.listFontPct,
            range = 80f..140f,
            steps = 11,
            onChange = { BriefLook.setListFontPct(context, it) },
            unit = "%",
        )
        TextButton(
            onClick = {
                BriefLook.setImageSize(context, BriefLook.IMAGE_DEFAULT)
                BriefLook.setCorner(context, BriefLook.CORNER_DEFAULT)
                BriefLook.setListFontPct(context, 100f)
                BriefLook.setShortenTitles(context, false)
            }
        ) {
            Text(stringResource(R.string.list_look_reset))
        }
    }
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.list_look_shorten),
            desc = stringResource(R.string.list_look_shorten_desc),
            onClick = { BriefLook.setShortenTitles(context, !BriefLook.shortenTitles) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefLook.shortenTitles) { BriefLook.setShortenTitles(context, !BriefLook.shortenTitles) } }
        SettingItem( // Lede
            title = "Group similar stories",
            desc = "In All and Unread, stories with alike titles sit in a sideways strip under the first one",
            onClick = { BriefLook.setGroupSimilar(context, !BriefLook.groupSimilar) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefLook.groupSimilar) { BriefLook.setGroupSimilar(context, !BriefLook.groupSimilar) } }
        SettingItem( // Lede
            title = "Pinch to resize the list",
            desc = "Two fingers: pinch in for smaller text, pinch out for pictures and cards",
            onClick = { BriefLook.setPinchResize(context, !BriefLook.pinchResize) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefLook.pinchResize) { BriefLook.setPinchResize(context, !BriefLook.pinchResize) } }
    }
}

/** One slider row in the joined-card design: icon, name, the value in a pill, then the slider. */
@Composable
internal fun LookSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    unit: String = "dp",
    format: ((Float) -> String)? = null, // Lede: for values like 1.2 or 0.5sp
) {
    var current by remember(value) { mutableStateOf(value) }
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(Corner.Card), color = lookCardColor(), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                    Text(
                        format?.invoke(current) ?: "${current.roundToInt()} $unit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
            BriefSlider(
                value = current.coerceIn(range.start, range.endInclusive),
                onValueChange = {
                    current = it
                    onChange(it)
                },
                valueRange = range,
                steps = steps,
            )
        }
    }
}

/** Brief You: the bottom bar's thickness, its distance from the sides, and its distance from the bottom. */
@Composable
fun BottomBarSections() {
    val context = LocalContext.current
    BriefLook.init(context)
    val labels =
        me.ash.reader.infrastructure.preference.LocalFlowFilterBarStyle.current.value !=
            me.ash.reader.infrastructure.preference.FlowFilterBarStylePreference.Icon.value
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.bottom_bar))
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        LookSlider(
            icon = Icons.Outlined.Height,
            label = stringResource(R.string.bottom_bar_thickness),
            value = BriefLook.barHeightDp(labels),
            range = (if (labels) BriefLook.MIN_LABEL_BAR else 48f)..100f,
            steps = 25,
            onChange = { BriefLook.setBarHeight(context, it) },
        )
        Spacer(Modifier.size(2.dp))
        // Classic's bar always runs edge to edge, so it has no side distance to set.
        if (BriefStyle.design != DesignStyle.Classic) {
            LookSlider(
                icon = Icons.Outlined.SwapHoriz,
                label = stringResource(R.string.bottom_bar_sides),
                value = BriefLook.barSideDp(),
                range = 0f..32f,
                steps = 15,
                onChange = { BriefLook.setBarSide(context, it) },
            )
            Spacer(Modifier.size(2.dp))
        }
        LookSlider(
            icon = Icons.Outlined.VerticalAlignBottom,
            label = stringResource(R.string.bottom_bar_bottom),
            value = BriefLook.barBottom,
            range = 0f..32f,
            steps = 15,
            onChange = { BriefLook.setBarBottom(context, it) },
        )
        TextButton(onClick = { BriefLook.resetBar(context) }) { Text(stringResource(R.string.list_look_reset)) }
    }
}

/** Brief You: how the glass looks, with every part adjustable. Shown under the glass switch. */
@Composable
fun GlassCustomSections() {
    val context = LocalContext.current
    me.ash.reader.brief.ui.glass.BriefGlass.init(context)
    val g = me.ash.reader.brief.ui.glass.BriefGlass
    // Lede: presets, then the sliders (each with its own icon), then where the glass shows.
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.glass_customise))
    Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        val current = g.currentPreset()
        me.ash.reader.brief.ui.glass.BriefGlass.Preset.entries.forEach { p ->
            androidx.compose.material3.FilterChip(selected = current == p, onClick = { g.apply(context, p) }, label = { Text(p.label) })
        }
    }
    Spacer(Modifier.size(8.dp))
    // Lede: the sliders are folded under "Fine-tune"; most people pick a preset and stop there.
    var fineTune by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    SettingGroup {
        SettingItem(
            title = "Fine-tune",
            desc = "Blur, frost, tint and colour strength",
            icon = Icons.Outlined.Tune,
            onClick = { fineTune = !fineTune },
        ) { Icon(if (fineTune) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null) }
    }
    if (fineTune) Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        LookSlider(Icons.Outlined.BlurOn, stringResource(R.string.glass_blur), g.blurDp(), 0f..30f, 29, { g.setBlur(context, it) })
        Spacer(Modifier.size(2.dp))
        LookSlider(Icons.Outlined.AcUnit, stringResource(R.string.glass_frost), g.frostPct(), 0f..80f, 15, { g.setFrost(context, it) }, unit = "%")
        Spacer(Modifier.size(2.dp))
        LookSlider(Icons.Outlined.Colorize, stringResource(R.string.glass_tint), g.tintPct(), 0f..80f, 15, { g.setTint(context, it) }, unit = "%")
        Spacer(Modifier.size(2.dp))
        LookSlider(Icons.Outlined.Contrast, stringResource(R.string.glass_saturation), g.saturationPct(), 50f..250f, 19, { g.setSaturation(context, it) }, unit = "%")
    }
    Spacer(Modifier.size(12.dp)) // Lede: Fine-tune and the switches are separate cards
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.glass_refraction),
            icon = Icons.Outlined.Lens,
            desc = stringResource(R.string.glass_refraction_desc) + if (BriefStyle.design == DesignStyle.Classic) " (best on Expressive's rounded bar)" else "",
            onClick = { g.setRefraction(context, !g.refractionOn()) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.refractionOn()) { g.setRefraction(context, !g.refractionOn()) } }
        SettingItem(
            title = stringResource(R.string.glass_outline),
            icon = Icons.Outlined.BorderOuter,
            desc = stringResource(R.string.glass_outline_desc),
            onClick = { g.setOutline(context, !g.outlineOn()) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.outlineOn()) { g.setOutline(context, !g.outlineOn()) } }
    }
    Spacer(Modifier.size(16.dp))
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Where the glass shows")
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.glass_reading),
            desc = stringResource(R.string.glass_reading_desc),
            onClick = { g.setReadingGlass(context, !g.readingGlass) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.readingGlass) { g.setReadingGlass(context, !g.readingGlass) } }
    }
    TextButton(modifier = Modifier.padding(horizontal = 16.dp), onClick = { g.reset(context) }) { Text(stringResource(R.string.list_look_reset)) }
}

/**
 * Lede: a choice made with a slider, in the same joined-card design as [LookSlider]: icon, name, the
 * chosen option in a pill, then a slider that stops once per option.
 */
@Composable
fun LookChoiceSlider(icon: ImageVector, label: String, options: List<String>, index: Int, caption: String? = null, onIndex: (Int) -> Unit) {
    val i = index.coerceIn(0, options.lastIndex)
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(Corner.Card), color = lookCardColor(), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                    Text(options[i], style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                }
            }
            if (options.size > 1) {
                BriefSlider(
                    value = i.toFloat(),
                    onValueChange = { onIndex(it.roundToInt().coerceIn(0, options.lastIndex)) },
                    valueRange = 0f..options.lastIndex.toFloat(),
                    steps = (options.size - 2).coerceAtLeast(0),
                )
            } else Spacer(Modifier.height(8.dp))
            if (caption != null) Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
        }
    }
}

/**
 * Lede: the article display mode as three picture tiles (Text only, Magazine, Cards). Cards is
 * greyed out in Classic Material 3, which has no cards look. Pinching the list changes this too.
 */
@Composable
fun DisplayModeTiles() {
    val context = LocalContext.current
    BriefLook.init(context)
    val classic = BriefStyle.design == DesignStyle.Classic
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Article display mode")
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        ListMode.entries.forEach { mode ->
            val enabled = mode != ListMode.Cards || !classic
            val selected = BriefLook.mode == mode
            val c = MaterialTheme.colorScheme
            val border by androidx.compose.animation.animateColorAsState(if (selected) c.primary else c.outlineVariant, label = "mode")
            Surface(
                onClick = { if (enabled) BriefLook.setMode(context, mode) },
                enabled = enabled,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = if (selected) c.secondaryContainer else c.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, border),
                modifier = Modifier.weight(1f).then(if (enabled) Modifier else Modifier.alpha(0.4f)),
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ModeThumb(mode)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(mode.title), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    if (!enabled) Text("Expressive only", style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                }
            }
        }
    }
    Text(
        stringResource(BriefLook.mode.desc) + "  ·  Pinch the list with two fingers to change it there too.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ModeThumb(mode: ListMode) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().height(60.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        when (mode) {
            ListMode.Text -> repeat(4) { Box(Modifier.fillMaxWidth(if (it % 2 == 0) 1f else 0.7f).height(8.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f))) }
            ListMode.Magazine -> repeat(2) {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f)))
                        Box(Modifier.fillMaxWidth(0.6f).height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.3f)))
                    }
                    Box(Modifier.size(24.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp)).background(c.primary.copy(alpha = 0.6f)))
                }
            }
            ListMode.Cards -> {
                Box(Modifier.fillMaxWidth().height(34.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).background(c.primary.copy(alpha = 0.6f)))
                Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f)))
                Box(Modifier.fillMaxWidth(0.6f).height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.3f)))
            }
        }
    }
}
