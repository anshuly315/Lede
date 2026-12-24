package me.ash.reader.brief.feeds

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import me.ash.reader.brief.media.ArticleExtras
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.player.BriefPlayer
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage
import android.content.Context
import androidx.compose.foundation.layout.BoxWithConstraints
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.webview.LedeYouTube

/** Lede: the tint and pill colours of a Watch & listen row (Lede's own colours, not YouTube's red). */
private data class MediaTint(val row: Color, val tile: Color, val ink: Color)

@Composable
private fun tintOf(kind: MediaFolders.Kind): MediaTint {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Lede (owner, 8 Dec): E-ink has no colour: the rows are paper greys with ink, like the other folders.
    if (BriefStyle.paper) return MaterialTheme.colorScheme.let { MediaTint(it.surfaceContainerHigh, it.surfaceContainerHighest, it.onSurface) }
    return when (kind) {
        MediaFolders.Kind.Video ->
            if (dark) MediaTint(Color(0xFF3A2620), Color(0xFF6B3A28), Color(0xFFFFC2A8))
            else MediaTint(Color(0xFFFBE9E0), Color(0xFFF7CDBA), Color(0xFF8A2E0A))
        MediaFolders.Kind.Audio ->
            if (dark) MediaTint(Color(0xFF2D2640), Color(0xFF4B3A78), Color(0xFFD7C8FF))
            else MediaTint(Color(0xFFECE4FB), Color(0xFFD8C9F6), Color(0xFF4B2C93))
    }
}

/**
 * Lede (owner, 6 Dec): "Watch & listen" on the Feeds page: the YouTube and Podcasts folders apart from the
 * others, under a heading that folds the section (showing the total when folded; hold it to move the section
 * to the top or the bottom). Each folder is a tinted row with a VIDEO / AUDIO pill that opens into a card:
 * the newest videos or episodes as pictures in a sideways strip (an episode plays at a tap, a video opens),
 * then its channels or shows.
 */
fun LazyListScope.watchAndListen(
    groups: List<GroupWithFeed>,
    actions: FeedsActions,
    openArticle: (Group, String) -> Unit,
) {
    if (groups.isEmpty()) return
    item(key = "lede-watch-listen-head") {
        WatchListenHeading(total = groups.sumOf { g -> g.feeds.sumOf { it.important } })
    }
    if (!MediaFolders.folded) {
        groups.forEach { gwf ->
            val kind = MediaFolders.kindOf(gwf.group) ?: return@forEach
            item(key = "lede-watch-listen-${gwf.group.id}") {
                WatchListenRow(gwf, kind, actions, openArticle)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WatchListenHeading(total: Int) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.padding(top = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = { MediaFolders.setFolded(context, !MediaFolders.folded) },
                    onLongClick = { menu = true },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Watch & listen",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
            // Lede (owner, 21 Dec): its own small count beside the name, open or folded (the top card leaves it out).
            if (total > 0) Text(
                "$total",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Icon(
                if (MediaFolders.folded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = if (MediaFolders.folded) "Show Watch & listen" else "Fold Watch & listen",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            WatchListenPlace.entries.forEach { p ->
                DropdownMenuItem(
                    text = { Text(if (p == WatchListenPlace.Top) "Move to top" else "Move to bottom") },
                    enabled = p != MediaFolders.place,
                    onClick = { menu = false; MediaFolders.setPlace(context, p) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WatchListenRow(
    gwf: GroupWithFeed,
    kind: MediaFolders.Kind,
    actions: FeedsActions,
    openArticle: (Group, String) -> Unit,
) {
    val context = LocalContext.current
    val tint = tintOf(kind)
    val group = gwf.group
    val count = gwf.feeds.sumOf { it.important }
    val isOpen = MediaFolders.open[group.id] == true
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (BriefStyle.paper) 4.dp else 20.dp)) // Lede (14 Dec): square in E-ink, like its folders
            .background(tint.row)
            .animateContentSize(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { actions.openGroup(group) }, onLongClick = { actions.groupOptions(group) })
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GroupIconTile(group.id, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            // Lede (round 8 review, 21 Dec): in the tablet's narrow side column the name was cut to "You…" while the
            // VIDEO pill repeated what the icon says. The name comes first; the pill shows only when there is room.
            BoxWithConstraints(Modifier.weight(1f)) {
                val roomy = maxWidth >= 170.dp
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (roomy) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            kind.pill,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
                            color = tint.ink,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(tint.tile).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (count > 0) CountPill(count)
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { MediaFolders.toggleOpen(context, group.id) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isOpen) "Close ${group.name}" else "Open ${group.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(visible = isOpen) {
            Column {
                MediaStrip(group, kind, tint, openArticle)
                gwf.feeds.forEach { feed -> MediaFeedRow(feed, actions) }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** The newest videos (wide) or episodes (square) as pictures that scroll sideways. */
@Composable
private fun MediaStrip(group: Group, kind: MediaFolders.Kind, tint: MediaTint, openArticle: (Group, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { EntryPointAccessors.fromApplication(context.applicationContext, SavedCardDependencies::class.java).articleDao() }
    val articles by remember(group.id) { runCatching { dao.flowLatestInGroup(group.accountId, group.id, 12) }.getOrElse { flowOf(emptyList()) } }
        .collectAsState(initial = emptyList())
    if (articles.isEmpty()) return
    val wide = kind == MediaFolders.Kind.Video
    LazyRow(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(articles, key = { it.id }) { a ->
            val listed = FeedContent.listImage(a.img, a.link) ?: LedeYouTube.thumbnail(a.link)
            // Lede (24 Dec): an episode's cover is often kept only with its audio details, where the mini player finds
            // it. A tile without a list picture looks there too, so it shows the same cover and is not left plain.
            val picture by produceState(listed, a.id) { if (listed == null) value = runCatching { ArticleMedia.of(a.id, a.img)?.image }.getOrNull() }
            Box(
                Modifier
                    .width(if (wide && LedeYouTube.isShortLink(a.link)) 44.dp else if (wide) 132.dp else 76.dp) // Lede (owner, 9 Dec): a Short stands upright (9:16)
                    .height(if (wide) 76.dp else 76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.tile)
                    .clickable {
                        if (wide) openArticle(group, a.id)
                        else scope.launch { playOrOpen(context, group, a, openArticle) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (picture != null) RYAsyncImage(modifier = Modifier.matchParentSize(), data = picture, contentScale = ContentScale.Crop)
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = a.title, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** An episode plays here; anything without a playable file opens as an article. */
private suspend fun playOrOpen(context: Context, group: Group, a: Article, openArticle: (Group, String) -> Unit) {
    val e = ArticleMedia.of(a.id, a.img)
    if (e?.mediaUrl != null && (e.isAudio || e.isVideo)) {
        BriefPlayer.play(
            context,
            BriefPlayer.Now(
                articleId = a.id, url = e.mediaUrl, kind = e.mediaKind ?: ArticleExtras.AUDIO,
                title = a.title, feedName = group.name, artwork = e.image ?: a.img, feedIcon = null,
            ),
            e.durationMs,
        )
    } else openArticle(group, a.id)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaFeedRow(feed: Feed, actions: FeedsActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { actions.openFeed(feed) }, onLongClick = { actions.feedOptions(feed) })
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FeedIcon(feedName = feed.name, iconUrl = feed.icon, size = 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(feed.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (feed.important > 0) Text("${feed.important}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
