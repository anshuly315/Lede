package me.ash.reader.brief.feeds.add

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.rss.RssHelper
import java.util.concurrent.ConcurrentHashMap

/*
 * Lede (Batch D, 5 Dec): the Add feeds pages, after Inoreader's Discover and NewsBlur's Add + Discover
 * Sites (looked at on the owner's phone): a start page with a button for each kind of source, topics and
 * trending; a search page; a topic page whose sites show their latest stories in a sideways row; a
 * site page before following; a Trending page; and Describe (the AI suggests sites).
 */

/** Where the Add feeds dialog is. */
sealed interface AddPage {
    data object Start : AddPage
    data object Search : AddPage
    data object AllTopics : AddPage
    data object Trending : AddPage
    data class Topic(val id: String) : AddPage
    data class Site(val url: String, val title: String, val desc: String) : AddPage
}

/** What the pages need from the dialog: following, the folders, opening other pages. */
class AddFeedsActions(
    val follow: (url: String, title: String) -> Unit,
    val followInto: (url: String, title: String, groupId: String) -> Unit,
    val options: (url: String) -> Unit,
    val open: (AddPage) -> Unit,
    val groups: List<Group>,
    val groupId: String?,
    val pickGroup: (String) -> Unit,
)

/** Lede (Batch D): the order of More topics (Advanced settings → Add feeds). */
enum class TopicOrder(val label: String, val desc: String) {
    Popular("Popular", "The catalogue's own order"),
    FromFeeds("From your feeds", "Topics you follow first, then their neighbours"),
    FromDiscover("From Discover", "Topics matching your Discover topics first"),
}

object AddFeedsPrefs {
    private const val FILE = "lede_add_feeds"
    private var ready = false
    var order by mutableStateOf(TopicOrder.Popular)
        private set
    var cards by mutableStateOf(true)
        private set
    /** The start page's tiles chosen in All topics; null: picked by [order]. */
    var tiles by mutableStateOf<List<FeedCatalogue.Category>?>(null)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        order = TopicOrder.entries.firstOrNull { it.name == p.getString("order", null) } ?: TopicOrder.Popular
        cards = p.getBoolean("cards", true)
        tiles = p.getString("tiles", null)?.split(',')?.mapNotNull { id -> FeedCatalogue.Category.entries.firstOrNull { it.id == id } }
        ready = true
    }

    fun setOrder(context: Context, value: TopicOrder) {
        order = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("order", value.name) }
    }

    fun setTiles(context: Context, value: List<FeedCatalogue.Category>?) {
        tiles = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { if (value == null) remove("tiles") else putString("tiles", value.joinToString(",") { it.id }) }
    }

    fun setCards(context: Context, value: Boolean) {
        cards = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("cards", value) }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FeedPreviewDependencies {
    fun rssHelper(): RssHelper
}

/** Lede (Batch D): a feed's newest stories, fetched once and kept for the session, a few at a time. */
object FeedPreview {
    data class Item(val title: String, val link: String, val image: String?, val date: Long)
    data class Preview(val title: String, val desc: String, val items: List<Item>, val perWeek: Int)

