package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (from Brief You a0248da): two switches. Collect reading stats (off: nothing new is counted and the
 * recap stops) and Prepare the AI at start (off: the on-phone model loads when first used, saving memory).
 * Prefs `lede_switches`.
 */
object LedeSwitches {
    private const val FILE = "lede_switches"
    private var ready = false
    var collectStats by mutableStateOf(true)
        private set
    var prepareAi by mutableStateOf(true)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        collectStats = p.getBoolean("collect_stats", true)
        prepareAi = p.getBoolean("prepare_ai", true)
        ready = true
    }

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(FILE)

    fun setCollectStats(context: Context, on: Boolean) { init(context); collectStats = on; prefs(context).edit { putBoolean("collect_stats", on) } }
    fun setPrepareAi(context: Context, on: Boolean) { init(context); prepareAi = on; prefs(context).edit { putBoolean("prepare_ai", on) } }

    /** Whether stats may be counted now (read outside the screens). */
    fun statsOn(context: Context): Boolean { init(context); return collectStats }
}
