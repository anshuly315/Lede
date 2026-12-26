package me.ash.reader.brief.feeds.add

import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.outlined.ExpandMore
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import me.ash.reader.brief.discover.YouTubeSearch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import me.ash.reader.brief.motion.holdCapture
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import me.ash.reader.brief.ui.style.pinchToResizeList
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.rss.RssHelper
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.ui.openOrSay
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.compositeOver
import java.net.URLEncoder
import me.ash.reader.R
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.LedeFilterChip
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.RYDialog

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from AddFeedsDiscover.kt, which had grown to 1950 lines.

/**
 * Long press on a site: the row lifts in Lede's hold menu (frosted, with the wobble). Follow, or
 * Unfollow for a site you follow, follow into a folder, preview, open its website.
 */
@Composable
private fun ColumnScope.HoldFollowItems(e: FeedCatalogue.Entry, a: AddFeedsActions, followed: Boolean, askUnfollow: () -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    var folders by remember { mutableStateOf(false) }
    if (!folders) {
        if (followed) DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_unfollow), fontWeight = FontWeight.SemiBold) }, leadingIcon = { Icon(Icons.Outlined.Close, null) }, onClick = { close(); askUnfollow() })
        else DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow), fontWeight = FontWeight.SemiBold) }, leadingIcon = { Icon(Icons.Outlined.Add, null) }, onClick = { close(); a.follow(e.url, e.title) })
        // Lede (19 Dec, step 7): a YouTube channel can be followed for its videos only, its Shorts only or its live streams only.
        if (!followed && YouTubeSearch.channelIdOfFeed(e.url) != null) {
            val channel = e.desc.takeIf { it.startsWith("By ") }?.substringAfter("By ")?.substringBefore(" · ") ?: e.title
            YouTubeSearch.ChannelPart.entries.forEach { part ->
                DropdownMenuItem(text = { Text(part.label) }, leadingIcon = { Icon(Icons.Outlined.Add, null) }, onClick = {
                    close(); YouTubeSearch.channelPartFeed(e.url, part)?.let { a.follow(it, "$channel · ${part.suffix}") }
                })
            }
        }
        if (!followed && a.groups.size > 1) DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_into_folder)) }, leadingIcon = { Icon(Icons.Outlined.Folder, null) }, onClick = { folders = true })
        DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_preview_2)) }, leadingIcon = { Icon(Icons.Outlined.Visibility, null) }, onClick = { close(); a.open(AddPage.Site(e.url, e.title, e.desc)) })
        DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_website)) }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) }, onClick = { close(); openLink(context, e.url) })
    } else {
        a.groups.forEach { g -> DropdownMenuItem(text = { Text(g.name) }, leadingIcon = { Icon(Icons.Outlined.Folder, null) }, onClick = { close(); a.followInto(e.url, e.title, g.id) }) }
    }
}

/** The plain menu, when motion is off in settings. */
@Composable
private fun HoldFollowMenu(e: FeedCatalogue.Entry, a: AddFeedsActions, open: Boolean, askUnfollow: () -> Unit, onDismiss: () -> Unit) {
    val followed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    BriefDropdownMenu(expanded = open, onDismissRequest = onDismiss) {
        HoldFollowItems(e, a, followed, askUnfollow, onDismiss)
    }
}

