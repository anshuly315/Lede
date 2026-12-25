package me.ash.reader.brief.ui.glass

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede: the glass look's settings, one place for what three apps do well:
 * - Lede/Brief You: blur, frost, theme tint, colour strength, refraction (Kyant backdrop, from SimpMusic).
 * - My Reader (FlowFolio): named looks that change several things at once (Soft, Frosted, Crystal), a fine
 *   frosted grain, a shine down from the top edge, a rim whose brightness can be set, and glass that turns
 *   more solid where text sits behind it.
 * - SimpMusic: the "Liquid" look (clear, bending glass) and the sliding glass tab pill.
 *
 * Own preferences file (`brief_glass`); each value is Compose state, so the bars change as a slider moves.
 * A value of -1 means "automatic": SimpMusic's look in Expressive, a tinted flat look in Classic.
 */
object BriefGlass {
    private const val FILE = "brief_glass"
    private var ready = false

    var blur by mutableFloatStateOf(-1f); private set        // dp
    var frost by mutableFloatStateOf(-1f); private set       // percent of white (or black in dark)
    var tint by mutableFloatStateOf(-1f); private set        // percent of the theme colour
    var saturation by mutableFloatStateOf(-1f); private set  // percent
    var grain by mutableFloatStateOf(-1f); private set       // percent, frosted noise (My Reader)
    var shine by mutableFloatStateOf(-1f); private set       // percent, sheen from the top edge (My Reader)
    var rim by mutableFloatStateOf(-1f); private set         // percent, brightness of the edge (0 = no edge)
    var refraction by mutableIntStateOf(-1); private set     // -1 auto, 0 off, 1 on

    /** Glass on the article page too. */
    var readingGlass by mutableStateOf(true); private set
    /** Glass on the bottom bar of the feeds and article lists. */
    var barGlass by mutableStateOf(true); private set
    /** Glass on the floating buttons (Mark as read, AI gist / Triage). */
    var fabGlass by mutableStateOf(true); private set
    /** The selected tab's pill slides (and can be dragged) between tabs (SimpMusic's bar). */
    var slidingTabs by mutableStateOf(true); private set
    /** Glass turns more solid where text sits right behind it, so the bar's own icons stay readable (My Reader). */
    var readable by mutableStateOf(true); private set

