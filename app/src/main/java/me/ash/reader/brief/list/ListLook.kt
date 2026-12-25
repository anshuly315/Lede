package me.ash.reader.brief.list

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.ListDensity
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.motion.ListMotion
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/** Lede: the day look. Warm and Gray tint the backgrounds and text in light mode; the chosen colour keeps the buttons. */
enum class LedeTheme(val label: String) { Normal("Normal"), Warm("Warm"), Gray("Gray") }

/** Lede: what a list shows (View menu → Layout → Show). Resets each time a list is opened. */
enum class ShowFilter(val label: String) { Everything("Everything"), Pictures("With pictures"), Media("Podcasts & videos"), Long("Long reads") }

/** Lede: fonts the article list can use (all bundled with the app). */
enum class ListFont(val label: String, val res: Int?) {
    App("App font", null),
    Inter("Inter", R.font.inter),
    Literata("Literata", R.font.literata),
    Lora("Lora", R.font.lora),
    Merriweather("Merriweather", R.font.merriweather),
    NotoSerif("Noto Serif", R.font.noto_serif),
    Roboto("Roboto", R.font.roboto),
    Newsreader("Newsreader", R.font.newsreader),
    SourceSerif("Source Serif", R.font.source_serif_4),
    Atkinson("Atkinson Hyperlegible", R.font.atkinson_hyperlegible),
    Lexend("Lexend", R.font.lexend),
    NunitoSans("Nunito Sans", R.font.nunito_sans);

    val family: FontFamily? by lazy { res?.let { FontFamily(Font(it)) } }
}

/**
 * Lede: one list's own choices from the View menu. Null means "as All lists". Kept by list
 * ("feed:<id>", "group:<id>") in prefs `lede_list_look`, one JSON object each; "all" holds the
 * app-wide values of the settings that are new with the View menu (the older ones stay where they
 * were: [BriefLook] and Read You's Flow settings, so Settings and the menu show the same thing).
 */
@Immutable
data class ListStyle(
    val mode: ListMode? = null,
    val density: ListDensity? = null,
    val fontPct: Float? = null,
    val lineHeightPct: Float? = null,
    val font: ListFont? = null,
    val sideMargin: Float? = null,
    val gap: Float? = null,
    val padH: Float? = null,
    val padV: Float? = null,
    val theme: LedeTheme? = null,
    val ascending: Boolean? = null,
    val showAuthor: Boolean? = null,
    val showDesc: Boolean? = null,
    val showImage: Boolean? = null,
    val showIcon: Boolean? = null,
    val showName: Boolean? = null,
    val showTime: Boolean? = null,
    /** Lede (9 Dec): the thin line in the feed's colour at the start of each story (View menu). */
    val colourLine: Boolean? = null,
) {
    val isEmpty get() = this == ListStyle()

    /** Lede (9 Dec): these choices with [over]'s on top, where it has them. */
    fun overlay(over: ListStyle) = ListStyle(
        mode = over.mode ?: mode, density = over.density ?: density, fontPct = over.fontPct ?: fontPct,
        lineHeightPct = over.lineHeightPct ?: lineHeightPct, font = over.font ?: font,
        sideMargin = over.sideMargin ?: sideMargin, gap = over.gap ?: gap, padH = over.padH ?: padH, padV = over.padV ?: padV,
        theme = over.theme ?: theme, ascending = over.ascending ?: ascending, showAuthor = over.showAuthor ?: showAuthor,
        showDesc = over.showDesc ?: showDesc, showImage = over.showImage ?: showImage, showIcon = over.showIcon ?: showIcon,
        showName = over.showName ?: showName, showTime = over.showTime ?: showTime,
    )

    fun toJson(): JSONObject = JSONObject().apply {
        mode?.let { put("mode", it.name) }
        density?.let { put("density", it.name) }
        fontPct?.let { put("fontPct", it.toDouble()) }
        lineHeightPct?.let { put("lineHeightPct", it.toDouble()) }
        font?.let { put("font", it.name) }
        sideMargin?.let { put("sideMargin", it.toDouble()) }
        gap?.let { put("gap", it.toDouble()) }
        padH?.let { put("padH", it.toDouble()) }
        padV?.let { put("padV", it.toDouble()) }
        theme?.let { put("theme", it.name) }
        ascending?.let { put("ascending", it) }
        showAuthor?.let { put("showAuthor", it) }
        showDesc?.let { put("showDesc", it) }
        showImage?.let { put("showImage", it) }
        showIcon?.let { put("showIcon", it) }
        showName?.let { put("showName", it) }
        showTime?.let { put("showTime", it) }
        colourLine?.let { put("colourLine", it) }
    }

    companion object {
        fun of(o: JSONObject): ListStyle {
            fun f(k: String) = if (o.has(k)) o.optDouble(k).toFloat() else null
            fun b(k: String) = if (o.has(k)) o.optBoolean(k) else null
            return ListStyle(
                mode = ListMode.entries.firstOrNull { it.name == o.optString("mode") },
                density = ListDensity.entries.firstOrNull { it.name == o.optString("density") },
                fontPct = f("fontPct"), lineHeightPct = f("lineHeightPct"),
                font = ListFont.entries.firstOrNull { it.name == o.optString("font") },
                sideMargin = f("sideMargin"), gap = f("gap"), padH = f("padH"), padV = f("padV"),
                theme = LedeTheme.entries.firstOrNull { it.name == o.optString("theme") },
                ascending = b("ascending"), showAuthor = b("showAuthor"), showDesc = b("showDesc"),
                showImage = b("showImage"), showIcon = b("showIcon"), showName = b("showName"), showTime = b("showTime"),
                colourLine = b("colourLine"),
            )
        }
    }
}

