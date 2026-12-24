package me.ash.reader.brief.ui.style

import me.ash.reader.brief.ui.selectedLookClip

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.outlined.ImageSearch

import androidx.compose.material.icons.outlined.RadioButtonChecked

import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode

import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewHeadline

import androidx.compose.material.icons.outlined.SwipeRight

import androidx.compose.material.icons.outlined.Visibility

import androidx.compose.material.icons.outlined.WbSunny

import androidx.compose.material.icons.outlined.Grain

import androidx.compose.material.icons.outlined.WaterDrop

import androidx.compose.material.icons.outlined.Diamond

import androidx.compose.material.icons.outlined.Cloud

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
    // Lede: Feeder's "Enhance thumbnails from article metadata".
    var findPictures by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(me.ash.reader.brief.media.PictureFinder.enabled(context)) }
    SettingGroup {
        SettingItem(
            title = "Find missing pictures",
            icon = Icons.Outlined.ImageSearch,
            desc = "For articles whose feed sends no picture, use the one the article's page shares. After each refresh, on Wi-Fi only",
            onClick = { findPictures = !findPictures; me.ash.reader.brief.media.PictureFinder.setEnabled(context, findPictures) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = findPictures) { findPictures = !findPictures; me.ash.reader.brief.media.PictureFinder.setEnabled(context, findPictures) } }
    }
    Spacer(Modifier.size(8.dp))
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
        SettingItem( // Lede
            title = stringResource(R.string.list_look_image_left),
            desc = stringResource(R.string.list_look_image_left_desc),
            onClick = { BriefLook.setImageLeft(context, !BriefLook.imageLeft) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = BriefLook.imageLeft) { BriefLook.setImageLeft(context, !BriefLook.imageLeft) } }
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

/**
 * Lede: one compact slider row: icon, name, the slider, then the value (tap it to type a number).
 * Drawn in the current look: Classic as a plain row on the page, Expressive as a tonal card,
 * glass as a frosted card with a light rim, e-ink with no fill and a hairline under it.
 */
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
    var typing by remember { mutableStateOf(false) }
    val colours = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val glass = !paper && BriefStyle.glass
    val classic = BriefStyle.design == DesignStyle.Classic
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (classic) 12.dp else Corner.Card)
    val dark = colours.surface.luminance() < 0.5f
    val frame = when {
        paper -> Modifier.drawBehind {
            drawLine(colours.onSurface.copy(alpha = 0.45f), androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 1.dp.toPx())
        }
        glass -> Modifier.clip(shape).background(colours.surfaceContainerHigh.copy(alpha = 0.55f))
            .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = if (dark) 0.10f else 0.45f), shape)
        classic -> Modifier
        else -> Modifier.clip(shape).background(lookCardColor())
    }
    val shown = format?.invoke(current) ?: "${current.roundToInt()} $unit"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Lede: a small gap between rows, so cards don't touch
        modifier = Modifier.padding(vertical = 5.dp).fillMaxWidth().then(frame).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), // Lede (owner, 7 Dec): roomier
    ) {
        if (paper) {
            Icon(icon, contentDescription = null, tint = colours.onSurface, modifier = Modifier.size(18.dp))
        } else {
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(colours.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = colours.onSecondaryContainer, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.width(104.dp),
        )
        Spacer(Modifier.width(8.dp))
        BriefSlider(
            value = current.coerceIn(range.start, range.endInclusive),
            onValueChange = {
                current = it
                onChange(it)
            },
            valueRange = range,
            steps = steps,
            modifier = Modifier.weight(1f),
        )
        Text(
            shown,
            style = MaterialTheme.typography.labelLarge,
            color = if (paper) colours.onSurface else colours.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier
                .widthIn(min = 52.dp)
                .clip(CircleShape)
                .clickable { typing = true }
                .padding(horizontal = 8.dp, vertical = 10.dp),
        )
    }
    if (typing) {
        val stepSize = (range.endInclusive - range.start) / (steps + 1).coerceAtLeast(1)
        me.ash.reader.brief.ui.NumberSheet(
            title = label,
            value = current,
            range = range,
            step = stepSize,
            default = value,
            suffix = if (format == null) " $unit" else "",
            decimals = if (format == null && stepSize >= 1f) 0 else 1,
            onSave = {
                current = it
                onChange(it)
            },
            onDismiss = { typing = false },
        )
    }
}

/** Brief You: the bottom bar's thickness, its distance from the sides, and its distance from the bottom. */
@Composable
fun BottomBarSections(extra: @Composable () -> Unit = {}) {
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = stringResource(R.string.bottom_bar))
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        extra()
        BottomBarMeasures()
    }
}