    private val classic get() = BriefStyle.design == DesignStyle.Classic
    fun blurDp() = if (blur >= 0f) blur else 14f
    fun frostPct() = if (frost >= 0f) frost else if (classic) 12f else 27f
    fun tintPct() = if (tint >= 0f) tint else if (classic) 38f else 0f
    fun saturationPct() = if (saturation >= 0f) saturation else 150f
    fun grainPct() = if (grain >= 0f) grain else 0f
    fun shinePct() = if (shine >= 0f) shine else if (classic) 0f else 8f
    fun rimPct() = if (rim >= 0f) rim else if (classic) 0f else 85f
    fun refractionOn() = if (refraction >= 0) refraction == 1 else !classic // the lens streaks a square Classic bar

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        blur = p.getFloat("blur", -1f); frost = p.getFloat("frost", -1f); tint = p.getFloat("tint", -1f)
        saturation = p.getFloat("saturation", -1f); refraction = p.getInt("refraction", -1)
        grain = p.getFloat("grain", -1f); shine = p.getFloat("shine", -1f)
        // The old Outline switch becomes the Rim slider: off → 0, on → full.
        rim = if (p.contains("rim")) p.getFloat("rim", -1f) else when (p.getInt("outline", -1)) { 0 -> 0f; 1 -> 85f; else -> -1f }
        readingGlass = p.getBoolean("readingGlass", true) // Lede: glass on the reading page too, by default
        barGlass = p.getBoolean("barGlass", true)
        fabGlass = p.getBoolean("fabGlass", true)
        slidingTabs = p.getBoolean("slidingTabs", true)
        readable = p.getBoolean("readable", true)
        ready = true
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)

    fun setBlur(c: Context, v: Float) { init(c); blur = v; prefs(c).edit { putFloat("blur", v) } }
    fun setFrost(c: Context, v: Float) { init(c); frost = v; prefs(c).edit { putFloat("frost", v) } }
    fun setTint(c: Context, v: Float) { init(c); tint = v; prefs(c).edit { putFloat("tint", v) } }
    fun setSaturation(c: Context, v: Float) { init(c); saturation = v; prefs(c).edit { putFloat("saturation", v) } }
    fun setGrain(c: Context, v: Float) { init(c); grain = v; prefs(c).edit { putFloat("grain", v) } }
    fun setShine(c: Context, v: Float) { init(c); shine = v; prefs(c).edit { putFloat("shine", v) } }
    fun setRim(c: Context, v: Float) { init(c); rim = v; prefs(c).edit { putFloat("rim", v) } }
    fun setRefraction(c: Context, v: Boolean) { init(c); refraction = if (v) 1 else 0; prefs(c).edit { putInt("refraction", refraction) } }
    fun setReadingGlass(c: Context, v: Boolean) { init(c); readingGlass = v; prefs(c).edit { putBoolean("readingGlass", v) } }
    fun setBarGlass(c: Context, v: Boolean) { init(c); barGlass = v; prefs(c).edit { putBoolean("barGlass", v) } }
    fun setFabGlass(c: Context, v: Boolean) { init(c); fabGlass = v; prefs(c).edit { putBoolean("fabGlass", v) } }
    fun setSlidingTabs(c: Context, v: Boolean) { init(c); slidingTabs = v; prefs(c).edit { putBoolean("slidingTabs", v) } }
    fun setReadable(c: Context, v: Boolean) { init(c); readable = v; prefs(c).edit { putBoolean("readable", v) } }

    /**
     * Four looks; each changes several things at once, so the difference shows even over a plain page.
     * Soft, Frosted and Crystal are My Reader's (FlowFolio's GlassMode); Liquid is SimpMusic's clear,
     * bending glass. The Fine-tune sliders start from the chosen look.
     */
    enum class Look(
        val label: String,
        val description: String,
        val blur: Float, val frost: Float, val tint: Float, val saturation: Float,
        val grain: Float, val shine: Float, val rim: Float, val refraction: Boolean,
    ) {
        Soft("Soft", "Nearly solid, a gentle blur", 10f, 55f, 6f, 120f, 2f, 5f, 70f, false),
        Frosted("Frosted", "Milky and grainy; what is behind turns to colour", 30f, 40f, 6f, 140f, 14f, 10f, 85f, false),
        Crystal("Crystal", "Clear, with a bright rim and shine", 3f, 10f, 0f, 130f, 0f, 32f, 100f, true),
        Liquid("Liquid", "Clear glass that bends light at its edges", 6f, 16f, 0f, 160f, 0f, 14f, 90f, true),
    }

    fun apply(c: Context, l: Look) {
        setBlur(c, l.blur); setFrost(c, l.frost); setTint(c, l.tint); setSaturation(c, l.saturation)
        setGrain(c, l.grain); setShine(c, l.shine); setRim(c, l.rim); setRefraction(c, l.refraction)
    }

    /** The look the settings match now, if any (moving a slider makes it "Custom"). */
    fun currentLook(): Look? = Look.entries.firstOrNull {
        close(blurDp(), it.blur) && close(frostPct(), it.frost) && close(tintPct(), it.tint) &&
            close(saturationPct(), it.saturation) && close(grainPct(), it.grain) && close(shinePct(), it.shine) &&
            close(rimPct(), it.rim) && refractionOn() == it.refraction
    }

    private fun close(a: Float, b: Float) = kotlin.math.abs(a - b) < 0.5f

    fun reset(c: Context) {
        init(c)
        blur = -1f; frost = -1f; tint = -1f; saturation = -1f; grain = -1f; shine = -1f; rim = -1f; refraction = -1
        readingGlass = true; barGlass = true; fabGlass = true; slidingTabs = true; readable = true
        prefs(c).edit { clear() }
    }
}
