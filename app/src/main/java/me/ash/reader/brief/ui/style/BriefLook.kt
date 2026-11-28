package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.R

/** How an article looks in the list: text only, a small picture beside the text (Read You's), or a card. */
enum class ListMode(val title: Int, val desc: Int) {
    Text(R.string.list_mode_text, R.string.list_mode_text_desc),
    Magazine(R.string.list_mode_magazine, R.string.list_mode_magazine_desc),
    Cards(R.string.list_mode_cards, R.string.list_mode_cards_desc),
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
    const val CORNER_DEFAULT = 16f

    var mode by mutableStateOf(ListMode.Magazine)
        private set
    var density by mutableStateOf(ListDensity.Comfortable)
        private set
    /** The picture's size in dp: the side picture's width and height, or half the card picture's height. */
    var imageSize by mutableFloatStateOf(IMAGE_DEFAULT)
        private set
    /** Corner radius in dp of the list pictures and the cards. */
    var corner by mutableFloatStateOf(CORNER_DEFAULT)
        private set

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
    var imageLeft by mutableStateOf(false)
        private set
    /** The small Capy-style bar: icons only, and the name beside the one that is selected. */
    var compactBar by mutableStateOf(false)
        private set

    /** Lede: the article page's bar height in dp (Classic's bar; the thickness of Expressive's pill). */
    var readingBar by mutableStateOf(56f)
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
    var pinchResize by mutableStateOf(true)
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
     * Lede: where the list sits on one scale, 0 to 3. 0..1 is text only (text 80% to 100%), 1..2 is
     * the magazine view (the side picture grows), 2..3 is cards (the card picture grows). Worked out
     * from the settings, so changing them by hand and then pinching carries on from there.
     */
    fun level(): Float = when (mode) {
        ListMode.Text -> ((listFontPct - 80f) / 20f).coerceIn(0f, 1f)
        ListMode.Magazine -> 1f + ((imageSize - 56f) / 54f).coerceIn(0f, 1f)
        ListMode.Cards -> if (classic) 2f else 2f + ((imageSize - 50f) / 40f).coerceIn(0f, 1f)
    }

    /** Sets everything for [level] (Classic stops at the end of Magazine, it has no cards). */
    fun setLevel(context: Context, level: Float) {
        init(context)
        val l = level.coerceIn(0f, if (classic) 1.999f else 3f)
        val newMode: ListMode
        when {
            l < 1f -> { newMode = ListMode.Text; listFontPct = 80f + 20f * l }
            l < 2f -> { newMode = ListMode.Magazine; listFontPct = 100f + 10f * (l - 1f); imageSize = 56f + 54f * (l - 1f) }
            else -> { newMode = ListMode.Cards; listFontPct = 110f + 10f * (l - 2f); imageSize = 50f + 40f * (l - 2f) }
        }
        mode = newMode
        prefs(context).edit {
            putString("mode", newMode.name); putFloat("listFontPct", listFontPct); putFloat("imageSize", imageSize)
        }
    }

    private val classic get() = BriefStyle.design == DesignStyle.Classic
    /** What "automatic" means for each measure, in this design style. */
    fun autoBarHeight(labels: Boolean) = if (classic) 72f else if (labels) 88f else 76f
    fun autoBarSide() = if (classic) 0f else 20f
    fun barHeightDp(labels: Boolean): Float {
        val h = if (barHeight >= 0f) barHeight else autoBarHeight(labels)
        // Brief You: icon + label needs room, otherwise the icon touches the top edge.
        return if (labels) h.coerceAtLeast(MIN_LABEL_BAR) else h
    }
    const val MIN_LABEL_BAR = 68f
    fun barSideDp() = if (classic) 0f else if (barSide >= 0f) barSide else autoBarSide()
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
        mode = ListMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: ListMode.Magazine
        density = ListDensity.entries.firstOrNull { it.name == prefs.getString("density", null) } ?: ListDensity.Comfortable
        imageSize = prefs.getFloat("imageSize", IMAGE_DEFAULT).coerceIn(48f, 140f)
        corner = prefs.getFloat("corner", CORNER_DEFAULT).coerceIn(0f, 32f)
        barHeight = prefs.getFloat("barHeight", -1f)
        barSide = prefs.getFloat("barSide", -1f)
        barBottom = prefs.getFloat("barBottom", 0f)
        compactBar = prefs.getBoolean("compactBar", false)
        readingBar = prefs.getFloat("readingBar", 56f)
        readingBarPadding = prefs.getFloat("readingBarPadding", 10f)
        labelGap = prefs.getFloat("labelGap", 4f).coerceIn(0f, 12f)
        listFontPct = prefs.getFloat("listFontPct", 100f).coerceIn(80f, 140f)
        shortenTitles = prefs.getBoolean("shortenTitles", false)
        imageLeft = prefs.getBoolean("imageLeft", false)
        pinchResize = prefs.getBoolean("pinchResize", true)
        groupSimilar = prefs.getBoolean("groupSimilar", true)
        ready = true
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun setMode(context: Context, value: ListMode) {
        init(context); mode = value
        prefs(context).edit { putString("mode", value.name) }
    }

    fun setDensity(context: Context, value: ListDensity) {
        init(context); density = value
        prefs(context).edit { putString("density", value.name) }
    }

    fun setImageSize(context: Context, value: Float) {
        init(context); imageSize = value.coerceIn(48f, 140f)
        prefs(context).edit { putFloat("imageSize", imageSize) }
    }

    fun setListFontPct(context: Context, value: Float) {
        init(context); listFontPct = value.coerceIn(80f, 140f)
        prefs(context).edit { putFloat("listFontPct", listFontPct) }
    }

    fun setImageLeft(context: Context, value: Boolean) {
        init(context); imageLeft = value
        prefs(context).edit { putBoolean("imageLeft", value) }
    }

    fun setShortenTitles(context: Context, value: Boolean) {
        init(context); shortenTitles = value
        prefs(context).edit { putBoolean("shortenTitles", value) }
    }

    fun setCorner(context: Context, value: Float) {
        init(context); corner = value.coerceIn(0f, 32f)
        prefs(context).edit { putFloat("corner", corner) }
    }
}
