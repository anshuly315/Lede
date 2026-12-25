package me.ash.reader.brief.splash

import me.ash.reader.brief.splash.OpeningMath.ease
import me.ash.reader.brief.splash.OpeningMath.eio
import me.ash.reader.brief.splash.OpeningMath.emph
import me.ash.reader.brief.splash.OpeningMath.hump
import me.ash.reader.brief.splash.OpeningMath.mix
import me.ash.reader.brief.splash.OpeningMath.span
import me.ash.reader.brief.splash.OpeningMath.spring

// Lede (owner, 24 Dec: "by style opening staying on long like in eink is better, icon style would be shorter and by
// style can be longer"): Expressive's opening keeps its own timeline and stands still in the middle of it, while the
// whole picture is there.

/** The opening's own timeline (s): the launch icon's parts, the L and its ring, the name, the tagline, the orange ring, the shapes. */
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

// ---- The first second: every part of the launch icon goes on (owner, 26 Dec, his pick from the playable mock-ups) ----

/** From here on the opening draws its own picture; until then the launch icon's parts are turning into it. */
internal const val PARTS_WHOLE = 1.16f
/** How deep the nine scallops of the first ring are, how far they have turned as the tile takes their shape. */
private const val RING_DEPTH = .035f
private const val TILE_DEPTH = .075f
private const val TILE_TURN = .10f

/** The first ring's scallops once it stands round the L: how deep they are (they ripple on a spring) and how far they have turned. */
internal fun ringDepthAt(u: Float): Float = RING_DEPTH * spring(u - .95f)
internal fun ringTurnAt(u: Float): Float = .3f * emph(span(u, .95f, 2f)) + .05f * (u - .95f).coerceAtLeast(0f)

/**
 * The launch icon [u] seconds into Expressive's opening, in parts of 1. The tile takes the scalloped shape and glides
 * to the ring's place, the orange ring sweeps round its edge, and its colour opens from the middle. All of it ends
 * exactly on the picture the opening goes on from at [PARTS_WHOLE].
 */
internal class FirstSecond(val u: Float) {
    /** From the middle of the window to the middle of the ring. */
    val glide: Float = ease(span(u, .10f, .60f))
    /** 0 the tile's own shape, 1 the scallops'. */
    val round: Float = emph(span(u, .08f, .50f))
    /** From the tile's size to the ring's, with one small bump as it sets off. */
    val grown: Float = ease(span(u, .10f, .80f))
    val bump: Float = 1f + .05f * hump(span(u, .08f, .34f))
    /** The tile's own light goes first; then its colour opens from the middle: 0 whole, 1 gone. */
    val light: Float = 1f - ease(span(u, .05f, .40f))
    val open: Float = eio(span(u, .56f, .98f))
    /** The orange ring: how much of the round it has swept, and its line, 0 thin, 1 the ring's own. */
    val swept: Float = emph(span(u, .16f, .72f))
    val thick: Float = emph(span(u, .20f, .75f))
    val depth: Float
    val turn: Float

    init {
        // The last bit eases into the values the ring goes on with, so nothing ticks where the two meet.
        val last = span(u, .95f, PARTS_WHOLE)
        depth = mix(TILE_DEPTH, RING_DEPTH, span(u, .5f, 1f)) + (ringDepthAt(PARTS_WHOLE) - RING_DEPTH) * last * last
        turn = TILE_TURN * span(u, .12f, 1.05f) + (ringTurnAt(PARTS_WHOLE) - TILE_TURN) * last * last * last * last
    }
}

/** When each of the icon's pages leaves for its sticker and when it lands (s): the back page the date, the front one the new stories, the middle one the topics. */
internal val PAGES_LEAVE = floatArrayOf(.16f, .34f, .24f)
internal val PAGES_LAND = floatArrayOf(.80f, .98f, .90f)

/** How much of a sticker's words is there [real] seconds in: they come once it has landed. */
internal fun stickerSaid(i: Int, real: Float): Float = ease(span(real, PAGES_LAND[i] + .02f, PAGES_LAND[i] + .30f))

/** The stickers' size [real] seconds in, once they are there: each gives a small bump as the last orange ring grows past it. */
internal fun stickerBump(i: Int, real: Float): Float = 1f + .07f * hump(span(real, STICKER_BUMPS[i], STICKER_BUMPS[i] + .4f))
internal val STICKER_BUMPS = floatArrayOf(2.2f, 2.3f, 2.4f)

/** The opening's own clock [real] seconds after it began: it runs, stands still for the stay, then runs on to its end. */
internal fun ledeClockAt(real: Float): Float = when {
    real <= LEDE_WHOLE -> real.coerceAtLeast(0f)
    real <= LEDE_WHOLE + LEDE_STAY -> LEDE_WHOLE
    else -> (real - LEDE_STAY).coerceAtMost(LEDE_TIMELINE)
}