    private val cache = ConcurrentHashMap<String, Preview>()
    private val failed = ConcurrentHashMap<String, Boolean>()
    private val gate = Semaphore(4)
    private val img = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)

    fun cached(url: String): Preview? = cache[url]

    suspend fun load(context: Context, url: String): Preview? {
        cache[url]?.let { return it }
        if (failed[url] == true) return null
        return gate.withPermit {
            cache[url] ?: withContext(Dispatchers.IO) {
                runCatching {
                    val helper = EntryPointAccessors.fromApplication(context.applicationContext, FeedPreviewDependencies::class.java).rssHelper()
                    val link = FeedSourceResolver.resolve(url)
                    val feed = helper.searchFeed(link).feed
                    val items = feed.entries.take(12).map { e ->
                        val html = (e.contents.firstOrNull()?.value ?: "") + (e.description?.value ?: "")
                        val image = e.enclosures.firstOrNull { it.type?.startsWith("image") == true }?.url
                            ?: e.foreignMarkup.firstOrNull { it.name == "thumbnail" || it.name == "content" }?.getAttributeValue("url")
                            ?: img.find(html)?.groupValues?.get(1)
                        Item(
                            title = e.title?.trim().orEmpty().ifBlank { "(no title)" },
                            link = e.link ?: e.uri ?: "",
                            image = image?.takeIf { it.startsWith("http") } ?: me.ash.reader.brief.webview.LedeYouTube.thumbnail(e.link), // YouTube: the video's picture
                            date = (e.publishedDate ?: e.updatedDate)?.time ?: 0L,
                        )
                    }.sortedByDescending { it.date }
                    val dated = items.filter { it.date > 0 }
                    val perWeek = if (dated.size >= 2) {
                        val span = (dated.first().date - dated.last().date).coerceAtLeast(86_400_000L) // at least a day, so a batch posted at once isn't "hundreds a day"
                        ((dated.size - 1) * 7.0 * 86_400_000 / span).toInt().coerceAtLeast(if (dated.isNotEmpty()) 1 else 0)
                    } else 0
                    Preview(feed.title?.trim().orEmpty(), feed.description?.trim().orEmpty(), items, perWeek)
                }.onFailure { failed[url] = true }.getOrNull()?.also { cache[url] = it }
            }
        }
    }

    fun ago(ms: Long): String {
        if (ms <= 0) return ""
        val m = (System.currentTimeMillis() - ms) / 60_000
        return when {
            m < 60 -> "${m.coerceAtLeast(1)}m"
            m < 60 * 24 -> "${m / 60}h"
            m < 60 * 24 * 7 -> "${m / (60 * 24)}d"
            else -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(ms))
        }
    }

    fun howOften(p: Preview?): String = when {
        p == null || p.perWeek <= 0 -> ""
        p.perWeek >= 14 -> "~${p.perWeek / 7} a day"
        else -> "~${p.perWeek} a week"
    }
}

private fun openLink(context: Context, link: String) {
    if (link.isBlank()) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** The twelve tiles of the start page: the ones chosen in All topics, else the first of the order. */
internal fun startTiles(context: Context, followed: Set<String>): List<FeedCatalogue.Category> {
    val ordered = orderedTopics(context, followed)
    val chosen = AddFeedsPrefs.tiles ?: return ordered.take(TILE_COUNT)
    // Chosen topics keep the setting's order; World and Languages (not in that order) come last.
    val mine = ordered.filter { it in chosen } + chosen.filter { it !in ordered }
    return (mine + ordered.filter { it !in mine }).take(TILE_COUNT)
}

/** Topics in the order the setting asks for. */
private fun orderedTopics(context: Context, followed: Set<String>): List<FeedCatalogue.Category> {
    AddFeedsPrefs.init(context)
    val all = FeedCatalogue.Category.entries.filter { it != FeedCatalogue.Category.World && it != FeedCatalogue.Category.Languages }
    return when (AddFeedsPrefs.order) {
        TopicOrder.Popular -> DEFAULT_TILES + all.filter { it !in DEFAULT_TILES }
        TopicOrder.FromFeeds -> {
            val entries = FeedCatalogue.all(context)
            val score = all.associateWith { c -> entries.count { it.category == c && FollowKey.isFollowed(it.url, followed) } }
            val liked = score.filter { it.value > 0 }.keys
            val sections = liked.map { it.section }.toSet()
            all.sortedWith(compareByDescending<FeedCatalogue.Category> { score[it] ?: 0 }.thenByDescending { if (it.section in sections) 1 else 0 })
        }
        TopicOrder.FromDiscover -> {
            val words = runCatching { me.ash.reader.brief.foryou.ForYouStore.topics(context) }.getOrDefault(emptyList()).joinToString(" ").lowercase()
            all.sortedByDescending { c -> if (c.id in words || c.name.lowercase() in words) 1 else 0 }
        }
    }
}

@Composable
private fun categoryName(c: FeedCatalogue.Category) = stringResource(c.title)

/** The box on the start page: tapping it opens the search page. */
@Composable
fun AddFeedsSearchBox(onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Search sites, or paste a link", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(4.dp))
    }
}