/** Lede: everything an article row needs to know about how it looks, worked out for the list on screen. */
@Immutable
data class Look(
    val mode: ListMode,
    val density: ListDensity,
    val fontPct: Float,
    val lineHeightPct: Float,
    val font: ListFont,
    val sideMargin: Float,
    val gap: Float,
    val padH: Float,
    val padV: Float,
    val showAuthor: Boolean,
    val showDesc: Boolean,
    val showImage: Boolean,
    val showIcon: Boolean,
    val showName: Boolean,
    val showTime: Boolean,
    val show: ShowFilter,
    val colourLine: Boolean = true,
)

/** Lede: the list on screen ("feed:<id>", "group:<id>"), or null for All / Unread / Starred of everything. */
val LocalListKey = compositionLocalOf<String?> { null }

/**
 * Lede (9 Dec, 2D): in a folder with "Folders show each feed's own look" on, the feed ("feed:<id>")
 * of the row being drawn, when that feed has choices of its own; they go over the folder's.
 */
val LocalRowFeed = compositionLocalOf<String?> { null }

object ListLook {
    private const val FILE = "lede_list_look"
    const val ALL = "all"
    private var ready = false
    private val styles: SnapshotStateMap<String, ListStyle> = mutableStateMapOf()
    private val autoCards: SnapshotStateMap<String, Boolean> = mutableStateMapOf()

    // Defaults of the new measures (dp), matching the row as it was drawn before the View menu.
    const val SIDE_DEFAULT = 12f
    const val GAP_DEFAULT = 0f
    const val PAD_H_DEFAULT = 12f
    const val PAD_V_DEFAULT = 12f
    const val PAD_V_COMPACT = 6f
    const val LINE_DEFAULT = 100f

    /** Makes the open list again (its order changed); set by the list's pager. */
    @Volatile var reloadList: (() -> Unit)? = null

    /** What the open list shows; back to Everything when another list opens. */
    var show by mutableStateOf(ShowFilter.Everything)
    /** Bumped on every change, for things that read the stored styles outside Compose. */
    var version by mutableIntStateOf(0)
        private set

