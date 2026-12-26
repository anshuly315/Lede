package me.ash.reader.brief.lock

import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 26 Dec: "app password / biometric authentication for the app"): a lock inside Lede, off unless it is
 * switched on. It asks the phone's own fingerprint, face or PIN (no password of Lede's own to forget), when Lede is
 * opened and again after it was left for a while. The recent apps view shows no page of Lede meanwhile, and alerts
 * can say only how many stories are new. Widgets still show headlines; a link shared to Read later is saved without
 * unlocking. What is on the phone is not encrypted by this: it keeps a person holding the unlocked phone out of Lede.
 *
 * On a phone whose own screen lock was taken away there is nothing to ask, and Lede opens.
 */
object AppLock {
    const val FILE = "lede_app_lock"

    enum class Again(val minutes: Int, val label: Int) {
        AtOnce(0, R.string.lede_t_lock_at_once),
        One(1, R.string.lede_t_lock_after_1),
        Five(5, R.string.lede_t_lock_after_5),
        Fifteen(15, R.string.lede_t_lock_after_15),
    }

    var on by mutableStateOf(false); private set
    var again by mutableStateOf(Again.One); private set
    var hideHeadlines by mutableStateOf(true); private set

    /** Lede's pages are behind the lock page now. */
    var locked by mutableStateOf(false); private set

    private var leftAt = 0L
    private var read = false

    /** Read once; a start of the app begins locked. */
    fun init(context: Context) {
        if (read) return
        read = true
        val prefs = context.ledePrefs(FILE)
        on = prefs.getBoolean("on", false)
        again = Again.entries.firstOrNull { it.name == prefs.getString("again", null) } ?: Again.One
        hideHeadlines = prefs.getBoolean("hide", true)
        locked = on
    }

    fun setOn(context: Context, value: Boolean) {
        on = value
        if (!value) { locked = false; leftAt = 0L }
        context.ledePrefs(FILE).edit { putBoolean("on", value) }
    }

    fun setAgain(context: Context, value: Again) { again = value; context.ledePrefs(FILE).edit { putString("again", value.name) } }

    fun setHideHeadlines(context: Context, value: Boolean) { hideHeadlines = value; context.ledePrefs(FILE).edit { putBoolean("hide", value) } }

    /** An alert says how many stories are new, and no more. */
    fun hidesHeadlines(context: Context): Boolean { init(context); return on && hideHeadlines }

    /** Lede went out of sight (not for a turn of the phone or a change of theme). */
    fun left(now: Long = SystemClock.elapsedRealtime()) { if (on && !locked) leftAt = now }

    /** Lede is in sight again: locked when it was away for as long as [again] says. */
    fun cameBack(now: Long = SystemClock.elapsedRealtime()) {
        if (on && !locked && leftAt != 0L && now - leftAt >= again.minutes * 60_000L) locked = true
        leftAt = 0L
    }

    fun unlocked() { locked = false; leftAt = 0L }

    /** The phone has a screen lock of its own (PIN, pattern, password), which is what Lede asks. */
    fun canLock(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /** For tests: as after a new start of the app. */
    internal fun readAgain(context: Context) { read = false; leftAt = 0L; init(context) }
}
