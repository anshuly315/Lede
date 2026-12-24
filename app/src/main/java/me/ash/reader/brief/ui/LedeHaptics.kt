package me.ash.reader.brief.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs
import android.annotation.SuppressLint
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Lede: how strongly Lede buzzes (Gestures → Haptics). */
enum class HapticStrength(val label: String) { Off("Off"), Light("Light"), Strong("Strong") }

/**
 * Lede (owner, 6 Dec): haptics you can feel. Compose's feedback goes through the view's
 * performHapticFeedback, whose ContextClick / KEYBOARD_TAP constants are weak or ignored on many phones
 * (vivo's touch feedback especially), so Lede drives the vibration motor itself: Android's composed
 * primitives where the phone has them (crisp clicks and ticks), its predefined click / tick effects
 * otherwise, and short pulses on the oldest phones.
 *
 * Four kinds, each with its own switch: taps (buttons, tiles, chips), ticks (switches, sliders, steps),
 * thresholds (a swipe or pull past its line) and holds (long presses, menus). [feedback] is handed to the
 * whole app as `LocalHapticFeedback`, so every existing `performHapticFeedback` call lands here.
 */
object LedeHaptics {
    private const val FILE = "lede_haptics"
    private var app: Context? = null
    private var vibrator: Vibrator? = null
    private var ready = false

    var strength by mutableStateOf(HapticStrength.Strong)
        private set
    var taps by mutableStateOf(true)
        private set
    var ticks by mutableStateOf(true)
        private set
    var swipes by mutableStateOf(true)
        private set
    var holds by mutableStateOf(true)
        private set