/** One site: a slim row, or a card with its newest stories. Tap opens its page; hold asks to follow. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceItem(e: FeedCatalogue.Entry, a: AddFeedsActions, card: Boolean, sideways: Boolean = false) {
    val context = LocalContext.current
    var preview by remember(e.url, FeedPreview.version) { mutableStateOf(FeedPreview.cached(e.url)) }
    var previewFailed by remember(e.url) { mutableStateOf(false) } // Lede (19 Dec): stop the loading line when the site refuses (Reddit without a key)
    if (card) LaunchedEffect(e.url) { FeedPreview.load(context, e.url)?.let { preview = it } ?: run { previewFailed = true } } // shown at once from what is known, then fresh
    var menu by remember { mutableStateOf(false) }
    val cap = me.ash.reader.brief.motion.rememberHoldCapture() // Lede: the row lifts in the hold menu
    val isFollowed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    val unfollow = LocalUnfollow.current
    var confirmUnfollow by remember { mutableStateOf(false) }
    RYDialog(
        visible = confirmUnfollow,
        onDismissRequest = { confirmUnfollow = false },
        title = { Text("Unfollow ${e.title}?") },
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_its_articles_are_removed_from_lede)) },
        confirmButton = { TextButton(onClick = { confirmUnfollow = false; unfollow(e.url) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_unfollow)) } },
        dismissButton = { TextButton(onClick = { confirmUnfollow = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
    val meta = listOf(e.desc.takeIf { it.isNotBlank() && !card }, FeedPreview.howOften(preview).ifBlank { null }, if (e.full) "Full article" else null).filterNotNull().joinToString(" · ")
    val body: @Composable () -> Unit = {
        Box {
            Row(
                Modifier.fillMaxWidth().background(if (card && !sideways) addFill().compositeOver(MaterialTheme.colorScheme.background) else MaterialTheme.colorScheme.background).holdCapture(cap)
                    .combinedClickable(
                        onClick = { if (AddSelect.on && !card) { if (!isFollowed) AddSelect.toggle(e) } else a.open(AddPage.Site(e.url, e.title, e.desc)) },
                        onLongClick = {
                            if (HoldMenu.enabled) {
                                me.ash.reader.brief.motion.openHoldMenu(cap, e.title, onTap = { a.open(AddPage.Site(e.url, e.title, e.desc)) }) { close ->
                                    HoldFollowItems(e, a, isFollowed, { confirmUnfollow = true }, close)
                                }
                            } else menu = true
                        },
                    ).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(e.title, size = if (sideways) 46 else 40, url = e.url, image = rememberArtwork(e))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(e.title, style = if (sideways) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge, fontWeight = if (sideways) FontWeight.Bold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (card && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (sideways) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Lede (owner, 19 Dec, step 3): a tick box while selecting; followed ones can't be ticked.
                if (AddSelect.on && !card) {
                    if (isFollowed) Icon(Icons.Outlined.Check, contentDescription = "Following", modifier = Modifier.padding(12.dp).size(20.dp), tint = MaterialTheme.colorScheme.outline)
                    else Checkbox(checked = AddSelect.isPicked(e.url), onCheckedChange = { AddSelect.toggle(e) })
                } else FollowPill(e, a) { confirmUnfollow = true }
            }
            HoldFollowMenu(e, a, menu, { confirmUnfollow = true }) { menu = false }
        }
        if (card) {
            val stories = preview?.items.orEmpty()
            if (preview == null && previewFailed) { // Lede (owner, 26 Dec): says why the card has no posts
                if (!sideways) Text(stringResource(R.string.lede_t_couldn_t_load_its_stories_now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            }
            else if (preview == null && sideways) {
                // Lede (owner, 8 Dec): grey boxes the size of the stories while a site loads, so the page doesn't jump.
                val grey = MaterialTheme.colorScheme.surfaceContainerHigh
                Row(Modifier.padding(top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) {
                        Column(Modifier.width(150.dp)) {
                            Box(Modifier.fillMaxWidth().height(92.dp).clip(AddLook.r(10)).background(grey))
                            Box(Modifier.padding(top = 8.dp).fillMaxWidth(0.9f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(grey))
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth(0.6f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(grey))
                        }
                    }
                }
            } else if (preview == null) BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 8.dp))
            else if (sideways) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)) {
                    items(stories.take(3)) { story -> StoryCard(story) } // Lede (owner, 6 Dec): three here; the site page has the rest
                }
            } else {
                stories.take(3).forEach { StoryLine(it, find = Communities.isHackerNews(e.url)) }
            }
        }
    }
    if (card && !sideways) {
        Surface(shape = AddLook.r(18), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { body() }
        }
    } else Column { body() }
}

@Composable
private fun StoryCard(it: FeedPreview.Item) {
    val context = LocalContext.current
    Column(Modifier.width(150.dp).clip(AddLook.r(10)).clickable { openLink(context, it.link) }) {
        if (it.image != null) {
            RYAsyncImage(modifier = Modifier.fillMaxWidth().height(92.dp).clip(AddLook.r(10)), data = it.image, contentScale = ContentScale.Crop)
            Text(it.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        } else {
            // No picture: the headline itself on a soft card, the same height as a picture and its title.
            Box(Modifier.fillMaxWidth().height(92.dp).addTile(AddLook.r(10)).padding(10.dp)) {
                Text(it.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(FeedPreview.ago(it.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun StoryLine(it: FeedPreview.Item, find: Boolean = false) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(AddLook.r(10)).clickable { openLink(context, it.link) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(it.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(FeedPreview.ago(it.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val picture = rememberStoryPicture(it, find)
        if (picture != null) {
            Spacer(Modifier.width(10.dp))
            RYAsyncImage(modifier = Modifier.width(64.dp).height(46.dp).clip(AddLook.r(8)), data = picture, contentScale = ContentScale.Crop)
        }
    }
}

/** Communities' place among the start page's tabs. */
internal const val COMMUNITIES_TAB = 3

/** Lede (26 Dec): the last search of a source tab, so that Back from one of its finds shows the others at once instead of asking again. */
internal object LastLiveSearch {
    private var asked: Any? = null
    private var found: Any? = null

