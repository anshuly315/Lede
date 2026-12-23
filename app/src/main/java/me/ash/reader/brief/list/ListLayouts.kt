package me.ash.reader.brief.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause // Lede: Filled for the playing control
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.ash.reader.brief.media.ArticleExtras
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.MediaFiles
import me.ash.reader.brief.player.BriefPlayer
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage

/** Lede: a list text style with the View menu's size, line height and font. */
fun TextStyle.forList(look: Look): TextStyle {
    val scaled = copy(
        fontSize = fontSize * (look.fontPct / 100f),
        lineHeight = lineHeight * (look.fontPct / 100f) * (look.lineHeightPct / 100f),
    )
    return look.font.family?.let { scaled.copy(fontFamily = it) } ?: scaled
}

/** Lede: whether an article belongs in the list with the Show filter ([ShowFilter]). */
fun ShowFilter.passes(articleId: String, link: String?, img: String?, feedId: String?, picture: Any?): Boolean = when (this) {
    ShowFilter.Everything -> true
    ShowFilter.Pictures -> picture != null && !MediaFiles.isMedia(img)
    ShowFilter.Media -> MediaFiles.isMedia(img) || me.ash.reader.brief.webview.LedeYouTube.videoId(link.orEmpty()) != null || ListLook.isAutoCards(feedId)
    ShowFilter.Long -> (me.ash.reader.brief.reading.ListReadingTime.of(articleId) ?: 0) >= LONG_READ_MINUTES
}

/** A long read: 8 minutes or more. */
const val LONG_READ_MINUTES = 8

