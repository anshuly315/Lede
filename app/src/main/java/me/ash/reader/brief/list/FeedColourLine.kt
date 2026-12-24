package me.ash.reader.brief.list

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.feeds.FeedAccent
import me.ash.reader.brief.feeds.rememberFeedAccent
import me.ash.reader.brief.feeds.GroupColours
import me.ash.reader.brief.ui.style.BriefStyle

/*
 * Lede (owner, 9 Dec, from NewsBlur): a thin rounded line at the start of each story in its feed's
 * colour, full strength while unread and faded once read. The colour comes from the feed's icon
 * (FeedAccent: worked out once off the main thread, kept on disk); a feed without one gets a steady
 * colour from its name. On E-ink the line is ink and only marks unread stories.
 */

/** A feed's colour from its name, the same every time (for feeds without an icon colour). */
private fun nameColour(name: String): Int {
    var h = 0
    for (ch in name.lowercase()) h = h * 31 + ch.code
    val hue = ((h % 360) + 360) % 360
    return android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.6f, 0.8f))
}

/** The line's colour for one story, or null for none. */
@Composable
fun rememberFeedLineColour(feedName: String, iconUrl: String?, unread: Boolean, groupId: String? = null): Color? {
    val scheme = MaterialTheme.colorScheme
    if (BriefStyle.paper) return if (unread) scheme.onSurface else null
    // Lede (13 Dec): a folder set to "Colour its stories too" gives its stories its own colour.
    if (GroupColours.storiesOn(groupId)) {
        GroupColours.colourOf(groupId)?.let { return if (unread) it else it.copy(alpha = 0.3f) }
    }
    val accent = rememberFeedAccent(iconUrl)
    val primary = scheme.primary
    val dark = scheme.surface.luminance() < 0.5f
    val base = accent ?: remember(feedName, primary, dark) { FeedAccent.themed(nameColour(feedName), primary, dark) }
    return if (unread) base else base.copy(alpha = 0.3f)
}

/** Draws the line in the row's side margin (the gutter left of the row), from top to bottom of the story. */
fun Modifier.feedLineInGutter(colour: Color?, gutter: Dp, bottomGap: Dp, inset: Dp = 6.dp): Modifier =
    if (colour == null) this else this.drawBehind {
        val w = 3.dp.toPx()
        val x = ((gutter.toPx() - w) / 2f).coerceAtLeast(1.dp.toPx())
        val top = inset.toPx()
        val bottom = size.height - bottomGap.toPx() - inset.toPx()
        if (bottom > top) drawRoundRect(colour, Offset(x, top), Size(w, bottom - top), CornerRadius(w / 2f))
    }

/** Draws the line at the start of a block and moves the block's content clear of it (cards: beside the text under the photo). */
fun Modifier.feedLineAtStart(colour: Color?): Modifier =
    if (colour == null) this else this.drawBehind {
        val w = 3.dp.toPx()
        val inset = 2.dp.toPx()
        if (size.height > inset * 2) drawRoundRect(colour, Offset(0f, inset), Size(w, size.height - inset * 2), CornerRadius(w / 2f))
    }.padding(start = 12.dp)

