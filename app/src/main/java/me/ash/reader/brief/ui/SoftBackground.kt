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
    GlassOnly("Glass only", "Behind Settings when glass is on"),
    Settings("Settings", "Behind the Settings pages"),
    WholeApp("Whole app", "Behind Feeds, story lists and Settings; never behind a story's text"),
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

/** Whether the soft background shows on a page of kind [where]: never on E-ink (flat paper) or AMOLED (pure black). */
@Composable
fun softBackgroundOn(where: SoftWhere): Boolean {
    SoftBackgroundPrefs.init(LocalContext.current)
    val scheme = MaterialTheme.colorScheme
    if (BriefStyle.paper || scheme.surface == Color.Black) return false
    return when (SoftBackgroundPrefs.mode) {
        SoftBackground.Off -> false
        SoftBackground.GlassOnly -> where == SoftWhere.Settings && me.ash.reader.brief.ui.glass.glassActive()
        SoftBackground.Settings -> where == SoftWhere.Settings
        SoftBackground.WholeApp -> true
    }
}

/** The colours for [drawSoftBackground]: the top tint, and the two glows (primary, then the accent). */
class SoftColours(val tint: Color, val glow1: Color, val glow2: Color)

@Composable
fun softColours(): SoftColours {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val themed = !isLedeColour()
    val hue = hueOf(scheme.primary)
    val tint = if (themed) (if (light) hsv(hue, 0.12f, 0.98f) else hsv(hue, 0.55f, 0.19f)) else if (light) Color(0xFFDCE7FB) else Color(0xFF0E1830)
    val accent = if (themed) scheme.tertiary else Color(0xFFFF8A2A)
    return SoftColours(tint, scheme.primary.copy(alpha = if (light) 0.22f else 0.28f), accent.copy(alpha = if (light) 0.16f else 0.14f))
}

/**
 * Lede (owner, 10 Dec): the soft page gradient. The top tinted, fading into the page by 60 % of the height; a primary
 * glow 260 dp wide at (70, 510) dp and an accent glow 220 dp wide by the right edge at 670 dp. Radial gradients, no blur,
 * so it's cheap and works on every Android version.
 */
fun DrawScope.drawSoftBackground(c: SoftColours) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(0f to c.tint, 0.6f to c.tint.copy(alpha = 0f), endY = h))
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

/** The top bar with content under it: the soft background's top colour, mostly opaque (no blur here). */
fun SoftColours.barScrolled(): Color = tint.copy(alpha = 0.90f)

/** Frosted fill and ring for the top-bar buttons on the soft background. */
@Composable
fun softButtonFill(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() > 0.5f) Color.White.copy(alpha = 0.55f) else scheme.surface.copy(alpha = 0.45f)
}

@Composable
fun softButtonRing(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (scheme.surface.luminance() > 0.5f) Color.White.copy(alpha = 0.85f) else scheme.outlineVariant.copy(alpha = 0.5f)
}

/** The soft background as a layer of its own, for pages that stack their parts in a Box. */
@Composable
fun SoftBackgroundLayer(where: SoftWhere, modifier: Modifier = Modifier) {
    if (!softBackgroundOn(where)) return
    val c = softColours()
    Canvas(modifier) { drawSoftBackground(c) }
}
