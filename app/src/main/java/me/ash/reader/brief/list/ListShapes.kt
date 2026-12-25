package me.ash.reader.brief.list

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.motion.ListMotion
import me.ash.reader.brief.ui.adaptive.LedeWideList

/**
 * Lede (9 Dec, owner: "optimise and clean up" the layout options): which layouts draw their stories
 * unevenly, as one choice instead of five switches. Pictures becomes the pinboard (#26), Cards and
 * Text go into two uneven columns, Magazine gets its rhythm (a wide story, two rows, a pair, a row
 * with the picture on the other side). Lives in Advanced settings → Lists and Feeds page, with the
 * mixed folders switch. Prefs `lede_list_shapes`; the earlier switches (in `lede_motion_extras`) are
 * read once when it starts.
 */
enum class UnevenLayouts(val label: String, val desc: String) {
    Off("Even", "Every layout as it has always been"),
    Pictures("Pictures only", "The Pictures layout as a pinboard of tall and short tiles"),
    PicturesCards("Pictures and Cards", "Cards in two uneven columns too; stories without a picture become text cards"),
    All("All layouts", "Also Magazine with a rhythm, and Text only as tiles in the feed's colour");

    val pictures get() = this != Off
    val cards get() = this == PicturesCards || this == All
    val magazine get() = this == All
    val text get() = this == All
}

object ListShapes {
    private const val FILE = "lede_list_shapes"
    private var ready = false

    var uneven by mutableStateOf(UnevenLayouts.Off)
        private set
    /** In a folder, a feed with a layout of its own keeps it, so one list mixes looks (2D). */
    var mixedFolder by mutableStateOf(false)
        private set
    /** Lede (adaptive UI, owner 9 Dec): picked in settings; until then a wide list draws Cards in uneven columns. */
    private var unevenPicked by mutableStateOf(false)

    /** In use now: the pick, or Pictures and Cards for a list alone on a wide screen while nothing was picked. */
    val effective: UnevenLayouts
        get() = if (!unevenPicked && uneven == UnevenLayouts.Off && LedeWideList.alone) UnevenLayouts.PicturesCards else uneven

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        if (!p.contains("uneven")) {
            // The earlier switches in Advanced settings → Motion, read once.
            val old = context.applicationContext.ledePrefs("lede_motion_extras")
            val level = when {
                old.getBoolean("magazine_rhythm", false) || old.getBoolean("uneven_text", false) -> UnevenLayouts.All
                old.getBoolean("uneven_cards", false) -> UnevenLayouts.PicturesCards
                old.getBoolean("pinboard", false) -> UnevenLayouts.Pictures
                else -> UnevenLayouts.Off
            }
            p.edit { putString("uneven", level.name); putBoolean("mixed_folder", old.getBoolean("mixed_folder", false)) }
        }
        uneven = UnevenLayouts.entries.firstOrNull { it.name == p.getString("uneven", null) } ?: UnevenLayouts.Off
        mixedFolder = p.getBoolean("mixed_folder", false)
        unevenPicked = p.getBoolean("uneven_picked", false)
        ready = true
    }

    fun setUneven(context: Context, value: UnevenLayouts) {
        init(context)
        if (value != uneven) ListMotion.layoutChanged()
        uneven = value
        unevenPicked = true
        prefs(context).edit { putString("uneven", value.name); putBoolean("uneven_picked", true) }
    }

    fun setMixedFolder(context: Context, value: Boolean) {
        init(context)
        if (value != mixedFolder) ListMotion.layoutChanged()
        mixedFolder = value
        prefs(context).edit { putBoolean("mixed_folder", value) }
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)
}
