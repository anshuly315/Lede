package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.materialkolor.PaletteStyle
import me.ash.reader.R

/** The colour-scheme styles Smart RSS offers; each is a Material Color Utilities variant. */
enum class SchemeStyle(val style: PaletteStyle, val title: Int, val desc: Int) {
    TonalSpot(PaletteStyle.TonalSpot, R.string.scheme_tonal_spot, R.string.scheme_tonal_spot_desc),
    Fidelity(PaletteStyle.Fidelity, R.string.scheme_fidelity, R.string.scheme_fidelity_desc),
    Neutral(PaletteStyle.Neutral, R.string.scheme_neutral, R.string.scheme_neutral_desc),
    Vibrant(PaletteStyle.Vibrant, R.string.scheme_vibrant, R.string.scheme_vibrant_desc),
    Expressive(PaletteStyle.Expressive, R.string.scheme_expressive, R.string.scheme_expressive_desc),
    Content(PaletteStyle.Content, R.string.scheme_content, R.string.scheme_content_desc),
    Rainbow(PaletteStyle.Rainbow, R.string.scheme_rainbow, R.string.scheme_rainbow_desc),
    FruitSalad(PaletteStyle.FruitSalad, R.string.scheme_fruit_salad, R.string.scheme_fruit_salad_desc),
    Monochrome(PaletteStyle.Monochrome, R.string.scheme_monochrome, R.string.scheme_monochrome_desc),
}

/** The overall shape language: Classic Material 3 (flat, small corners) or Material Expressive (the app's look so far). */
enum class DesignStyle(val title: Int, val desc: Int) {
    Classic(R.string.design_classic, R.string.design_classic_desc),
    Expressive(R.string.design_expressive, R.string.design_expressive_desc),
}

/**
 * Lede: how the bottom bar's pill moves. Lede (owner, 12 Dec): Follow style is the default, so the bar
 * moves the way the look does (Expressive → Spring, Classic → Glide, E-ink → still); Glide and Spring
 * stay as overrides for the coloured looks. E-ink never moves, whatever is picked.
 */
enum class BarMotion(val title: Int) {
    Follow(R.string.bar_motion_follow),
    Current(R.string.bar_motion_current),
    SolCube(R.string.bar_motion_solcube),
}

/** Lede (owner, 12 Dec): the motion the bottom bar actually uses now; see [BriefStyle.barFeel]. */
enum class BarFeel { Still, Glide, Spring }

/** Lede: when the opening animation (the book) plays: every cold launch, once after an update, or never. */
enum class OpeningMode(val title: Int) {
    EveryLaunch(R.string.opening_every_launch),
    AfterUpdate(R.string.opening_after_update),
    Off(R.string.opening_off),
}

/** Contrast levels: standard, medium, high (Material's 0, 0.5 and 1). */
enum class ContrastLevel(val value: Double, val title: Int) {
    Standard(0.0, R.string.contrast_standard),
    Medium(0.5, R.string.contrast_medium),
    High(1.0, R.string.contrast_high),
}

/**
 * Brief You: the extra Color & Style choices (colour-scheme style, contrast, glass). Kept in their
 * own preferences file (`brief_style`) so Read You's settings are untouched. The values are
 * Compose state, so changing one redraws the app at once.
 */
object BriefStyle {
    private const val FILE = "brief_style"
    private var ready = false

    var scheme by mutableStateOf(SchemeStyle.TonalSpot)
        private set
    var contrast by mutableStateOf(ContrastLevel.Standard)
        private set
    var glass by mutableStateOf(false)
        private set
    var design by mutableStateOf(DesignStyle.Expressive)
        private set
    /** Lede: the e-ink look: paper-toned colours, no glass, flat surfaces. */
    var paper by mutableStateOf(false)

    /** Lede: in E-ink with the light theme, white paper instead of sepia. */
    var paperWhite by mutableStateOf(false)
        private set

    /** Lede: in E-ink, pictures in shades of grey. */
    var paperGreyPictures by mutableStateOf(true)

    /** Lede: the reading page takes its colours from the article's main picture. */
    var pictureColors by mutableStateOf(true)
        private set
    var barMotion by mutableStateOf(BarMotion.Follow) // Lede (owner, 12 Dec): follows the style by default
        private set

    /**
     * Lede (owner, 12 Dec): the bottom bar's motion now. Still in E-ink, with App animations Off and with
     * the E-ink motion style; otherwise the override picked under Bottom bar → Look, or the style's own:
     * Spring for Expressive motion, Glide for Classic.
     */
    fun barFeel(): BarFeel = when {
        paper || LedeMotion.factor <= 0f || LedeMotion.still -> BarFeel.Still
        barMotion == BarMotion.SolCube -> BarFeel.Spring
        barMotion == BarMotion.Current -> BarFeel.Glide
        LedeMotion.effectiveStyle == MotionStyle.Expressive -> BarFeel.Spring
        else -> BarFeel.Glide
    }
    /** Lede (owner, 6 Dec): the glow around the bottom bar's pill, with either motion; off by default. */
    var pillGlow by mutableStateOf(false)
        private set
    var opening by mutableStateOf(OpeningMode.EveryLaunch)
    /** Lede: Hidden settings, unlocked by tapping the version seven times in About (like Android's developer options). */
    var hiddenUnlocked by mutableStateOf(false)
        private set
    /** Lede: the Feeds page shows the Lede logo (with its swish) instead of the account name. */
    var showLogo by mutableStateOf(true)
        private set

