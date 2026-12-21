package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.brief.ui.style.BriefStyle

/** Lede (owner, 10 Dec): where the soft page gradient from the Glass Settings mock-ups shows. */
enum class SoftBackground(val label: String, val desc: String) {
    Off("Off", "Plain pages"),
    GlassOnly("Glass only", "Behind Settings when glass is on, by day"),
    Settings("Settings", "Behind the Settings pages, by day"),
    WholeApp("Whole app", "Behind Feeds, story lists and Settings, by day; never behind a story's text"),
}

/** Which kind of page asks: a Settings page, or one of the app's own (Feeds, story lists). */
enum class SoftWhere { Settings, App }

object SoftBackgroundPrefs {
    private const val FILE = "lede_soft_background"
    private var ready = false
    var mode by mutableStateOf(SoftBackground.Settings)
        private set

    fun init(context: Context) {
        if (ready) return
        val name = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("mode", null)
        mode = SoftBackground.entries.firstOrNull { it.name == name } ?: SoftBackground.Settings
        ready = true
    }

    fun set(context: Context, value: SoftBackground) {
        init(context)
        mode = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("mode", value.name) }
    }
}

/**
 * Whether the soft background shows on a page of kind [where]: never on E-ink (flat paper) or AMOLED (pure black), and,
 * Lede (owner, 12 Dec), only by day: on a dark theme it isn't drawn (the saved choice is kept and returns by day).
 */
@Composable
fun softBackgroundOn(where: SoftWhere): Boolean {
    SoftBackgroundPrefs.init(LocalContext.current)
    val scheme = MaterialTheme.colorScheme
    if (BriefStyle.paper || scheme.surface == Color.Black || scheme.surface.luminance() < 0.5f) return false
    // Lede (owner, 21 Dec, note 2): only with glass on, and then behind the whole app (light theme only, above). The
    // setting is a plain switch: any saved choice but Off counts as on, so older choices carry over.
    if (!me.ash.reader.brief.ui.glass.glassActive()) return false
    return SoftBackgroundPrefs.mode != SoftBackground.Off
}

/** The colours for [drawSoftBackground]: the top tint, and the two glows (primary, then the accent). */
class SoftColours(val tint: Color, val glow1: Color, val glow2: Color, val look: SoftLook = SoftLook.Expressive)

/**
 * Lede (owner, 10 Dec, top bar A in four looks): the soft background and its top bar differ by design
 * (Expressive or Classic) and by whether Glass is on.
 */
enum class SoftLook(val classic: Boolean, val glass: Boolean) {
    Expressive(false, false), ExpressiveGlass(false, true), Classic(true, false), ClassicGlass(true, true)
}

@Composable
fun softLook(): SoftLook {
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    val classic = BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    return when {
        classic && glass -> SoftLook.ClassicGlass
        classic -> SoftLook.Classic
        glass -> SoftLook.ExpressiveGlass
        else -> SoftLook.Expressive
    }
}

@Composable
fun softColours(): SoftColours {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val themed = !isLedeColour()
    val hue = hueOf(scheme.primary)
    val tint = if (themed) (if (light) hsv(hue, 0.12f, 0.98f) else hsv(hue, 0.55f, 0.19f)) else if (light) Color(0xFFDCE7FB) else Color(0xFF0E1830)
    val accent = if (themed) scheme.tertiary else Color(0xFFFF8A2A)
    // Lede (owner, 10 Dec): Expressive with Glass keeps the Glass gradient (blue, orange glow). Expressive without
    // Glass: the app colour with a faint tertiary glow. Classic (either): warm paper cream with faint ink and accent glows.
    return when (val look = softLook()) {
        SoftLook.ExpressiveGlass -> SoftColours(tint, scheme.primary.copy(alpha = if (light) 0.22f else 0.28f), accent.copy(alpha = if (light) 0.16f else 0.14f), look)
        SoftLook.Classic, SoftLook.ClassicGlass -> SoftColours(
            if (light) Color(0xFFF6EEDF) else Color(0xFF1C1912),
            scheme.onSurface.copy(alpha = if (light) 0.06f else 0.08f),
            (if (themed) scheme.tertiary else Color(0xFFFF8A2A)).copy(alpha = if (light) 0.10f else 0.08f), look)
        SoftLook.Expressive -> SoftColours(
            if (light) hsv(hue, 0.14f, 0.97f) else hsv(hue, 0.50f, 0.18f),
            scheme.primary.copy(alpha = if (light) 0.20f else 0.24f),
            scheme.tertiary.copy(alpha = if (light) 0.14f else 0.12f), look)
    }
}

/**
 * Lede (owner, 10 Dec): the soft page gradient. The top tinted, fading into the page by 60 % of the height; a primary
 * glow 260 dp wide at (70, 510) dp and an accent glow 220 dp wide by the right edge at 670 dp. Radial gradients, no blur,
 * so it's cheap and works on every Android version.
 */
