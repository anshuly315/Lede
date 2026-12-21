package me.ash.reader.brief.ui.style

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lede (owner, 22 Dec: "classic was light and quiet … go with your pick"): Classic's calm defaults, in one switch
 * (hold "Feeds page" in Settings › "Calm Classic"; on to start with). While on, and only in Classic:
 * - the chosen bottom-bar tab is marked by its bold name alone (no filled pill), until a mark is picked by hand;
 * - the fold arrows and the folder button have no ring.
 * (Owner, 22 Dec: the counts and the Settings icons and lines keep their colour.)
 * Expressive and E-ink are never touched.
 */
object ClassicCalm {
    private const val FILE = "lede_classic_calm"
    private var ready = false
    var on by mutableStateOf(true)
        private set

    fun init(context: Context) {
        if (ready) return
        on = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("on", true)
        ready = true
    }

    fun set(context: Context, value: Boolean) {
        init(context); on = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("on", value).apply()
    }

    /** Calm is on and the look is Classic (not E-ink, which sits on Classic's shapes). */
    val active: Boolean get() = on && BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper
}
