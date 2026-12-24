package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ui.adaptive.LedeWideList

/** How an article looks in the list: text only, a small picture beside the text (Read You's), or a card. */
enum class ListMode(val title: Int, val desc: Int) {
    // Lede: in pinch order, smallest first (Audio is picked from the View menu only).
    Headlines(R.string.list_mode_headlines, R.string.list_mode_headlines_desc),
    Text(R.string.list_mode_text, R.string.list_mode_text_desc),
    Magazine(R.string.list_mode_magazine, R.string.list_mode_magazine_desc),
    Social(R.string.list_mode_social, R.string.list_mode_social_desc),
    Audio(R.string.list_mode_audio, R.string.list_mode_audio_desc),
    Cards(R.string.list_mode_cards, R.string.list_mode_cards_desc),
    Video(R.string.list_mode_video, R.string.list_mode_video_desc),
    Pictures(R.string.list_mode_pictures, R.string.list_mode_pictures_desc),
}

enum class ListDensity(val title: Int) {
    Comfortable(R.string.density_comfortable),
    Compact(R.string.density_compact),
}

/**
 * Brief You: how the article list looks (view mode, density, picture size, corner roundness). Own
 * preferences file (`brief_look`); the values are Compose state, so the list redraws as a slider moves.
 */
object BriefLook {
    private const val FILE = "brief_look"
    private var ready = false

    const val IMAGE_DEFAULT = 80f
    /** Lede (owner, 24 Dec, "80 and 92"): Classic's picture sits on the left and starts bigger. */
    const val IMAGE_DEFAULT_CLASSIC = 92f
    /** The side picture's size at the two ends of a pinch. The Picture size slider still goes from 48 to 140. */
    const val IMAGE_PINCH_MIN = 72f
    const val IMAGE_PINCH_MAX = 110f
    const val CORNER_DEFAULT = 16f

    /**
     * Lede (owner, 22 Dec: "in classic keep the default view title while in expressive the default can be list view"):
     * each look keeps its own list layout. Until one is picked in a look, Classic starts in Titles and Expressive in
     * Magazine. The layout picked before this (one for every look) stays as Expressive's and E-ink's.
     */
    private val modePicks = androidx.compose.runtime.mutableStateMapOf<String, ListMode>()
    private fun lookKey(): String = if (BriefStyle.paper) "eink" else if (BriefStyle.design == DesignStyle.Classic) "classic" else "expressive"

    /**
     * Lede (owner, 24 Dec, picture "Pictures in the story list"): what a look starts with until the reader picks.
     * Classic: Magazine with the picture on the left, 92 dp, in Classic's 8 dp corners (it was the newspaper list,
     * which stays one tap away as "Text only"). Expressive: Magazine, 80 dp on the right. E-ink: the newspaper list.
     */
    fun defaultMode(look: String): ListMode = if (look == "eink") ListMode.Text else ListMode.Magazine
    fun defaultImage(look: String): Float = if (look == "classic") IMAGE_DEFAULT_CLASSIC else IMAGE_DEFAULT
    fun defaultImageLeft(look: String): Boolean = look == "classic"
    /** The side picture's size [inside] a pinch's Magazine step (0 to 1). It went down to 56 dp, too small to make out. */
    fun pinchImage(inside: Float): Float = IMAGE_PINCH_MIN + (IMAGE_PINCH_MAX - IMAGE_PINCH_MIN) * inside.coerceIn(0f, 1f)
    /**
     * A stored size that was never a choice: under the pinch's new floor (a pinch left it there), or exactly the old
     * start (every pinch wrote the size back, moved or not). The 24 Dec clean-up forgets these once.
     */
    fun staleImage(stored: Float): Boolean = stored < IMAGE_PINCH_MIN || stored == IMAGE_DEFAULT
    var mode: ListMode
        get() = modePicks[lookKey()] ?: defaultMode(lookKey()) // Lede (owner, 24 Dec): Classic starts in Magazine (it was the newspaper list since 23 Dec)
        private set(value) { modePicks[lookKey()] = value }
    var density by mutableStateOf(ListDensity.Comfortable)
        private set
    /** The picture's size in dp: the side picture's width and height, or half the card picture's height. */
    val imageSize: Float get() = if (imagePicked) imageStored else defaultImage(lookKey())
    private var imageStored by mutableFloatStateOf(IMAGE_DEFAULT)
    private var imagePicked by mutableStateOf(false)
    /** Corner radius in dp of the list pictures and the cards. */
    private var cornerStored by mutableFloatStateOf(CORNER_DEFAULT)
    private var cornerPicked by mutableStateOf(false)
    /**
     * Lede (design round 2, 20 Dec): until the reader moves the Corners slider, Classic's pictures take
     * Classic's small corner (8 dp) rather than the 16 dp made for Expressive.
     */
    val corner: Float
        get() = if (!cornerPicked && BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper) 8f else cornerStored

