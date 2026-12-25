package me.ash.reader.brief.ui

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import me.ash.reader.brief.brand.LedeOrange
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle

/** Lede: the time of day the Briefing header paints (morning, afternoon, evening, night). */
internal enum class DayPart(val greeting: String) { Morning("Good morning"), Afternoon("Good afternoon"), Evening("Good evening"), Night("Good night") }

private fun dayPart(): DayPart = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> DayPart.Morning
    in 12..16 -> DayPart.Afternoon
    in 17..20 -> DayPart.Evening
    else -> DayPart.Night
}

/**
 * Lede: the Briefing header from the mockups (final2: D, D+glass, E, E+glass).
 *  - Expressive (D): a time-of-day scene behind the status bar (morning peach with a sun, blue
 *    afternoon, dusk, a night sky with a moon), "Good morning, Anshul", a big "Briefing", the count,
 *    and the range chips. With glass, the date, the count and the chips sit on a frosted strip.
 *  - Classic (E): a newspaper masthead: double rules, the RSS mark and "The Briefing" in serif,
 *    double rules, then the date and "12 STORIES · 38 SOURCES" in small capitals, and square chips.
 * [title] is "Briefing" (For you uses the same header without chips when it has no picture).
 */
@Composable
fun BriefingHeader(
    title: String,
    countLine: String?,
    onBack: () -> Unit,
    chips: (@Composable () -> Unit)? = null,
) {
    val classic = BriefStyle.design == DesignStyle.Classic
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    // Lede (owner, 25 Dec: "improve readability ... in front page in classic", "its in the top"): by night the sky is
    // dark navy whatever the app's theme. The chips not chosen kept the page's dark ink on it (1.2 : 1, measured on the
    // phone) and so did the status bar's clock. The chips now take the header's ink, and the status bar's icons are
    // light for as long as a dark sky is at the top of the screen.
    val part = remember { dayPart() }
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bannerInk = if (BriefStyle.paper) MaterialTheme.colorScheme.onSurface else skyInk(part == DayPart.Night, darkTheme)
    LightStatusIconsWhile(!BriefStyle.paper && (part == DayPart.Night || darkTheme))
    androidx.compose.runtime.CompositionLocalProvider(LocalBannerInk provides bannerInk) {
        // Lede: E-ink gets the masthead printed straight on the paper (no sky, no colour).
        if (BriefStyle.paper) ClassicMasthead(title, countLine, false, onBack, chips, paper = true)
        else if (classic) ClassicMasthead(title, countLine, glass, onBack, chips)
        else ExpressiveScene(title, countLine, glass, onBack, chips)
    }
}

/** Light status bar icons while [on] and this is on screen; what was there before comes back when it leaves. */
@Composable
internal fun LightStatusIconsWhile(on: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    val context = LocalContext.current
    androidx.compose.runtime.DisposableEffect(on) {
        var c = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val controller = if (on) (c as? android.app.Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) } else null
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }
}

@Composable
private fun ExpressiveScene(title: String, countLine: String?, glass: Boolean, onBack: () -> Unit, chips: (@Composable () -> Unit)?) {
    val context = LocalContext.current
    LedeProfile.init(context)
    val part = remember { dayPart() }
    val sky = skyInks(part)
    val night = sky.night
    val dark = sky.dark
    val ink = sky.ink
    val subInk = sky.subInk
    var asking by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth()) {
        SkyScene(part, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ink)
            }
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)) {
                Text(
                    part.greeting + (LedeProfile.name?.let { ", $it" } ?: ""),
                    style = MaterialTheme.typography.titleMedium,
                    color = subInk,
                    modifier = Modifier.clickable { asking = true },
                )
                Text(
                    title,
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                )
            }
            val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
            if (glass) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = if (night || dark) 0.12f else 0.45f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                ) {
                    Column(Modifier.padding(vertical = 12.dp)) {
                        Text(
                            listOfNotNull(date, countLine).joinToString(" · "),
                            style = MaterialTheme.typography.labelLarge,
                            color = subInk,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        if (chips != null) Box(Modifier.padding(top = 8.dp)) { chips() }
                    }
                }
            } else {
                if (countLine != null) {
                    Text(countLine, style = MaterialTheme.typography.bodyMedium, color = subInk, modifier = Modifier.padding(start = 24.dp, top = 6.dp))
                }
                Box(Modifier.padding(top = 12.dp, bottom = 28.dp)) { chips?.invoke() ?: Spacer(Modifier.size(1.dp)) }
            }
        }
    }
    if (asking) NameDialog { asking = false }
}