    fun init(context: Context) {
        if (ready) return
        val c = context.applicationContext
        app = c
        vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                (c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            else @Suppress("DEPRECATION") (c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        val p = prefs(c)
        // The old on/off switch (Gestures → Haptic feedback): off becomes Off.
        val old = c.ledePrefs("lede_gestures").getBoolean("haptics", true)
        strength = HapticStrength.entries.firstOrNull { it.name == p.getString("strength", null) }
            ?: if (old) HapticStrength.Strong else HapticStrength.Off
        taps = p.getBoolean("taps", true)
        ticks = p.getBoolean("ticks", true)
        swipes = p.getBoolean("swipes", true)
        holds = p.getBoolean("holds", true)
        ready = true
    }

    private fun prefs(c: Context) = c.ledePrefs(FILE)

    fun setStrength(context: Context, value: HapticStrength) {
        init(context); strength = value; prefs(context).edit { putString("strength", value.name) }
        LedeGestures.setHaptics(context, value != HapticStrength.Off)
        if (value != HapticStrength.Off) tap()
    }
    fun setTaps(context: Context, on: Boolean) { init(context); taps = on; prefs(context).edit { putBoolean("taps", on) }; if (on) tap() }
    fun setTicks(context: Context, on: Boolean) { init(context); ticks = on; prefs(context).edit { putBoolean("ticks", on) }; if (on) tick() }
    fun setSwipes(context: Context, on: Boolean) { init(context); swipes = on; prefs(context).edit { putBoolean("swipes", on) }; if (on) threshold() }
    fun setHolds(context: Context, on: Boolean) { init(context); holds = on; prefs(context).edit { putBoolean("holds", on) }; if (on) hold() }

    private enum class Kind { Tap, Tick, Threshold, Hold, Confirm, Reject, Reveal }

    fun tap() = play(Kind.Tap)
    fun tick() = play(Kind.Tick)
    fun threshold() = play(Kind.Threshold)
    fun hold() = play(Kind.Hold)
    fun confirm() = play(Kind.Confirm)
    fun reject() = play(Kind.Reject)
    /** Lede (9 Dec): a hidden setting or page opens (a long press that shows more, Advanced unlocked). */
    fun reveal() = play(Kind.Reveal)
    /** Lede (9 Dec): a list scrolled into its top or bottom edge; a light tick (follows the Ticks switch). */
    fun edge() = play(Kind.Tick)

    private fun allowed(kind: Kind): Boolean =
        strength != HapticStrength.Off && when (kind) {
            Kind.Tap, Kind.Confirm, Kind.Reject -> taps
            Kind.Tick -> ticks
            Kind.Threshold -> swipes
            Kind.Hold, Kind.Reveal -> holds
        }

    private var lastKind: Kind? = null
    private var lastAt = 0L
    private var systemCheckedAt = 0L
    private var systemOn = true

    /**
     * Lede (9 Dec): Android's own "Touch feedback" / "Vibration & haptics" switch. Lede drives the motor
     * itself, so it reads that setting (at most every two seconds) and stays quiet when it is off.
     */
    private fun systemAllows(): Boolean {
        val c = app ?: return true
        val now = SystemClock.uptimeMillis()
        if (now - systemCheckedAt > 2000) {
            systemCheckedAt = now
            systemOn = runCatching {
                Settings.System.getInt(c.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
            }.getOrDefault(true)
        }
        return systemOn
    }

    private fun play(kind: Kind) {
        if (!ready || !allowed(kind)) return
        if (!systemAllows()) return
        // Lede (9 Dec): one buzz when a press is reported twice (a long press both by Compose's own
        // haptics and by the code that handles it).
        val now = SystemClock.uptimeMillis()
        if (kind == lastKind && now - lastAt < 80) return
        lastKind = kind; lastAt = now
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val strong = strength == HapticStrength.Strong
        runCatching { v.vibrate(effectFor(v, kind, strong)) }
    }

    @SuppressLint("WrongConstant") // Lede (audit, 24 Dec, Lint): the numbers are VibrationEffect.Composition's own constants, passed along in a list
    private fun effectFor(v: Vibrator, kind: Kind, strong: Boolean): VibrationEffect {
        val k = if (strong) 1f else 0.55f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val click = VibrationEffect.Composition.PRIMITIVE_CLICK
            val tick = VibrationEffect.Composition.PRIMITIVE_TICK
            val low = VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            val thud = VibrationEffect.Composition.PRIMITIVE_THUD
            val needed = when (kind) {
                Kind.Tap, Kind.Confirm -> intArrayOf(click)
                Kind.Tick -> intArrayOf(tick)
                Kind.Threshold -> intArrayOf(click, low)
                Kind.Hold -> intArrayOf(thud, click)
                Kind.Reject -> intArrayOf(low, tick)
                Kind.Reveal -> intArrayOf(tick, click)
            }
            if (v.areAllPrimitivesSupported(*needed)) {
                val c = VibrationEffect.startComposition()
                when (kind) {
                    Kind.Tap -> c.addPrimitive(click, 0.7f * k)
                    Kind.Tick -> c.addPrimitive(tick, 0.8f * k)
                    Kind.Threshold -> c.addPrimitive(click, 1f * k).addPrimitive(low, 0.6f * k, 40)
                    Kind.Hold -> c.addPrimitive(thud, 0.8f * k).addPrimitive(click, 0.6f * k, 30)
                    Kind.Confirm -> c.addPrimitive(click, 0.7f * k).addPrimitive(click, 0.9f * k, 80)
                    Kind.Reject -> c.addPrimitive(low, 1f * k).addPrimitive(tick, 0.8f * k, 60).addPrimitive(low, 1f * k, 60)
                    Kind.Reveal -> c.addPrimitive(tick, 0.5f * k).addPrimitive(tick, 0.7f * k, 50).addPrimitive(click, 0.9f * k, 50)
                }
                return c.compose()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val id = when (kind) {
                Kind.Tap -> if (strong) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK
                Kind.Tick -> VibrationEffect.EFFECT_TICK
                Kind.Threshold, Kind.Hold -> if (strong) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK
                Kind.Confirm, Kind.Reject, Kind.Reveal -> VibrationEffect.EFFECT_DOUBLE_CLICK
            }
            return VibrationEffect.createPredefined(id)
        }
        val ms = when (kind) { Kind.Tick -> 8L; Kind.Tap -> 14L; Kind.Threshold, Kind.Confirm, Kind.Reject -> 22L; Kind.Hold, Kind.Reveal -> 30L }
        val amp = if (strong) 255 else 120
        return VibrationEffect.createOneShot(ms, if (v.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /** Compose's haptics, handed to the whole app (`LocalHapticFeedback`). */
    val feedback: HapticFeedback = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            when (hapticFeedbackType) {
                HapticFeedbackType.LongPress -> hold()
                HapticFeedbackType.TextHandleMove, HapticFeedbackType.SegmentTick, HapticFeedbackType.SegmentFrequentTick -> tick()
                HapticFeedbackType.GestureThresholdActivate, HapticFeedbackType.GestureEnd -> threshold()
                HapticFeedbackType.Confirm -> confirm()
                HapticFeedbackType.Reject -> reject()
                else -> tap() // ContextClick, KeyboardTap, VirtualKey, ToggleOn / ToggleOff
            }
        }
    }
}

/**
 * Lede (9 Dec): a light tick when a list, scrolled by a finger or a fling, runs into its top or bottom
 * edge: once per arrival, never while it simply sits there. Put it next to any LazyColumn/LazyRow.
 */
@Composable
fun ScrollEdgeTicks(state: ScrollableState) {
    LaunchedEffect(state) {
        var wasBack = state.canScrollBackward
        var wasForward = state.canScrollForward
        androidx.compose.runtime.snapshotFlow { Triple(state.canScrollBackward, state.canScrollForward, state.isScrollInProgress) }
            .collect { (back, forward, moving) ->
                if (moving && ((wasBack && !back) || (wasForward && !forward))) LedeHaptics.edge()
                wasBack = back
                wasForward = forward
            }
    }
}

/**
 * Lede (9 Dec): a tick each time a picker (a pager of choices, a row you swipe through) settles on a new
 * item while it is being moved; nothing when the page is set from code without a finger.
 */
@Composable
fun PagerTicks(state: PagerState) {
    LaunchedEffect(state) {
        var last = state.currentPage
        androidx.compose.runtime.snapshotFlow { state.currentPage to state.isScrollInProgress }.collect { (page, moving) ->
            if (page != last && moving) LedeHaptics.tick()
            last = page
        }
    }
}