    @Suppress("UNCHECKED_CAST")
    fun <T> of(question: Any): T? = if (asked == question) found as T? else null
    fun keep(question: Any, answer: Any) { asked = question; found = answer }
    fun forget() { asked = null; found = null }
}

/** A source tab (YouTube, Reddit, Podcasts, Newsletters, Bluesky): its sources at once; cards or list. [typed]: what its box starts with. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourceTab(kind: FeedCatalogue.Kind, a: AddFeedsActions, typed: String = "", onSearch: (String) -> Unit) {
    val context = LocalContext.current
    AddFeedsPrefs.init(context)
    val cards = if (kind == FeedCatalogue.Kind.Reddit) AddFeedsPrefs.communityCards else AddFeedsPrefs.cards
    var topic by rememberSaveable(kind) { mutableStateOf<FeedCatalogue.Category?>(null) }
    var topicsOpen by rememberSaveable { mutableStateOf(false) }
    val list = remember(kind, topic) { FeedCatalogue.ofKind(context, kind, topic) }
    val hint = when (kind) {
        FeedCatalogue.Kind.YouTube -> "a channel link or @handle"
        FeedCatalogue.Kind.Reddit -> "r/name, a subreddit link or !community@lemmy"
        FeedCatalogue.Kind.Podcast -> "an Apple Podcasts link or feed"
        FeedCatalogue.Kind.Newsletter -> "a Substack or newsletter link"
        FeedCatalogue.Kind.Bluesky -> "@name.bsky.social or a profile link"
        else -> "a link"
    }
    // Lede (owner, 6 Dec): one box per tab. Where the service has a public search it searches live
    // (YouTube, Reddit, newsletters, Bluesky, podcasts); a pasted link or handle can be followed straight away.
    val live = SourceDirectory.canSearch(kind)
    var query by rememberSaveable(kind) { mutableStateOf(typed) }
    var place by rememberSaveable(kind) { mutableStateOf<String?>(null) } // Lede (24 Dec): Communities, the source chip chosen (null: all); since 26 Dec it stays while typing
    // Lede (owner, 19 Dec): set from Places & languages ("YouTube in Japan"); shown here so it can be undone.
    var setPlace by remember(kind) {
        mutableStateOf(when (kind) {
            FeedCatalogue.Kind.YouTube -> YouTubeSearch.countryOverride
            FeedCatalogue.Kind.Podcast -> PodcastDirectory.countryOverride
            else -> null
        })
    }
    setPlace?.let { code ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Places.flag(code) + "  Searching in " + Places.name(code), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                if (kind == FeedCatalogue.Kind.YouTube) YouTubeSearch.setCountry(null) else PodcastDirectory.countryOverride = null
                setPlace = null
            }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_my_country)) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (live) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                // Lede (25 Dec): "Search Podcasts, or paste an A…" was cut off; the tab above says which kind it is
                placeholder = { Text(stringResource(if (kind == FeedCatalogue.Kind.YouTube) R.string.lede_t_search_link_or_handle else R.string.lede_t_search_or_paste_a_link), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear") } }) else null,
                singleLine = true, shape = AddLook.r(14),
                modifier = Modifier.weight(1f),
            )
        } else Surface(shape = AddLook.r(14), color = addFill(), border = addBorder(), modifier = Modifier.weight(1f).height(46.dp).clip(AddLook.r(14)).clickable { onSearch("") }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(8.dp))
                Text("Add $hint", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // Lede (owner, 26 Dec: "in communities tab the view button does nothing"): there it switches Communities' own choice.
        // On Telegram and over search results it could switch nothing either, so it isn't shown there.
        // Nor over the subreddits: every card would be a question to Open RSS (26 Dec).
        if (kind != FeedCatalogue.Kind.Telegram && !(live && query.isNotBlank()) && !(kind == FeedCatalogue.Kind.Reddit && place == Communities.REDDIT)) IconButton(onClick = {
            if (kind == FeedCatalogue.Kind.Reddit) AddFeedsPrefs.setCommunityCards(context, !cards) else AddFeedsPrefs.setCards(context, !cards)
        }) {
            Icon(if (cards) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView, contentDescription = if (cards) "Show as a list" else "Show as cards")
        }
    }
    if (kind == FeedCatalogue.Kind.Podcast) PodcastLanguageChip() // Lede (19 Dec, step 7)
    if (kind == FeedCatalogue.Kind.Newsletter && live && query.isNotBlank()) NewsletterPlatformChips() // Lede (19 Dec, step 7)
    if (live && query.isNotBlank() && kind == FeedCatalogue.Kind.YouTube) return YouTubeLive(query, a) // Lede (19 Dec): channels, videos, playlists, live
    if (live && query.isNotBlank()) return LiveResults(kind, query, a, place) { place = it }
    // Lede (owner, 24 Dec): Communities. With nothing typed: places to start and the way into Reddit. Since 26 Dec the source
    // chips are here too, and Reddit shows how to add a subreddit and then the well-known ones, which can be followed again.
    if (kind == FeedCatalogue.Kind.Reddit) {
        CommunityChips(place) { place = it }
        if (place != Communities.REDDIT) return CommunitiesHome(a, place)
        RedditHome()
    }
    if (kind == FeedCatalogue.Kind.Telegram) return TelegramPane(a) // Lede (8 Dec)
    // Lede (owner, 8 Dec): NewsBlur's catalogue, by its categories, in a drop-down (not pills).
    val nb by androidx.compose.runtime.produceState(NewsBlurCatalogue.loaded()) { value = NewsBlurCatalogue.all(context) }
    val nbList = nb
    if (nbList != null && nbList.any { it.kind == kind }) {
        var cat by remember(kind) { mutableStateOf<String?>(null) }
        var platform by remember(kind) { mutableStateOf<String?>(null) }
        var catOpen by remember { mutableStateOf(false) }
        val cats = remember(nbList, kind) { NewsBlurCatalogue.categories(nbList, kind) }
        Box(Modifier.padding(top = 10.dp).fillMaxWidth()) {
            Surface(shape = AddLook.r(14), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().height(50.dp).clip(AddLook.r(14)).clickable { catOpen = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_category), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(cat?.let { NewsBlurCatalogue.label(it) } ?: "All", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            BriefDropdownMenu(expanded = catOpen, onDismissRequest = { catOpen = false }) {
                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_all)) }, onClick = { cat = null; catOpen = false })
                cats.forEach { c -> DropdownMenuItem(text = { Text(NewsBlurCatalogue.label(c)) }, onClick = { cat = c; catOpen = false }) }
            }
        }
        if (kind == FeedCatalogue.Kind.Newsletter) {
            Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", "substack" to "Substack", "medium" to "Medium", "ghost" to "Ghost").forEach { (key, label) ->
                    LedeFilterChip(selected = platform == key, onClick = { platform = key }, label = { Text(label) })
                }
            }
            NewsletterByEmail()
        }
        val shown = remember(nbList, kind, cat, platform) { NewsBlurCatalogue.of(nbList, kind, cat, platform).take(40) }
        SectionTitle((if (kind == FeedCatalogue.Kind.Site) "Popular sites" else if (kind == FeedCatalogue.Kind.Reddit) "Popular subreddits" else "Popular " + kind.label) + (cat?.let { " · " + NewsBlurCatalogue.label(it) } ?: ""))
        shown.forEach { e ->
            val readers = when { e.readers >= 1_000_000 -> "%.1fM".format(e.readers / 1_000_000f); e.readers >= 1000 -> "${e.readers / 1000}k"; else -> e.readers.toString() }
            if (kind == FeedCatalogue.Kind.Reddit) SourceItem(e.copy(desc = listOf(SourceDirectory.members(e.readers.toLong()), e.desc).filter { it.isNotBlank() }.joinToString(" · ")), a, card = false)
            else SourceItem(e.copy(desc = listOf(e.desc, "$readers readers").filter { it.isNotBlank() }.joinToString(" · ")), a, card = cards)
        }
        if (kind == FeedCatalogue.Kind.Podcast) PodcastResults(a, list)
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lists_from_newsblur_s_open_catalogue), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        return
    }
    val topics = remember(kind) { FeedCatalogue.ofKind(context, kind).map { it.category }.distinct() }
    Box(Modifier.padding(top = 8.dp)) {
        Surface(shape = AddLook.pill, color = addFill(), border = addBorder(), modifier = Modifier.clip(AddLook.pill).clickable { topicsOpen = true }) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_topic) + (topic?.let { categoryName(it) } ?: "All") + " ▾", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
        }
        BriefDropdownMenu(expanded = topicsOpen, onDismissRequest = { topicsOpen = false }) {
            DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_all)) }, onClick = { topic = null; topicsOpen = false })
            topics.forEach { c -> DropdownMenuItem(text = { Text(categoryName(c)) }, onClick = { topic = c; topicsOpen = false }) }
        }
    }
    if (kind == FeedCatalogue.Kind.Podcast) return PodcastResults(a, list) // Lede (6 Dec): Lede's picks and the country's top shows
    SectionTitle("Popular on " + kind.label)
    if (list.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_none_in_the_list_yet_add), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    list.forEach { SourceItem(it, a, card = cards) }
}

/**
 * Lede (6 Dec): live results in a source tab: a pasted link or handle first (Follow it as it is), then
 * what the service's search finds, each with its picture.
 */
