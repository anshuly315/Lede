package me.ash.reader.brief.ui.style

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import me.ash.reader.brief.ui.selectedLook

import androidx.compose.foundation.verticalScroll
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import me.ash.reader.brief.ui.holdToReveal
import me.ash.reader.brief.motion.holdHint
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.draw.clip
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import me.ash.reader.infrastructure.preference.CustomPrimaryColorPreference
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.infrastructure.preference.ThemeIndexPreference
import me.ash.reader.brief.ui.LEDE_COLOUR
import me.ash.reader.brief.ui.isLedeColour
import me.ash.reader.brief.ui.ColourLook
import me.ash.reader.brief.ui.colourLook
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.theme.palette.TonalPalettes
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import me.ash.reader.brief.search.SettingsSearch
import me.ash.reader.brief.ui.BriefSlider
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.RevealSubtitle
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.foldsOpen
import me.ash.reader.infrastructure.preference.LocalDarkTheme

// Lede (owner, 6 Dec evening): Indigo is back, so the open card has 15 tiles in 3 rows of 5.
internal val LedeNamedColours = listOf(
    "Indigo" to "3F51B5", "Blue" to "2196F3", "Purple" to "9C27B0", "Pink" to "E91E63", "Red" to "F44336",
    "Orange" to "FF9800", "Yellow" to "FFEB3B", "Lime" to "CDDC39", "Green" to "4CAF50", "Cyan" to "00BCD4",
)

/**
 * Lede (owner, 6 Dec evening): all the colours in one card (a card behind them in Expressive, none in
 * Classic). Closed: Lede, Blend 1–3 (from the wallpaper) (each a mix of its wallpaper palette's three colours, like the
 * Lede tile) and More. Open: 3 rows of 5: the first row with Custom in More's place, then the ten
 * fixed colours. Without wallpaper colours (Android 11 and older), Indigo, Blue and Purple take
 * their places.
 */
@Composable
fun ColourCard(wallpaper: List<TonalPalettes>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeIndex = LocalThemeIndex.current
    val custom = LocalCustomPrimaryColor.current
    val chosenNamed = LedeNamedColours.firstOrNull { themeIndex == 4 && custom.equals(it.second, ignoreCase = true) }
    val ledeSelected = themeIndex == 4 && custom.isLedeColour()
    val chosenLook = if (themeIndex == 4) custom.colourLook() else null // Lede (12 Dec)
    // Lede (owner, 21 Dec, note 4, board 1 C): Blend 4, the wallpaper's second and third colours mixed (Android gives
    // only three, so it is kept as a picked colour and needs no new theme). Without three, the first one's third tone.
    val walls = wallpaper.take(3)
    val blend4 = when {
        walls.size >= 3 -> androidx.compose.ui.graphics.lerp(walls[1] primary 40, walls[2] primary 40, 0.5f)
        walls.isNotEmpty() -> walls[0] tertiary 40
        else -> null
    }
    val blend4Hex = blend4?.let { String.format("%06X", it.toArgb() and 0xFFFFFF) }
    val blend4Selected = themeIndex == 4 && blend4Hex != null && custom.equals(blend4Hex, ignoreCase = true)
    val customSelected = themeIndex == 4 && chosenNamed == null && !ledeSelected && chosenLook == null && !blend4Selected
    var customSheet by remember { mutableStateOf(false) }
    // Lede (owner, 9 Dec): hold the card to show the colour scheme style and contrast (they were in Advanced).
    var extrasShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val schemeTitle = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.color_scheme_style)
    val contrastTitle = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.contrast_level)
    val searched = SettingsSearch.target
    LaunchedEffect(searched) { if (searched == schemeTitle || searched == contrastTitle) extrasShown = true }
    fun pickNamed(hex: String) { CustomPrimaryColorPreference.put(context, scope, hex); ThemeIndexPreference.put(context, scope, 4) }

    val expressive = BriefStyle.design == DesignStyle.Expressive
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill()
    // Lede (owner, 21 Dec, note 4): the card folds again; folded it shows the colour in use. Remembered.
    // Lede (owner, 26 Dec: "the colors row is collapsed by default"): it starts folded; opened or folded by hand, it stays so.
    val foldPrefs = remember { context.ledePrefs("lede_colour_card") }
    var open by remember { mutableStateOf(foldPrefs.getBoolean("open", false)) }
    fun setOpen(v: Boolean) { open = v; foldPrefs.edit().putBoolean("open", v).apply() }
    val inUse = when {
        ledeSelected -> "Lede"
        themeIndex in 5..7 -> "Blend ${themeIndex - 4}"
        blend4Selected -> "Blend 4"
        chosenNamed != null -> chosenNamed.first
        chosenLook != null -> chosenLook.label
        customSelected -> "Custom"
        else -> "Colour"
    }
    // Lede (owner, 9 Dec): hold the word "Colour" (a dotted pill) for the scheme style and contrast.
    RevealSubtitle("Colour", open = extrasShown, onToggle = { extrasShown = !extrasShown })
    Surface(
        color = if (expressive) fill else Color.Transparent,
        border = if (expressive) border else null,
        shape = RoundedCornerShape(Corner.Card),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 10.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // the fold line: the colour in use, and a chevron; tap to fold or open
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = if (open) "Fold" else "Open") { setOpen(!open) }.foldsOpen(open) { setOpen(!open) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Owner, 21 Dec: folded, the dot was always the plain accent colour, so a blend, a day/night look or Lede's
                // own three colours didn't read as what was picked. It is now the chosen tile's own drawing.
                val useLook = chosenLook
                val useThree = when {
                    ledeSelected -> listOf(Color(0xFF0E244D), Color(0xFF2D7FF9), Color(0xFFF25200))
                    themeIndex in 5..7 -> walls.getOrNull(themeIndex - 5)?.let { listOf(it primary 40, it secondary 70, it tertiary 60) }
                    else -> null
                }
                val accent = MaterialTheme.colorScheme.primary
                Box(
                    Modifier.size(34.dp).selectedLook(true, CircleShape).padding(4.dp).clip(CircleShape).then(
                        when {
                            useThree != null -> Modifier.background(Brush.sweepGradient(0f to useThree[0], 0.33f to useThree[0], 0.33f to useThree[1], 0.66f to useThree[1], 0.66f to useThree[2], 1f to useThree[2]))
                            useLook != null -> Modifier.drawBehind {
                                val day = useLook.swatch; val night = useLook.twin.swatch
                                val (a, b) = if (ColourLook.dayRow.contains(useLook)) day to night else night to day
                                drawRect(a[0])
                                drawPath(Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, b[0])
                                drawCircle(a[2], radius = size.minDimension * .11f, center = Offset(size.width * .32f, size.height * .32f))
                                drawCircle(b[2], radius = size.minDimension * .11f, center = Offset(size.width * .68f, size.height * .68f))
                            }
                            else -> Modifier.background(chosenNamed?.second?.let { hexColour(it) } ?: accent)
                        }
                    ),
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(if (open) "In use" else "In use · tap to change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (useLook != null) "$inUse · day and night" else inUse, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (open) {
            // Lede (owner, 19 Dec, colour mock-up): three short rows, nothing to open. Row one: Lede, the wallpaper blends
            // (or the first fixed colours) and Custom.
            Row {
                Swatch("Lede", ledeSelected, Modifier.weight(1f), lede = true) {
                    CustomPrimaryColorPreference.put(context, scope, LEDE_COLOUR); ThemeIndexPreference.put(context, scope, 4)
                }
                if (walls.isNotEmpty()) {
                    walls.forEachIndexed { i, p ->
                        Swatch("Blend ${i + 1}" /* Lede (owner, 7 Dec): one name for the three wallpaper mixes */, themeIndex == 5 + i, Modifier.weight(1f), mix = listOf(p primary 40, p secondary 70, p tertiary 60)) {
                            ThemeIndexPreference.put(context, scope, 5 + i)
                        }
                    }
                    repeat(3 - walls.size) { Spacer(Modifier.weight(1f)) }
                    if (blend4 != null && blend4Hex != null) {
                        val mix4 = if (walls.size >= 3) listOf(walls[1] primary 40, blend4, walls[2] primary 40) else listOf(walls[0] tertiary 30, blend4, walls[0] tertiary 70)
                        Swatch("Blend 4", blend4Selected, Modifier.weight(1f), mix = mix4) { pickNamed(blend4Hex) }
                    } else Spacer(Modifier.weight(1f))
                } else {
                    LedeNamedColours.take(4).forEach { (name, hex) ->
                        Swatch(name, chosenNamed?.second == hex, Modifier.weight(1f), colour = hexColour(hex)) { pickNamed(hex) }
                    }
                }
            }
            // Row two: the five looks, one circle per day/night pair. A tap picks the pair; Theme mode decides which half
            // shows (the half matching what the app shows now is stored), so picking a look never changes Theme mode.
            val darkNow = LocalDarkTheme.current.isDarkTheme()
            Row {
                ColourLook.dayRow.forEach { day ->
                    val night = day.twin
                    Swatch(day.label, chosenLook == day || chosenLook == night, Modifier.weight(1f), split = day.swatch to night.swatch) {
                        val look = if (darkNow) night else day
                        CustomPrimaryColorPreference.put(context, scope, look.key); ThemeIndexPreference.put(context, scope, 4)
                        context.ledePrefs("lede_look_pairs").edit().putBoolean("done", true).apply()
                    }
                }
            }
            // Row three: the fixed colours as one strip of small dots, no names; the chosen one's name at the strip's end.
            // Lede (owner, 21 Dec, note 4): spread across the card, with Custom as the last circle.
            val rest = if (walls.isNotEmpty()) LedeNamedColours else LedeNamedColours.drop(4)
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                rest.forEach { (name, hex) ->
                    val on = chosenNamed?.second == hex
                    Box(
                        Modifier.size(26.dp)
                            .then(if (on) Modifier.selectedLook(true, CircleShape).padding(3.dp) else Modifier)
                            .clip(CircleShape)
                            .background(hexColour(hex) ?: Color.Gray)
                            .semantics { contentDescription = name }
                            .selectable(on, role = Role.RadioButton) { pickNamed(hex) },
                    )
                }
                Box(
                    Modifier.size(26.dp)
                        .then(if (customSelected) Modifier.selectedLook(true, CircleShape).padding(3.dp) else Modifier)
                        .clip(CircleShape)
                        .then(
                            if (customSelected) Modifier.background(hexColour(custom) ?: Color.Gray)
                            else Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        .semantics { contentDescription = "Custom colour" }
                        .selectable(customSelected, role = Role.RadioButton) { customSheet = true },
                    contentAlignment = Alignment.Center,
                ) { if (!customSelected) Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            }
        }
    }
    androidx.compose.animation.AnimatedVisibility(visible = extrasShown) {
        Column {
            Spacer(Modifier.height(12.dp))
            SchemeStyleItem()
            Spacer(Modifier.height(8.dp))
            ContrastSlider()
        }
    }
    if (customSheet) CustomColourSheet(start = if (customSelected) hexColour(custom) ?: Color(0xFF2E7D6E) else Color(0xFF2E7D6E), onDismiss = { customSheet = false }, onTry = { pickNamed(it) }) { hex ->
        pickNamed(hex)
        LedeRecentColours.add(context, hex)
        customSheet = false
    }
}

private fun hexColour(hex: String): Color? = runCatching { Color(0xFF000000 or hex.removePrefix("#").toLong(16)) }.getOrNull()

@Composable
private fun Swatch(
    name: String,
    selected: Boolean,
    modifier: Modifier,
    colour: Color? = null,
    mix: List<Color>? = null,
    lede: Boolean = false,
    icon: ImageVector? = null,
    split: Pair<List<Color>, List<Color>>? = null, // Lede (19 Dec): a day/night pair, the day page over the night page
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val three = when {
            lede -> listOf(Color(0xFF0E244D), Color(0xFF2D7FF9), Color(0xFFF25200))
            mix != null -> mix
            else -> null
        }
        Box(
            Modifier.size(38.dp)
                // Lede (owner, 9 Dec): the shared selected look: soft halo, 2 dp ring (brief/ui/Selected.kt)
                .then(if (selected) Modifier.selectedLook(true, CircleShape).padding(4.dp) else Modifier)
                .clip(CircleShape)
                .then(
                    when {
                        split != null -> Modifier.drawBehind {
                            drawRect(split.first[0])
                            val night = Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                            drawPath(night, split.second[0])
                            // Each half's accent as a small dot, so pairs with the same pages still read apart.
                            drawCircle(split.first[2], radius = size.minDimension * .11f, center = Offset(size.width * .32f, size.height * .32f))
                            drawCircle(split.second[2], radius = size.minDimension * .11f, center = Offset(size.width * .68f, size.height * .68f))
                        }
                        three != null -> Modifier.background(Brush.sweepGradient(0f to three[0], 0.33f to three[0], 0.33f to three[1], 0.66f to three[1], 0.66f to three[2], 1f to three[2]))
                        colour != null -> Modifier.background(colour)
                        else -> Modifier.background(scheme.secondaryContainer)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null && colour == null) Icon(icon, null, modifier = Modifier.size(18.dp), tint = scheme.onSecondaryContainer)
            else if (selected && three == null) Icon(Icons.Outlined.Check, null, tint = if ((colour ?: Color.Black).luminanceSimple() > 0.6f) Color.Black else Color.White, modifier = Modifier.size(16.dp))
        }
        Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = SelectedLook.weight(selected), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp)) // Lede (25 Dec): in larger type a name was cut
    }
}

