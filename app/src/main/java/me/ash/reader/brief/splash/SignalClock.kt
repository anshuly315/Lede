package me.ash.reader.brief.splash

import kotlin.math.roundToInt

// Lede (owner, 24 Dec): Classic Signal's clock, apart from its drawing, so the first start and later starts can keep
// different times and the times can be tested.

/** From when to when one part comes in or goes (ms). */
internal class Stretch(val from: Float, val to: Float) {
    /** How much of it has passed at [ms], setting off and arriving gently (0 to 1). */
    fun at(ms: Float): Float = smooth((ms - from) / (to - from))
}

/** Classic Signal's times (ms): when each part comes in, when the tagline starts to leave, when the name starts for the Feeds logo, and its end. */
internal class SignalClock(
    val tagOut: Float,
    val flyFrom: Float,
    val total: Float,
    /** The name, its curves and the tagline are all there from here (the tagline is the last of them). */
    val whole: Float,
    val glow: Stretch,
    /** The first ripple leaves the waves' point here; the second follows [RIPPLE_NEXT] later. */
    val ripples: Float,
    val dot: Stretch,
    val dotGone: Stretch,
    val word: Stretch,
    val swish: Stretch,
    val tag: Stretch,
    val figures: Stretch,
    /** The two curves at the name's end, drawn where they stay. Null: the launch icon's own waves come there ([QuietIcon]). */
    val curves: Pair<Stretch, Stretch>?,
) {
    /** The page behind lets Feeds through from here. */
    val fadeFrom: Float get() = flyFrom + 100f
    /** It is gone here, a little before the name lands. */
    val fadeTo: Float get() = total - 200f
    /** How long the whole picture (name, curves, tagline) stands before anything leaves. */
    val stay: Float get() = tagOut - whole
}

/** One ripple's time, and how long after the first the second sets off. */
internal const val RIPPLE_MS = 880f
internal const val RIPPLE_NEXT = 260f

/** On the first start the name, its curves and the tagline are all there from here. */
internal const val SIGNAL_WHOLE = 1550f

/** The first start's hand-over into Feeds: the approved mock-up's times (owner, 22 Dec). */
internal val SIGNAL_FIRST = SignalClock(
    tagOut = 1900f, flyFrom = 2050f, total = 2950f, whole = SIGNAL_WHOLE,
    glow = Stretch(0f, 450f), ripples = 120f, dot = Stretch(60f, 300f), dotGone = Stretch(700f, 1000f),
    word = Stretch(620f, 1120f), swish = Stretch(900f, 1400f), tag = Stretch(1150f, 1550f), figures = Stretch(1300f, 1750f),
    curves = Stretch(220f, 620f) to Stretch(380f, 800f),
)

/**
 * Later starts, opening "By style" (owner, 24 Dec: "by style opening staying on long like in eink is better, icon
 * style would be shorter and by style can be longer"): the whole picture stands two seconds, as E-ink's masthead does.
 * Lede (owner, 26 Dec, his pick from the playable mock-ups, "One quiet move"): it grows out of the launch icon
 * ([QuietIcon]), so the name comes a little later than it did, out from behind the icon's pages.
 */
internal val SIGNAL_LATER = SignalClock(
    tagOut = 3850f, flyFrom = 4000f, total = 4850f, whole = 1830f,
    glow = Stretch(60f, 560f), ripples = 1140f, dot = Stretch(1080f, 1200f), dotGone = Stretch(1450f, 1750f),
    word = Stretch(800f, 1300f), swish = Stretch(1180f, 1680f), tag = Stretch(1430f, 1830f), figures = Stretch(1600f, 2050f),
    curves = null,
)

/**
 * Lede (owner, 26 Dec: E-ink's icon "becomes a part of the opening but in classic and expressive it disappears"): what
 * becomes of the launch icon in Classic's opening on later starts, by the time since it began (ms; every value 0 to 1).
 * The tile's edge opens into the rings' circle while its blue goes; the icon's two waves come on and slide to the end
 * of the name, turning up as they go, and are its curves from [HOME] on; the pages draw back into the waves' point.
 */
internal object QuietIcon {
    /** The waves are home: from here the name draws them itself, in the same place, size and colour. */
    const val HOME = 1240f

    /** 0 the tile's edge as the launch page shows it, 1 the circle the dashed ring is then drawn on. */
    fun opened(ms: Float): Float = smooth((ms - 100f) / 720f)
    /** The tile's blue, and its light, which goes first. */
    fun tile(ms: Float): Float = 1f - smooth((ms - 120f) / 500f)
    fun light(ms: Float): Float = 1f - smooth((ms - 100f) / 320f)

    /** The back pages come out a little way; the pages get an outline as the blue behind them goes. */
    fun fan(ms: Float): Float = .55f * OpeningMath.easeOut(((ms - 140f) / 380f).coerceIn(0f, 1f))
    fun edge(ms: Float): Float = .5f * smooth((ms - 240f) / 360f)
    /** They draw back to a tenth of their size, and are gone just before that. */
    fun drawnBack(ms: Float): Float = OpeningMath.eio(((ms - 600f) / 580f).coerceIn(0f, 1f))
    fun pages(ms: Float): Float = 1f - ((drawnBack(ms) - .82f) / .18f).coerceIn(0f, 1f)

    /** The inner and the outer wave come on. */
    fun inner(ms: Float): Float = OpeningMath.easeOut(((ms - 240f) / 280f).coerceIn(0f, 1f))
    fun outer(ms: Float): Float = OpeningMath.easeOut(((ms - 330f) / 310f).coerceIn(0f, 1f))
    /** Their way from the icon to the end of the name. */
    fun gone(ms: Float): Float = OpeningMath.eio(((ms - 620f) / (HOME - 620f)).coerceIn(0f, 1f))
}

// ---- The fine rings behind the name (owner, 24 Dec: "the fine rings only in the opening by style animation") ----

/** The dashed ring starts as the tile's edge nears its circle and is whole as the tagline lands. */
internal const val RING_FROM = 640f
internal const val RING_WHOLE = 1800f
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