@Composable
private fun LiveResults(kind: FeedCatalogue.Kind, query: String, a: AddFeedsActions, source: String?, onSource: (String?) -> Unit) {
    val context = LocalContext.current
    val question = Triple(kind, query, PodcastDirectory.countryOverride)
    val before = remember { LastLiveSearch.of<SourceDirectory.Found>(question) } // Lede (26 Dec): back from one of the finds
    var results by remember(kind) { mutableStateOf(before?.list) }
    var problem by remember(kind) { mutableStateOf(before?.problem) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(kind, query, retry) {
        if (retry == 0 && LastLiveSearch.of<SourceDirectory.Found>(question)?.list === results && results != null) return@LaunchedEffect
        results = null; problem = null
        kotlinx.coroutines.delay(450) // after a pause in typing
        if (kind == FeedCatalogue.Kind.Reddit) NewsBlurCatalogue.all(context) // Lede (26 Dec): the packed list has the subreddits; read once
        // Lede (owner, 19 Dec, step 3): what went wrong is kept, so it can be said instead of "nothing found".
        val got = SourceDirectory.searchChecked(kind, query)
        problem = got.problem
        results = got.list
        if (got.problem == null) LastLiveSearch.keep(question, got)
    }
    val text = query.trim()
    val looksLikeLink = FeedSourceResolver.detect(text) != null || "://" in text || (text.contains('.') && !text.contains(' '))
    if (looksLikeLink) {
        SectionTitle("Add this")
        // Lede (26 Dec): a subreddit under its name and its own address, so "Following" shows for one that is followed.
        val sub = FeedSourceResolver.detect(text)?.takeIf { it.kind == FeedSourceResolver.Kind.Reddit }
        SourceItem(FeedCatalogue.Entry(sub?.title ?: text, sub?.feedUrl ?: text, "Follow what you pasted", FeedCatalogue.Category.World, "", "", kind), a, card = false)
    }
    if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink) CommunityChips(source, onSource) // Lede (owner, 24 Dec): in place of the "needs a key" banner
    // Lede (owner, 26 Dec): the subreddit called just what was typed is offered too when the packed list doesn't have it.
    val found = results?.let { all ->
        val called = if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink) SourceDirectory.subredditCalled(text) else null
        if (called == null || all.any { it.url.equals(called.url, ignoreCase = true) }) all
        else all.toMutableList().apply { add(all.count { Communities.sourceOf(it) == Communities.REDDIT }.coerceAtMost(4), called) } // after the known ones, among the five that show
    }
    // Lede (owner, 19 Dec, board 4): Reddit's own results, then Lemmy's, each under its own heading.
    if (kind == FeedCatalogue.Kind.Reddit && found != null && found.isNotEmpty()) {
        // Lede (owner, 24 Dec): each source under its own heading, Reddit first.
        val groups = found.groupBy { Communities.sourceOf(it) }
        var shown = 0
        (listOf(Communities.REDDIT) + Communities.sources).forEach { name ->
            val rows = groups[name].orEmpty()
            if (rows.isNotEmpty() && (source == null || source == name)) {
                shown += rows.size; ResultsTitle("From $name")
                // Seen on the phone (24 Dec): Lemmy's 25 rows pushed every other source off the page. Under All each
                // source shows its first five; the rest are one tap away (that tap chooses the source's chip).
                val few = if (source == null) rows.take(5) else rows
                few.forEach { SourceItem(it, a, card = false) }
                if (few.size < rows.size) TextButton(onClick = { onSource(name) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("All ${rows.size} from $name") }
            }
        }
        if (shown == 0) Text("Nothing from ${source ?: "these places"} for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    } else {
    val substackOff = kind == FeedCatalogue.Kind.Newsletter && !NewsletterChoice.substack
    if (!substackOff) {
    ResultsTitle(if (kind == FeedCatalogue.Kind.Newsletter) "Substack" else "Results")
    val why = problem
    when {
        found == null -> LoadingRows()
        found.isEmpty() && why != null && !(kind == FeedCatalogue.Kind.Reddit && RedditKey.needsKey) -> SourceProblem(kind.label, why) { retry++ }
        found.isEmpty() -> Text(if (kind == FeedCatalogue.Kind.Reddit) "No communities found for that." else "Nothing found on ${kind.label} for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        kind == FeedCatalogue.Kind.Podcast -> PodcastsInLanguage(found, a) // Lede (19 Dec, step 7)
        else -> found.forEach { SourceItem(it, a, card = false) }
    }
    }
    }
    if (kind == FeedCatalogue.Kind.Newsletter) NewsletterPlatformResults(text, looksLikeLink, a) // Lede (19 Dec, step 7)
    if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink && found != null && (source == null || source == Communities.REDDIT)) AllOfReddit(text, found.mapTo(HashSet()) { it.url.lowercase() }, a)
    if (kind == FeedCatalogue.Kind.Reddit) BrowseRedditRow()
    // Reddit's search feed only answers with a key (24 Dec).
    if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink && RedditKey.configured) SaveSearchCard(
        "Follow Reddit posts about \"$text\"",
        "A feed of new posts across Reddit that match these words, newest first. Add -word to leave words out.",
    ) { a.follow("https://www.reddit.com/search.rss?sort=new&q=" + URLEncoder.encode(text, "UTF-8"), "Reddit: $text") }
    Text(
        when (kind) {
            FeedCatalogue.Kind.Podcast -> "Search: Apple's podcast directory, as GlassCast uses it."
            FeedCatalogue.Kind.YouTube -> "Search: YouTube's channel results."
            FeedCatalogue.Kind.Reddit -> "Search: Lemmy communities, Hacker News (feeds by hnrss.org), Mastodon tags (mastodon.social) and Stack Exchange. Subreddits: " + if (RedditKey.configured) "Reddit, with your app key." else "NewsBlur's open catalogue."
            FeedCatalogue.Kind.Newsletter -> "Search: Substack's newsletters; Buttondown and Beehiiv through your own SearXNG (they have no public search)."
            FeedCatalogue.Kind.Bluesky -> "Search: Bluesky's public directory."
            else -> ""
        },
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp),
    )
}