    /** The bottom bar's own measures in dp; -1 means "automatic" (it depends on the design style). */
    var barHeight by mutableFloatStateOf(-1f)
        private set
    var barSide by mutableFloatStateOf(-1f)
        private set
    var barBottom by mutableFloatStateOf(0f)
        private set
    /** Size of the text in the article list, in percent (100 = normal), and whether titles stop at two lines (from Capy Reader). */
    var listFontPct by mutableFloatStateOf(100f)
        private set
    var shortenTitles by mutableStateOf(false)
        private set
    /** Lede: in the Magazine view the picture sits on the left of the title instead of the right. */
    val imageLeft: Boolean get() = if (imageLeftPicked) imageLeftStored else defaultImageLeft(lookKey())
    private var imageLeftStored by mutableStateOf(false)
    private var imageLeftPicked by mutableStateOf(false)
    /** The small Capy-style bar: icons only, and the name beside the one that is selected. */
    var compactBar by mutableStateOf(false)
        private set

    /** Lede: the article page's bar height in dp (Classic's bar; the thickness of Expressive's pill). */
    var readingBar by mutableStateOf(READING_BAR_DEFAULT)
        private set

    fun setReadingBar(context: Context, value: Float) {
        init(context); readingBar = value.coerceIn(44f, 72f)
        prefs(context).edit { putFloat("readingBar", readingBar) }
    }

    /** Lede: the space at the ends of the article page's pill and between its buttons, in dp (roadmap item 5). */
    var readingBarPadding by mutableStateOf(10f)
        private set

    fun setReadingBarPadding(context: Context, value: Float) {
        init(context); readingBarPadding = value.coerceIn(2f, 28f)
        prefs(context).edit { putFloat("readingBarPadding", readingBarPadding) }
    }

    /** Lede: the space between a tab's icon and its name in the bottom bar, in dp. */
    var labelGap by mutableStateOf(4f)
        private set

    fun setLabelGap(context: Context, value: Float) {
        init(context); labelGap = value.coerceIn(0f, 12f)
        prefs(context).edit { putFloat("labelGap", labelGap) }
    }

    /** Lede: pinch the list to resize it (Text, then Cards, then Magazine). */
    var pinchResize by mutableStateOf(false) // Lede (owner, 25 Dec): off to start with in every look; the switch is on the List defaults page
        private set

    /** Lede: in the All and Unread lists, similar stories sit under the first one in a sideways strip. */
    var groupSimilar by mutableStateOf(true)
        private set

    fun setGroupSimilar(context: Context, value: Boolean) {
        init(context); groupSimilar = value
        prefs(context).edit { putBoolean("groupSimilar", value) }
    }

    fun setPinchResize(context: Context, value: Boolean) {
        init(context); pinchResize = value
        prefs(context).edit { putBoolean("pinchResize", value) }
    }

    /**
     * Lede: the layouts a pinch steps through, smallest first. Text, Magazine and Cards also grow
     * inside their step (text size, side picture, card picture), as before; the others are one stop
     * each. Classic has no cards look, so Cards is left out there; Audio is chosen from the menu.
     */
    fun pinchSteps(): List<ListMode> = ListMode.entries.filter { it != ListMode.Audio && (it != ListMode.Cards || !classic) }

    /** Lede: where [m] sits on the pinch scale (0 up to the number of steps), from the settings. */
    fun level(m: ListMode = mode): Float {
        val steps = pinchSteps()
        val i = steps.indexOf(m).let { if (it < 0) steps.indexOf(ListMode.Magazine) else it }
        val inside = when (m) {
            ListMode.Text -> ((listFontPct - 80f) / 20f).coerceIn(0f, 1f)
            ListMode.Magazine -> ((imageSize - IMAGE_PINCH_MIN) / (IMAGE_PINCH_MAX - IMAGE_PINCH_MIN)).coerceIn(0f, 1f)
            ListMode.Cards -> ((imageSize - 50f) / 40f).coerceIn(0f, 1f)
            else -> 0.5f
        }
        return i + inside
    }