/** Lede: the Headlines layout: one line per story, the feed icon first, the time at the end. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeadlineRow(
    look: Look, feedName: String, feedIconUrl: String?, title: String, timeLabel: String, isStarred: Boolean,
    onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(horizontal = look.sideMargin.dp)
            .padding(bottom = look.gap.dp)
            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.row(12.dp))) // Lede: follows Classic and E-ink
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = look.padH.dp, vertical = (look.padV * 0.6f).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (look.showIcon) {
            FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 16.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge.forList(look),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isStarred) me.ash.reader.ui.page.home.flow.StarredIcon(Modifier.padding(start = 6.dp))
        if (look.showTime && timeLabel.isNotBlank()) {
            Text(
                timeLabel.substringAfterLast(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
            )
        }
    }
}

/** Lede: the Social layout: the feed's picture as an avatar, the name and time, then the whole post (6 lines, then "more"). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SocialRow(
    look: Look, feedName: String, author: String?, feedIconUrl: String?, title: String, text: String, timeLabel: String,
    picture: Any?, isStarred: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var cut by remember { mutableStateOf(false) }
    // A post often repeats its first words as the title: show the text once.
    val body = remember(title, text) {
        val t = title.trim(); val d = text.trim()
        when {
            d.isBlank() -> t
            t.isBlank() || d.startsWith(t.removeSuffix("…").removeSuffix("...").take(40)) -> d
            else -> "$t\n$d"
        }
    }
    Row(
        modifier = modifier
            .padding(horizontal = look.sideMargin.dp)
            .padding(bottom = look.gap.dp)
            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.row(20.dp))) // Lede: follows Classic and E-ink
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = look.padH.dp, vertical = look.padV.dp),
    ) {
        FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (look.showAuthor && !author.isNullOrBlank()) author else feedName,
                    style = MaterialTheme.typography.titleSmall.forList(look),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (look.showTime && timeLabel.isNotBlank()) {
                    Text(
                        " · " + timeLabel.substringAfterLast(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (isStarred) me.ash.reader.ui.page.home.flow.StarredIcon(Modifier.padding(start = 6.dp))
            }
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium.forList(look),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) cut = it.hasVisualOverflow },
                modifier = Modifier.padding(top = 2.dp),
            )
            if (cut && !expanded) {
                Text(
                    "more",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(8.dp)).clickable { expanded = true }.padding(vertical = 4.dp, horizontal = 2.dp),
                )
            }
            if (picture != null && look.showImage) {
                RYAsyncImage(
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(socialRatio(look)).clip(RoundedCornerShape(me.ash.reader.brief.ui.style.BriefLook.corner.dp)), // Lede (8 Dec): follows picture size and corners
                    data = picture,
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/** Lede: the Audio layout: the episode's picture, title and length, and a play button that plays it here. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AudioRow(
    look: Look, articleId: String, rawImg: String?, feedName: String, feedIconUrl: String?, title: String, timeLabel: String,
    picture: Any?, isStarred: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras by produceState<ArticleExtras?>(null, articleId) { value = ArticleMedia.of(articleId, rawImg) }
    val player by BriefPlayer.state.collectAsState()
    val current = player.isFor(articleId)
    Row(
        modifier = modifier
            .padding(horizontal = look.sideMargin.dp)
            .padding(bottom = look.gap.dp)
            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.row(20.dp))) // Lede: follows Classic and E-ink
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = look.padH.dp, vertical = look.padV.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Lede (owner, 23 Dec, the approved mock-up): the play button sits under the cover, so the headline has the
        // row's whole width and is shown in full.
        val art = extras?.image ?: picture
        val e = extras
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (art != null && look.showImage) {
                RYAsyncImage(modifier = Modifier.size(audioArt()).clip(RoundedCornerShape(me.ash.reader.brief.ui.style.BriefLook.corner.dp)), data = art, contentScale = ContentScale.Crop) // Lede (8 Dec): follows picture size and corners
            } else {
                FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = audioArt())
            }
            if (e != null && e.mediaUrl != null && (e.isAudio || e.isVideo)) {
                FilledIconButton(
                    onClick = {
                        if (current) BriefPlayer.toggle(context)
                        else BriefPlayer.play(
                            context,
                            BriefPlayer.Now(
                                articleId = articleId, url = e.mediaUrl, kind = e.mediaKind ?: ArticleExtras.AUDIO,
                                title = title, feedName = feedName, artwork = e.image ?: (picture as? String), feedIcon = feedIconUrl,
                            ),
                            e.durationMs,
                        )
                    },
                    modifier = Modifier.padding(top = 6.dp).size(36.dp),
                ) {
                    Icon(
                        if (current && player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (current && player.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (look.showName) {
                me.ash.reader.brief.ui.WordCutText(feedName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary) // Lede (21 Dec, note 29)
            }
            Text(title, style = MaterialTheme.typography.titleSmall.forList(look))
            val length = e?.durationMs?.takeIf { it > 0 }?.let { lengthLabel(it) }
            val line = listOfNotNull(length, timeLabel.takeIf { look.showTime && it.isNotBlank() }?.substringAfterLast(" · ")).joinToString(" · ")
            if (line.isNotBlank()) {
                Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (isStarred) me.ash.reader.ui.page.home.flow.StarredIcon(Modifier.padding(horizontal = 4.dp))
    }
}

/** "42 min" or "1 h 05 min". */
fun lengthLabel(ms: Long): String {
    val min = (ms / 60_000).toInt()
    return if (min >= 60) "${min / 60} h ${"%02d".format(min % 60)} min" else "${maxOf(1, min)} min"
}

/** "12:04" for the Video layout's corner. */
fun clockLabel(ms: Long): String {
    val s = (ms / 1000).toInt()
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Lede: the Video layout's length, when the feed gave one (read once per row). */
@Composable
fun rememberVideoLength(articleId: String?, rawImg: String?): Long? {
    if (articleId == null) return null
    val extras by produceState<ArticleExtras?>(null, articleId) { value = ArticleMedia.of(articleId, rawImg) }
    return extras?.durationMs?.takeIf { it > 0 }
}

/** Lede (round 11): whether the story is a video (its file or YouTube): only those get a play mark in the Video layout. */
@Composable
fun rememberIsVideo(articleId: String?, rawImg: String?): Boolean {
    if (articleId == null) return false
    val extras by produceState<ArticleExtras?>(null, articleId) { value = ArticleMedia.of(articleId, rawImg) }
    return extras?.isVideo == true
}

/** Lede: the Pictures layout: a picture with the title under it. Tap opens; hold shows the picture large. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PictureTile(
    look: Look, title: String, feedName: String, picture: Any?, isUnread: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier,
    /** Lede (#26): the picture's width-to-height ratio in the Pinboard layout (null: the usual). */
    ratio: Float? = null,
) {
    var large by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)) // Lede: follows Classic and E-ink
            .combinedClickable(onClick = onClick, onLongClick = { if (picture != null) large = true })
            .padding(4.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(ratio ?: pictureRatio()).clip(RoundedCornerShape(me.ash.reader.brief.ui.style.BriefLook.corner.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), // Lede (8 Dec)
            contentAlignment = Alignment.Center,
        ) {
            if (picture != null) {
                me.ash.reader.brief.list.GentleBackdrop(picture) // Lede (round 8): no grey bands
                RYAsyncImage(modifier = Modifier.fillMaxSize(), data = picture, contentScale = me.ash.reader.brief.list.GentleCrop, backdrop = false) // Lede (owner, 21 Dec): no heavy crops
            } else {
                Text(feedName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (isUnread) {
                Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.labelLarge.forList(look),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
        )
    }
    if (large && picture != null) PictureLarge(picture) { large = false }
}

/** Lede: a picture full screen on black; a tap closes it. */
@Composable
fun PictureLarge(picture: Any, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            RYAsyncImage(modifier = Modifier.fillMaxWidth(), data = picture, contentScale = ContentScale.Fit)
        }
    }
}

