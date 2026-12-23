package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.motion.bubbleReveal
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp

import me.ash.reader.brief.ui.Corner
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AssistChip
import me.ash.reader.brief.ui.Button // Brief You
import me.ash.reader.brief.ui.BriefDropdownMenu // Brief You
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeState
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from AddFeedPage.kt, which had grown to 1414 lines.

private val topicBlocks: List<TopicBlock> = run {
    listOf(
        TopicBlock(FeedCatalogue.Category.World.id, tallLeft = false, top = listOf(POPULAR), bottom = listOf(FeedCatalogue.Category.Money.id, FeedCatalogue.Category.Tech.id)),
        TopicBlock(FeedCatalogue.Category.Science.id, tallLeft = true, top = listOf(FeedCatalogue.Category.Health.id), bottom = listOf(FeedCatalogue.Category.Medicine.id, FeedCatalogue.Category.Focus.id)),
        TopicBlock(FeedCatalogue.Category.LongReads.id, tallLeft = false, top = listOf(FeedCatalogue.Category.Planet.id), bottom = listOf(FeedCatalogue.Category.Arts.id, FeedCatalogue.Category.Uplifting.id)),
        TopicBlock(FeedCatalogue.Category.Sport.id, tallLeft = true, top = listOf(FeedCatalogue.Category.Local.id), bottom = listOf(FeedCatalogue.Category.Languages.id)),
    )
}

/** Lede: which of the three soft tones each topic wears, scattered so neighbours and columns differ. */
private val topicToneOf: Map<String, Int> = run {
    mapOf(
        POPULAR to 0, FeedCatalogue.Category.World.id to 2, FeedCatalogue.Category.Money.id to 1, FeedCatalogue.Category.Tech.id to 2,
        FeedCatalogue.Category.Science.id to 0, FeedCatalogue.Category.Health.id to 1, FeedCatalogue.Category.Medicine.id to 2, FeedCatalogue.Category.Focus.id to 0,
        FeedCatalogue.Category.Planet.id to 2, FeedCatalogue.Category.LongReads.id to 1, FeedCatalogue.Category.Arts.id to 0, FeedCatalogue.Category.Uplifting.id to 2,
        FeedCatalogue.Category.Sport.id to 1, FeedCatalogue.Category.Local.id to 0, FeedCatalogue.Category.Languages.id to 2,
    )
}

private class TopicTone(val top: androidx.compose.ui.graphics.Color, val bottom: androidx.compose.ui.graphics.Color, val icon: androidx.compose.ui.graphics.Color)

/** Lede: soft versions of the theme's main colour, a neutral, and its third colour, each with a faint diagonal shade. */
@Composable
private fun topicTone(key: String): TopicTone {
    val s = MaterialTheme.colorScheme
    val base = s.surfaceContainer
    // Lede: E-ink: no tints, just paper with ink icons (the tiles get a hairline edge in TopicTile).
    if (me.ash.reader.brief.ui.style.BriefStyle.paper) return TopicTone(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Transparent, s.onSurface)
    return when (topicToneOf[key] ?: 1) {
        0 -> TopicTone(androidx.compose.ui.graphics.lerp(base, s.primaryContainer, 0.55f), androidx.compose.ui.graphics.lerp(base, s.primaryContainer, 0.38f), s.primary)
        2 -> TopicTone(androidx.compose.ui.graphics.lerp(base, s.tertiaryContainer, 0.5f), androidx.compose.ui.graphics.lerp(base, s.tertiaryContainer, 0.34f), s.tertiary)
        else -> TopicTone(s.surfaceContainerHigh, androidx.compose.ui.graphics.lerp(s.surfaceContainerHigh, base, 0.5f), s.onSurfaceVariant)
    }
}

private val TileGap = 8.dp
private val TileRow = 96.dp

/**
 * Lede: the topics as blocks of wide and tall tiles (each block two rows high, its tall tile on
 * alternate sides), in three soft tones scattered so no column is one colour. Tapping a tile turns
 * it solid and opens its sites in a card just below that tile's block; the blocks below move down.
 */