/**
 * Lede (owner, 22 Dec): the three sliders on their own, for the Bar & buttons page's Size and spacing
 * fold, which lost them when the page was rebuilt on 21 Dec. [more] sits between them and Reset.
 */
@Composable
fun BottomBarMeasures(more: @Composable () -> Unit = {}) {
    val context = LocalContext.current
    BriefLook.init(context)
    val labels =
        me.ash.reader.infrastructure.preference.LocalFlowFilterBarStyle.current.value !=
            me.ash.reader.infrastructure.preference.FlowFilterBarStylePreference.Icon.value
    LookSlider(
        icon = Icons.Outlined.Height,
        label = stringResource(R.string.bottom_bar_thickness),
        value = if (BriefLook.compactBar) me.ash.reader.brief.ui.compactBarHeight() else BriefLook.barHeightDp(labels),
        range = if (BriefLook.compactBar) 48f..80f else (if (labels) BriefLook.MIN_LABEL_BAR else 48f)..100f,
        steps = 25,
        onChange = { BriefLook.setBarHeight(context, it) },
    )
    Spacer(Modifier.size(2.dp))
    // Classic's bar always runs edge to edge, so it has no side distance to set.
    // Lede: the compact bar is only as wide as its tabs, so it has no side distance either.
    if (BriefStyle.design != DesignStyle.Classic && !BriefLook.compactBar) {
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
    more()
    TextButton(onClick = { BriefLook.resetBar(context) }) { Text(stringResource(R.string.list_look_reset)) }
}

/**
 * Lede: how the glass looks, shown under the glass switch: a live preview, four looks (My Reader's Soft,
 * Frosted and Crystal, SimpMusic's Liquid), the sliders folded under Fine-tune, then where the glass shows.
 */
@Composable
fun GlassCustomSections() {
    val context = LocalContext.current
    me.ash.reader.brief.ui.glass.BriefGlass.init(context)
    val g = me.ash.reader.brief.ui.glass.BriefGlass
    // Lede (owner, 6 Dec evening): the preview is pinned at the top of the page; the four looks are one
    // slider, with their icons and a line saying what the chosen one is.
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Look")
    GlassLookSlider()
    Spacer(Modifier.size(12.dp))
    // The sliders are folded under "Fine-tune"; most people pick a look and stop there.
    var fineTune by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    SettingGroup {
        SettingItem(
            title = "Fine-tune",
            desc = "Blur, frost, tint, colour, grain, shine and rim",
            icon = Icons.Outlined.Tune,
            onClick = { fineTune = !fineTune },
        ) { Icon(if (fineTune) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null) }
        if (fineTune) {
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.BlurOn, stringResource(R.string.glass_blur), g.blurDp(), 0f..30f, 29, { g.setBlur(context, it) })
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.AcUnit, stringResource(R.string.glass_frost), g.frostPct(), 0f..80f, 15, { g.setFrost(context, it) }, unit = "%")
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.Colorize, stringResource(R.string.glass_tint), g.tintPct(), 0f..80f, 15, { g.setTint(context, it) }, unit = "%")
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.Contrast, stringResource(R.string.glass_saturation), g.saturationPct(), 50f..250f, 19, { g.setSaturation(context, it) }, unit = "%")
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.Grain, "Grain", g.grainPct(), 0f..30f, 14, { g.setGrain(context, it) }, unit = "%")
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.WbSunny, "Shine", g.shinePct(), 0f..40f, 19, { g.setShine(context, it) }, unit = "%")
            Spacer(Modifier.size(2.dp))
            LookSlider(Icons.Outlined.BorderOuter, "Rim", g.rimPct(), 0f..100f, 19, { g.setRim(context, it) }, unit = "%")
        }
    }
    Spacer(Modifier.size(12.dp))
    SettingGroup {
        SettingItem(
            title = stringResource(R.string.glass_refraction),
            icon = Icons.Outlined.Lens,
            desc = stringResource(R.string.glass_refraction_desc) + if (BriefStyle.design == DesignStyle.Classic) " (best on Expressive's rounded bar)" else "",
            onClick = { g.setRefraction(context, !g.refractionOn()) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.refractionOn()) { g.setRefraction(context, !g.refractionOn()) } }
        SettingItem(
            title = "Stay readable",
            icon = Icons.Outlined.Visibility,
            desc = "Over the article, the glass turns a little more solid so its icons stay easy to see",
            onClick = { g.setReadable(context, !g.readable) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.readable) { g.setReadable(context, !g.readable) } }
    }
    Spacer(Modifier.size(16.dp))
    // Lede (owner, 6 Dec evening): Sliding tabs moved to Advanced settings → Motion.
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Where the glass shows")
    SettingGroup {
        SettingItem(
            title = "Bottom bar",
            icon = Icons.Outlined.ViewDay,
            desc = "On the feeds and article lists",
            onClick = { g.setBarGlass(context, !g.barGlass) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.barGlass) { g.setBarGlass(context, !g.barGlass) } }
        SettingItem(
            title = stringResource(R.string.glass_reading),
            icon = Icons.AutoMirrored.Outlined.ChromeReaderMode,
            desc = stringResource(R.string.glass_reading_desc),
            onClick = { g.setReadingGlass(context, !g.readingGlass) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.readingGlass) { g.setReadingGlass(context, !g.readingGlass) } }
        SettingItem(
            title = "Floating buttons",
            icon = Icons.Outlined.RadioButtonChecked,
            desc = "Mark as read, AI gist and Triage",
            onClick = { g.setFabGlass(context, !g.fabGlass) },
        ) { me.ash.reader.ui.component.base.RYSwitch(activated = g.fabGlass) { g.setFabGlass(context, !g.fabGlass) } }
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
    // Lede (owner, 9 Dec): hold the words "Article display mode" for uneven layouts, mixed folders and the inline "more"
    val listsOpen = me.ash.reader.brief.ui.rememberHoldOpen(listOf("\"more\" at the end of a story's text", "Uneven layouts", "Folders show each feed's own look"))
    me.ash.reader.brief.ui.RevealSubtitle("Article display mode", open = listsOpen.value, onToggle = { listsOpen.value = !listsOpen.value })
    // Lede: eight layouts, four to a row.
    ListMode.entries.chunked(4).forEach { rowModes ->
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        rowModes.forEach { mode ->
            val enabled = mode != ListMode.Cards || !classic
            val selected = BriefLook.mode == mode
            val c = MaterialTheme.colorScheme
            val border = me.ash.reader.brief.ui.SelectedLook.ring(selected) // Lede (owner, 9 Dec): the shared selected look
            Surface(
                onClick = { if (enabled) BriefLook.setMode(context, mode) },
                enabled = enabled,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = if (selected) me.ash.reader.brief.ui.SelectedLook.fill(true) else c.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, border),
                modifier = Modifier.weight(1f).then(if (enabled) Modifier else Modifier.alpha(0.4f)),
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ModeThumb(mode)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(mode.title), style = MaterialTheme.typography.labelMedium.copy(fontWeight = me.ash.reader.brief.ui.SelectedLook.weight(selected)), maxLines = 1)
                    if (!enabled) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_expressive_only), style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
                }
            }
        }
    }
    } // Lede: rows of four
    Text(
        stringResource(BriefLook.mode.desc) + "  ·  Pinch the list with two fingers to change it there too.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
    Spacer(Modifier.height(16.dp))
    me.ash.reader.brief.ui.HoldOptions(listsOpen.value, "Layouts") { ListHoldOptions() }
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
            ListMode.Headlines -> repeat(5) { Box(Modifier.fillMaxWidth(if (it % 2 == 0) 0.9f else 0.75f).height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f))) }
            ListMode.Social -> repeat(2) {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.6f)))
                    Column(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f)))
                        Box(Modifier.fillMaxWidth(0.8f).height(6.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.3f)))
                    }
                }
            }
            ListMode.Audio -> repeat(2) {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp)).background(c.primary.copy(alpha = 0.4f)))
                    Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f)))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(c.primary))
                }
            }
            ListMode.Video -> {
                Box(Modifier.fillMaxWidth().height(40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).background(c.primary.copy(alpha = 0.6f)))
                Box(Modifier.fillMaxWidth(0.8f).height(7.dp).clip(CircleShape).background(c.onSurfaceVariant.copy(alpha = 0.5f)))
            }
            ListMode.Pictures -> repeat(2) {
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                    repeat(2) { Box(Modifier.weight(1f).height(26.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp)).background(c.primary.copy(alpha = 0.5f))) }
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


