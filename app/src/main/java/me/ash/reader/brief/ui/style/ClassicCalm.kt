package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 22 Dec: "classic was light and quiet … go with your pick"): Classic's calm defaults, in one switch
 * (hold "Feeds page" in Settings › "Calm Classic"; on to start with). While on, and only in Classic:
 * - the fold arrows and the folder button have no ring.
 * (Until 23 Dec it also marked the chosen bottom-bar tab by its bold name alone; the owner then asked for Classic's
 * pill, see TabMarks, so that half is gone and the switch's description says only what it still does.)
 * (Owner, 22 Dec: the counts and the Settings icons and lines keep their colour.)
 * Expressive and E-ink are never touched.
 */
object ClassicCalm {
    private const val FILE = "lede_classic_calm"
    private var ready = false
    var on by mutableStateOf(true)
        private set

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        on = context.applicationContext.ledePrefs(FILE).getBoolean("on", true)
        ready = true
    }

    fun set(context: Context, value: Boolean) {
        init(context); on = value
        context.applicationContext.ledePrefs(FILE).edit().putBoolean("on", value).apply()
    }

    /** Calm is on and the look is Classic (not E-ink, which sits on Classic's shapes). */
    val active: Boolean get() = on && BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper
}
