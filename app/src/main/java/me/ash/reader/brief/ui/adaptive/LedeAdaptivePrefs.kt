package me.ash.reader.brief.ui.adaptive

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.motion.ListMotion

/**
 * Lede (adaptive UI, phase 3): the wide-screen switches in Advanced settings → Lists and Feeds page.
 * Both are on by default and change nothing on a phone held upright. Prefs `lede_adaptive`.
 */
object LedeAdaptivePrefs {
    private const val FILE = "lede_adaptive"
    private var ready = false

    /** Two columns of stories in one pane on Medium windows (600–839 dp). */
    var twoColumns by mutableStateOf(true)
        private set

    /** The navigation rail on the left on Expanded windows (840 dp and up). */
    var rail by mutableStateOf(true)
        private set

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        twoColumns = p.getBoolean("two_columns", true)
        rail = p.getBoolean("rail", true)
        ready = true
    }

    fun setTwoColumns(context: Context, value: Boolean) {
        init(context)
        if (value != twoColumns) ListMotion.layoutChanged()
        twoColumns = value
        prefs(context).edit { putBoolean("two_columns", value) }
    }

    fun setRail(context: Context, value: Boolean) {
        init(context)
        rail = value
        prefs(context).edit { putBoolean("rail", value) }
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)
}
