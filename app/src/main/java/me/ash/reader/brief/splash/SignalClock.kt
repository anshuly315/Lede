package me.ash.reader.brief.splash

import kotlin.math.roundToInt

// Lede (owner, 24 Dec): Classic Signal's clock, apart from its drawing, so the first start and later starts can keep
// different times and the times can be tested.

/** When Classic Signal's tagline starts to leave, when the name starts for the Feeds logo, and its end (ms). */
internal class SignalClock(val tagOut: Float, val flyFrom: Float, val total: Float) {
    /** The page behind lets Feeds through from here. */
    val fadeFrom: Float get() = flyFrom + 100f
    /** It is gone here, a little before the name lands. */
    val fadeTo: Float get() = total - 200f
    /** How long the whole picture (name, curves, tagline) stands before anything leaves. */
    val stay: Float get() = tagOut - SIGNAL_WHOLE
}

/** The name, its curves and the tagline are all there from here (the tagline is the last one in). */
internal const val SIGNAL_WHOLE = 1550f

/** The first start's hand-over into Feeds: the approved mock-up's times (owner, 22 Dec). */
internal val SIGNAL_FIRST = SignalClock(tagOut = 1900f, flyFrom = 2050f, total = 2950f)

/**
 * Later starts, opening "By style" (owner, 24 Dec: "by style opening staying on long like in eink is better, icon
 * style would be shorter and by style can be longer"): the whole picture stands two seconds, as E-ink's masthead does.
 */
internal val SIGNAL_LATER = SignalClock(tagOut = 3550f, flyFrom = 3700f, total = 4550f)

// ---- The fine rings behind the name (owner, 24 Dec: "the fine rings only in the opening by style animation") ----

/** The dashed ring starts with the signal and is whole as the tagline lands. */
internal const val RING_FROM = 200f
internal const val RING_WHOLE = 1500f
/** The rings' middle radius as a part of the name's width at rest (150 dp on a phone, as in Pick your style). */
internal const val RING_PART = 0.58f
/** Degrees a millisecond the orange point keeps travelling once the ring is whole. */
internal const val RING_DRIFT = 0.02f
private const val DRIFT_EASE = 400f

/** How much of the dashed ring is drawn at [ms] (0 to 1), setting off and arriving gently. */
internal fun signalRingDrawn(ms: Float): Float {
    val x = ((ms - RING_FROM) / (RING_WHOLE - RING_FROM)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** Degrees the orange point has gone on round the whole ring at [ms]: it sets off gently, then keeps a slow, even pace. */
internal fun signalRingDrift(ms: Float): Float {
    val x = (ms - RING_WHOLE).coerceAtLeast(0f)
    return RING_DRIFT * if (x < DRIFT_EASE) x * x / (2f * DRIFT_EASE) else x - DRIFT_EASE / 2f
}

/** The rings' ink at [ms]: full while the picture stands, gone soon after the name has left for Feeds. */
internal fun signalRingInk(ms: Float, clock: SignalClock): Float {
    val x = ((ms - clock.tagOut) / (clock.flyFrom + 300f - clock.tagOut)).coerceIn(0f, 1f)
    return 1f - x * x * (3f - 2f * x)
}

// ---- The first start's circle (owner, 24 Dec: "that pickers circle is good maybe that can be used in first startup itself") ----
// As Expressive's shape glides behind the name, Classic's hand disc grows into the circle of Pick your style. Times
// are in ms from the start of the hand-over (the lead-in included), so its two halves draw one and the same circle.

/** The circle leaves the hand disc here and is whole behind the name here, as the letters settle. */
internal const val CIRCLE_FROM = 150f
internal const val CIRCLE_WHOLE = 1700f

private fun smooth(x: Float): Float = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

/** How far the circle has grown at [u] (0 the hand disc's size, 1 whole). */
internal fun firstCircleGrown(u: Float): Float = smooth((u - CIRCLE_FROM) / (CIRCLE_WHOLE - CIRCLE_FROM))

/** How far it has come from the hand disc to the name's middle: it is there a little before it is whole. */
internal fun firstCircleGlide(u: Float): Float = (firstCircleGrown(u) * 1.1f).coerceAtMost(1f)

/** Its ink: in as the disc sets off, whole while the picture stands, gone a little before the name lands on Feeds. */
internal fun firstCircleInk(u: Float, lead: Float, clock: SignalClock): Float {
    val t = u - lead
    return smooth((u - 100f) / 350f) * (1f - smooth((t - clock.flyFrom) / (clock.total - 100f - clock.flyFrom)))
}

/** The gap that lets dashes [on] long go round a ring of [circumference] a whole number of times: no odd dash where it closes. */
internal fun wholeDashGap(circumference: Float, on: Float, gap: Float): Float {
    val n = (circumference / (on + gap)).roundToInt().coerceAtLeast(1)
    return circumference / n - on
}