/** The Discover tab: explore topics, more topics, trending today. */
@Composable
fun DiscoverHome(a: AddFeedsActions) {
    val context = LocalContext.current
    val followed = LocalFollowed.current
    SectionTitle("Explore topics")
    val explore = listOf(
        FeedCatalogue.Category.World to "By region",
        FeedCatalogue.Category.Medicine to "Journals, news",
        FeedCatalogue.Category.Science to "Research",
        FeedCatalogue.Category.Tech to "Gadgets, code",
        FeedCatalogue.Category.Museums to "Collections",
        FeedCatalogue.Category.Languages to "Not in English",
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(explore) { (c, sub) -> ExploreTile(c, categoryName(c), sub) { a.open(AddPage.Topic(c.id)) } }
    }
    SectionTitle("More topics", "All topics ›") { a.open(AddPage.AllTopics) }
    val topics = remember(followed, AddFeedsPrefs.order, AddFeedsPrefs.tiles) { startTiles(context, followed) }
    val entries = remember { FeedCatalogue.all(context) }
    val followedTopics = remember(followed) { entries.filter { FollowKey.isFollowed(it.url, followed) }.map { it.category }.toSet() }
    TopicGrid(topics, followed = { it in followedTopics }) { a.open(AddPage.Topic(it.id)) }
    SectionTitle("Trending today", "See all ›") { a.open(AddPage.Trending) }
    val trending = rememberTrending()
    if (trending == null) {
        me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    } else {
        trending.take(3).forEach { t -> TrendingRow(t, a) }
    }
}

/** One story that many sites cover. */
data class Trend(val item: FeedPreview.Item, val source: String, val sourceUrl: String, val sources: Int)

private val trendingCache = mutableStateOf<List<Trend>?>(null)

/** Stories covered by the most sites in Lede's catalogue (worked out on the phone from their newest stories). */
@Composable
private fun rememberTrending(windowHours: Int = 24): List<Trend>? {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (trendingCache.value != null) return@LaunchedEffect
        val pool = (FeedCatalogue.popular(context) + FeedCatalogue.inCategory(context, FeedCatalogue.Category.World).take(10) +
            FeedCatalogue.inCategory(context, FeedCatalogue.Category.Tech).take(4) + FeedCatalogue.inCategory(context, FeedCatalogue.Category.Science).take(4))
            .distinctBy { it.url }.take(28)
        val loaded = coroutineScope { pool.map { e -> async { e to FeedPreview.load(context, e.url) } }.awaitAll() }
        val items = loaded.flatMap { (e, p) -> p?.items.orEmpty().map { Triple(it, e.title, e.url) } }
            .filter { it.first.date > System.currentTimeMillis() - 7L * 86_400_000 }
        val toks = items.map { me.ash.reader.brief.intel.StoryClusters.tokens(it.first.title) }
        val parent = IntArray(items.size) { it }
        fun find(x: Int): Int { var r = x; while (parent[r] != r) r = parent[r]; return r }
        for (i in items.indices) for (j in i + 1 until items.size) {
            if (find(i) != find(j) && me.ash.reader.brief.intel.StoryClusters.similar(toks[i], toks[j])) parent[find(i)] = find(j)
        }
        trendingCache.value = items.indices.groupBy { find(it) }.values.map { idx ->
            val group = idx.map { items[it] }
            val lead = group.firstOrNull { it.first.image != null } ?: group.first()
            Trend(lead.first, lead.second, lead.third, group.map { it.second }.distinct().size)
        }.sortedWith(compareByDescending<Trend> { it.sources }.thenByDescending { it.item.date })
    }
    return trendingCache.value?.filter { it.item.date > System.currentTimeMillis() - windowHours * 3_600_000L }
}

@Composable
private fun TrendingRow(t: Trend, a: AddFeedsActions) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { openLink(context, t.item.link) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (t.item.image != null) {
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.width(84.dp).height(62.dp).clip(RoundedCornerShape(10.dp)), data = t.item.image, contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(t.item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(t.source, FeedPreview.ago(t.item.date), if (t.sources > 1) "↗ ${t.sources} sites" else "").filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { a.open(AddPage.Site(t.sourceUrl, t.source, "")) },
            )
        }
    }
}

