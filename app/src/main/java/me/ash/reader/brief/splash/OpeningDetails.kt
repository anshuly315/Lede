package me.ash.reader.brief.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.feeds.NewSinceRefresh
import me.ash.reader.brief.looks.EinkEdition
import me.ash.reader.ui.ext.currentAccountId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Lede (owner, 24 Dec: "to make the expressive and classic more infomrative", "like how eink is showing some
// details"): Classic's and Expressive's openings "By style" show what E-ink's masthead shows: the date, how many
// stories the last refresh brought, and in how many of your topics there is news. Classic sets them as two figures
// under its rings (his pick B), Expressive as three stickers (his pick A).

/** The two counts; one is null while the app does not know it, and is then left out, as the masthead leaves its box out. */
internal data class OpeningDetails(val newSince: Int?, val topics: Int?) {
    /** No topic with news: nothing to say, so it is left out too. */
    val topicsShown: Int? get() = topics?.takeIf { it > 0 }
}

/** The opening's date: whole words in Classic ("Thursday 24 December"), short on Expressive's sticker ("Thu 24 Dec"). */
internal fun openingDate(long: Boolean, now: Date = Date(), locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat(if (long) "EEEE d MMMM" else "EEE d MMM", locale).format(now)

/**
 * The counts, from where the masthead takes them: the last refresh's count is read at once, the topics' count is the
 * one kept from the last start and is counted afresh meanwhile (read only), unless [fresh] is off.
 */
@Composable
internal fun rememberOpeningDetails(fresh: Boolean = true): OpeningDetails {
    if (LocalOpeningQuiet.current) return OpeningDetails(null, null)
    val context = LocalContext.current
    remember {
        NewSinceRefresh.init(context)
        EinkEdition.newSinceLast = runCatching { NewSinceRefresh.of(context.currentAccountId) }.getOrNull()
        EinkEdition.recallTopics(context)
        0
    }
    if (fresh) LaunchedEffect(Unit) { EinkEdition.countTopics(context) }
    return OpeningDetails(EinkEdition.newSinceLast, EinkEdition.topics)
}

/** Lede (owner, 26 Dec): on the app lock's page the picture keeps its counts to itself, and counts nothing. */
internal val LocalOpeningQuiet = androidx.compose.runtime.staticCompositionLocalOf { false }

// ---- Classic: the two figures under the rings ----

/** The outer hairline ring's radius as a part of the rings' middle radius (184 of 150 units). */
internal const val RING_OUTER = 184f / 150f

/**
 * How far Classic's whole picture moves up (px) so that [need] px fit under the rings: 0 on a tall phone, more on a
 * short one. Null when there is no room even so (a wide or very short screen): the opening then plays without them.
 */
internal fun signalLift(screenH: Float, ringsTop: Float, ringsBottom: Float, need: Float, topInset: Float, bottomInset: Float): Float? {
    val over = ringsBottom + need - (screenH - bottomInset)
    if (over <= 0f) return 0f
    return if (over <= ringsTop - topInset) over else null
}

// ---- Expressive: the three stickers ----

/** One sticker's place: its middle, half its width and height (px) and its tilt (degrees, clockwise). */
internal class StickerSpot(val cx: Float, val cy: Float, val halfW: Float, val halfH: Float, val tilt: Float)

/**
 * Where the stickers sit round the name and its orange ring (the ring's middle is at height [ringY], its radius
 * [ringR]): the date pill above on the left, the cookie with the new stories below on the left, the square with the
 * topics below on the right. [unit] sets their size (the screen's width on a phone). Near the screen's top or bottom
 * edge a sticker moves towards the name; one that would then touch the ring or the tagline is null (left out).
 */
internal fun stickerSpots(w: Float, h: Float, ringY: Float, ringR: Float, unit: Float, topInset: Float, bottomInset: Float, margin: Float): List<StickerSpot?> {
    /** Room for a sticker's tilt and its pop's overshoot. */
    fun reach(half: Float) = half * .3f + margin
    val pill = run {
        val hw = unit * .1725f; val hh = unit * .046f
        val cy = maxOf(ringY - ringR * 1.30f, topInset + hh + reach(hw))
        StickerSpot(w * .27f, cy, hw, hh, -5f).takeIf { cy + hh <= ringY - ringR * .82f } // above the ring's upper left
    }
    val cookie = run {
        val r = unit * .136f
        val cy = minOf(ringY + ringR * 1.385f, h - bottomInset - r - reach(r))
        StickerSpot(w * .247f, cy, r, r, 6f).takeIf { cy - r >= ringY + ringR * .74f } // under the tagline
    }
    val square = run {
        val r = unit * .111f
        val cy = minOf(ringY + ringR * 1.49f, h - bottomInset - r - reach(r))
        StickerSpot(w * .687f, cy, r, r, -7f).takeIf { cy - r >= ringY + ringR * 1.105f } // under the ring
    }
    return listOf(pill, cookie, square)
}