private fun Color.luminanceSimple(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Lede: the last three custom colours (prefs `lede_colours`). */
object LedeRecentColours {
    fun get(context: Context): List<String> =
        context.ledePrefs("lede_colours").getString("recent", "")!!.split(',').filter { it.length == 6 }
    fun add(context: Context, hex: String) {
        val list = (listOf(hex.uppercase()) + get(context).filterNot { it.equals(hex, ignoreCase = true) }).take(3)
        context.ledePrefs("lede_colours").edit().putString("recent", list.joinToString(",")).apply()
    }
}

/**
 * Lede (owner, 6 Dec evening): Custom colour: a colour wheel (hue around, strength outwards), a
 * brightness slider, the hex code, the last three custom colours, and Pick from a photo (choose a
 * photo, tap a spot on it).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColourSheet(start: Color, onDismiss: () -> Unit, onTry: (String) -> Unit = {}, onUse: (String) -> Unit) {
    val context = LocalContext.current
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(start.toArgb(), it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2].coerceAtLeast(0.2f)) }
    fun colour() = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    fun hexOf(c: Color) = String.format("%06X", c.toArgb() and 0xFFFFFF)
    var hexText by remember { mutableStateOf(hexOf(start)) }
    fun setFrom(c: Color) {
        val f = FloatArray(3); android.graphics.Color.colorToHSV(c.toArgb(), f)
        hue = f[0]; sat = f[1]; value = f[2].coerceAtLeast(0.05f); hexText = hexOf(c)
    }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photo = runCatching {
            context.contentResolver.openInputStream(uri)?.use { s ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeStream(s, null, opts)
            }
        }.getOrNull()
    }
    val recent = remember { LedeRecentColours.get(context) }
    // Lede (8 Dec): picking applied nothing until Use, and Use sat below the half-open sheet. The
    // sheet now opens fully and scrolls, and each colour you pick is tried on the app at once.
    LaunchedEffect(hue, sat, value) {
        kotlinx.coroutines.delay(300)
        if (hexOf(colour()) != hexOf(start)) onTry(hexOf(colour())) // not on opening, only once you pick
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_custom_colour), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            val bmp = photo
            if (bmp != null) {
                // Tap a spot on the photo to take its colour.
                var size by remember { mutableStateOf(IntSize.Zero) }
                Image(
                    bmp.asImageBitmap(), contentDescription = "Your photo: tap a spot to take its colour",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(16.dp))
                        .onSizeChanged { size = it }
                        .pointerInputTap { o ->
                            if (size.width > 0 && size.height > 0) {
                                val scale = min(size.width / bmp.width.toFloat(), size.height / bmp.height.toFloat())
                                val dx = (size.width - bmp.width * scale) / 2f; val dy = (size.height - bmp.height * scale) / 2f
                                val x = ((o.x - dx) / scale).toInt(); val y = ((o.y - dy) / scale).toInt()
                                if (x in 0 until bmp.width && y in 0 until bmp.height) setFrom(Color(bmp.getPixel(x, y)))
                            }
                        },
                )
                TextButton(onClick = { photo = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_back_to_the_colour_wheel)) }
            } else {
                ColourWheel(hue, sat, value, Modifier.size(200.dp)) { h, s -> hue = h; sat = s; hexText = hexOf(colour()) }
            }
            Spacer(Modifier.height(8.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_brightness), style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
            BriefSlider(value = value, onValueChange = { value = it; hexText = hexOf(colour()) }, valueRange = 0.15f..1f, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(colour()))
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { t ->
                        hexText = t.removePrefix("#").take(6).uppercase()
                        if (hexText.length == 6) hexColour(hexText)?.let { setFrom(it) }
                    },
                    prefix = { Text("#") },
                    singleLine = true,
                    label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_hex_code)) },
                    modifier = Modifier.weight(1f),
                )
                recent.forEach { hex ->
                    hexColour(hex)?.let { c -> Box(Modifier.size(32.dp).clip(CircleShape).background(c).clickable { setFrom(c) }) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_pick_from_a_photo))
                }
                Spacer(Modifier.weight(1f))
                Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { onUse(hexOf(colour())) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use)) }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun Modifier.pointerInputTap(onTap: (Offset) -> Unit): Modifier =
    this.pointerInput(Unit) { detectTapGestures(onTap = onTap) }

/** A hue (around) and strength (outwards) wheel at the given brightness; drag or tap to choose. */
@Composable
private fun ColourWheel(hue: Float, sat: Float, value: Float, modifier: Modifier, onPick: (Float, Float) -> Unit) {
    fun pick(o: Offset, w: Float) {
        val c = w / 2f
        val dx = o.x - c; val dy = o.y - c
        val r = (hypot(dx, dy) / c).coerceIn(0f, 1f)
        var h = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
        if (h < 0) h += 360f
        onPick(h, r)
    }
    var w by remember { mutableFloatStateOf(1f) }
    Canvas(
        modifier.aspectRatio(1f).onSizeChanged { w = it.width.toFloat() }
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { pick(it, size.width.toFloat()) }) { change, _ -> change.consume(); pick(change.position, size.width.toFloat()) }
            }
            .pointerInput("tap") { detectTapGestures { pick(it, size.width.toFloat()) } },
    ) {
        val r = size.minDimension / 2f
        val hues = (0..12).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 30f, 1f, value))) }
        drawCircle(Brush.sweepGradient(hues, center), radius = r)
        val grey = Color(android.graphics.Color.HSVToColor(floatArrayOf(0f, 0f, value)))
        drawCircle(Brush.radialGradient(listOf(grey, grey.copy(alpha = 0f)), center, r), radius = r)
        val a = Math.toRadians(hue.toDouble())
        val p = Offset(center.x + (cos(a) * sat * r).toFloat(), center.y + (sin(a) * sat * r).toFloat())
        drawCircle(Color.White, radius = 11.dp.toPx(), center = p, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.4f), radius = 12.5.dp.toPx(), center = p, style = Stroke(1.dp.toPx()))
    }
}
