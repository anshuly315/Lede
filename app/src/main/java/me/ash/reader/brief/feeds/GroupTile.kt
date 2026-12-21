package me.ash.reader.brief.feeds

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import me.ash.reader.ui.component.FeedIcon

/**
 * A group's icon on the feeds page: the icon chosen for it (an emoji or an image, from the group's
 * options) on a small rounded tile, or a folder.
 * A chosen Material icon is drawn in the tile's colours, like the folder.
 */
@Composable
fun GroupIconTile(
    groupId: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    /** Lede (owner, 13 Dec): true or false where the row unfolds its feeds in place, so a default folder opens and
     *  closes like the big button beside "Feeds"; null where a folder has no open state (tiles, chips, sheets). */
    open: Boolean? = null,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupIcons.load(context); FolderAutoIcons.load(context) }
    val icon = GroupIcons.icons[groupId]
    // Lede (owner, 13 Dec): the folder's colour (null for Auto, and always in E-ink): the folder or symbol takes it, and
    // the tile a soft wash of it (Classic keeps its plain tile, only the icon takes the colour).
    val colour = GroupColours.colourOf(groupId)
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val ink = colour ?: tileInk()
    Box(
        modifier =
            modifier
                .size(size)
                .clip(RoundedCornerShape(size / 3))
                .background(if (classic) androidx.compose.ui.graphics.Color.Transparent else if (colour != null) groupTileWash(colour) else MaterialTheme.colorScheme.secondaryContainer), // Brief You: plain in Classic
        contentAlignment = Alignment.Center,
    ) {
        // Lede (owner, 21 Dec): a folder with no icon of its own wears the one picked for its name (FolderAutoIcons).
        val symbol = SymbolIcons.of(icon) ?: (if (icon == null) FolderAutoIcons.picks[groupId]?.let { SymbolIcons.of(SymbolIcons.PREFIX + it) } else null)
        if (symbol != null) {
            Icon(
                symbol,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(size * 0.55f),
            )
        } else if (icon != null) {
            FeedIcon(feedName = null, iconUrl = icon, size = size * 0.6f)
        } else {
            // Lede (owner, 13 Dec): the default folder is drawn in the big button's family: open while the folder is
            // unfolded, closed while folded (or where there is no open state). Chosen icons above stay as chosen.
            val still = me.ash.reader.brief.ui.style.LedeMotion.factor == 0f
            if (open == null || still) {
                Icon(if (open == true) FolderOpenIconSmall else FolderClosedIconSmall, contentDescription = null, tint = ink, modifier = Modifier.size(size * 0.55f))
            } else {
                androidx.compose.animation.Crossfade(targetState = open, label = "folderTile") { isOpen ->
                    Icon(if (isOpen) FolderOpenIconSmall else FolderClosedIconSmall, contentDescription = null, tint = ink, modifier = Modifier.size(size * 0.55f))
                }
            }
        }
    }
}

/** A count in a small pill (a group's unread count on the feeds page). */
@Composable
fun CountPill(count: Int, modifier: Modifier = Modifier) {
    // Lede (8 Dec motion batch): the figures roll to the new number after a sync (RollingNumber).
    // Lede: on AMOLED black the count is a light pill with dark figures (clear, like Smart RSS);
    // elsewhere a soft tonal pill.
    // Lede: the counts carry the accent (the Lede colour's orange), so the brand shows on Feeds.
    // Lede (owner, 13 Dec): every pill the same width, sized for three figures ("888" in this
    // style), the number centred, so the pills line up in one even column down the Feeds tree.
    // Only a count of 1000 or more makes its pill wider.
    val style = MaterialTheme.typography.labelMedium.merge(
        fontFeatureSettings = "tnum", letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
    )
    val pills = FeedsLayoutPrefs.countPills
    // Lede (owner, 21 Dec, round 1): the pill's figures reach 4.5:1 on its fill in every colour look. The Lede look's
    // orange with white figures was 3.6:1; the fill is now deepened (or lightened, for dark figures) until they pass.
    val pillInk = if (amoledBlack()) Color.Black else MaterialTheme.colorScheme.onTertiaryContainer
    val pillFill = readableFill(if (amoledBlack()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer, pillInk)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val minWidth = remember(style, measurer, density) { with(density) { measurer.measure("888", style).size.width.toDp() } + 20.dp }
    androidx.compose.foundation.layout.Box(
        modifier
            .widthIn(min = minWidth)
            // Lede (design round 2, 20 Dec, approved mock-up): no pill behind the count. The figure itself carries
            // the accent, right-aligned in the same fixed width, so the counts still line up down the page.
            // Lede (owner, 21 Dec): Settings > Feeds page > Count pills brings the pill back.
            .then(
                if (pills) Modifier.clip(me.ash.reader.brief.ui.Corner.Pill)
                    .background(pillFill)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                else Modifier.padding(start = 10.dp, end = 6.dp, top = 3.dp, bottom = 3.dp)
            ),
        contentAlignment = if (pills) androidx.compose.ui.Alignment.Center else androidx.compose.ui.Alignment.CenterEnd,
    ) {
        me.ash.reader.brief.motion.RollingNumber(
            value = count,
            style = MaterialTheme.typography.labelMedium,
            color = if (pills) pillInk
                else if (me.ash.reader.brief.ui.style.BriefStyle.paper) MaterialTheme.colorScheme.onSurface else ledeCountInk(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.surface),
            // Lede (12 Dec): SemiBold in every style (was only on AMOLED; Classic/E-ink/Glass got
            // Medium, which looked thin and soft in the tonal pill). RollingNumber makes the figures
            // tabular and evenly spaced.
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
    }
}

/**
 * Lede (owner, 21 Dec, count-orange mock-up B): on a light page the Lede look's counts are the logo's spark orange
 * #F25200 (3.3:1), brighter than the 4.5:1 burnt orange they had; the owner chose it over the contrast floor. Other
 * colour looks (their accent isn't orange) and dark pages keep the accent as it is.
 */
internal fun ledeCountInk(accent: Color, page: Color): Color {
    if (page.luminance() < 0.5f) return accent
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt()), hsv)
    return if (hsv[0] in 10f..35f && hsv[1] > 0.6f) Color(0xFFF25200) else accent
}

/** Lede (round 1): [fill] moved toward black (light [ink]) or white (dark [ink]) until [ink] on it reaches [ratio]. */
internal fun readableFill(fill: Color, ink: Color, ratio: Float = 4.5f): Color {
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance(); val lb = b.luminance()
        return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }
    if (contrast(fill, ink) >= ratio) return fill
    val toward = if (ink.luminance() > 0.5f) Color.Black else Color.White
    var t = 0f
    var out = fill
    while (t < 1f && contrast(out, ink) < ratio) {
        t += 0.02f
        out = androidx.compose.ui.graphics.lerp(fill, toward, t)
    }
    return out
}

/** Lede: whether the page is AMOLED black (dark theme with "AMOLED" on). */
@Composable
fun amoledBlack(): Boolean = MaterialTheme.colorScheme.surface == Color.Black

/**
 * Lede: the folder's colour: the tile's own ink on Expressive's tile; on Classic, with no tile, the
 * main colour (the tile's ink was nearly white there and the folder barely showed).
 */
@Composable
private fun tileInk(): Color =
    if (me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSecondaryContainer
