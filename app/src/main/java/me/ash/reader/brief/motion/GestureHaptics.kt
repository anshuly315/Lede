package me.ash.reader.brief.motion

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import me.ash.reader.brief.ui.HapticStrength
import me.ash.reader.brief.ui.LedeHaptics
import kotlin.random.Random
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import android.annotation.SuppressLint
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.Composable
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.style.LedeMotion

/**
 * Lede (9 Dec, gesture batch #35–#38): haptics that move with a gesture, after Android's haptics
 * samples (android/platform-samples, user-interface/haptics, Apache-2.0): Resist, Expand, Bounce and
 * Wobble. Built on the phone's composed primitives (Android 12+); older phones get Lede's plain
 * tick. Every pattern goes through Lede's Haptics settings: nothing plays when Haptics is Off or
 * the matching switch is off, and Light plays them softer.
 */
object GestureHaptics {
    private var vibrator: Vibrator? = null
    private var lastResist = 0L
    private var lastHum = 0L

    fun init(context: Context) {
        if (vibrator != null) return
        val app = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }

    private val scale get() = if (LedeHaptics.strength == HapticStrength.Strong) 1f else 0.55f
    private fun on(switch: Boolean) = switch && LedeHaptics.strength != HapticStrength.Off

    @SuppressLint("WrongConstant") // Lede (audit, 24 Dec, Lint): the numbers are VibrationEffect.Composition's own constants, passed along in a list
    private fun compose(vararg parts: Triple<Int, Float, Int>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        val ids = parts.map { it.first }.toIntArray()
        if (!v.areAllPrimitivesSupported(*ids)) return false
        val c = VibrationEffect.startComposition()
        parts.forEach { (id, strength, delay) -> c.addPrimitive(id, (strength * scale).coerceIn(0f, 1f), delay) }
        return runCatching { v.vibrate(c.compose()) }.isSuccess
    }

    /**
     * #35 Resist: call on every move of a pull with how far along it is (0 to 1). Ticks come every
     * 60 ms at 20% strength at the start, and every 30 ms at 80% near the end (the sample's
     * TICK_INTERVAL_MAX/MIN_MS and TICK_INTENSITY_MIN/MAX), so the pull feels like it tightens.
     */
    fun resist(fraction: Float) {
        if (!on(LedeHaptics.swipes)) return
        val f = fraction.coerceIn(0f, 1f)
        if (f <= 0.02f || f >= 1f) return
        val now = SystemClock.uptimeMillis()
        val interval = (60 - 30 * f).toLong()
        if (now - lastResist < interval) return
        lastResist = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val low = VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            if (compose(Triple(low, 0.2f + 0.6f * f, 0))) return
            if (compose(Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.2f + 0.6f * f, 0))) return
        }
    }

    /** #36 Expand: a slow rise as something opens up, then a crisp tick as it settles. */
    fun swell() {
        if (!on(LedeHaptics.ticks)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (compose(
                    Triple(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.3f, 0),
                    Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.3f, 0),
                    Triple(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f, 30),
                )) return
        }
        LedeHaptics.tick()
    }

    /** #37 Bounce: a thud as something lands, then lighter taps on its bounces. */
    fun land(bounces: Int = 2) {
        if (!on(LedeHaptics.taps)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val thud = VibrationEffect.Composition.PRIMITIVE_THUD
            val tick = VibrationEffect.Composition.PRIMITIVE_TICK
            val parts = buildList {
                add(Triple(thud, 0.9f, 0))
                var s = 0.5f
                repeat(bounces) { i -> add(Triple(tick, s, 90 - i * 25)); s *= 0.6f }
            }
            if (compose(*parts.toTypedArray())) return
        }
        LedeHaptics.tap()
    }

    /**
     * #38 Wobble: a soft hum while something is dragged, two spins at a time with a little random
     * strength (the sample's SPINS_PER_COMPOSITION, SPIN_MIN_INTENSITY and its random window),
     * stronger the faster it moves ([speed] 0 to 1). Call on each move; it paces itself.
     */
    fun hum(speed: Float) {
        if (!on(LedeHaptics.ticks)) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHum < 120) return
        lastHum = now
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val spin = VibrationEffect.Composition.PRIMITIVE_SPIN
            val base = 0.01f + 0.3f * speed.coerceIn(0f, 1f)
            compose(
                Triple(spin, base + Random.nextFloat() * 0.1f, 0),
                Triple(spin, base + Random.nextFloat() * 0.1f, 20),
            )
        }
    }
}

/**
 * #38: the lifted row tilts gently back and forth while it is held, after the Wobble sample's
 * shape (Lede's own small version: ±1.2° and a little lift). Still with motion off.
 */
@Composable
fun androidx.compose.ui.Modifier.dragWobble(): androidx.compose.ui.Modifier {
    if (LedeMotion.factor <= 0f) return this
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "wobble")
    val a = t.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "wobble",
    )
    return this.graphicsLayer { rotationZ = a.value; scaleX = 1.03f; scaleY = 1.03f }
}