    fun maxLevel(): Float = pinchSteps().size - 0.001f

    /** Lede: the layout for a pinch [level], and the measures inside it; returns the layout. */
    fun setLevel(context: Context, level: Float, changeMode: Boolean = true): ListMode {
        init(context)
        val steps = pinchSteps()
        val l = level.coerceIn(0f, maxLevel())
        val newMode = steps[l.toInt().coerceIn(0, steps.lastIndex)]
        val inside = l - l.toInt()
        when (newMode) {
            ListMode.Text -> listFontPct = 80f + 20f * inside
            ListMode.Magazine -> { listFontPct = 100f + 10f * inside; imageStored = pinchImage(inside); imagePicked = true }
            ListMode.Cards -> { listFontPct = 110f + 10f * inside; imageStored = 50f + 40f * inside; imagePicked = true }
            else -> {}
        }
        if (changeMode) mode = newMode
        prefs(context).edit {
            if (changeMode) putString("mode_" + lookKey(), newMode.name)
            putFloat("listFontPct", listFontPct); if (imagePicked) putFloat("imageSize", imageStored) // only a size that was picked: a pinch in Text must not fix the look's own start
        }
        return newMode
    }

    private val classic get() = BriefStyle.design == DesignStyle.Classic
    /** Lede (owner, 12 Dec): the bottom bar is the flat, docked strip in Classic and always in E-ink. */
    private val flatBar get() = classic || BriefStyle.paper
    /** What "automatic" means for each measure, in this design style. */
    // Lede (owner, 24 Dec: "bit thinner ... in all the views since they look big with empty space in them"): Classic's
    // strip 58 to 52 (58 was the owner's on 23 Dec), E-ink's 72 to 62, the floating bar 76 to 64 (88 to 78 with names).
    fun autoBarHeight(labels: Boolean) = if (classic && !BriefStyle.paper) 52f else if (flatBar) 62f else if (labels) 78f else 64f
    fun autoBarSide() = if (flatBar) 0f else 20f
    fun barHeightDp(labels: Boolean): Float {
        val h = if (barHeight >= 0f) barHeight else autoBarHeight(labels)
        // Brief You: icon + label needs room, otherwise the icon touches the top edge.
        return if (labels) h.coerceAtLeast(MIN_LABEL_BAR) else h
    }
    const val MIN_LABEL_BAR = 68f
    /** Lede (owner, 24 Dec): the article page's bar was 56 thick round 48 dp buttons; now 50, with the same buttons. */
    const val READING_BAR_DEFAULT = 50f
    /** How much thicker the article page's bar is than its buttons (1 dp above and below; it was 4 and 4). */
    const val READING_BAR_EDGE = 2f
    /** Lede (owner, 24 Dec): the compact bar, 56 before. */
    const val COMPACT_BAR_DEFAULT = 52f
    fun barSideDp() = if (flatBar) 0f else if (barSide >= 0f) barSide else autoBarSide()
    /** Classic bar corners: square at the screen edge, rounding off as the bar moves in from the sides (a pill from 20 dp). */
    fun classicBarCorner(): Float = (barSideDp() * 1.6f).coerceIn(0f, 32f)

    fun setBarHeight(context: Context, value: Float) {
        init(context); barHeight = value.coerceIn(48f, 100f)
        prefs(context).edit { putFloat("barHeight", barHeight) }
    }

    fun setBarSide(context: Context, value: Float) {
        init(context); barSide = value.coerceIn(0f, 32f)
        prefs(context).edit { putFloat("barSide", barSide) }
    }

    fun setBarBottom(context: Context, value: Float) {
        init(context); barBottom = value.coerceIn(0f, 32f)
        prefs(context).edit { putFloat("barBottom", barBottom) }
    }

    fun setCompactBar(context: Context, value: Boolean) {
        init(context); compactBar = value
        prefs(context).edit { putBoolean("compactBar", value) }
    }

    fun resetBar(context: Context) {
        init(context); barHeight = -1f; barSide = -1f; barBottom = 0f
        prefs(context).edit { remove("barHeight"); remove("barSide"); remove("barBottom") }
    }