/**
 * Lede (19 Dec, discovery step 3): YouTube search by type (channels, videos, playlists, live) with
 * Newest, date and length filters, through NewPipeExtractor. Following a video or a live stream follows
 * its channel. If the extractor finds nothing for channels, the older page reading is tried.
 */
/** Lede (19 Dec, discovery step 4): turns the search on screen into a feed that keeps finding new matches. */
@Composable
internal fun SaveSearchCard(title: String, sub: String, onSave: () -> Unit) {
    Surface(shape = AddLook.r(16), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(AddLook.r(16)).clickable { onSave() }) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

private object YouTubeChoice {
    var type by mutableStateOf(YouTubeSearch.Type.Channels)
    var newest by mutableStateOf(false)
    var within by mutableStateOf(YouTubeSearch.When.Any)
    var length by mutableStateOf(YouTubeSearch.Length.Any)
    var noShorts by mutableStateOf(false) // Lede (19 Dec, step 7)
    var language by mutableStateOf<String?>(null) // null: the phone's language
}

@Composable
private fun YouTubeLive(query: String, a: AddFeedsActions) {
    val c = YouTubeChoice
    Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        YouTubeSearch.Type.entries.forEach { t -> LedeFilterChip(selected = c.type == t, onClick = { c.type = t }, label = { Text(t.label) }) }
    }
    val videos = c.type == YouTubeSearch.Type.Videos || c.type == YouTubeSearch.Type.Live || c.type == YouTubeSearch.Type.Shorts
    val context = LocalContext.current
    val shortsMode = when {
        c.type == YouTubeSearch.Type.Shorts -> YouTubeSearch.ShortsMode.Only
        c.type == YouTubeSearch.Type.Videos && c.noShorts -> YouTubeSearch.ShortsMode.Hide
        else -> YouTubeSearch.ShortsMode.Any
    }
    var langOpen by remember { mutableStateOf(false) }
    run {
        var whenOpen by remember { mutableStateOf(false) }
        var lengthOpen by remember { mutableStateOf(false) }
        Row(Modifier.padding(top = 8.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (videos) {
            LedeFilterChip(selected = c.newest, onClick = { c.newest = !c.newest }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_newest_first)) })
            Box {
                LedeFilterChip(selected = c.within != YouTubeSearch.When.Any, onClick = { whenOpen = true }, label = { Text(c.within.label + " ▾") })
                BriefDropdownMenu(expanded = whenOpen, onDismissRequest = { whenOpen = false }) {
                    YouTubeSearch.When.entries.forEach { w -> DropdownMenuItem(text = { Text(w.label) }, onClick = { c.within = w; whenOpen = false }) }
                }
            }
            if (c.type == YouTubeSearch.Type.Videos) Box {
                LedeFilterChip(selected = c.length != YouTubeSearch.Length.Any, onClick = { lengthOpen = true }, label = { Text(c.length.label + " ▾") })
                BriefDropdownMenu(expanded = lengthOpen, onDismissRequest = { lengthOpen = false }) {
                    YouTubeSearch.Length.entries.forEach { l -> DropdownMenuItem(text = { Text(l.label) }, onClick = { c.length = l; lengthOpen = false }) }
                }
            }
            if (c.type == YouTubeSearch.Type.Videos) LedeFilterChip(selected = c.noShorts, onClick = { c.noShorts = !c.noShorts }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_shorts)) }) // Lede (step 7)
            }
            // Lede (19 Dec, step 7): search as a speaker of a language (YouTube ranks it first; there is no strict filter).
            if (videos) Box {
                LedeFilterChip(selected = c.language != null, onClick = { langOpen = true }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_language) + (c.language?.let { Places.label(it) } ?: "phone's") + " ▾") })
                BriefDropdownMenu(expanded = langOpen, onDismissRequest = { langOpen = false }) {
                    DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_phone_s_language)) }, onClick = { c.language = null; langOpen = false })
                    remember { (Places.pickedLangs(context) + Places.POPULAR).map { Places.base(it) }.distinct() }.forEach { l ->
                        DropdownMenuItem(text = { Text(Places.label(l)) }, onClick = { c.language = l; langOpen = false })
                    }
                }
            }
        }
    }
    val question = listOf(query, c.type, c.newest, c.within, c.length, shortsMode, c.language, YouTubeSearch.countryOverride)
    var results by remember { mutableStateOf(LastLiveSearch.of<List<FeedCatalogue.Entry>>(question)) } // Lede (26 Dec): back from one of the finds
    var timedOut by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(query, c.type, c.newest, c.within, c.length, shortsMode, c.language, retry) {
        if (retry == 0 && results != null && LastLiveSearch.of<List<FeedCatalogue.Entry>>(question) === results) return@LaunchedEffect
        results = null; timedOut = false
        kotlinx.coroutines.delay(450) // after a pause in typing
        val found = kotlinx.coroutines.withTimeoutOrNull(25_000) { YouTubeSearch.search(query, c.type, sortNewest = c.newest, within = if (videos) c.within else YouTubeSearch.When.Any, length = if (c.type == YouTubeSearch.Type.Videos) c.length else YouTubeSearch.Length.Any, shorts = shortsMode, language = if (videos) c.language else null) }
        if (found == null) { timedOut = true; results = emptyList(); return@LaunchedEffect } // Lede (19 Dec, step 3): no endless loading
        results = (if (found.isEmpty() && c.type == YouTubeSearch.Type.Channels) SourceDirectory.search(FeedCatalogue.Kind.YouTube, query) else found)
            .also { if (it.isNotEmpty()) LastLiveSearch.keep(question, it) }
    }
    val text = query.trim()
    if (FeedSourceResolver.detect(text) != null || "://" in text) {
        SectionTitle("Add this")
        SourceItem(FeedCatalogue.Entry(text, text, "Follow what you pasted", FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.YouTube), a, card = false)
    }
    ResultsTitle(c.type.label)
    val found = results
    when {
        found == null -> LoadingRows()
        timedOut -> ProblemCard("YouTube didn't answer in 25 s", "Check the connection", "Retry") { retry++ }
        found.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_found_on_youtube_for_that) + (if (videos && (c.within != YouTubeSearch.When.Any || c.length != YouTubeSearch.Length.Any)) " with these filters." else "."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        c.type == YouTubeSearch.Type.Shorts -> ShortsTiles(found, a) // Lede (19 Dec, step 7): two tall tiles to a row
        else -> found.forEach { SourceItem(it, a, card = false) }
    }
    if (found != null && found.isNotEmpty() && c.type != YouTubeSearch.Type.Playlists) Text(
        "Hold a result to follow only the channel's videos, only its Shorts or only its live streams.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
    )
    if (videos && text.isNotBlank()) SaveSearchCard(
        "Save this search as a feed",
        (if (shortsMode == YouTubeSearch.ShortsMode.Only) "New Shorts" else "New videos") + " for \"$text\"" + (if (c.within != YouTubeSearch.When.Any) " (" + c.within.label.lowercase() + ")" else "") +
            (if (shortsMode == YouTubeSearch.ShortsMode.Hide) ", without Shorts," else "") + " arrive with every refresh. Add -word to leave words out.",
    ) { a.follow(YouTubeSearch.SavedSearch.addressOf(text, c.within.days, shortsMode, if (videos) c.language else null), (if (shortsMode == YouTubeSearch.ShortsMode.Only) "YouTube Shorts: " else "YouTube: ") + text) }
    Text(
        "Search: YouTube, read by NewPipe's extractor; no Google account. YouTube orders results; Newest, date and length sort and filter what it returns.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp),
    )
}