/** Lede: two Pictures tiles side by side (the list pairs stories within a day). */
@Composable
fun PictureRow(look: Look, left: @Composable (Modifier) -> Unit, right: (@Composable (Modifier) -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = look.sideMargin.dp).padding(bottom = look.gap.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        left(Modifier.weight(1f))
        if (right != null) right(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
    }
}


/**
 * Lede (9 Dec, #26): the Pinboard layout, two columns of picture tiles of different heights, after
 * CHTCollectionViewWaterfallLayout by Nelson Tai (MIT; the waterfall in YouXianMing's demos): each
 * tile goes into whichever column is shorter so far ("shortest column first"), so the columns stay
 * even. A tile's height comes from a ratio picked from its story id, so it stays the same.
 */
@Composable
fun PinboardRow(look: Look, tiles: List<Pair<String, @Composable (Modifier, Float) -> Unit>>) {
    val ratios = listOf(0.78f, 1.0f, 1.3f, 0.9f, 1.5f)
    val left = mutableListOf<Pair<Float, @Composable (Modifier, Float) -> Unit>>()
    val right = mutableListOf<Pair<Float, @Composable (Modifier, Float) -> Unit>>()
    var hl = 0f; var hr = 0f
    tiles.forEach { (id, tile) ->
        val r = ratios[(id.hashCode() and 0x7fffffff) % ratios.size]
        val h = 1f / r + 0.28f // the picture plus about two lines of title
        if (hl <= hr) { left += r to tile; hl += h } else { right += r to tile; hr += h }
    }
    // Lede (round 8 review, 21 Dec): the group's two columns ended unevenly, leaving a hole above the next six. The
    // last picture of the shorter column takes up the difference (within 0.6–2.4 of the width tall).
    val short = if (hl < hr) left else right
    val d = kotlin.math.abs(hl - hr)
    if (short.isNotEmpty() && d > 0.02f) {
        val (r, t) = short.last()
        short[short.lastIndex] = (1f / (1f / r + d).coerceIn(1f / 2.4f, 1f / 0.6f)) to t
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = look.sideMargin.dp).padding(bottom = look.gap.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(Modifier.weight(1f)) { left.forEach { (r, t) -> t(Modifier.fillMaxWidth(), r) } }
        Column(Modifier.weight(1f)) { right.forEach { (r, t) -> t(Modifier.fillMaxWidth(), r) } }
    }
}

// Lede (8 Dec): Picture size and Corners now change the Social, Audio and Pictures layouts too
// (they had fixed sizes, so the List defaults sliders did nothing there). Size runs 48..140.
private fun sizeShare(): Float = ((me.ash.reader.brief.ui.style.BriefLook.imageSize - 48f) / 92f).coerceIn(0f, 1f)
private fun audioArt() = (44f + 44f * sizeShare()).dp
private fun pictureRatio(): Float = 1.25f - 0.5f * sizeShare() // small: wide tiles; large: tall tiles
@Suppress("UNUSED_PARAMETER") private fun socialRatio(look: Look): Float = 2f - 0.8f * sizeShare() // small: a strip; large: 6:5
