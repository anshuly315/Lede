package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf

/**
 * Lede (owner, 14 Dec): how many articles the last refresh brought, per account, for the second line of the
 * Feeds top card ("N new since last refresh"). Counted from the first refresh after this was added; before
 * that there is no number and the line leaves it out. Kept in its own small prefs file (no database change).
 */
object NewSinceRefresh {
    private const val PREFS = "new_since_refresh"
    private val counts = mutableStateMapOf<Int, Int>()
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.forEach { (k, v) ->
                val id = k.toIntOrNull()
                if (id != null && v is Int) counts[id] = v
            }
        }
    }

    /** The last refresh's count for [accountId]; null until a refresh has been counted. */
    fun of(accountId: Int?): Int? = accountId?.let { counts[it] }

    fun set(context: Context, accountId: Int, n: Int) {
        init(context)
        counts[accountId] = n
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(accountId.toString(), n).apply()
        }
    }
}