fun DrawScope.drawSoftBackground(c: SoftColours, top: Float = 0f) {
    val w = size.width; val h = size.height
    // Lede (owner, 11 Dec): [top] > 0 (the Classic Settings banner's lower edge): solid tint down to it, and the fade
    // starts there, so the soft colour begins where the banner ends instead of half-faded under it.
    if (top > 0f) {
        drawRect(c.tint, size = androidx.compose.ui.geometry.Size(w, top))
        drawRect(Brush.verticalGradient(0f to c.tint, 1f to c.tint.copy(alpha = 0f), startY = top, endY = top + 0.45f * h),
            topLeft = Offset(0f, top), size = androidx.compose.ui.geometry.Size(w, 0.45f * h))
    } else drawRect(Brush.verticalGradient(0f to c.tint, 0.6f to c.tint.copy(alpha = 0f), endY = h))
    val dp = 1.dp.toPx()
    val g1 = Offset(70 * dp, 510 * dp)
    drawCircle(Brush.radialGradient(listOf(c.glow1, Color.Transparent), center = g1, radius = 130 * dp), radius = 130 * dp, center = g1)
    val g2 = Offset(w - 30 * dp, 670 * dp)
    drawCircle(Brush.radialGradient(listOf(c.glow2, Color.Transparent), center = g2, radius = 110 * dp), radius = 110 * dp, center = g2)
}

/**
 * Lede (owner, 10 Dec, option A): when a page shows the soft background, its top bar sits in it.
 * Provided by RYScaffold while the soft background is showing; null otherwise (bars look as before).
 */
val LocalSoftBar = androidx.compose.runtime.staticCompositionLocalOf<SoftColours?> { null }

/** The top bar at rest: clear, so the soft colour runs up under the status bar and the title. */
val softBarRest: Color = Color.Transparent

/**
 * The top bar with content under it: solid without Glass; with Glass the mock-ups' blurred bar, here the same tint
 * at 90 % since the top bar has no backdrop to blur yet.
 */
fun SoftColours.barScrolled(): Color = if (look.glass) tint.copy(alpha = 0.90f) else tint

/**
 * Lede (owner, 10 Dec): what the bar draws under itself. At rest Classic has a thin double rule (ink 25 %, inset 16 dp).
 * Scrolled ([scrolled] 0..1): the bar fill, then Classic's 1 dp ink line (55 %), a 2 dp gap and a 3 dp accent rule;
 * Expressive Glass a hairline; Expressive a soft 2 dp shadow below the bar.
 */
fun DrawScope.drawSoftBar(c: SoftColours, scrolled: Float, ink: Color, accent: Color) {
    val w = size.width; val h = size.height; val dp = 1.dp.toPx()
    if (scrolled > 0f) drawRect(c.barScrolled().copy(alpha = c.barScrolled().alpha * scrolled), size = size)
    if (c.look.classic) {
        val inset = 16 * dp * (1f - scrolled)
        if (scrolled < 1f) {
            val a = 0.25f * (1f - scrolled)
            drawLine(ink.copy(alpha = a), Offset(inset, h - dp / 2), Offset(w - inset, h - dp / 2), dp)
            drawLine(ink.copy(alpha = a), Offset(inset, h - 3.5f * dp), Offset(w - inset, h - 3.5f * dp), dp)
        }
        if (scrolled > 0f) {
            drawRect(ink.copy(alpha = 0.55f * scrolled), Offset(0f, h - 6 * dp), androidx.compose.ui.geometry.Size(w, dp))
            drawRect(c.tint.copy(alpha = scrolled), Offset(0f, h - 5 * dp), androidx.compose.ui.geometry.Size(w, 2 * dp))
            drawRect(accent.copy(alpha = scrolled), Offset(0f, h - 3 * dp), androidx.compose.ui.geometry.Size(w, 3 * dp))
        }
    } else if (scrolled > 0f) {
        if (c.look.glass) drawLine(ink.copy(alpha = me.ash.reader.brief.ui.LedeAlpha.Hairline * scrolled), Offset(0f, h - dp / 2), Offset(w, h - dp / 2), dp)
        else drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f * scrolled), Color.Transparent), startY = h, endY = h + 4 * dp),
            Offset(0f, h), androidx.compose.ui.geometry.Size(w, 4 * dp))
    }
}

/** Frosted fill and ring for the top-bar buttons on the soft background. */
@Composable
fun softButtonFill(look: SoftLook): Color {
    val scheme = MaterialTheme.colorScheme
    return when (look) {
        SoftLook.Expressive -> scheme.secondaryContainer.copy(alpha = 0.72f) // tonal, on the app colour
        else -> if (scheme.surface.luminance() > 0.5f) Color.White.copy(alpha = 0.55f) else scheme.surface.copy(alpha = 0.45f) // frosted
    }
}

/** A fine ring on Glass buttons only; null for the other looks. (Classic draws plain icons, no fill or ring.) */
@Composable
fun softButtonRing(look: SoftLook): Color? {
    if (look != SoftLook.ExpressiveGlass) return null
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() > 0.5f) Color.White.copy(alpha = 0.85f) else scheme.outlineVariant.copy(alpha = 0.5f)
}

/** The soft background as a layer of its own, for pages that stack their parts in a Box. */
@Composable
fun SoftBackgroundLayer(where: SoftWhere, modifier: Modifier = Modifier, top: Float = 0f) {
    if (!softBackgroundOn(where)) return
    val c = softColours()
    Canvas(modifier) { drawSoftBackground(c, top) }
}