/** The Trending page: Hot (12 h), Today, This week. */
@Composable
fun TrendingPage(a: AddFeedsActions) {
    var tab by remember { mutableIntStateOf(1) }
    val hours = listOf(12, 24, 24 * 7)[tab]
    PageTitle("Trending")
    Row(Modifier.padding(top = 4.dp)) {
        listOf("Hot", "Today", "This week").forEachIndexed { i, t ->
            Text(t, style = MaterialTheme.typography.titleSmall, color = if (i == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (i == tab) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { tab = i }.padding(horizontal = 10.dp, vertical = 8.dp))
        }
    }
    val list = rememberTrending(hours)
    if (list == null) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    else if (list.isEmpty()) Text("Nothing yet for this window.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
    else list.take(40).forEach { TrendingRow(it, a) }
    Text("Trending = stories covered by the most sites in Lede's catalogue, worked out on your phone. Tap a story to read it; tap its site's name to see that site.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun PageTitle(text: String, sub: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The Follow pill (or Following, or busy). */
@Composable
private fun FollowPill(e: FeedCatalogue.Entry, a: AddFeedsActions) {
    val followed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    val busy = e.url in LocalFollowing.current
    when {
        busy -> me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.padding(horizontal = 14.dp).size(22.dp), strokeWidth = 2.5.dp)
        followed -> Surface(shape = RoundedCornerShape(50), color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Check, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Following", style = MaterialTheme.typography.labelLarge)
            }
        }
        else -> Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { a.follow(e.url, e.title) }) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(4.dp))
                Text("Follow", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/** Lede: the site's icon packed into the app (assets/site_icons, see tools/fetch_site_icons.py), else its first letter. */
@Composable
private fun Avatar(title: String, size: Int = 40, url: String? = null) {
    val context = LocalContext.current
    val icon = remember(url) { url?.let { SiteIcons.get(context, it) } }
    if (icon != null) {
        androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)))
        return
    }
    Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        Text(title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** Lede: the packed site icons, read once each. */
object SiteIcons {
    private val cache = ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private var have: Set<String>? = null

    fun get(context: Context, url: String): androidx.compose.ui.graphics.ImageBitmap? {
        val host = runCatching { Uri.parse(if ("://" in url) url else "https://$url").host.orEmpty().lowercase().removePrefix("www.") }.getOrDefault("")
        if (host.isEmpty() || host in missing) return null
        cache[host]?.let { return it }
        val names = have ?: (runCatching { context.assets.list("site_icons")?.toSet() }.getOrNull() ?: emptySet()).also { have = it }
        val bmp = if ("$host.webp" in names) runCatching {
            context.assets.open("site_icons/$host.webp").use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull() else null
        if (bmp == null) missing += host else cache[host] = bmp
        return bmp
    }
}

/**
 * Long press on a site: the row lifts in Lede's hold menu (frosted, with the wobble). Follow, or
 * Unfollow for a site you follow, follow into a folder, preview, open its website.
 */
@Composable
private fun ColumnScope.HoldFollowItems(e: FeedCatalogue.Entry, a: AddFeedsActions, followed: Boolean, askUnfollow: () -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    var folders by remember { mutableStateOf(false) }
    if (!folders) {
        if (followed) DropdownMenuItem(text = { Text("Unfollow", fontWeight = FontWeight.SemiBold) }, leadingIcon = { Icon(Icons.Outlined.Close, null) }, onClick = { close(); askUnfollow() })
        else DropdownMenuItem(text = { Text("Follow", fontWeight = FontWeight.SemiBold) }, leadingIcon = { Icon(Icons.Outlined.Add, null) }, onClick = { close(); a.follow(e.url, e.title) })
        if (!followed && a.groups.size > 1) DropdownMenuItem(text = { Text("Follow into folder ›") }, leadingIcon = { Icon(Icons.Outlined.Folder, null) }, onClick = { folders = true })
        DropdownMenuItem(text = { Text("Preview") }, leadingIcon = { Icon(Icons.Outlined.Visibility, null) }, onClick = { close(); a.open(AddPage.Site(e.url, e.title, e.desc)) })
        DropdownMenuItem(text = { Text("Open website") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) }, onClick = { close(); openLink(context, e.url) })
    } else {
        a.groups.forEach { g -> DropdownMenuItem(text = { Text(g.name) }, leadingIcon = { Icon(Icons.Outlined.Folder, null) }, onClick = { close(); a.followInto(e.url, e.title, g.id) }) }
    }
}

/** The plain menu, when motion is off in settings. */
@Composable
private fun HoldFollowMenu(e: FeedCatalogue.Entry, a: AddFeedsActions, open: Boolean, askUnfollow: () -> Unit, onDismiss: () -> Unit) {
    val followed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    me.ash.reader.brief.ui.BriefDropdownMenu(expanded = open, onDismissRequest = onDismiss) {
        HoldFollowItems(e, a, followed, askUnfollow, onDismiss)
    }
}

/** One site: a slim row, or a card with its newest stories. Tap opens its page; hold asks to follow. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SourceItem(e: FeedCatalogue.Entry, a: AddFeedsActions, card: Boolean, sideways: Boolean = false) {
    val context = LocalContext.current
    var preview by remember(e.url) { mutableStateOf(FeedPreview.cached(e.url)) }
    if (card) LaunchedEffect(e.url) { if (preview == null) preview = FeedPreview.load(context, e.url) }
    var menu by remember { mutableStateOf(false) }
    val cap = me.ash.reader.brief.motion.rememberHoldCapture() // Lede: the row lifts in the hold menu
    val isFollowed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    val unfollow = LocalUnfollow.current
    var confirmUnfollow by remember { mutableStateOf(false) }
    me.ash.reader.ui.component.base.RYDialog(
        visible = confirmUnfollow,
        onDismissRequest = { confirmUnfollow = false },
        title = { Text("Unfollow ${e.title}?") },
        text = { Text("Its articles are removed from Lede. You can follow it again any time.") },
        confirmButton = { TextButton(onClick = { confirmUnfollow = false; unfollow(e.url) }) { Text("Unfollow") } },
        dismissButton = { TextButton(onClick = { confirmUnfollow = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
    val meta = listOf(e.desc.takeIf { it.isNotBlank() && !card }, FeedPreview.howOften(preview).ifBlank { null }, if (e.full) "Full article" else null).filterNotNull().joinToString(" · ")
    val body: @Composable () -> Unit = {
        Box {
            Row(
                Modifier.fillMaxWidth().background(if (card && !sideways) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.background).holdCapture(cap)
                    .combinedClickable(
                        onClick = { a.open(AddPage.Site(e.url, e.title, e.desc)) },
                        onLongClick = {
                            if (me.ash.reader.brief.motion.HoldMenu.enabled) {
                                me.ash.reader.brief.motion.openHoldMenu(cap, onTap = { a.open(AddPage.Site(e.url, e.title, e.desc)) }) { close ->
                                    HoldFollowItems(e, a, isFollowed, { confirmUnfollow = true }, close)
                                }
                            } else menu = true
                        },
                    ).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(e.title, url = e.url)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (card && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FollowPill(e, a)
            }
            HoldFollowMenu(e, a, menu, { confirmUnfollow = true }) { menu = false }
        }
        if (card) {
            val stories = preview?.items.orEmpty()
            if (preview == null) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 8.dp))
            else if (sideways) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                    items(stories.take(10)) { story -> StoryCard(story) }
                }
            } else {
                stories.take(3).forEach { StoryLine(it) }
            }
        }
    }
    if (card && !sideways) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { body() }
        }
    } else Column { body() }
}

@Composable
private fun StoryCard(it: FeedPreview.Item) {
    val context = LocalContext.current
    Column(Modifier.width(140.dp).clip(RoundedCornerShape(12.dp)).clickable { openLink(context, it.link) }) {
        if (it.image != null) {
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(12.dp)), data = it.image, contentScale = ContentScale.Crop)
            Text(it.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        } else {
            // No picture: the headline itself on a soft card, the same height as a picture and its title.
            Box(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)) {
                Text(it.title, style = MaterialTheme.typography.labelLarge, maxLines = 5, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(FeedPreview.ago(it.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StoryLine(it: FeedPreview.Item) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { openLink(context, it.link) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(it.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(FeedPreview.ago(it.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (it.image != null) {
            Spacer(Modifier.width(10.dp))
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.width(64.dp).height(46.dp).clip(RoundedCornerShape(8.dp)), data = it.image, contentScale = ContentScale.Crop)
        }
    }
}

/** A source tab (YouTube, Reddit, Podcasts, Newsletters, Bluesky): its sources at once; cards or list. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourceTab(kind: FeedCatalogue.Kind, a: AddFeedsActions, onSearch: (String) -> Unit) {
    val context = LocalContext.current
    AddFeedsPrefs.init(context)
    var topic by remember(kind) { mutableStateOf<FeedCatalogue.Category?>(null) }
    var topicsOpen by remember { mutableStateOf(false) }
    val list = remember(kind, topic) { FeedCatalogue.ofKind(context, kind, topic) }
    val hint = when (kind) {
        FeedCatalogue.Kind.YouTube -> "a channel link or @handle"
        FeedCatalogue.Kind.Reddit -> "r/name or a subreddit link"
        FeedCatalogue.Kind.Podcast -> "an Apple Podcasts link or feed"
        FeedCatalogue.Kind.Newsletter -> "a Substack or newsletter link"
        FeedCatalogue.Kind.Bluesky -> "@name.bsky.social or a profile link"
        else -> "a link"
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onSearch(if (kind == FeedCatalogue.Kind.Reddit) "r/" else "") }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(8.dp))
                Text("Add $hint", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = { AddFeedsPrefs.setCards(context, !AddFeedsPrefs.cards) }) {
            Icon(if (AddFeedsPrefs.cards) Icons.Outlined.ViewList else Icons.Outlined.GridView, contentDescription = if (AddFeedsPrefs.cards) "Show as a list" else "Show as cards")
        }
    }
    val topics = remember(kind) { FeedCatalogue.ofKind(context, kind).map { it.category }.distinct() }
    Box(Modifier.padding(top = 8.dp)) {
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { topicsOpen = true }) {
            Text("Topic: " + (topic?.let { categoryName(it) } ?: "All") + " ▾", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
        }
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = topicsOpen, onDismissRequest = { topicsOpen = false }) {
            DropdownMenuItem(text = { Text("All") }, onClick = { topic = null; topicsOpen = false })
            topics.forEach { c -> DropdownMenuItem(text = { Text(categoryName(c)) }, onClick = { topic = c; topicsOpen = false }) }
        }
    }
    SectionTitle("Popular on " + kind.label)
    if (list.isEmpty()) Text("None in the list yet: add one with the box above.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    list.forEach { SourceItem(it, a, card = AddFeedsPrefs.cards) }
}

/** A topic: its sub-groups, a sort, and each site with its newest stories in a sideways row. */
@Composable
fun TopicPage(id: String, a: AddFeedsActions) {
    val context = LocalContext.current
    val c = FeedCatalogue.Category.of(id)
    val all = remember(id) { FeedCatalogue.inCategory(context, c) }
    val groups = remember(id) { all.map { it.group }.filter { it.isNotBlank() }.distinct() }
    var sub by remember(id) { mutableStateOf<String?>(null) }
    var sort by remember { mutableIntStateOf(0) }
    var sortOpen by remember { mutableStateOf(false) }
    var shown by remember(id, sub) { mutableIntStateOf(12) }
    val sorts = listOf("Popular", "Most posts", "Recently updated", "Full article first", "A to Z")
    val followed = LocalFollowed.current
    val list = remember(id, sub, sort, followed) {
        val l = all.filter { sub == null || it.group == sub }
        when (sort) {
            1 -> l.sortedByDescending { FeedPreview.cached(it.url)?.perWeek ?: -1 }
            2 -> l.sortedByDescending { FeedPreview.cached(it.url)?.items?.firstOrNull()?.date ?: 0L }
            3 -> l.sortedByDescending { if (it.full) 1 else 0 }
            4 -> l.sortedBy { it.title.lowercase() }
            else -> l
        }
    }
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) { PageTitle(categoryName(c), "${all.size} sites") }
        Box {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { sortOpen = true }) {
                Text(sorts[sort] + " ▾", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                sorts.forEachIndexed { i, s -> DropdownMenuItem(text = { Text((if (i == sort) "✓ " else "") + s) }, onClick = { sort = i; sortOpen = false }) }
            }
        }
    }
    if (groups.size > 1) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<String?>(null) + groups).forEach { g ->
                val on = g == sub
                Surface(shape = RoundedCornerShape(50), color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { sub = g }) {
                    Text(g ?: "All", style = MaterialTheme.typography.labelLarge, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    list.take(shown).forEachIndexed { i, e ->
        // The first sites show their newest stories in a sideways row; the rest load them when opened.
        SourceItem(e, a, card = i < 8, sideways = true)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
    if (list.size > shown) TextButton(onClick = { shown += 20 }) { Text("Show more (${list.size - shown})") }
}

/** A site before following: its newest stories, the folder, Follow. */
@Composable
fun SitePage(page: AddPage.Site, a: AddFeedsActions) {
    val context = LocalContext.current
    val entry = remember(page.url) { FeedCatalogue.all(context).firstOrNull { it.url == page.url } }
        ?: FeedCatalogue.Entry(page.title, page.url, page.desc, FeedCatalogue.Category.World, "", "en")
    var preview by remember(page.url) { mutableStateOf(FeedPreview.cached(page.url)) }
    var failed by remember(page.url) { mutableStateOf(false) }
    LaunchedEffect(page.url) { if (preview == null) { preview = FeedPreview.load(context, page.url); failed = preview == null } }
    var oldest by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(entry.title, 80, url = entry.url)
        Text(preview?.title?.ifBlank { null } ?: entry.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        val desc = entry.desc.ifBlank { preview?.desc.orEmpty() }
        if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        val facts = listOf(FeedPreview.howOften(preview), if (entry.full) "Full article" else "", preview?.items?.firstOrNull()?.date?.let { "Updated ${FeedPreview.ago(it)} ago" } ?: "").filter { it.isNotBlank() }
        if (facts.isNotEmpty()) Text(facts.joinToString(" · ").uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        TextButton(onClick = { openLink(context, entry.url) }) { Text("Website ↗") }
    }
    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Newest" to false, "Oldest" to true).forEach { (t, v) ->
            Surface(shape = RoundedCornerShape(50), color = if (oldest == v) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { oldest = v }) {
                Text(t, style = MaterialTheme.typography.labelLarge, color = if (oldest == v) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
    when {
        preview != null -> (if (oldest) preview!!.items.reversed() else preview!!.items).forEach { StoryLine(it) }
        failed -> Text("Couldn't load its stories now. You can still follow it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        else -> me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    }
    Text("Folder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        a.groups.forEach { g ->
            val on = g.id == a.groupId
            Surface(shape = RoundedCornerShape(50), color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { a.pickGroup(g.id) }) {
                Text(g.name, style = MaterialTheme.typography.labelLarge, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { a.options(entry.url) }) { Text("Options…") }
        Spacer(Modifier.weight(1f))
        FollowPill(entry, a)
    }
}

/** Describe it: the AI suggests sites for what you describe; each is checked before it's shown. */
@Composable
fun DescribePane(a: AddFeedsActions) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val text = remember { androidx.compose.foundation.text.input.TextFieldState() }
    var working by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<FeedCatalogue.Entry, String>>>(emptyList()) }
    var note by remember { mutableStateOf<String?>(null) }
    fun run() {
        val wanted = text.text.toString().trim()
        if (wanted.isBlank() || working) return
        val summarizer = me.ash.reader.brief.ai.summarizerOf(context)
        if (!summarizer.canGenerate()) { note = "Set up AI first (Settings → AI)."; return }
        working = true; note = null; results = emptyList()
        scope.launch {
            var answer = ""
            summarizer.runAction(DESCRIBE_PROMPT, "Find feeds", wanted).catch { }.collect { answer = it }
            val picks = answer.lines().mapNotNull { line ->
                val parts = line.trim().trimStart('-', '*', '•', ' ').split("|").map { it.trim() }
                if (parts.size >= 2 && parts[1].contains('.')) Triple(parts[0], parts[1], parts.getOrElse(2) { "" }) else null
            }.take(10)
            val checked = coroutineScope {
                picks.map { (name, url, why) -> async { FeedPreview.load(context, url)?.let { FeedCatalogue.Entry(name, url, why, FeedCatalogue.Category.World, "", "en") to why } } }.awaitAll()
            }.filterNotNull()
            results = checked
            working = false
            if (checked.isEmpty()) note = "No working feeds found for that. Try other words."
        }
    }
    Text("Describe what you want to read, and the AI suggests sites. Each feed is checked before it's shown.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(Modifier.padding(14.dp).heightIn(min = 56.dp)) {
            BasicTextField(state = text, textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface), cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth())
            if (text.text.isEmpty()) Text("e.g. child psychiatry in India, and teaching material for students", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Uses your AI (Settings → AI).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { run() }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(6.dp))
                Text("Find feeds", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
    if (working) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp)) }
    if (results.isNotEmpty()) SectionTitle("Suggested")
    results.forEach { (e, _) -> SourceItem(e, a, card = false) }
}

private const val DESCRIBE_PROMPT =
    "You suggest RSS feeds to follow. From what the reader describes, list up to 10 real, well-known, currently active websites, " +
        "newsletters, podcasts, YouTube channels or subreddits that publish on it. One per line, exactly as: Name | https://address | why, in under ten words. " +
        "Use the site's home page or its feed address. No other text."
