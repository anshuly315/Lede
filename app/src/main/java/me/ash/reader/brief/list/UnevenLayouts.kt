package me.ash.reader.brief.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.feeds.rememberFeedAccent
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage

/*
 * Lede (9 Dec): the pinboard's uneven feel for the other layouts (Advanced settings → Motion):
 * Cards in two uneven columns (2A), Magazine with a rhythm (2B) and Text only as a pinboard (2C).
 * The columns are filled the same way as [PinboardRow]: each tile goes into the shorter column.
 */

/** Lede (2B): the Magazine row whose picture sits on the other side (every sixth story). */
val LocalFlipPicture = compositionLocalOf { false }

/** A tile's picture ratio, picked from its story id so it stays the same (the pinboard's ratios). */
fun unevenRatio(id: String): Float = listOf(0.78f, 1.0f, 1.3f, 0.9f, 1.5f)[(id.hashCode() and 0x7fffffff) % 5]

/** Roughly how tall a card tile is, in column widths: the picture, then the title and its lead. */
fun cardTileHeight(ratio: Float?, title: String, desc: String): Float =
    (ratio?.let { 1f / it } ?: 0f) + 0.16f + lines(title, 20, 3) * 0.12f + (if (ratio == null) lines(desc, 24, 4) * 0.1f else 0f)

/** Roughly how tall a text tile is, in column widths. */
fun textTileHeight(title: String, desc: String): Float =
    0.2f + lines(title, 18, 4) * 0.13f + lines(desc, 24, 6) * 0.1f

private fun lines(text: String, perLine: Int, max: Int) = if (text.isBlank()) 0 else ((text.length + perLine - 1) / perLine).coerceIn(1, max)

/** Two columns of tiles of different heights; [tiles] pairs each tile with its rough height. */
@Composable
fun UnevenColumns(look: Look, tiles: List<Pair<Float, @Composable (Modifier) -> Unit>>) {
    val left = mutableListOf<@Composable (Modifier) -> Unit>()
    val right = mutableListOf<@Composable (Modifier) -> Unit>()
    var hl = 0f; var hr = 0f
    tiles.forEach { (h, tile) -> if (hl <= hr) { left += tile; hl += h } else { right += tile; hr += h } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = look.sideMargin.dp).padding(bottom = look.gap.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { left.forEach { it(Modifier.fillMaxWidth()) } }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { right.forEach { it(Modifier.fillMaxWidth()) } }
    }
}

/** Lede (2A, and 2B's pair): a card in a column: the picture at [ratio], else the story's lead as text. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnevenCardTile(
    look: Look, title: String, feedName: String, feedIconUrl: String?, desc: String, picture: Any?, isUnread: Boolean,
    ratio: Float, onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
) {
    val corner = BriefLook.corner.dp
    Column(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (picture != null && look.showImage) {
            Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                RYAsyncImage(modifier = Modifier.fillMaxSize(), data = picture, contentScale = me.ash.reader.brief.list.GentleCrop) // Lede (owner, 21 Dec): no heavy crops
                if (isUnread) UnreadDot(Modifier.align(Alignment.TopEnd))
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FeedLine(look, feedName, feedIconUrl, isUnread && (picture == null || !look.showImage))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.forList(look),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if ((picture == null || !look.showImage) && desc.isNotBlank()) {
                Text(
                    desc,
                    style = MaterialTheme.typography.bodySmall.forList(look),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Lede (2C): a text tile, tinted with the feed's colour, as long as the story's opening lines. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnevenTextTile(
    look: Look, title: String, feedName: String, feedIconUrl: String?, desc: String, isUnread: Boolean,
    onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
) {
    val base = MaterialTheme.colorScheme.surfaceContainerLow
    val tint = rememberFeedAccent(feedIconUrl)?.copy(alpha = 0.10f)?.compositeOver(base) ?: base
    Column(
        modifier
            .clip(RoundedCornerShape(BriefLook.corner.dp))
            .background(tint)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FeedLine(look, feedName, feedIconUrl, isUnread)
        Text(
            title,
            style = (if (desc.length > 120) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall).forList(look),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (look.showDesc && desc.isNotBlank()) {
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall.forList(look),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FeedLine(look: Look, feedName: String, feedIconUrl: String?, unread: Boolean) {
    if (!look.showName && !look.showIcon && !unread) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (look.showIcon) {
            FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 14.dp)
            Spacer(Modifier.width(6.dp))
        }
        if (look.showName) {
            Text(
                feedName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (unread) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
    }
}

@Composable
private fun UnreadDot(modifier: Modifier) =
    Box(modifier.padding(8.dp).size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
