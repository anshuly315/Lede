package me.ash.reader.brief.splash

// Lede (owner, 24 Dec: "by style opening staying on long like in eink is better, icon style would be shorter and by
// style can be longer"): Expressive's opening keeps its own timeline and stands still in the middle of it, while the
// whole picture is there.

/** The opening's own timeline (s): the L and its ring, the name, the tagline, the orange ring, the shapes. */
internal const val LEDE_TIMELINE = 3.6f
/** The name and tagline are whole from here on the timeline. */
internal const val LEDE_NAME_WHOLE = 2.2f
/** The orange ring is whole too: the picture stands from here. */
internal const val LEDE_WHOLE = 2.6f
/**
 * How long it stands before the ring opens onto Feeds. Lede (owner, 25 Dec: the ring "was supposed to open completely
 * and reveal the screen, not hold up there longer"): 1.2 s (it was 1.6 s), and the ring is never still in it, see
 * [ledeRingGrowth]. The name and tagline are whole for 1.6 s.
 */
internal const val LEDE_STAY = 1.2f
/** How long the opening plays in all. */
internal const val LEDE_PLAYS = LEDE_TIMELINE + LEDE_STAY
/** Radians a second the orange ring keeps turning while it is there. */
internal const val LEDE_RING_TURN = 0.08f
/** While the picture stands the orange ring keeps opening by this share of its size, so it never stands still. */
internal const val LEDE_RING_CREEP = 0.12f
/** Seconds the ring then takes to open until it has left the screen (it ends with the shapes, inside the timeline). */
internal const val LEDE_RING_OPENS = 0.85f

/**
 * Lede (owner, 25 Dec): the orange ring's size [real] seconds after the opening began, as a multiple of its size when
 * the picture became whole. 1 until then; it creeps on while the picture stands; then it opens faster and faster
 * until it is [gone] (the multiple at which the whole ring is past the screen's farthest corner). It never shrinks
 * and its speed has no step where the stay ends.
 */
internal fun ledeRingGrowth(real: Float, gone: Float): Float {
    if (real <= LEDE_WHOLE) return 1f
    val crept = 1f + LEDE_RING_CREEP * ((real - LEDE_WHOLE) / LEDE_STAY).coerceAtMost(1f)
    val x = ((real - LEDE_WHOLE - LEDE_STAY) / LEDE_RING_OPENS).coerceIn(0f, 1f)
    if (x <= 0f) return crept
    val carried = LEDE_RING_CREEP * LEDE_RING_OPENS / LEDE_STAY // the creep's own speed, kept through the opening
    val rest = (gone - crept - carried).coerceAtLeast(0f)
    return crept + carried * x + rest * Math.pow(x.toDouble(), 2.4).toFloat()
}

/** The opening's own clock [real] seconds after it began: it runs, stands still for the stay, then runs on to its end. */
internal fun ledeClockAt(real: Float): Float = when {
    real <= LEDE_WHOLE -> real.coerceAtLeast(0f)
    real <= LEDE_WHOLE + LEDE_STAY -> LEDE_WHOLE
    else -> (real - LEDE_STAY).coerceAtMost(LEDE_TIMELINE)
}