@Composable
private fun TopicGrid(
    open: String?,
    followed: Set<String>,
    onToggle: (String) -> Unit,
    onAdd: (FeedCatalogue.Entry) -> Unit,
    onAddAll: (List<FeedCatalogue.Entry>) -> Unit,
    onOptions: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(TileGap),
        modifier = Modifier.fillMaxWidth().animateContentSize(androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.9f), stiffness = 420f)), // Lede (polish 10): no bounce in Classic and E-ink
    ) {
        topicBlocks.forEach { block ->
            TopicBlockRow(block, open, followed, onToggle)
            val here = open != null && (open == block.tall || open in block.top || open in block.bottom)
            if (here) {
                key(open) {
                    val visible = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
                    androidx.compose.animation.AnimatedVisibility(
                        visibleState = visible,
                        enter = androidx.compose.animation.expandVertically(
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.9f), stiffness = 380f), // Lede (polish 10): no bounce in Classic and E-ink
                            expandFrom = Alignment.Top,
                        ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick, delayMillis = 40)),
                    ) {
                        TopicCard(open!!, followed, onClose = { onToggle(open) }, onAdd = onAdd, onAddAll = onAddAll, onOptions = onOptions)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicBlockRow(block: TopicBlock, open: String?, followed: Set<String>, onToggle: (String) -> Unit) {
    val height = TileRow * 2 + TileGap
    @Composable
    fun tile(k: String, modifier: Modifier, tall: Boolean = false) =
        TopicTile(k, followed, isOpen = k == open, tall = tall, onClick = { onToggle(k) }, modifier = modifier)
    Row(horizontalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.fillMaxWidth().height(height)) {
        if (block.tallLeft) tile(block.tall, Modifier.weight(1f).fillMaxSize(), tall = true)
        Column(verticalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.weight(2f).fillMaxSize()) {
            listOf(block.top, block.bottom).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    line.forEach { k -> tile(k, Modifier.weight(1f).fillMaxSize()) }
                }
            }
        }
        if (!block.tallLeft) tile(block.tall, Modifier.weight(1f).fillMaxSize(), tall = true)
    }
}

/** Lede: a topic tile: icon, name (up to two lines), and how many sites (and how many you follow). */
@Composable
private fun TopicTile(key: String, followed: Set<String>, isOpen: Boolean, tall: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val entries = remember(key) { topicEntries(context, key) }
    val count = remember(key, followed) { entries.count { FollowKey.isFollowed(it.url, followed) } }
    val tone = topicTone(key)
    val s = MaterialTheme.colorScheme
    val top by androidx.compose.animation.animateColorAsState(if (isOpen) s.primary else tone.top, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileTop")
    val bottom by androidx.compose.animation.animateColorAsState(if (isOpen) s.primary else tone.bottom, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileBottom")
    val fg by androidx.compose.animation.animateColorAsState(if (isOpen) s.onPrimary else s.onSurface, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileFg")
    val iconTint by androidx.compose.animation.animateColorAsState(if (isOpen) s.onPrimary else tone.icon, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileIcon")
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 0.95f else 1f, /* Lede (polish 12) */ androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.6f), stiffness = 700f), label = "tilePress")
    val shape = RoundedCornerShape(Corner.Tile)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(top, bottom)))
            .then(if (me.ash.reader.brief.ui.style.BriefStyle.paper && !isOpen) Modifier.border(1.dp, s.onSurface.copy(alpha = 0.55f), shape) else Modifier)
            .then(if (me.ash.reader.brief.ui.style.BriefStyle.glass && !me.ash.reader.brief.ui.style.BriefStyle.paper && !isOpen)
                Modifier.border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = if (s.surface.let { it.red + it.green + it.blue } < 1.5f) 0.12f else 0.5f), shape) else Modifier)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
    ) {
        if (tall) {
            // Lede: a tall tile keeps its icon and name together at the top, with a large faint copy of
            // the icon filling the lower corner (instead of a long gap between icon and name).
            Icon(
                topicIcon(key), contentDescription = null, tint = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.size(84.dp).align(Alignment.BottomEnd).offset(x = 16.dp, y = 14.dp),
            )
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Icon(topicIcon(key), contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(10.dp))
                TileText(key, entries.size, count, fg, tall = true)
            }
        } else {
            Icon(topicIcon(key), contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp).align(Alignment.TopStart))
            Column(modifier = Modifier.align(Alignment.BottomStart)) { TileText(key, entries.size, count, fg, tall = false) }
        }
    }
}