/** Lede (owner, 6 Dec evening): Soft · Frosted · Crystal · Liquid as one slider with icons and a line under it. */
@Composable
fun GlassLookSlider() {
    val context = LocalContext.current
    val g = me.ash.reader.brief.ui.glass.BriefGlass
    val looks = me.ash.reader.brief.ui.glass.BriefGlass.Look.entries
    val current = g.currentLook()
    var pos by androidx.compose.runtime.remember(current) { androidx.compose.runtime.mutableFloatStateOf((current?.ordinal ?: 1).toFloat()) }
    var dragged by androidx.compose.runtime.remember(current) { androidx.compose.runtime.mutableStateOf(false) }
    val shown = looks[pos.roundToInt().coerceIn(0, looks.lastIndex)]
    fun iconOf(look: me.ash.reader.brief.ui.glass.BriefGlass.Look) = when (look) {
        me.ash.reader.brief.ui.glass.BriefGlass.Look.Soft -> Icons.Outlined.Cloud
        me.ash.reader.brief.ui.glass.BriefGlass.Look.Frosted -> Icons.Outlined.AcUnit
        me.ash.reader.brief.ui.glass.BriefGlass.Look.Crystal -> Icons.Outlined.Diamond
        me.ash.reader.brief.ui.glass.BriefGlass.Look.Liquid -> Icons.Outlined.WaterDrop
    }
    SettingGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                looks.forEach { look ->
                    val on = current == look
                    Column(
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        modifier = Modifier.width(70.dp).selectedLookClip(on, androidx.compose.foundation.shape.RoundedCornerShape(14.dp), hairline = false).clickable { g.apply(context, look) }.padding(vertical = 8.dp), // Lede (owner, 9 Dec): the shared selected look
                    ) {
                        Icon(iconOf(look), contentDescription = null, tint = if (on) me.ash.reader.brief.ui.SelectedLook.content(true) else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(look.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = me.ash.reader.brief.ui.SelectedLook.weight(on)), color = me.ash.reader.brief.ui.SelectedLook.content(on))
                    }
                }
            }
            me.ash.reader.brief.ui.BriefSlider( // Lede (7 Dec): the app's own slider, per design
                value = pos,
                onValueChange = { pos = it; dragged = true },
                onValueChangeFinished = { g.apply(context, looks[pos.roundToInt().coerceIn(0, looks.lastIndex)]) },
                valueRange = 0f..looks.lastIndex.toFloat(),
                steps = looks.size - 2,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            Text(
                if (current == null && !dragged) "Custom · your own Fine-tune settings. Slide to a look to start again from it."
                else shown.label + " · " + shown.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}


/**
 * Lede (owner, 6 Dec evening): List defaults' spacing as two tiles, and the picture sliders only for
 * the layouts that use them (Magazine, Cards, Video, Pictures); text size for all; Reset.
 */
@Composable
fun ListSpacingAndSliders() {
    val context = LocalContext.current
    BriefLook.init(context)
    me.ash.reader.brief.ui.LedeTileGrid(columns = 2, tiles = ListDensity.entries.map { d ->
        me.ash.reader.brief.ui.LedeTile(if (d == ListDensity.Comfortable) Icons.Outlined.ViewAgenda else Icons.Outlined.ViewHeadline, stringResource(d.title), on = BriefLook.density == d) { BriefLook.setDensity(context, d) }
    })
    Spacer(Modifier.size(6.dp))
    val usesPictures = BriefLook.mode in listOf(ListMode.Magazine, ListMode.Cards, ListMode.Video, ListMode.Pictures)
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        if (usesPictures) {
            LookSlider(icon = Icons.Outlined.PhotoSizeSelectLarge, label = stringResource(R.string.list_look_image_size), value = BriefLook.imageSize, range = 48f..140f, steps = 22, onChange = { BriefLook.setImageSize(context, it) })
            Spacer(Modifier.size(2.dp))
            LookSlider(icon = Icons.Outlined.RoundedCorner, label = stringResource(R.string.list_look_corners), value = BriefLook.corner, range = 0f..32f, steps = 15, onChange = { BriefLook.setCorner(context, it) })
            Spacer(Modifier.size(2.dp))
        }
        LookSlider(icon = Icons.Outlined.TextFields, label = stringResource(R.string.list_look_text_size), value = BriefLook.listFontPct, range = 80f..140f, steps = 11, onChange = { BriefLook.setListFontPct(context, it) }, unit = "%")
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (!usesPictures) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_this_layout_has_no_picture_settings), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp).weight(1f))
            else Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                BriefLook.setImageSize(context, BriefLook.IMAGE_DEFAULT)
                BriefLook.setCorner(context, BriefLook.CORNER_DEFAULT)
                BriefLook.setListFontPct(context, 100f)
                BriefLook.setShortenTitles(context, false)
            }) { Text(stringResource(R.string.list_look_reset)) }
        }
    }
}