/** Lede: the colours a header's text takes over the time-of-day scene. */
private class SkyInks(val night: Boolean, val dark: Boolean, val ink: Color, val subInk: Color)

@Composable
private fun skyInks(part: DayPart): SkyInks {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val night = part == DayPart.Night
    val ink = skyInk(night, dark)
    return SkyInks(night, dark, ink, ink.copy(alpha = 0.72f))
}

/** The ink for words on the time-of-day sky: cream on a dark sky (night, or a dark theme), dark brown by day. */
internal fun skyInk(night: Boolean, dark: Boolean): Color = if (night || dark) Color(0xFFFFF4E6) else Color(0xFF2B1D12)

/** The sky's top and bottom colours for [part]; night is the same navy in every theme. */
internal fun skyColours(part: DayPart, dark: Boolean): Pair<Color, Color> = when (part) {
    DayPart.Morning -> if (dark) Color(0xFF5A3A26) to Color(0xFF3A2A22) else Color(0xFFFFD9B0) to Color(0xFFFBEBD8)
    DayPart.Afternoon -> if (dark) Color(0xFF1E3A5F) to Color(0xFF16263C) else Color(0xFFBFDDFB) to Color(0xFFEAF3FC)
    DayPart.Evening -> if (dark) Color(0xFF4A2A4E) to Color(0xFF5A2E24) else Color(0xFFF4B6A0) to Color(0xFFFBD9B8)
    DayPart.Night -> Color(0xFF0E1A3A) to Color(0xFF1B2A55)
}

/**
 * Lede: the time-of-day scene (sky, sun or moon, hills) drawn behind a header; shared by
 * Expressive's header and Classic's masthead.
 */
@Composable
private fun SkyScene(part: DayPart, modifier: Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val page = MaterialTheme.colorScheme.surface
    // The sky: top colour, bottom colour, the sun (or moon) and its halo, and the hill.
    val (skyTop, skyBottom) = skyColours(part, dark)
    val sun = when (part) {
        DayPart.Morning -> Color(0xFFFFB347)
        DayPart.Afternoon -> Color(0xFFFFD25E)
        DayPart.Evening -> Color(0xFFFF8A4C)
        DayPart.Night -> Color(0xFFF2EBD3)
    }
    val night = part == DayPart.Night
    // A slow breath of the sun's halo, and the stars twinkling at night.
    val t = rememberInfiniteTransition(label = "scene")
    val breathe by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse), label = "breathe")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(skyTop, skyBottom)))
        if (night) {
            val stars = listOf(0.08f to 0.20f, 0.22f to 0.12f, 0.35f to 0.30f, 0.50f to 0.10f, 0.62f to 0.24f, 0.15f to 0.42f, 0.44f to 0.46f, 0.90f to 0.38f)
            stars.forEachIndexed { i, (x, y) ->
                val a = 0.35f + 0.65f * (if (i % 2 == 0) breathe else 1f - breathe)
                drawCircle(Color.White.copy(alpha = a), radius = (1.2f + (i % 3)) * density, center = Offset(w * x, h * y))
            }
        }
        val c = Offset(w * 0.80f, h * 0.30f)
        val r = minOf(w, h) * 0.17f
        drawCircle(sun.copy(alpha = 0.18f + 0.10f * breathe), radius = r * 1.55f, center = c)
        drawCircle(sun, radius = r, center = c)
        if (night) drawCircle(skyTop, radius = r * 0.85f, center = c + Offset(r * 0.45f, -r * 0.25f)) // a crescent
        // A soft hill along the bottom, in the page's colour so the list flows out of it.
        val hill = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.35f, h * 0.70f, w * 0.65f, h * 0.62f, w, h * 0.58f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(hill, skyBottom.copy(alpha = 0.55f))
        val ground = Path().apply {
            moveTo(0f, h * 0.97f)
            cubicTo(w * 0.40f, h * 0.93f, w * 0.75f, h * 0.95f, w, h * 0.92f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(ground, page)
    }
}