/**
 * Lede (19 Dec, step 7): Shorts as tall tiles, two to a row: the picture, the title and the channel. A tap
 * previews the channel; holding offers the same follow choices as the rows (Shorts only among them).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortsTiles(found: List<FeedCatalogue.Entry>, a: AddFeedsActions) {
    found.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { e ->
                var menu by remember { mutableStateOf(false) }
                Column(
                    Modifier.weight(1f).clip(AddLook.r(14))
                        .combinedClickable(onClick = { a.open(AddPage.Site(e.url, e.desc.substringAfter("By ").substringBefore(" · "), e.desc)) }, onLongClick = { menu = true }),
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(9f / 14f).clip(AddLook.r(14)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        e.image?.let { RYAsyncImage(modifier = Modifier.fillMaxSize(), data = it, contentScale = ContentScale.Crop) }
                    }
                    Text(e.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    Text(e.desc.substringBefore(" · Following"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    HoldFollowMenu(e, a, menu, {}) { menu = false }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Lede (19 Dec, step 7): which languages the Podcasts tab keeps; it starts from Places & languages. */
@Composable
private fun PodcastLanguageChip() {
    val context = LocalContext.current
    val langs = PodcastLanguageChoice.langs(context)
    var open by remember { mutableStateOf(false) }
    val saved = remember { Places.savedLangs(context)?.map { Places.base(it) }?.distinct().orEmpty() }
    Box(Modifier.padding(top = 10.dp)) {
        LedeFilterChip(
            selected = langs.isNotEmpty(), onClick = { open = true },
            label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_language) + (if (langs.isEmpty()) "any" else langs.joinToString(", ") { Places.label(it) }) + " ▾") },
        )
        BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_any_language)) }, onClick = { PodcastLanguageChoice.chosen = emptySet(); open = false })
            if (saved.size > 1) DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_languages) + saved.joinToString(", ") { Places.label(it) } + ")") }, onClick = { PodcastLanguageChoice.chosen = saved.toSet(); open = false })
            remember { (saved + Places.POPULAR).map { Places.base(it) }.distinct() }.forEach { l ->
                DropdownMenuItem(text = { Text(Places.label(l)) }, onClick = { PodcastLanguageChoice.chosen = setOf(l); open = false })
            }
        }
    }
}