/**
 * Lede: sites you don't follow yet from the topics you already follow (a few from each, in turn),
 * or from Popular while you follow none. Fills the space under the tiles.
 */
@Composable
internal fun Suggested(followed: Set<String>, onAdd: (FeedCatalogue.Entry) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val picks = remember(followed) {
        val all = FeedCatalogue.all(context)
        val liked = all.filter { FollowKey.isFollowed(it.url, followed) }.map { it.category }.distinct()
            .filter { it != FeedCatalogue.Category.Languages && it != FeedCatalogue.Category.Local }
        val pools = if (liked.isEmpty()) listOf(FeedCatalogue.popular(context))
            else liked.map { c -> all.filter { it.category == c } }
        val open = pools.map { pool -> pool.filter { !FollowKey.isFollowed(it.url, followed) }.toMutableList() }
        val out = mutableListOf<FeedCatalogue.Entry>()
        while (out.size < 6 && open.any { it.isNotEmpty() }) open.forEach { if (it.isNotEmpty() && out.size < 6) out += it.removeAt(0) }
        out
    }
    if (picks.isEmpty()) return
    Text(
        stringResource(R.string.add_page_suggested),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp, start = 4.dp),
    )
    Column {
        picks.forEach { e -> SiteRow(e, onOptions = { onOptions(e.url) }) { onAdd(e) } }
    }
}

@Composable
private fun TileText(key: String, sites: Int, followedCount: Int, fg: androidx.compose.ui.graphics.Color, tall: Boolean) {
    Text(
        topicLabel(key),
        style = if (tall) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
        color = fg,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = if (tall) 20.sp else 17.sp,
    )
    Text(
        stringResource(R.string.add_page_sites_count, sites) + if (followedCount > 0) " · $followedCount" else "",
        style = MaterialTheme.typography.labelSmall,
        color = fg.copy(alpha = 0.7f),
        maxLines = 1,
    )
}

