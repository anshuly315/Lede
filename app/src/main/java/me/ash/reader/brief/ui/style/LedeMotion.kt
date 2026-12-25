package me.ash.reader.brief.ui.style

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.backup.ledePrefs

/** Lede: how much the whole app moves (Hidden settings → Animation). */
enum class MotionLevel(val title: Int, val desc: Int) {
    System(R.string.motion_system, R.string.motion_system_desc),
    Full(R.string.motion_full, R.string.motion_full_desc),
    Fast(R.string.motion_fast, R.string.motion_fast_desc),
    Off(R.string.motion_off, R.string.motion_off_desc),
}

/**
 * Lede (owner, 9 Dec): how the app moves, beside how fast. Follow the design by default
 * (Expressive look → springy, Classic → smooth with no overshoot, E-ink → still), or pick one.
 */
enum class MotionStyle(val label: String) {
    Design("Follow the design"),
    Expressive("Expressive · springy, with a little overshoot"),
    Classic("Classic · smooth and quick, no overshoot"),
    Still("E-ink · nothing moves, changes appear at once"),
}

/**
 * Lede: one speed for every animation in the app. Compose times its animations by the
 * [MotionDurationScale] in the window's recomposer; Android's own one reads "Animator duration
 * scale" from Developer options. [install] gives the window ours instead, which reads the setting
 * on every frame, so a change applies at once:
 * - System: Android's scale (the default, as before);
 * - Full: normal speed, even when Android's is slowed or off;
 * - Fast: everything at a little over half its time;
 * - Off: every animation ends at once (the opening animation is skipped too).
 */
object LedeMotion {
    private const val FILE = "lede_motion"
    private var ready = false
    private var app: Context? = null

    var level by mutableStateOf(MotionLevel.System)
        private set

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        app = context.applicationContext
        level = MotionLevel.entries.firstOrNull { it.name == prefs(context).getString("level", null) } ?: MotionLevel.System
        style = MotionStyle.entries.firstOrNull { it.name == prefs(context).getString("style", null) } ?: MotionStyle.Design
        ready = true
    }

    var style by mutableStateOf(MotionStyle.Design)
        private set

    fun setStyle(context: Context, value: MotionStyle) {
        init(context)
        style = value
        prefs(context).edit { putString("style", value.name) }
    }

    /** The style in use: [style], or the one that goes with the current design. */
    val effectiveStyle: MotionStyle
        // Lede (owner, 12 Dec): E-ink is always still, whatever motion style or speed is chosen (the choices are kept for the other looks).
        get() = if (BriefStyle.paper) MotionStyle.Still else when (style) {
            MotionStyle.Design -> when {
                BriefStyle.paper -> MotionStyle.Still
                BriefStyle.design == DesignStyle.Expressive -> MotionStyle.Expressive
                else -> MotionStyle.Classic
            }
            else -> style
        }

    /** True when the motion style is E-ink: decorative motion stays still. */
    val still: Boolean get() = effectiveStyle == MotionStyle.Still

    fun set(context: Context, value: MotionLevel) {
        init(context)
        level = value
        prefs(context).edit { putString("level", value.name) }
    }

    /** The factor every animation's duration is multiplied by now. */
    val factor: Float
        get() = if (BriefStyle.paper) 0f else when (level) { // Lede (owner, 12 Dec): E-ink never moves
            MotionLevel.System -> if (still) 0f else systemScale() * classicTrim // Lede (owner, 8 Dec): E-ink is still, unless a speed is chosen
            MotionLevel.Full -> 1f * classicTrim
            MotionLevel.Fast -> 0.55f * classicTrim
            MotionLevel.Off -> 0f
        }

    /** Lede (26 Dec): motion is switched off by the reader, here or in Android; E-ink's stillness, which is the look's own, is not that. */
    val switchedOff: Boolean get() = level == MotionLevel.Off || (level == MotionLevel.System && systemScale() <= 0f)

    /** Lede (9 Dec): Classic motion is a touch quicker than Expressive's springs. */
    private val classicTrim: Float get() = if (effectiveStyle == MotionStyle.Classic) 0.85f else 1f

    /** Lede (owner, 8 Dec): bounce and wobble belong to Expressive; Classic settles without overshoot and E-ink does not move. */
    val bouncy: Boolean get() = factor > 0f && effectiveStyle == MotionStyle.Expressive

    /** [expressive] (a spring's damping ratio below 1) in Expressive; no bounce (1) in Classic and E-ink. */
    fun bounce(expressive: Float): Float = if (bouncy) expressive else 1f

    private fun systemScale(): Float =
        app?.let { runCatching { Settings.Global.getFloat(it.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrNull() } ?: 1f

    private object Scale : MotionDurationScale {
        override val scaleFactor: Float get() = factor
    }

    /** Call in onCreate before setContent: the window's compositions run on a recomposer with [Scale]. */
    @OptIn(InternalComposeUiApi::class)
    fun install(activity: ComponentActivity) {
        init(activity)
        val decor = activity.window.decorView
        decor.compositionContext = decor.createLifecycleAwareWindowRecomposer(Scale, activity.lifecycle)
    }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)
}
