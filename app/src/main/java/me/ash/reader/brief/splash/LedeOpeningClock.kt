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
/** How long it stands before the shapes open onto Feeds: with this the name and tagline stay two seconds, as Classic's do. */
internal const val LEDE_STAY = 1.6f
/** How long the opening plays in all. */
internal const val LEDE_PLAYS = LEDE_TIMELINE + LEDE_STAY
/** Radians a second the orange ring keeps turning while it is there. */
internal const val LEDE_RING_TURN = 0.08f

/** The opening's own clock [real] seconds after it began: it runs, stands still for the stay, then runs on to its end. */
internal fun ledeClockAt(real: Float): Float = when {
    real <= LEDE_WHOLE -> real.coerceAtLeast(0f)
    real <= LEDE_WHOLE + LEDE_STAY -> LEDE_WHOLE
    else -> (real - LEDE_STAY).coerceAtMost(LEDE_TIMELINE)
}
