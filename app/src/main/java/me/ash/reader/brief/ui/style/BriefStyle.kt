package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.materialkolor.PaletteStyle
import me.ash.reader.R
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import me.ash.reader.infrastructure.preference.BasicFontsPreference
import me.ash.reader.infrastructure.preference.ReadingFontsPreference
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put
import me.ash.reader.brief.backup.ledePrefs
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex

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
    Still(R.string.bar_motion_still), // Lede (owner, 21 Dec): no motion in the bar, in any style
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
        paper || LedeMotion.factor <= 0f || LedeMotion.still || barMotion == BarMotion.Still -> BarFeel.Still
        barMotion == BarMotion.SolCube -> BarFeel.Spring
        barMotion == BarMotion.Current -> BarFeel.Glide
        LedeMotion.effectiveStyle == MotionStyle.Expressive -> BarFeel.Spring
        else -> BarFeel.Glide
    }
    /** Lede (owner, 6 Dec): the glow around the bottom bar's pill, with either motion; off by default. */
    var pillGlow by mutableStateOf(false)
        private set
    /** Lede (owner, 17 Dec): the ink and orange line along the top of Classic's docked bottom bar; on by default. */
    var barRules by mutableStateOf(true)
        private set
    var opening by mutableStateOf(OpeningMode.EveryLaunch)
    /** Lede: Hidden settings, unlocked by tapping the version seven times in About (like Android's developer options). */
    var hiddenUnlocked by mutableStateOf(false)
        private set
    /** Lede: the Feeds page shows the Lede logo (with its swish) instead of the account name. */
    var showLogo by mutableStateOf(true)
        private set

    /** Reads the saved choices, once. Safe to call from anywhere, any number of times. */
    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        ClassicCalm.init(context)
        val prefs = context.applicationContext.ledePrefs(FILE)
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
        barRules = prefs.getBoolean("bar_rules", true)
        // Lede: a new key, so the opening animation plays on every launch again for everyone; the choice now lives in Hidden settings.
        opening = OpeningMode.entries.firstOrNull { it.name == prefs.getString("opening_mode", null) } ?: OpeningMode.EveryLaunch
        hiddenUnlocked = prefs.getBoolean("hidden_unlocked", false)
        showLogo = prefs.getBoolean("show_logo", true)
        ready = true
        listsOnce(context)
        listsNewsOnce(context)
    }

    private fun prefs(context: Context) =
        context.applicationContext.ledePrefs(FILE)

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

    fun setBarRules(context: Context, value: Boolean) {
        init(context); barRules = value
        prefs(context).edit { putBoolean("bar_rules", value) }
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
            PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0)) // Lede (audit, 24 Dec, Lint): longVersionCode itself does not exist on Android 8.0 and 8.1, where this crashed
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
        design = value
        prefs(context).edit { putString("design", value.name) }
    }

    /** Lede: the three looks the style pickers offer. E-ink keeps Classic's shapes underneath. */
    private fun lookName(design: DesignStyle, paper: Boolean) = if (paper) "Eink" else design.name

    /** Lede (owner, 26 Dec): the look in use, by the name its own choices are kept under (Classic, Expressive or Eink). */
    val lookInUse: String get() = lookName(design, paper)

    /** Lede (owner, 26 Dec, LookReset): the look in use takes its row of the list table again, as on a first start. */
    internal suspend fun ownLists(context: Context) = fontSwitch.withLock { applyLists(context.applicationContext, listTable(lookInUse)) }

    /** One switch at a time, so quick taps can't save one look's fonts under another. */
    private val fontSwitch = Mutex()

    /**
     * Lede (owner, 14 Dec): switches the look (Classic, Expressive, or E-ink when [design] is null) and
     * its fonts. The app and reading fonts in use are remembered for the look being left, and the look
     * being entered gets back the fonts last used in it; a look never visited (or after app data is
     * cleared) starts with its own defaults: Expressive Google Sans + Literata, Classic and E-ink
     * Inter + Source Serif 4. Kept in this preferences file, so no database change. A font left on
     * "Matches the look" is not remembered, so that look's defaults come back for it.
     */
    fun setLook(context: Context, design: DesignStyle?) {
        init(context)
        val fromDesign = this.design
        val fromPaper = paper
        val toDesign = design ?: DesignStyle.Classic
        val toPaper = design == null
        if (fromDesign == toDesign && fromPaper == toPaper) return
        val from = lookName(fromDesign, fromPaper)
        val to = lookName(toDesign, toPaper)
        if (paper != toPaper) setPaper(context, toPaper)
        if (this.design != toDesign) setDesign(context, toDesign)
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            fontSwitch.withLock { switchFonts(app, from, to); switchLists(app, from, to) }
        }
    }

    /**
     * Lede (owner, 22 Dec, the look table he approved): what a story list shows is kept per look, as the fonts are.
     * [desc] is the summary (0 none, 1 short), then the picture, the feed's icon and name, the time, the density and
     * the title size. A look never visited starts from this table; one that was gets back what it had when left.
     */
    private class ListSet(val desc: Int, val image: Boolean, val icon: Boolean, val name: Boolean, val time: Boolean, val density: ListDensity, val fontPct: Float)

    private fun listTable(look: String) = when (look) {
        "Eink" -> ListSet(1, false, false, true, true, ListDensity.Comfortable, 110f)
        DesignStyle.Classic.name -> ListSet(1, false, false, true, true, ListDensity.Comfortable, 100f) // Lede (owner, 23 Dec): the newspaper list: feed and time, headline, two lines of text, no picture
        else -> ListSet(0, true, true, true, true, ListDensity.Comfortable, 100f) // Lede (owner, 24 Dec, pick 8): Expressive's rows carried no time at all; the time now follows the feed's name
    }

    private suspend fun applyLists(context: Context, set: ListSet) {
        val store = context.dataStore
        store.put(DataStoreKey.flowArticleListDesc, set.desc)
        store.put(DataStoreKey.flowArticleListImage, set.image)
        store.put(DataStoreKey.flowArticleListFeedIcon, set.icon)
        store.put(DataStoreKey.flowArticleListFeedName, set.name)
        store.put(DataStoreKey.flowArticleListTime, set.time)
        kotlinx.coroutines.withContext(Dispatchers.Main) {
            BriefLook.setDensity(context, set.density)
            BriefLook.setListFontPct(context, set.fontPct)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun switchLists(context: Context, from: String, to: String) {
        val now = context.dataStore.data.first()
        fun bool(name: String, default: Boolean) = (DataStoreKey.keys[name]?.key as? Preferences.Key<Boolean>)?.let { now[it] } ?: default
        val descNow = (DataStoreKey.keys[DataStoreKey.flowArticleListDesc]?.key as? Preferences.Key<Int>)?.let { now[it] } ?: 1
        BriefLook.init(context)
        prefs(context).edit {
            putInt("list_desc_$from", descNow)
            putBoolean("list_image_$from", bool(DataStoreKey.flowArticleListImage, true))
            putBoolean("list_icon_$from", bool(DataStoreKey.flowArticleListFeedIcon, true))
            putBoolean("list_name_$from", bool(DataStoreKey.flowArticleListFeedName, true))
            putBoolean("list_time_$from", bool(DataStoreKey.flowArticleListTime, true))
            putString("list_density_$from", BriefLook.density.name)
            putFloat("list_font_$from", BriefLook.listFontPct)
        }
        val p = prefs(context)
        val t = listTable(to)
        applyLists(context, if (!p.contains("list_desc_$to")) t else ListSet(
            p.getInt("list_desc_$to", t.desc), p.getBoolean("list_image_$to", t.image), p.getBoolean("list_icon_$to", t.icon),
            p.getBoolean("list_name_$to", t.name), p.getBoolean("list_time_$to", t.time),
            ListDensity.entries.firstOrNull { it.name == p.getString("list_density_$to", null) } ?: t.density, p.getFloat("list_font_$to", t.fontPct),
        ))
    }

    /**
     * Lede (owner, 23 Dec): once, on the update that made Classic's list the newspaper list: Classic takes its new
     * row of the table, now if it is the look in use, else the next time it is switched to.
     */
    private fun listsNewsOnce(context: Context) {
        val p = prefs(context)
        if (p.getBoolean("lists23Dec", false)) return
        val classic = DesignStyle.Classic.name
        p.edit {
            putBoolean("lists23Dec", true)
            listOf("desc", "image", "icon", "name", "time", "density", "font").forEach { remove("list_${it}_$classic") }
        }
        if (lookName(design, paper) != classic) return
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch { fontSwitch.withLock { applyLists(app, listTable(classic)) } }
    }

    /** Once, on the update that brought the table: the look in use takes its row of it. */
    private fun listsOnce(context: Context) {
        val p = prefs(context)
        if (p.getBoolean("lists22Dec", false)) return
        p.edit { putBoolean("lists22Dec", true) }
        val app = context.applicationContext
        val look = lookName(design, paper)
        CoroutineScope(Dispatchers.IO).launch { fontSwitch.withLock { applyLists(app, listTable(look)) } }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun switchFonts(context: Context, from: String, to: String) {
        val store = context.dataStore
        val now = store.data.first()
        val basicKey = DataStoreKey.keys[DataStoreKey.basicFonts]?.key as? Preferences.Key<Int>
        val readingKey = DataStoreKey.keys[DataStoreKey.readingFonts]?.key as? Preferences.Key<Int>
        val basicNow = basicKey?.let { now[it] }
        val readingNow = readingKey?.let { now[it] }
        prefs(context).edit {
            if (basicNow == null || basicNow == BasicFontsPreference.ByLook.value) remove("font_app_$from")
            else putInt("font_app_$from", basicNow)
            if (readingNow == null || readingNow == ReadingFontsPreference.ByLook.value) remove("font_reading_$from")
            else putInt("font_reading_$from", readingNow)
        }
        val p = prefs(context)
        val expressive = to == DesignStyle.Expressive.name
        val basic = if (p.contains("font_app_$to")) p.getInt("font_app_$to", 0)
            else if (expressive) BasicFontsPreference.GoogleSans.value else BasicFontsPreference.Inter.value
        val reading = if (p.contains("font_reading_$to")) p.getInt("font_reading_$to", 0)
            else if (expressive) ReadingFontsPreference.Literata.value else ReadingFontsPreference.SourceSerif.value
        // Written straight to the store, not through the font's put(), so an External font doesn't restart
        // the app in the middle of a style switch; it loads on the next start, as after a restore.
        store.put(DataStoreKey.basicFonts, basic)
        store.put(DataStoreKey.readingFonts, reading)
    }
}