    /** Reads the saved choices, once. Safe to call from anywhere, any number of times. */
    fun init(context: Context) {
        if (ready) return
        val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        scheme = SchemeStyle.entries.firstOrNull { it.name == prefs.getString("scheme", null) } ?: SchemeStyle.TonalSpot
        contrast = ContrastLevel.entries.firstOrNull { it.name == prefs.getString("contrast", null) } ?: ContrastLevel.Standard
        glass = prefs.getBoolean("glass", false)
        design = DesignStyle.entries.firstOrNull { it.name == prefs.getString("design", null) } ?: DesignStyle.Expressive
        paper = prefs.getBoolean("paper", false)
        pictureColors = prefs.getBoolean("picture_colors", true)
        paperGreyPictures = prefs.getBoolean("paper_grey_pictures", true)
        paperWhite = prefs.getBoolean("paper_white", false)
        // Lede (owner, 12 Dec): a new key, so everyone starts on Follow style (the old Glide/Spring pick is not carried over).
        barMotion = BarMotion.entries.firstOrNull { it.name == prefs.getString("bar_motion_2", null) } ?: BarMotion.Follow
        pillGlow = prefs.getBoolean("pill_glow", false)
        // Lede: a new key, so the opening animation plays on every launch again for everyone; the choice now lives in Hidden settings.
        opening = OpeningMode.entries.firstOrNull { it.name == prefs.getString("opening_mode", null) } ?: OpeningMode.EveryLaunch
        hiddenUnlocked = prefs.getBoolean("hidden_unlocked", false)
        showLogo = prefs.getBoolean("show_logo", true)
        ready = true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun setScheme(context: Context, value: SchemeStyle) {
        init(context); scheme = value
        prefs(context).edit { putString("scheme", value.name) }
    }

    fun setContrast(context: Context, value: ContrastLevel) {
        init(context); contrast = value
        prefs(context).edit { putString("contrast", value.name) }
    }

    fun setGlass(context: Context, value: Boolean) {
        init(context); glass = value
        prefs(context).edit { putBoolean("glass", value) }
    }

    fun setPaperWhite(context: Context, value: Boolean) {
        init(context); paperWhite = value
        prefs(context).edit { putBoolean("paper_white", value) }
    }

    fun setPaperGreyPictures(context: Context, value: Boolean) {
        init(context); paperGreyPictures = value
        prefs(context).edit { putBoolean("paper_grey_pictures", value) }
    }

    fun setPictureColors(context: Context, value: Boolean) {
        init(context); pictureColors = value
        prefs(context).edit { putBoolean("picture_colors", value) }
    }

    fun setPaper(context: Context, value: Boolean) {
        init(context); paper = value
        prefs(context).edit { putBoolean("paper", value) }
    }

    fun setBarMotion(context: Context, value: BarMotion) {
        init(context); barMotion = value
        prefs(context).edit { putString("bar_motion_2", value.name) }
    }

    fun setPillGlow(context: Context, value: Boolean) {
        init(context); pillGlow = value
        prefs(context).edit { putBoolean("pill_glow", value) }
    }

    fun setShowLogo(context: Context, value: Boolean) {
        init(context); showLogo = value
        prefs(context).edit { putBoolean("show_logo", value) }
    }

    fun setHiddenUnlocked(context: Context, value: Boolean) {
        init(context); hiddenUnlocked = value
        prefs(context).edit { putBoolean("hidden_unlocked", value) }
    }

    fun setOpening(context: Context, value: OpeningMode) {
        init(context); opening = value
        prefs(context).edit { putString("opening_mode", value.name) }
    }

    /** Lede (startup v2): true on the first launch after an update, until the opening has read it. */
    private var updatedThisLaunch = false

    /** Whether this launch follows an update; true once, so a replay plays the style's own opening. */
    fun takeUpdated(): Boolean = updatedThisLaunch.also { updatedThisLaunch = false }

    /**
     * Whether the opening animation plays on this launch. Called once per fresh launch, before the
     * first frame. "After update" compares the app's version code with the one seen last time; the
     * code is stored on every launch, so the animation plays again only after an update.
     */
    fun shouldPlayOpening(context: Context): Boolean {
        init(context)
        val code = try {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } catch (e: Exception) {
            0L
        }
        val last = prefs(context).getLong("opening_version", -1L)
        prefs(context).edit { putLong("opening_version", code) }
        updatedThisLaunch = last != -1L && last != code // Lede (startup v2): the Night opening plays after an update
        return when (opening) {
            OpeningMode.EveryLaunch -> true
            OpeningMode.AfterUpdate -> last != code
            OpeningMode.Off -> false
        }
    }

    fun setDesign(context: Context, value: DesignStyle) {
        init(context)
        val changed = design != value
        design = value
        prefs(context).edit { putString("design", value.name) }
        // Lede: each style brings its own fonts (from the ones in the app). They can still be
        // changed afterwards; they are set again only when the style is switched.
        if (changed) {
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
            when (value) {
                DesignStyle.Expressive -> {
                    me.ash.reader.infrastructure.preference.BasicFontsPreference.GoogleSans.put(context, scope)
                    me.ash.reader.infrastructure.preference.ReadingFontsPreference.Literata.put(context, scope)
                }
                DesignStyle.Classic -> {
                    me.ash.reader.infrastructure.preference.BasicFontsPreference.Inter.put(context, scope)
                    me.ash.reader.infrastructure.preference.ReadingFontsPreference.SourceSerif.put(context, scope)
                }
            }
        }
    }
}
