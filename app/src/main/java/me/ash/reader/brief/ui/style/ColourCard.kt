package me.ash.reader.brief.ui.style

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
    val customSelected = themeIndex == 4 && chosenNamed == null && !ledeSelected && chosenLook == null
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(chosenNamed != null || customSelected) } // Lede (9 Dec): kept when the card scrolls out of the list
    var customSheet by remember { mutableStateOf(false) }
    // Lede (owner, 9 Dec): hold the card to show the colour scheme style and contrast (they were in Advanced).
    var extrasShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val schemeTitle = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.color_scheme_style)
    val contrastTitle = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.contrast_level)
    val searched = me.ash.reader.brief.search.SettingsSearch.target
    androidx.compose.runtime.LaunchedEffect(searched) { if (searched == schemeTitle || searched == contrastTitle) extrasShown = true }
    val walls = wallpaper.take(3)
    fun pickNamed(hex: String) { CustomPrimaryColorPreference.put(context, scope, hex); ThemeIndexPreference.put(context, scope, 4) }

    val expressive = BriefStyle.design == DesignStyle.Expressive
    val (fill, border) = me.ash.reader.brief.ui.lookCardFill()
    // Lede (owner, 9 Dec): hold the word "Colour" (a dotted pill) for the scheme style and contrast.
    me.ash.reader.brief.ui.RevealSubtitle("Colour", open = extrasShown, onToggle = { extrasShown = !extrasShown })
    Surface(
        color = if (expressive) fill else Color.Transparent,
        border = if (expressive) border else null,
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                } else {
                    LedeNamedColours.take(3).forEach { (name, hex) ->
                        Swatch(name, chosenNamed?.second == hex, Modifier.weight(1f), colour = hexColour(hex)) { pickNamed(hex) }
                    }
                }
                if (open) Swatch("Custom", customSelected, Modifier.weight(1f), icon = Icons.Outlined.Add, colour = if (customSelected) hexColour(custom) else null) { customSheet = true }
                else Swatch("More", false, Modifier.weight(1f), icon = Icons.Outlined.ExpandMore) { open = true }
            }
            // Lede (owner, 15 Dec): the ten looks as five day/night pairs, a column each: the day look over its
            // night twin. Picking either half picks the pair and sets Theme mode to match; the ring marks the
            // half Theme mode shows now, and the chosen pair's column is tinted.
            val darkNow = me.ash.reader.infrastructure.preference.LocalDarkTheme.current.isDarkTheme()
            val followPhone = me.ash.reader.infrastructure.preference.LocalDarkTheme.current == me.ash.reader.infrastructure.preference.DarkThemePreference.UseDeviceTheme
            val phoneDark = androidx.compose.foundation.isSystemInDarkTheme()
            val shownLook = chosenLook?.forDark(darkNow)
            fun pickLook(look: ColourLook) {
                CustomPrimaryColorPreference.put(context, scope, look.key); ThemeIndexPreference.put(context, scope, 4)
                // Follow phone stays on when the phone already shows the half you tapped.
                if (!(followPhone && phoneDark == look.dark)) {
                    (if (look.dark) me.ash.reader.infrastructure.preference.DarkThemePreference.ON
                     else me.ash.reader.infrastructure.preference.DarkThemePreference.OFF).put(context, scope)
                }
                context.getSharedPreferences("lede_look_pairs", android.content.Context.MODE_PRIVATE).edit().putBoolean("done", true).apply()
            }
            Row {
                ColourLook.dayRow.forEach { day ->
                    val night = day.twin
                    val pairChosen = chosenLook == day || chosenLook == night
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small))
                            .then(if (pairChosen) Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) else Modifier)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Swatch(day.label, shownLook == day, Modifier.fillMaxWidth(), mix = day.swatch) { pickLook(day) }
                        Swatch(night.label, shownLook == night, Modifier.fillMaxWidth(), mix = night.swatch) { pickLook(night) }
                    }
                }
            }
            if (open) {
                val rest = if (walls.isNotEmpty()) LedeNamedColours else LedeNamedColours.drop(3)
                rest.chunked(5).forEach { row ->
                    Row {
                        row.forEach { (name, hex) -> Swatch(name, chosenNamed?.second == hex, Modifier.weight(1f), colour = hexColour(hex)) { pickNamed(hex) } }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                TextButton(onClick = { open = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Outlined.ExpandLess, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Less")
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
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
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
        Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = me.ash.reader.brief.ui.SelectedLook.weight(selected), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

private fun Color.luminanceSimple(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Lede: the last three custom colours (prefs `lede_colours`). */
object LedeRecentColours {
    fun get(context: android.content.Context): List<String> =
        context.getSharedPreferences("lede_colours", android.content.Context.MODE_PRIVATE).getString("recent", "")!!.split(',').filter { it.length == 6 }
    fun add(context: android.content.Context, hex: String) {
        val list = (listOf(hex.uppercase()) + get(context).filterNot { it.equals(hex, ignoreCase = true) }).take(3)
        context.getSharedPreferences("lede_colours", android.content.Context.MODE_PRIVATE).edit().putString("recent", list.joinToString(",")).apply()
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
    var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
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
    androidx.compose.runtime.LaunchedEffect(hue, sat, value) {
        kotlinx.coroutines.delay(300)
        if (hexOf(colour()) != hexOf(start)) onTry(hexOf(colour())) // not on opening, only once you pick
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Custom colour", style = MaterialTheme.typography.titleLarge)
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
                TextButton(onClick = { photo = null }) { Text("Back to the colour wheel") }
            } else {
                ColourWheel(hue, sat, value, Modifier.size(200.dp)) { h, s -> hue = h; sat = s; hexText = hexOf(colour()) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Brightness", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
            me.ash.reader.brief.ui.BriefSlider(value = value, onValueChange = { value = it; hexText = hexOf(colour()) }, valueRange = 0.15f..1f, modifier = Modifier.fillMaxWidth())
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
                    label = { Text("Hex code") },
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
                    Text("Pick from a photo")
                }
                Spacer(Modifier.weight(1f))
                Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { onUse(hexOf(colour())) }) { Text("Use") }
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