    fun init(context: Context) {
        if (ready) return
        val prefs = prefs(context)
        // Lede (owner, 23 Dec): Classic's list became the newspaper list. A stored "Headlines" (Classic's start until
        // now, and what a pinch left behind) gives way to it once; picked again afterwards, it stays.
        if (!prefs.getBoolean("mode23Dec", false)) {
            val wasTitles = prefs.getString("mode_classic", null) == ListMode.Headlines.name
            prefs.edit { putBoolean("mode23Dec", true); if (wasTitles) remove("mode_classic") }
        }
        // Lede (owner, 24 Dec): the picture's size starts per look. A stored size that was never a choice is forgotten once.
        if (!prefs.getBoolean("image24Dec", false)) {
            val stale = prefs.contains("imageSize") && staleImage(prefs.getFloat("imageSize", IMAGE_DEFAULT))
            prefs.edit { putBoolean("image24Dec", true); if (stale) remove("imageSize") }
        }
        val old = ListMode.entries.firstOrNull { it.name == prefs.getString("mode", null) }
        for (l in listOf("classic", "expressive", "eink")) {
            val own = ListMode.entries.firstOrNull { it.name == prefs.getString("mode_$l", null) } ?: if (l == "expressive") old else null
            if (own != null) modePicks[l] = own
        }
        density = ListDensity.entries.firstOrNull { it.name == prefs.getString("density", null) } ?: ListDensity.Comfortable
        imagePicked = prefs.contains("imageSize")
        imageStored = prefs.getFloat("imageSize", IMAGE_DEFAULT).coerceIn(48f, 140f)
        cornerStored = prefs.getFloat("corner", CORNER_DEFAULT).coerceIn(0f, 32f)
        cornerPicked = prefs.contains("corner")
        barHeight = prefs.getFloat("barHeight", -1f)
        barSide = prefs.getFloat("barSide", -1f)
        barBottom = prefs.getFloat("barBottom", 0f)
        compactBar = prefs.getBoolean("compactBar", false)
        readingBar = prefs.getFloat("readingBar", READING_BAR_DEFAULT)
        readingBarPadding = prefs.getFloat("readingBarPadding", 10f)
        labelGap = prefs.getFloat("labelGap", 4f).coerceIn(0f, 12f)
        listFontPct = prefs.getFloat("listFontPct", 100f).coerceIn(80f, 140f)
        shortenTitles = prefs.getBoolean("shortenTitles", false)
        imageLeftPicked = prefs.contains("imageLeft")
        imageLeftStored = prefs.getBoolean("imageLeft", false)
        pinchResize = prefs.getBoolean("pinchResize", false) // Lede (owner, 25 Dec): off unless it was switched on
        groupSimilar = prefs.getBoolean("groupSimilar", true)
        ready = true
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)

    /** For tests: reads the settings file again. */
    internal fun reload(context: Context) { ready = false; modePicks.clear(); init(context) }

    /** Lede (adaptive UI, owner 9 Dec): a layout has been picked; until then a wide list starts in Cards. */
    val modePicked: Boolean get() = lookKey() in modePicks

    /** The layout a list without its own uses: the pick, or Cards for a list alone on a wide screen (600 dp and up). */
    val effectiveMode: ListMode
        get() = if (!modePicked && LedeWideList.alone) ListMode.Cards else mode

    fun setMode(context: Context, value: ListMode) {
        init(context); mode = value
        prefs(context).edit { putString("mode_" + lookKey(), value.name) }
    }

    fun setDensity(context: Context, value: ListDensity) {
        init(context); density = value
        prefs(context).edit { putString("density", value.name) }
    }

    fun setImageSize(context: Context, value: Float) {
        init(context); imageStored = value.coerceIn(48f, 140f); imagePicked = true
        prefs(context).edit { putFloat("imageSize", imageStored) }
    }

    fun setListFontPct(context: Context, value: Float) {
        init(context); listFontPct = value.coerceIn(80f, 140f)
        prefs(context).edit { putFloat("listFontPct", listFontPct) }
    }

    fun setImageLeft(context: Context, value: Boolean) {
        init(context); imageLeftStored = value; imageLeftPicked = true
        prefs(context).edit { putBoolean("imageLeft", value) }
    }

    fun setShortenTitles(context: Context, value: Boolean) {
        init(context); shortenTitles = value
        prefs(context).edit { putBoolean("shortenTitles", value) }
    }

    fun setCorner(context: Context, value: Float) {
        init(context); cornerStored = value.coerceIn(0f, 32f); cornerPicked = true
        prefs(context).edit { putFloat("corner", cornerStored) }
    }
}
