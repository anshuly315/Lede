package me.ash.reader.brief.app

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.ui.plainMessage

/**
 * Lede (audit, 26 Dec, F07 and F08): does what a reader asked of their account (a feed renamed, moved, unfollowed). An account on a
 * server needs its server for that, and without a connection Lede used to close. Now nothing is changed, and a
 * message says why. True when it was done.
 */
internal suspend fun Context.orSayWhy(work: suspend () -> Unit): Boolean =
    try {
        work()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("RLog", "not done: $e")
        val why = whyNot(e)
        withContext(Dispatchers.Main) { ledeToast(this@orSayWhy, why, long = true) }
        false
    }

/** Why the server didn't do it, in words; not the page or the code it answered with. */
internal fun Context.whyNot(fault: Throwable): String {
    val words = fault.plainMessage("")
    return when {
        words == "Unauthorized" || words == "Forbidden" -> getString(R.string.lede_t_server_login)
        words.isBlank() || words == "BadRequest" || words.length > 160 || words.any { it in "<{" } -> getString(R.string.lede_t_server_refused)
        else -> words
    }
}
