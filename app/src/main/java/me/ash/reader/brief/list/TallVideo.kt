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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.size.Precision
import coil3.size.Scale
import me.ash.reader.brief.motion.pictureSource
import me.ash.reader.ui.component.base.RYAsyncImage
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.ui.WordCutText
import me.ash.reader.brief.webview.VideoPlayMark
import me.ash.reader.ui.component.FeedIcon

/*
 * Lede (owner, 9 Dec): upright videos (YouTube Shorts) in story lists, two ways, picked by the list:
 *  - a Short on its own: the upright picture on the left, the Short pill, channel, title and time beside it;
 *  - Shorts that follow each other: two to a row, each an upright picture with its title under it
 *    (paired in ArticleList's ledeListRow, as the Pictures layout pairs its tiles; an odd one left
 *    over is drawn on its own).
 * The thumbnail is cropped to 9:16 from its middle, where a Short's upright frame sits.
 */

private val ShortCorner = 18.dp

/** The upright picture with the play mark and, when known, the length bottom-right. */
@Composable
private fun ShortPicture(data: Any, lengthMs: Long?, modifier: Modifier = Modifier, articleId: String? = null, link: String? = null, onLongClick: (() -> Unit)? = null) {
    ListVideoFrame( // Lede (12 Dec): a tap on the picture plays the Short right here
        articleId = articleId, link = link, onLongClick = onLongClick,
        // Lede (round 10): a Short's picture flies into its story and back; round 11: before the black
        // background, so the whole tile hides while the picture flies back into it (no black box under it)
        modifier = modifier.aspectRatio(9f / 16f).pictureSource(articleId, data).clip(RoundedCornerShape(ShortCorner)).background(Color.Black),
    ) {
        RYAsyncImage(
            modifier = Modifier.matchParentSize(),
            data = data,
            scale = Scale.FILL,
            precision = Precision.INEXACT,
            contentScale = ContentScale.Crop,
        )
        VideoPlayMark()
        if (lengthMs != null) {
            Text(
                clockLabel(lengthMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/** The house pill: "Short". */
@Composable
private fun ShortPill() {
    Text(
        "Short",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/**
 * A Short on its own: one card row, the upright picture on the left (140 dp on a phone, following the
 * list's picture size) and the pill, channel, title and time beside it. Same card as the list's video cards.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TallVideoRow(
    look: Look, feedName: String, feedIconUrl: String?, title: String, timeLabel: String, picture: Any,
    lengthMs: Long?, corner: Dp, imageSize: Dp,
    onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
    articleId: String? = null, link: String? = null,
) {
    val width = (140f * imageSize.value / 80f).coerceIn(110f, 180f).dp // 140 dp at the usual picture size
    Row(
        modifier = modifier
            .padding(horizontal = look.sideMargin.dp)
            .padding(bottom = look.gap.dp)
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = look.padH.dp, vertical = look.padV.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShortPicture(picture, lengthMs, Modifier.width(width), articleId, link, onLongClick)
        Column(Modifier.weight(1f).padding(top = 4.dp)) {
            ShortPill()
            Spacer(Modifier.height(10.dp))
            if (look.showName) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (look.showIcon) {
                        FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    WordCutText(feedName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary) // Lede (21 Dec, note 29)
                }
                Spacer(Modifier.height(6.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.forList(look),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
            if (look.showTime && timeLabel.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(timeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Shorts that follow each other: one of a pair, the upright picture with the title under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortTile(
    look: Look, title: String, feedName: String, picture: Any, lengthMs: Long?, isUnread: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier,
    articleId: String? = null, link: String? = null,
    onLongClick: (() -> Unit)? = null, // Lede (round 8): the story's hold menu
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ShortCorner))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(4.dp),
    ) {
        ShortPicture(picture, lengthMs, Modifier.fillMaxWidth(), articleId, link, onLongClick)
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal),
            color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        )
        if (look.showName) {
            Text(
                feedName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}