/**
 * Lede (19 Dec, step 7): podcasts in the chosen languages. Each show's language comes from Podcast Index
 * when it gave one, else from the show's own feed; shows that state another language are hidden behind
 * "Show them", shows that state none are kept.
 */
@Composable
internal fun PodcastsInLanguage(list: List<FeedCatalogue.Entry>, a: AddFeedsActions) {
    val context = LocalContext.current
    val langs = PodcastLanguageChoice.langs(context)
    if (langs.isEmpty()) { list.forEach { SourceItem(it, a, card = false) }; return }
    val checked by androidx.compose.runtime.produceState<Map<String, String?>?>(null, list, langs) {
        val gate = Semaphore(6)
        value = kotlinx.coroutines.coroutineScope {
            list.map { e ->
                async {
                    gate.withPermit { e.url to (e.language.ifBlank { null } ?: PodcastLanguage.of(e.url))?.let { Places.base(it) } }
                }
            }.awaitAll().toMap()
        }
    }
    val got = checked
    if (got == null) {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_checking_each_show_s_language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
        LoadingRows(2)
        return
    }
    fun labelled(e: FeedCatalogue.Entry) = got[e.url]?.let { e.copy(desc = Places.label(it) + " · " + e.desc) } ?: e
    val (kept, other) = list.partition { e -> got[e.url].let { if (it == null) ScriptGuess.mayBe(e.title + " " + e.desc, langs) else it in langs } }
    var showOthers by remember(list, langs) { mutableStateOf(false) }
    if (kept.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_none_of_these_shows_is_in) + langs.joinToString(" or ") { Places.label(it) } + ".", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    kept.forEach { SourceItem(labelled(it), a, card = false) }
    if (other.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${other.size} in other languages hidden", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = { showOthers = !showOthers }) { Text(if (showOthers) "Hide them" else "Show them") }
        }
        if (showOthers) other.forEach { SourceItem(labelled(it), a, card = false) }
    }
}

/** Lede (19 Dec, step 7): which newsletter platforms the Letters search shows. */
internal object NewsletterChoice {
    var substack by mutableStateOf(true)
    var buttondown by mutableStateOf(true)
    var beehiiv by mutableStateOf(true)
}

@Composable
private fun NewsletterPlatformChips() {
    val c = NewsletterChoice
    Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LedeFilterChip(selected = c.substack, onClick = { c.substack = !c.substack }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_substack)) })
        LedeFilterChip(selected = c.buttondown, onClick = { c.buttondown = !c.buttondown }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_buttondown)) })
        LedeFilterChip(selected = c.beehiiv, onClick = { c.beehiiv = !c.beehiiv }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_beehiiv)) })
    }
}
