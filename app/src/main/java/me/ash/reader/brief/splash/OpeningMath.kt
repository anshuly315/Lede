package me.ash.reader.brief.splash

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Lede (26 Dec): the curves the openings' clocks and drawings share. All of them go from 0 to 1. */
internal object OpeningMath {
    const val TAU = (2 * PI).toFloat()

    /** How far [t] has come on its way from [a] to [b]. */
    fun span(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

    /** Sets off and arrives gently. */
    fun ease(x: Float): Float = x * x * (3f - 2f * x)

    /** Sets off at once and arrives gently. */
    fun easeOut(x: Float): Float = 1f - (1f - x).pow(3)

    /** As [ease], with a quicker middle. */
    fun eio(x: Float): Float = if (x < .5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f

    fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k

    /** Nothing at both ends, 1 in the middle. */
    fun hump(x: Float): Float = sin(PI.toFloat() * x)

    /** Material's emphasised curve (cubic-bezier .2, 0, 0, 1). */
    fun emph(x: Float): Float = bezier(.2f, 0f, 0f, 1f, x)

    private fun bezier(x1: Float, y1: Float, x2: Float, y2: Float, t: Float): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        var lo = 0f; var hi = 1f; var m = .5f
        repeat(24) {
            m = (lo + hi) / 2f
            val x = 3 * (1 - m) * (1 - m) * m * x1 + 3 * (1 - m) * m * m * x2 + m * m * m
            if (x < t) lo = m else hi = m
        }
        return 3 * (1 - m) * (1 - m) * m * y1 + 3 * (1 - m) * m * m * y2 + m * m * m
    }

    /** A damped spring from 0 to 1, a little past it on the way (GlassCast's scallops). */
    fun spring(tau: Float, z: Float = .5f, w: Float = 11f): Float {
        if (tau <= 0f) return 0f
        val wd = w * sqrt(1 - z * z)
        return 1f - exp(-z * w * tau) * (cos(wd * tau) + z / sqrt(1 - z * z) * sin(wd * tau))
    }
}
