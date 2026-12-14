package me.ash.reader.brief.ui.style

import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.ignoresSchemeStyle
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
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

/** Colour mood (was Colour scheme style): one row (like Basic fonts) that opens the list of styles. */
@Composable
fun SchemeStyleItem() {
    val context = LocalContext.current
    BriefStyle.init(context)
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Lede (9 Dec): previews come from the colour you picked, as the app builds it (they had used the
    // primary the current style had already made, so names and dots did not match what you got).
    val source = me.ash.reader.brief.ui.currentThemeColorSource()
    me.ash.reader.brief.ui.SettingGroup {
        SettingItem(
            title = stringResource(R.string.color_scheme_style),
            desc = stringResource(BriefStyle.scheme.title),
            iconContent = { SchemePreview(BriefStyle.scheme, source, tile = 40.dp) }, // Lede (14 Dec): the same drawing as in the list
            onClick = { open = true },
        ) {}
    }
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

/**
 * Lede (owner, 13-14 Dec, Colour mood): a tile with the mood's two-tone drawing, in that mood's own colours (what it
 * makes of the current colour), no palette dots. A rounded square: 14 dp, Classic 6 dp, E-ink 2 dp. The list uses
 * 48 dp tiles; the Colour & style row a 40 dp one, like its neighbours.
 */
@Composable
private fun SchemePreview(option: SchemeStyle, source: me.ash.reader.brief.ui.ThemeColorSource, tile: androidx.compose.ui.unit.Dp = 48.dp) {
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminanceOf() < 0.5f
    val contrast = BriefStyle.contrast
    val scheme = androidx.compose.runtime.remember(option, source, dark, contrast) {
        me.ash.reader.brief.ui.previewColorScheme(context, source, dark, option.style, contrast.value)
    }
    val paper = BriefStyle.paper
    val corner = when {
        paper -> 2.dp
        BriefStyle.design == DesignStyle.Classic -> 6.dp
        else -> 14.dp
    }
    val page = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(corner)
    androidx.compose.foundation.layout.Box(
        Modifier.size(tile).clip(shape)
            .then(if (paper) Modifier.background(page).border(1.dp, ink, shape) else Modifier.background(scheme.primaryContainer)),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        val colours = if (paper) MoodColours(ink, ink, ink.copy(alpha = 0.7f), page, ink, page, ink = true)
        else MoodColours(scheme.primary, scheme.tertiary, scheme.onSurfaceVariant, Color.White, if (dark) scheme.onSurface else Color(0xFF1B1B1B), if (dark) Color(0xFF1B1B1B) else Color.White)
        // Lede (owner, 14 Dec, pick C): the tile stays filled like its neighbours (Glass, Fonts), and the drawing
        // sits on a pale disc with a white rim, so the symbol reads clearly in every colour and at night.
        if (!paper) {
            val disc = if (dark) androidx.compose.ui.graphics.lerp(scheme.primaryContainer, Color.White, 0.82f) else Color.White.copy(alpha = 0.86f)
            androidx.compose.foundation.layout.Box(
                Modifier.size(tile * 0.8f).clip(androidx.compose.foundation.shape.CircleShape).background(disc)
                    .border(1.5.dp, Color.White, androidx.compose.foundation.shape.CircleShape),
            )
        }
        MoodIcon(option, if (paper || !dark) colours else MoodColours(scheme.inversePrimary, scheme.tertiaryContainer, Color(0xFF5A5A5A), Color.White, Color(0xFF1B1B1B), Color.White), Modifier.size(tile * (if (paper) 0.78f else 0.66f)))
    }
}

/** The colours a Colour mood drawing uses; [ink] true on E-ink, where the fixed hues become ink too. */
private class MoodColours(
    val p: Color, val a: Color, val line: Color, val white: Color, val dark: Color, val light: Color, val ink: Boolean = false,
)

private fun moodPath(d: String): androidx.compose.ui.graphics.Path =
    androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath()

private val MoodPaths by lazy {
    mapOf(
        "dropper" to moodPath("M27 8l5 5-12 12-6 1 1-6z"),
        "spark" to moodPath("M20 9l2.4 7.6L30 19l-7.6 2.4L20 29l-2.4-7.6L10 19l7.6-2.4z"),
        "pin1" to moodPath("M20 20L20 4A16 16 0 0 1 35.2 24.9z"),
        "pin2" to moodPath("M20 20L35.2 24.9A16 16 0 0 1 5.9 28z"),
        "pin3" to moodPath("M20 20L5.9 28A16 16 0 0 1 20 4z"),
        "roller" to moodPath("M27 12h4v7H18v5"),
        "q1" to moodPath("M20 20V4A16 16 0 0 1 36 20z"),
        "q2" to moodPath("M20 20h16A16 16 0 0 1 20 36z"),
        "q3" to moodPath("M20 20v16A16 16 0 0 1 4 20z"),
        "q4" to moodPath("M20 20H4A16 16 0 0 1 20 4z"),
        "half" to moodPath("M20 4a16 16 0 0 1 0 32z"),
    )
}

/**
 * Lede (owner's picks, 14 Dec): the nine Colour mood drawings on a 40-unit grid, scaled to [modifier]'s size.
 * Playful and Medley keep fixed hues (they are about many colours); the rest use the mood's own colours.
 */
@Composable
private fun MoodIcon(option: SchemeStyle, c: MoodColours, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val s = size.minDimension / 40f
        fun hue(v: Long) = if (c.ink) c.p else Color(v)
        fun o(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(x, y)
        withTransform({ scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) }) {
            val round = androidx.compose.ui.graphics.StrokeCap.Round
            when (option) {
                SchemeStyle.TonalSpot -> {
                    drawCircle(c.p, 8f, o(15f, 20f))
                    drawCircle(c.a, 8f, o(25f, 20f), alpha = 0.75f)
                }
                SchemeStyle.Fidelity -> {
                    drawPath(MoodPaths.getValue("dropper"), c.p)
                    drawLine(c.white, o(26f, 9f), o(31f, 14f), 1.6f)
                    drawCircle(c.p, 4f, o(12.5f, 29.5f))
                }
                SchemeStyle.Neutral -> {
                    drawLine(c.line.copy(alpha = 0.45f), o(8f, 15f), o(32f, 15f), 2.6f, round)
                    drawLine(c.line.copy(alpha = 0.45f), o(11f, 21f), o(29f, 21f), 2.6f, round)
                    drawLine(c.line.copy(alpha = 0.45f), o(14f, 27f), o(26f, 27f), 2.6f, round)
                    drawCircle(c.p, 3f, o(31f, 27f))
                }
                SchemeStyle.Vibrant -> {
                    drawCircle(c.p, 16f, o(20f, 20f))
                    drawPath(MoodPaths.getValue("spark"), c.white)
                }
                SchemeStyle.Expressive -> {
                    drawPath(MoodPaths.getValue("pin1"), hue(0xFFA63DB8))
                    drawPath(MoodPaths.getValue("pin2"), if (c.ink) c.p.copy(alpha = 0.6f) else Color(0xFFF29A4A))
                    drawPath(MoodPaths.getValue("pin3"), if (c.ink) c.p.copy(alpha = 0.3f) else Color(0xFF3DB8A6))
                    drawCircle(c.white, 4.5f, o(20f, 20f))
                }
                SchemeStyle.Content -> {
                    drawRoundRect(c.p, o(7f, 8f), androidx.compose.ui.geometry.Size(20f, 8f), androidx.compose.ui.geometry.CornerRadius(3f))
                    drawPath(MoodPaths.getValue("roller"), c.line, style = androidx.compose.ui.graphics.drawscope.Stroke(2f, cap = round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    drawRoundRect(c.line, o(15.5f, 24f), androidx.compose.ui.geometry.Size(5f, 9f), androidx.compose.ui.geometry.CornerRadius(2f))
                }
                SchemeStyle.Rainbow -> {
                    drawRoundRect(c.white, o(8f, 7f), androidx.compose.ui.geometry.Size(24f, 26f), androidx.compose.ui.geometry.CornerRadius(4f))
                    drawRoundRect(c.line.copy(alpha = 0.35f), o(8f, 7f), androidx.compose.ui.geometry.Size(24f, 26f), androidx.compose.ui.geometry.CornerRadius(4f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f))
                    drawLine(c.line.copy(alpha = 0.35f), o(12f, 13f), o(24f, 13f), 2f, round)
                    drawLine(c.line.copy(alpha = 0.35f), o(12f, 18f), o(21f, 18f), 2f, round)
                    drawRoundRect(c.a, o(12f, 24f), androidx.compose.ui.geometry.Size(12f, 5f), androidx.compose.ui.geometry.CornerRadius(2.5f))
                }
                SchemeStyle.FruitSalad -> {
                    drawPath(MoodPaths.getValue("q1"), hue(0xFF3D6FD9))
                    drawPath(MoodPaths.getValue("q2"), if (c.ink) c.p.copy(alpha = 0.7f) else Color(0xFF3DA86B))
                    drawPath(MoodPaths.getValue("q3"), if (c.ink) c.p.copy(alpha = 0.45f) else Color(0xFFF2B33D))
                    drawPath(MoodPaths.getValue("q4"), if (c.ink) c.p.copy(alpha = 0.25f) else Color(0xFFE0567A))
                }
                SchemeStyle.Monochrome -> {
                    drawCircle(c.light, 16f, o(20f, 20f))
                    drawPath(MoodPaths.getValue("half"), c.dark)
                    drawCircle(c.dark, 16f, o(20f, 20f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                }
            }
        }
    }
}