@Composable
private fun TopicPill(key: String, followed: Set<String>, open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val count = remember(key, followed) { topicEntries(context, key).count { FollowKey.isFollowed(it.url, followed) } }
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 0.94f else 1f, /* Lede (polish 12) */ androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.55f), stiffness = 600f), label = "pillPress")
    val fg = if (open) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = AddLook.pill,
        color = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (open) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(AddLook.pill)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(topicIcon(key), contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                topicLabel(key),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (count > 0 && !open) {
                Spacer(Modifier.width(4.dp))
                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (open) {
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Outlined.ExpandLess, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Lede: an open topic: its pill, how many you follow, Follow all, then its sites as a list that scrolls inside the card. */
@Composable
private fun TopicCard(
    key: String,
    followed: Set<String>,
    onClose: () -> Unit,
    onAdd: (FeedCatalogue.Entry) -> Unit,
    onAddAll: (List<FeedCatalogue.Entry>) -> Unit,
    onOptions: (String) -> Unit,
) {
    val context = LocalContext.current
    val entries = remember(key) { topicEntries(context, key) }
    val isLanguages = key == FeedCatalogue.Category.Languages.id
    val subGroups = remember(key) { if (key == POPULAR) emptyList() else entries.map { it.group }.filter { it.isNotEmpty() }.distinct() }
    var sub by rememberSaveable(key) { mutableStateOf(subGroups.firstOrNull() ?: "") }
    val shown = if (subGroups.size > 1) entries.filter { it.group == sub } else entries
    val done = shown.count { FollowKey.isFollowed(it.url, followed) }
    Surface(
        shape = RoundedCornerShape(Corner.Tile),
        color = topicTone(key).bottom,
        border = if (me.ash.reader.brief.ui.style.BriefStyle.paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 2.dp)) {
                TopicPill(key, followed, open = true, onClick = onClose)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (done > 0) stringResource(R.string.add_page_followed_of, done, shown.size)
                    else stringResource(R.string.add_page_sites_count, shown.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                if (done < shown.size) {
                    androidx.compose.material3.TextButton(onClick = { onAddAll(shown) }) {
                        Text(stringResource(R.string.add_page_follow_all))
                    }
                }
            }
            if (subGroups.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    subGroups.forEach { g ->
                        val label = if (isLanguages) me.ash.reader.brief.ai.LedeLanguages.englishName(g) else g
                        val on = g == sub
                        Surface(
                            shape = AddLook.pill,
                            color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            modifier = Modifier.clip(AddLook.pill).clickable { sub = g },
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
            // The sites scroll inside the card (no scroll bar); once the list ends, the page scrolls on.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 10.dp, end = 8.dp, bottom = 6.dp),
            ) {
                shown.forEach { e ->
                    SiteRow(e, onContainer = true, onOptions = { onOptions(e.url) }) { onAdd(e) }
                }
            }
        }
    }
}


/** Lede: one site — a letter avatar, its name and one-line description, and a Follow pill. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun SiteRow(e: FeedCatalogue.Entry, onContainer: Boolean = false, onOptions: () -> Unit = {}, onFollow: () -> Unit) {
    val isFollowed = FollowKey.isFollowed(e.url, LocalFollowed.current) // Lede: already followed → "Following"
    val busy = e.url in LocalFollowing.current
    // Lede: tapping a followed site asks before unfollowing it.
    val unfollow = LocalUnfollow.current
    var confirmUnfollow by remember { mutableStateOf(false) }
    me.ash.reader.ui.component.base.RYDialog(
        visible = confirmUnfollow,
        onDismissRequest = { confirmUnfollow = false },
        title = { Text("Unfollow ${e.title}?") },
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_its_articles_are_removed_from_lede)) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { confirmUnfollow = false; unfollow(e.url) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_unfollow)) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { confirmUnfollow = false }) { Text(stringResource(android.R.string.cancel)) }
        },
    )
    val fg = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val sub = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).combinedClickable(enabled = !busy, onLongClick = onOptions, onClick = { if (isFollowed) confirmUnfollow = true else onFollow() }).padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(Corner.Inner + 4.dp),
            color = if (onContainer) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    e.title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (onContainer) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (e.desc.isNotEmpty()) {
                Text(e.desc, style = MaterialTheme.typography.bodySmall, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (isFollowed) {
            Surface(
                shape = AddLook.pill,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_following), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else if (busy) {
            me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.padding(end = 18.dp).size(22.dp), strokeWidth = 2.5.dp)
        } else
        Surface(
            shape = AddLook.pill,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(AddLook.pill).combinedClickable(onLongClick = onOptions, onClick = onFollow),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.add_page_follow), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
internal fun Results(query: String, onAdd: (url: String, title: String) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val detected = remember(query) { FeedSourceResolver.detect(query) }
    // Lede (emulator test, 9 Dec): searched off the main thread, a moment after typing stops (the 65,000 NewsBlur sites took seconds per letter and froze the page).
    val searched by androidx.compose.runtime.produceState<List<FeedCatalogue.Entry>?>(null, query) {
        value = null
        kotlinx.coroutines.delay(150)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { FeedCatalogue.find(context, query) }
    }
    val found = searched.orEmpty()
    val looksLikeAddress = remember(query) { query.trim().let { it.startsWith("http", true) || ('.' in it && ' ' !in it) } }

    Column {
        if (detected != null) {
            val heading =
                when (detected.kind) {
                    FeedSourceResolver.Kind.Reddit -> stringResource(R.string.add_page_hint_reddit)
                    FeedSourceResolver.Kind.YouTube -> stringResource(R.string.add_page_hint_youtube)
                    FeedSourceResolver.Kind.YouTubePlaylist -> stringResource(R.string.add_page_hint_playlist)
                    FeedSourceResolver.Kind.Substack -> "Substack newsletter"
                    FeedSourceResolver.Kind.Medium -> "Medium writer or publication"
                    FeedSourceResolver.Kind.Mastodon -> "Mastodon account"
                    FeedSourceResolver.Kind.Bluesky -> "Bluesky account"
                    FeedSourceResolver.Kind.Podcast -> "Podcast"
                    FeedSourceResolver.Kind.Lemmy -> "Lemmy community"
                    FeedSourceResolver.Kind.Telegram -> "Telegram channel"
                    FeedSourceResolver.Kind.Buttondown -> "Buttondown newsletter"
                }
            val icon =
                when (detected.kind) {
                    FeedSourceResolver.Kind.Reddit, FeedSourceResolver.Kind.Mastodon, FeedSourceResolver.Kind.Bluesky, FeedSourceResolver.Kind.Lemmy, FeedSourceResolver.Kind.Telegram -> Icons.Outlined.Forum
                    FeedSourceResolver.Kind.YouTube, FeedSourceResolver.Kind.YouTubePlaylist -> Icons.Outlined.PlayCircle
                    FeedSourceResolver.Kind.Podcast -> Icons.Outlined.Podcasts
                    else -> Icons.Outlined.Newspaper
                }
            ResultRow(icon, heading, detected.title, busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query, detected.title) }
        } else if (looksLikeAddress) {
            ResultRow(Icons.Outlined.RssFeed, stringResource(R.string.add_page_hint_site), query.trim(), busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query, query.trim()) }
        }
        found.forEach { e -> SiteRow(e, onOptions = { onOptions(e.url) }) { onAdd(e.url, e.title) } }
        if (searched?.isEmpty() == true && detected == null && !looksLikeAddress) { // Lede: not while still searching
            Text(
                stringResource(R.string.add_page_no_results),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            )
        }
        // Lede: not in the list — try it as a website, or look for its feed on the web.
        if (detected == null && !looksLikeAddress && query.isNotBlank()) {
            // Lede (owner, 23 Dec): the words as a subject of research: new papers about them, as a feed (ResearchFeed).
            val research = remember(query) { me.ash.reader.brief.discover.ResearchFeed.addressOf(me.ash.reader.brief.discover.ResearchFeed.Words(listOf(query.trim()))) }
            ResultRow(Icons.Outlined.Science, "Research papers on \"${query.trim()}\"", "New papers from Europe PMC (PubMed and preprints), as a feed", busy = research in LocalFollowing.current, onLong = { onOptions(research) }) { onAdd(research, "Research: ${query.trim()}") }
            val guess = query.trim().lowercase().filter { it.isLetterOrDigit() || it == '-' }
            if (guess.length >= 2) {
                ResultRow(Icons.Outlined.RssFeed, "Try $guess.com", "Look for a feed on that website", busy = "$guess.com" in LocalFollowing.current, onLong = { onOptions("$guess.com") }) { onAdd("$guess.com", "$guess.com") }
            }
            ResultRow(Icons.Outlined.Search, "Search the web for \"${query.trim()}\"", "Find its feed address, then paste it above") {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(query.trim() + " rss feed", "UTF-8")),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ResultRow(icon: ImageVector, title: String, subtitle: String, busy: Boolean = false, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).combinedClickable(enabled = !busy, onLongClick = onLong, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                if (busy) me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                else Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}


/** Lede: "New feeds go to [group ▾]" — one compact line at the bottom of the page. */
@Composable
internal fun GroupLine(
    groups: List<Group>,
    selectedId: String?,
    selectedName: String,
    onPick: (String) -> Unit,
    onCreate: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(R.string.add_page_goes_to),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Box {
            Surface(
                shape = AddLook.pill,
                color = addFill(), border = addBorder(),
                modifier = Modifier.height(38.dp).clip(AddLook.pill).clickable { open = true },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 8.dp)) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        selectedName.ifEmpty { stringResource(R.string.create_new_group) },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                groups.forEach { g ->
                    DropdownMenuItem(
                        text = { Text(g.name) },
                        leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                        trailingIcon = { if (g.id == selectedId) Icon(Icons.Outlined.Check, contentDescription = null) },
                        onClick = {
                            open = false
                            onPick(g.id)
                        },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.create_new_group), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        open = false
                        onCreate()
                    },
                )
            }
        }
    }
}