@Composable
private fun ClassicMasthead(title: String, countLine: String?, glass: Boolean, onBack: () -> Unit, chips: (@Composable () -> Unit)?, paper: Boolean = false) {
    // Lede: Classic (mockup A): the newspaper masthead printed over the same time-of-day picture as
    // Expressive's header, with the greeting above it.
    val context = LocalContext.current
    LedeProfile.init(context)
    val part = remember { dayPart() }
    val sky = skyInks(part)
    val paperInk = MaterialTheme.colorScheme.onSurface
    val ink = if (paper) paperInk else sky.ink
    val subInk = if (paper) paperInk.copy(alpha = 0.72f) else sky.subInk
    var asking by remember { mutableStateOf(false) }
    val date = remember { SimpleDateFormat("EEEE d MMM yyyy", Locale.getDefault()).format(Date()).uppercase(Locale.getDefault()) }
    Box(Modifier.fillMaxWidth()) {
        if (!paper) SkyScene(part, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = 16.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ink)
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    part.greeting + (LedeProfile.name?.let { ", $it" } ?: ""),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
                    color = subInk,
                    modifier = Modifier.padding(top = 24.dp, bottom = 10.dp).clickable { asking = true },
                )
                DoubleRule(ink)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    QuarterMark(Modifier.size(22.dp), if (paper) ink else LedeOrange)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (title == "Front page") "The Front Page" else title,
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                        color = ink,
                    )
                }
                DoubleRule(ink)
                val meta: @Composable () -> Unit = {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(date, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp), color = ink, modifier = Modifier.weight(1f))
                        if (countLine != null) Text(countLine.uppercase(me.ash.reader.brief.ui.ledeLocale()), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp), color = ink)
                    }
                }
                if (glass) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = if (sky.night || sky.dark) 0.12f else 0.45f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                            meta()
                            if (chips != null) Box(Modifier.padding(bottom = 8.dp)) { chips() }
                        }
                    }
                } else {
                    meta()
                    if (chips != null) Box(Modifier.padding(bottom = 12.dp)) { chips() }
                }
            }
        }
    }
    if (asking) NameDialog { asking = false }
}

@Composable
private fun DoubleRule(ink: Color) {
    HorizontalDivider(thickness = 1.5.dp, color = ink)
    HorizontalDivider(thickness = 0.8.dp, color = ink, modifier = Modifier.padding(top = 2.dp))
}

/**
 * Lede: the masthead's small mark: an orange ring with its top-right quarter filled, like a clock
 * at a quarter past (the day's news, read).
 */
@Composable
private fun QuarterMark(modifier: Modifier, colour: Color = LedeOrange) {
    Canvas(modifier) {
        val s = size.minDimension
        val stroke = s * 0.12f
        val r = (s - stroke) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(colour, radius = r, center = c, style = Stroke(stroke))
        drawArc(
            colour, startAngle = -90f, sweepAngle = 90f, useCenter = true,
            topLeft = c - Offset(r, r), size = Size(r * 2, r * 2),
        )
    }
}

/** Asks the name the greeting uses. */
@Composable
private fun NameDialog(onDone: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(LedeProfile.name.orEmpty()) }
    InWindowAlertDialog(
        onDismissRequest = onDone,
        title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_name)) },
        text = {
            Column {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_for_the_greeting_at_the_top), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = { TextButton(onClick = { LedeProfile.setName(context, text); onDone() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
        dismissButton = { TextButton(onClick = onDone) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
    )
}
