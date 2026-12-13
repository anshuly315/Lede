package me.ash.reader.brief.looks

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlin.math.pow

/**
 * Lede (owner, 12 Dec): the three startup looks, Lede's own in place of Brief You's tour visuals. Each
 * has an opening (later starts, and the first start once picked) and draws the first-run tour.
 */
enum class StartupLook(val label: String) {
    FrontPage("Front page"),
    Night("Night edition"),
    Signal("Signal line"),
}

/** Where (ms) the look's opening has glided into the tour's welcome page (the mock-ups' timelines). */
internal val StartupLook.introEnd: Float
    get() = when (this) {
        StartupLook.FrontPage -> 3400f
        StartupLook.Night -> 3500f
        StartupLook.Signal -> 3200f
    }

/** Later starts: where the drawn opening has its full mark; it holds that frame until [STARTUP_HOLD]. */
internal val StartupLook.holdEnd: Float
    get() = when (this) {
        StartupLook.FrontPage -> 1700f
        StartupLook.Night -> 1800f
        StartupLook.Signal -> 2050f
    }

/**
 * Later starts (and Play full screen): when the ending in the middle begins, the same for every look, so the opening
 * lasts about as long as Classic Signal (2.95 s) whatever its own timeline. Lede (phone check, 12 Dec): it ended at
 * holdEnd before, about 1.8 s, which read as a one-second flash on Night edition.
 */
internal const val STARTUP_HOLD = 2900f

/** How long the ending in the middle takes. */
internal const val END_MS = 600f

/**
 * Lede (owner, 12 Dec): the look the tour is drawn in (prefs `lede_opening`, beside the opening's own
 * choices). Set by Pick your look and by choosing a look in Advanced settings → Motion → Opening animation;
 * Signal line when Pick your look was skipped.
 */
object LookPrefs {
    private const val FILE = "lede_opening"
    private var ready = false
    var tourLook by mutableStateOf(StartupLook.Signal)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        tourLook = StartupLook.entries.firstOrNull { it.name == p.getString("tour_look", null) } ?: StartupLook.Signal
        ready = true
    }

    fun setTourLook(context: Context, look: StartupLook) {
        init(context)
        tourLook = look
        prefs(context).edit { putString("tour_look", look.name) }
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

// ---- Timing helpers (the mock-ups' seg / E / IO / L) ----

/** 0..1 across the window [a, b] ms. */
internal fun seg(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

/** Ease out (cubic). */
internal fun eOut(x: Float): Float = 1f - (1f - x).pow(3)

/** Ease in and out (cubic): the owner's smooth glide, no overshoot. */
internal fun eIO(x: Float): Float = if (x < .5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f

internal fun mixf(a: Float, b: Float, k: Float): Float = a + (b - a) * k