    fun keyOf(feedId: String?, groupId: String?): String? =
        feedId?.let { "feed:$it" } ?: groupId?.let { "group:$it" }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; styles.clear(); autoCards.clear(); init(context); version++ }

    fun init(context: Context) {
        if (ready) return
        ListShapes.init(context) // Lede (9 Dec)
        val p = prefs(context)
        p.all.forEach { (k, v) ->
            when {
                k == "auto_cards" -> (v as? Set<*>)?.forEach { id -> autoCards[id.toString()] = true }
                v is String -> runCatching { styles[k] = ListStyle.of(JSONObject(v)) }
            }
        }
        ready = true
    }

    fun style(key: String?): ListStyle = key?.let { styles[it] } ?: ListStyle()
    fun all(): ListStyle = styles[ALL] ?: ListStyle()

    /** Changes one list's choices ([key] = null or [ALL] for the app-wide ones). */
    fun update(context: Context, key: String?, change: (ListStyle) -> ListStyle) {
        init(context)
        val k = key ?: ALL
        val next = change(style(k))
        if (next.isEmpty) styles.remove(k) else styles[k] = next
        prefs(context).edit { if (next.isEmpty) remove(k) else putString(k, next.toJson().toString()) }
        version++
    }

    /** Forgets everything one list chose for itself. */
    fun reset(context: Context, key: String) = update(context, key) { ListStyle() }

    fun hasOwn(key: String?): Boolean = key != null && key != ALL && styles[key]?.isEmpty == false

    /** Every list with choices of its own (for the feed options mark and resetting). */
    fun ownKeys(): Set<String> = styles.keys.filter { it != ALL }.toSet()

    /** A podcast or video feed with no layout of its own starts as Cards. */
    fun markAutoCards(context: Context, feedId: String) {
        init(context)
        if (autoCards[feedId] == true) return
        autoCards[feedId] = true
        prefs(context).edit { putStringSet("auto_cards", autoCards.keys.toSet()) }
    }

    fun isAutoCards(feedId: String?) = feedId != null && autoCards[feedId] == true

    /** The list's sort: its own, else the Unread setting. */
    fun ascending(feedId: String?, groupId: String?, default: Boolean): Boolean =
        style(keyOf(feedId, groupId)).ascending ?: all().ascending ?: default

    /** The theme for one list (or the app, for null). */
    fun theme(key: String?): LedeTheme = style(key).theme ?: all().theme ?: LedeTheme.Normal

    /** The theme of an article opened from a feed: the feed's own, then its group's, then the app's. */
    fun themeForArticle(feedId: String?, groupId: String?): LedeTheme =
        style(feedId?.let { "feed:$it" }).theme ?: style(groupId?.let { "group:$it" }).theme ?: all().theme ?: LedeTheme.Normal

    fun setTheme(context: Context, key: String?, theme: LedeTheme) = update(context, key) { it.copy(theme = theme) }

    /** Lede (23 Dec): no layout was picked for [key] itself in the View menu. */
    fun modeUnpicked(key: String?): Boolean = style(key).mode == null

    /** The layout in use for [key], as pinching and the menu see it. */
    fun mode(key: String?): ListMode {
        val feedId = key?.takeIf { it.startsWith("feed:") }?.removePrefix("feed:")
        return style(key).mode ?: if (isAutoCards(feedId)) ListMode.Cards else BriefLook.effectiveMode // Lede (adaptive UI): Cards on a wide list until a layout is picked
    }

    /**
     * Lede (9 Dec, 2D): the feed whose own look a row in the list [listKey] takes, or null. Only in a
     * folder, with "Folders show each feed's own look" on, and only for a feed with choices of its own.
     */
    fun rowFeed(listKey: String?, feedId: String?): String? {
        if (!ListShapes.mixedFolder || listKey?.startsWith("group:") != true || feedId == null) return null
        val k = "feed:$feedId"
        return k.takeIf { hasOwn(it) || isAutoCards(feedId) }
    }

    /** Lede (9 Dec, 2D): the layout of a row in [listKey]: its feed's own when [rowFeed] says so, else the list's. */
    fun rowMode(listKey: String?, feedId: String?): ListMode {
        val f = rowFeed(listKey, feedId) ?: return mode(listKey)
        return style(f).mode ?: if (isAutoCards(feedId)) ListMode.Cards else mode(listKey)
    }

    /** Sets the layout of [key] (null: All lists, which is the Lists setting itself). */
    fun setMode(context: Context, key: String?, mode: ListMode) {
        if (mode != mode(key)) ListMotion.layoutChanged() // Lede (8 Dec motion batch): rows morph to the new layout
        if (key == null || key == ALL) BriefLook.setMode(context, mode)
        else update(context, key) { it.copy(mode = mode) }
    }

    /** Lede: the look of the list on screen: its own choices over the app's. */
    @Composable
    fun current(): Look {
        val context = LocalContext.current
        init(context)
        BriefLook.init(context)
        val key = LocalListKey.current
        val rowFeed = LocalRowFeed.current // Lede (9 Dec, 2D)
        @Suppress("UNUSED_VARIABLE") val v = version // read, so a change redraws
        val own = if (rowFeed != null) style(key).overlay(style(rowFeed)) else style(key) // Lede (9 Dec, 2D): the feed's own over the folder's
        val all = all()
        val density = own.density ?: BriefLook.density
        return Look(
            mode = if (rowFeed != null) rowMode(key, rowFeed.removePrefix("feed:")) else mode(key), // Lede (9 Dec, 2D)
            density = density,
            fontPct = own.fontPct ?: BriefLook.listFontPct,
            lineHeightPct = own.lineHeightPct ?: all.lineHeightPct ?: LINE_DEFAULT,
            font = own.font ?: all.font ?: ListFont.App,
            sideMargin = own.sideMargin ?: all.sideMargin ?: SIDE_DEFAULT,
            gap = own.gap ?: all.gap ?: GAP_DEFAULT,
            padH = own.padH ?: all.padH ?: PAD_H_DEFAULT,
            padV = own.padV ?: all.padV ?: if (density == ListDensity.Compact) PAD_V_COMPACT else PAD_V_DEFAULT,
            showAuthor = own.showAuthor ?: all.showAuthor ?: false,
            showDesc = own.showDesc ?: (LocalFlowArticleListDesc.current.value != 0),
            showImage = own.showImage ?: LocalFlowArticleListImage.current.value,
            showIcon = own.showIcon ?: LocalFlowArticleListFeedIcon.current.value,
            showName = own.showName ?: LocalFlowArticleListFeedName.current.value,
            showTime = own.showTime ?: LocalFlowArticleListTime.current.value,
            show = show,
            colourLine = own.colourLine ?: all.colourLine ?: colourLineByLook,
        )
    }
}

/**
 * Lede (owner, 22 Dec: "classic was light and quiet"): until the Colour line tile is tapped (View menu), Classic's
 * lists have no coloured line down the side; Expressive keeps it. A picked value always wins.
 */
val colourLineByLook: Boolean
    get() = !(BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper)
