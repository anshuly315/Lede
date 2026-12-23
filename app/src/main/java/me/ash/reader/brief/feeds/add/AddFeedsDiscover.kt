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
import androidx.compose.runtime.collectAsState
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
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.rss.RssHelper
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.ui.openOrSay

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
    /** Lede (owner, 6 Dec): where Trending (in Discover) looks. */
    var trending by mutableStateOf(TrendingSource.Catalogue)
        private set
    /** Lede (owner, 8 Dec): the Trending line on the Front page (Advanced settings; on). */
    var frontTrending by mutableStateOf(true)
        private set
    /** The start page's tiles chosen in All topics; null: picked by [order]. */
    var tiles by mutableStateOf<List<FeedCatalogue.Category>?>(null)
        private set
    /** Lede (owner, 6 Dec): suggested sites under More topics on the start page (Advanced settings; off). */
    var suggested by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        order = TopicOrder.entries.firstOrNull { it.name == p.getString("order", null) } ?: TopicOrder.Popular
        cards = p.getBoolean("cards", true)
        suggested = p.getBoolean("suggested", false)
        frontTrending = p.getBoolean("front_trending", true)
        trending = TrendingSource.entries.firstOrNull { it.name == p.getString("trending", null) } ?: TrendingSource.Catalogue
        tiles = p.getString("tiles", null)?.split(',')?.mapNotNull { id -> FeedCatalogue.Category.entries.firstOrNull { it.id == id } }
        ready = true
    }

    fun setOrder(context: Context, value: TopicOrder) {
        order = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("order", value.name) }
    }

    fun setFrontTrending(context: Context, on: Boolean) {
        frontTrending = on
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("front_trending", on) }
    }

    fun setTrending(context: Context, value: TrendingSource) {
        trending = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("trending", value.name) }
    }

    fun setTiles(context: Context, value: List<FeedCatalogue.Category>?) {
        tiles = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { if (value == null) remove("tiles") else putString("tiles", value.joinToString(",") { it.id }) }
    }

    fun setSuggested(context: Context, value: Boolean) {
        suggested = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean("suggested", value) }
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

/**
 * Lede (Batch D; fast start 6 Dec): a feed's newest stories. Shown at once from what is known (the
 * stories fetched on an earlier visit, else the snapshot packed into the app by
 * tools/make_feed_snapshot.py), then fetched fresh once per session, a few at a time, and remembered.
 */
object FeedPreview {
    data class Item(val title: String, val link: String, val image: String?, val date: Long, val summary: String = "")
    data class Preview(val title: String, val desc: String, val items: List<Item>, val perWeek: Int)

    private val cache = ConcurrentHashMap<String, Preview>() // fetched this session
    private val known = ConcurrentHashMap<String, Preview>() // from an earlier visit or the snapshot
    private val failed = ConcurrentHashMap<String, Boolean>()
    private val gate = Semaphore(6)
    private val img = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    @Volatile private var started = false
    private var saveJob: kotlinx.coroutines.Job? = null
    private val io = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    /** Bumped when the snapshot or remembered stories arrive, so open pages redraw. */
    var version by mutableIntStateOf(0)
        private set

    private fun previewOf(o: org.json.JSONObject): Preview {
        val arr = o.optJSONArray("i") ?: org.json.JSONArray()
        val items = List(arr.length()) { k ->
            val i = arr.getJSONArray(k)
            Item(i.optString(0), i.optString(1), i.optString(2).takeIf { it.startsWith("http") }, i.optLong(3), i.optString(4))
        }
        return Preview(o.optString("t"), o.optString("d"), items, o.optInt("w"))
    }

    private fun jsonOf(p: Preview) = org.json.JSONObject().put("t", p.title).put("d", p.desc).put("w", p.perWeek).put(
        "i", org.json.JSONArray(p.items.map { org.json.JSONArray(listOf(it.title, it.link, it.image ?: "", it.date, it.summary)) }),
    )

    private fun savedFile(context: Context) = java.io.File(context.applicationContext.filesDir, "addfeeds_previews.json")

    /** Reads the packed snapshot and the stories remembered from earlier visits (once, off the main thread). */
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        io.launch {
            runCatching {
                val text = packedAsset(app, "feed_snapshot.json") // Lede (8 Dec): the build drops the .gz ending
                val feeds = org.json.JSONObject(text).getJSONObject("feeds")
                feeds.keys().forEach { k -> known.putIfAbsent(k, previewOf(feeds.getJSONObject(k))) }
            }
            runCatching {
                val saved = org.json.JSONObject(savedFile(app).readText())
                saved.keys().forEach { k -> known[k] = previewOf(saved.getJSONObject(k)) } // newer than the snapshot
            }
            withContext(Dispatchers.Main) { version++ }
        }
    }

    private fun keep(context: Context, url: String, p: Preview) {
        known[url] = p
        val app = context.applicationContext
        saveJob?.cancel()
        saveJob = io.launch {
            kotlinx.coroutines.delay(3_000) // one write after a burst of fetches
            runCatching {
                val file = savedFile(app)
                val saved = runCatching { org.json.JSONObject(file.readText()) }.getOrDefault(org.json.JSONObject())
                cache.forEach { (k, v) -> saved.put(k, jsonOf(v)) }
                file.writeText(saved.toString())
            }
        }
    }

    /** Writes what was fetched this session at once (the background refresh, before it ends). */
    suspend fun saveNow(context: Context) = withContext(Dispatchers.IO) {
        saveJob?.cancel()
        runCatching {
            val file = savedFile(context)
            val saved = runCatching { org.json.JSONObject(file.readText()) }.getOrDefault(org.json.JSONObject())
            cache.forEach { (k, v) -> saved.put(k, jsonOf(v)) }
            file.writeText(saved.toString())
        }
    }

    /** What is known now: fetched this session, else remembered, else from the snapshot. */
    fun cached(url: String): Preview? = cache[url] ?: known[url]

    suspend fun load(context: Context, url: String): Preview? {
        start(context)
        cache[url]?.let { return it }
        if (failed[url] == true) return known[url]
        return gate.withPermit {
            cache[url] ?: withContext(Dispatchers.IO) {
                runCatching {
                    val helper = EntryPointAccessors.fromApplication(context.applicationContext, FeedPreviewDependencies::class.java).rssHelper()
                    val link = FeedSourceResolver.resolve(url)
                    val feed = helper.searchFeed(link).feed
                    val items = feed.entries.take(12).map { e ->
                        val html = (e.contents.firstOrNull()?.value ?: "") + (e.description?.value ?: "")
                        // Lede (owner, 8 Dec): the feed's own picture (media:thumbnail and the like, as the article
                        // lists read it) was missed here, so many sites showed no pictures; addresses are unescaped.
                        val image = (e.enclosures.firstOrNull { it.type?.startsWith("image") == true }?.url
                            ?: runCatching { helper.findThumbnail(e) }.getOrNull()
                            ?: e.foreignMarkup.firstOrNull { it.name == "thumbnail" || it.name == "content" }?.getAttributeValue("url")
                            ?: img.find(html)?.groupValues?.get(1))
                            ?.replace("&amp;", "&")?.let { if (it.startsWith("//")) "https:$it" else it }
                        Item(
                            title = e.title?.trim().orEmpty().ifBlank { "(no title)" },
                            link = e.link ?: e.uri ?: "",
                            image = image?.takeIf { it.startsWith("http") } ?: me.ash.reader.brief.webview.LedeYouTube.thumbnail(e.link), // YouTube: the video's picture
                            date = (e.publishedDate ?: e.updatedDate)?.time ?: 0L,
                            summary = html.replace(Regex("<[^>]+>"), " ").replace(Regex("&[a-z#0-9]+;"), " ").replace(Regex("\\s+"), " ").trim().take(220),
                        )
                    }.sortedByDescending { it.date }
                    val dated = items.filter { it.date > 0 }
                    val perWeek = if (dated.size >= 2) {
                        val span = (dated.first().date - dated.last().date).coerceAtLeast(86_400_000L) // at least a day, so a batch posted at once isn't "hundreds a day"
                        ((dated.size - 1) * 7.0 * 86_400_000 / span).toInt().coerceAtLeast(if (dated.isNotEmpty()) 1 else 0)
                    } else 0
                    Preview(feed.title?.trim().orEmpty(), feed.description?.trim().orEmpty(), items, perWeek)
                }.onFailure { failed[url] = true }.getOrNull()?.also { cache[url] = it; keep(context, url, it) } ?: known[url]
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

internal fun openTrendLink(context: Context, link: String) = openLink(context, link)

private fun openLink(context: Context, link: String) {
    if (link.isBlank()) return
    context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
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

/** The box on the start page: tapping it opens the search page; the small button pastes a copied link. */
@Composable
fun AddFeedsSearchBox(onPaste: (() -> Unit)? = null, onClick: () -> Unit) {
    Surface(shape = AddLook.r(14), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().height(50.dp).clip(AddLook.r(14)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 6.dp)) {
            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Search sites, or paste a link", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onPaste != null) Box(
                Modifier.size(36.dp).addTile(AddLook.r(10)).clickable(onClick = onPaste),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste a link", modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.padding(top = 14.dp, bottom = 8.dp).clip(AddLook.r(8)).then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (onAction != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = action, modifier = Modifier.size(22.dp))
    }
}

/** Lede (owner, 19 Dec, plan step 3): "Select" on result headings: tick several, then Add or Make a folder (bar in AddFeedPage). */
internal object AddSelect {
    var on by mutableStateOf(false)
    val picked = androidx.compose.runtime.mutableStateListOf<FeedCatalogue.Entry>()
    /** Lede (owner, 19 Dec, step 5): Describe's suggested folder name, and its words when a Google News search is among the picks. */
    var folderHint by mutableStateOf<String?>(null)
    var folderHintByAi by mutableStateOf(false)
    var topicWords by mutableStateOf<List<String>?>(null)
    fun isPicked(url: String) = picked.any { it.url == url }
    fun toggle(e: FeedCatalogue.Entry) { if (isPicked(e.url)) picked.removeAll { it.url == e.url } else picked.add(e) }
    fun clear() { on = false; picked.clear(); folderHint = null; folderHintByAi = false; topicWords = null }
}

/** Lede (owner, 19 Dec, step 5, "use your picks"): the sources Describe searches, chosen by chips and remembered. */
internal enum class DescribeSource(val key: String, val label: String) {
    Ai("ai", "✦ Sites the AI suggests"), GoogleNews("gnews", "Google News"), YouTube("yt", "YouTube"), Reddit("reddit", "Reddit"),
    Newsletters("news", "Newsletters"), Bluesky("bsky", "Bluesky"), Podcasts("pod", "Podcasts"), Telegram("tg", "Telegram"), Web("web", "The web");
    companion object {
        private val DEFAULT = setOf("ai", "gnews", "yt", "reddit", "news", "pod", "tg", "web")
        private fun prefs(c: Context) = c.getSharedPreferences("lede_describe", Context.MODE_PRIVATE)
        fun chosen(c: Context): Set<String> = prefs(c).getStringSet("sources", null)?.toSet() ?: DEFAULT
        fun save(c: Context, keys: Set<String>) = prefs(c).edit().putStringSet("sources", keys).apply()
    }
}

/** A result heading with Select (Done while ticking). */
@Composable
internal fun ResultsTitle(text: String, side: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SectionTitle(text) }
        if (side != null) Text(side, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { if (AddSelect.on) AddSelect.clear() else AddSelect.on = true }) { Text(if (AddSelect.on) "Done" else "Select") }
    }
}

/** Lede (owner, 19 Dec, step 3): rows the shape of real results while a source loads (not an endless bar). */
@Composable
internal fun LoadingRows(count: Int = 3) {
    val grey = MaterialTheme.colorScheme.surfaceContainerHigh
    repeat(count) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(grey))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(grey))
                Box(Modifier.padding(top = 6.dp).fillMaxWidth(0.4f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(grey))
            }
        }
    }
}

/** Lede (owner, 19 Dec, step 3): why a source shows nothing, said plainly, with Retry or Add a key. */
@Composable
internal fun ProblemCard(title: String, sub: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(AddLook.r(12)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null && onAction != null) androidx.compose.material3.OutlinedButton(onClick = onAction, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(action) }
    }
}

/** A source's problem as a card: Reddit's missing key gets "Add a key", anything else Retry. */
@Composable
internal fun SourceProblem(label: String, problem: String, onRetry: () -> Unit) {
    var keyOpen by remember { mutableStateOf(false) }
    if (problem.contains("app key", ignoreCase = true)) ProblemCard("Reddit needs an app key", "Lemmy still works", "Add a key") { keyOpen = true }
    else if (problem.startsWith("Nothing found")) ProblemCard(problem, "Try fewer or other words")
    else ProblemCard("$label didn't answer", problem, "Retry", onRetry)
    if (keyOpen) me.ash.reader.brief.discover.RedditKeyDialog { keyOpen = false }
}

/**
 * Lede (owner, 19 Dec, step 2): web results (from the owner's SearXNG) turned into followable sites: each
 * site's home page is checked for a feed, as Describe does with the AI's picks; sites without one are dropped.
 */
internal suspend fun feedsOnSites(context: Context, results: List<me.ash.reader.brief.discover.OwnServices.WebResult>, max: Int = 8): List<FeedCatalogue.Entry> = coroutineScope {
    results.distinctBy { runCatching { java.net.URI(it.url).host.removePrefix("www.") }.getOrDefault(it.url) }.take(max + 4).map { r ->
        async {
            val host = runCatching { java.net.URI(r.url).host }.getOrNull() ?: return@async null
            FeedSourceResolver.candidates("https://$host/").take(6).firstNotNullOfOrNull { feed ->
                FeedPreview.load(context, feed)?.let { FeedCatalogue.Entry(r.title.ifBlank { host }.take(80), feed, host.removePrefix("www.") + if (r.text.isNotBlank()) " · " + r.text.take(90) else "", FeedCatalogue.Category.World, "", "") }
            }
        }
    }.awaitAll().filterNotNull().distinctBy { FollowKey.of(it.url) }.take(max)
}

/** The start page: explore topics and more topics (Trending is a Discover filter now). */
@Composable
fun DiscoverHome(a: AddFeedsActions, columns: Int? = null) { // Lede (adaptive UI): columns = the right column of the two-column start page
    val context = LocalContext.current
    val followed = LocalFollowed.current
    SectionTitle("Explore topics")
    // Lede (owner, 8 Dec 23:34): ten cards, the topics most in the news in the world now (ExploreTrending).
    // A newer order replaces the row only while it still rests at its start, so it never moves under a finger.
    val live = ExploreTrending.order(context)
    val row = rememberLazyListState()
    var explore by remember { mutableStateOf(live) }
    LaunchedEffect(live) { if (!row.isScrollInProgress && row.firstVisibleItemIndex == 0) explore = live }
    LaunchedEffect(Unit) { ExploreTrending.refresh(context) }
    if (columns != null) { // Lede (adaptive UI): photo tiles in rows, `columns` across, instead of a sliding row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            explore.chunked(columns).forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { c -> ExploreTile(c, categoryName(c), "", Modifier.weight(1f)) { a.open(AddPage.Topic(c.id)) } }
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    } else
    LazyRow(state = row, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(explore) { c -> ExploreTile(c, categoryName(c), "") { a.open(AddPage.Topic(c.id)) } }
    }
    SectionTitle("More topics", "All topics") { a.open(AddPage.AllTopics) }
    val topics = remember(followed, AddFeedsPrefs.order, AddFeedsPrefs.tiles) { startTiles(context, followed) }
    val entries = remember { FeedCatalogue.all(context) }
    val followedTopics = remember(followed) { entries.filter { FollowKey.isFollowed(it.url, followed) }.map { it.category }.toSet() }
    TopicGrid(topics, followed = { it in followedTopics }, columns = columns) { a.open(AddPage.Topic(it.id)) } // Lede (adaptive UI)
    Spacer(Modifier.height(8.dp)) // Lede (owner, 6 Dec): Trending moved to Discover; the page fits one screen

}

/** One story that many sites cover. */
data class Trend(val item: FeedPreview.Item, val source: String, val sourceUrl: String, val sources: Int)

/** Lede (owner, 6 Dec): where Trending looks (Advanced settings → Discover). */
enum class TrendingSource(val label: String, val desc: String) {
    Catalogue("Lede's catalogue", "The sites in Add feeds, followed or not"),
    MyFeeds("Your feeds only", "The stories in the feeds you follow"),
    Both("Both", "Lede's catalogue and your feeds"),
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TrendingDependencies {
    fun briefArticleDao(): me.ash.reader.brief.data.BriefArticleDao
    fun accountService(): me.ash.reader.domain.service.AccountService
}

private val trendingCache = mutableStateOf<Pair<TrendingSource, List<Trend>>?>(null)

/** Groups stories about the same thing; the most-covered first. */
private fun clusterTrends(items: List<Triple<FeedPreview.Item, String, String>>): List<Trend> {
    val recent = items.filter { it.first.date > System.currentTimeMillis() - 7L * 86_400_000 }
    val toks = recent.map { me.ash.reader.brief.intel.StoryClusters.tokens(it.first.title) }
    val parent = IntArray(recent.size) { it }
    fun find(x: Int): Int { var r = x; while (parent[r] != r) r = parent[r]; return r }
    for (i in recent.indices) for (j in i + 1 until recent.size) {
        if (find(i) != find(j) && me.ash.reader.brief.intel.StoryClusters.similar(toks[i], toks[j])) parent[find(i)] = find(j)
    }
    return recent.indices.groupBy { find(it) }.values.map { idx ->
        val group = idx.map { recent[it] }
        val lead = group.firstOrNull { it.first.image != null } ?: group.first()
        Trend(lead.first, lead.second, lead.third, group.map { it.second }.distinct().size)
    }.sortedWith(compareByDescending<Trend> { it.sources }.thenByDescending { it.item.date })
}

/** The stories in the followed feeds from the last three days, as trend material. */
private suspend fun myFeedStories(context: Context): List<Triple<FeedPreview.Item, String, String>> = withContext(Dispatchers.IO) {
    runCatching {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, TrendingDependencies::class.java)
        val since = java.util.Date(System.currentTimeMillis() - 3L * 86_400_000)
        deps.briefArticleDao().queryRecentForFilters(deps.accountService().getCurrentAccountId(), since, 600).map { a ->
            Triple(
                FeedPreview.Item(a.article.title, a.article.link, me.ash.reader.brief.reading.FeedContent.listImage(a.article.img, a.article.link), a.article.date.time, a.article.shortDescription.take(220)),
                a.feed.name, a.feed.url,
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * Stories covered by the most sites, worked out on the phone: from Lede's catalogue (their newest
 * stories), from the followed feeds, or both (Advanced settings). Shown at once from what is known, then fresh.
 */
@Composable
internal fun rememberTrending(windowHours: Int = 24): List<Trend>? {
    val context = LocalContext.current
    AddFeedsPrefs.init(context)
    val source = AddFeedsPrefs.trending
    LaunchedEffect(source) {
        if (trendingCache.value?.first == source) return@LaunchedEffect
        trendingCache.value = null
        val pool = if (source == TrendingSource.MyFeeds) emptyList() else
            (FeedCatalogue.popular(context) + FeedCatalogue.inCategory(context, FeedCatalogue.Category.World).take(10) +
                FeedCatalogue.inCategory(context, FeedCatalogue.Category.Tech).take(4) + FeedCatalogue.inCategory(context, FeedCatalogue.Category.Science).take(4))
                .distinctBy { it.url }.take(40)
        fun fromPool(get: (FeedCatalogue.Entry) -> FeedPreview.Preview?) =
            pool.flatMap { e -> get(e)?.items.orEmpty().map { Triple(it, e.title, e.url) } }
        val mine = if (source == TrendingSource.Catalogue) emptyList() else myFeedStories(context)
        FeedPreview.start(context)
        kotlinx.coroutines.delay(300) // the snapshot is read in the background
        withContext(Dispatchers.Default) { clusterTrends(fromPool { FeedPreview.cached(it.url) } + mine) }
            .takeIf { it.isNotEmpty() }?.let { trendingCache.value = source to it }
        if (pool.isNotEmpty()) {
            val loaded = coroutineScope { pool.map { e -> async { e to FeedPreview.load(context, e.url) } }.awaitAll() }.toMap()
            trendingCache.value = source to withContext(Dispatchers.Default) { clusterTrends(fromPool { loaded[it] } + mine) }
        } else if (trendingCache.value == null) trendingCache.value = source to emptyList()
    }
    return trendingCache.value?.takeIf { it.first == source }?.second?.filter { it.item.date > System.currentTimeMillis() - windowHours * 3_600_000L }
}

@Composable
private fun TrendingRow(t: Trend, a: AddFeedsActions, divider: Boolean = true) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().clickable { openLink(context, t.item.link) }.padding(vertical = 10.dp)) {
        if (t.item.image != null) {
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.size(64.dp).clip(AddLook.r(8)), data = t.item.image, contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(t.item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (t.item.summary.isNotBlank()) Text(t.item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOf(t.source + " / " + FeedPreview.ago(t.item.date), if (t.sources > 1) "${t.sources} sites" else "").filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).clickable { a.open(AddPage.Site(t.sourceUrl, t.source, "")) },
                )
                Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (divider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

/** Lede (6 Dec): a story in Lede's own list row, so the View menu and pinching change it like any feed. */
@Composable
private fun StoryRow(item: FeedPreview.Item, site: String) {
    val context = LocalContext.current
    me.ash.reader.ui.page.home.flow.ArticleItem(
        feedName = site,
        title = item.title,
        shortDescription = item.summary,
        timeString = FeedPreview.ago(item.date),
        imgData = item.image,
        isUnread = true,
        onClick = { openLink(context, item.link) },
    )
}

/** Lede (6 Dec): ⋮ at the top of the site and Trending pages opens the View menu of the feed lists. */
@Composable
private fun ViewButton() {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "View") }
    if (open) me.ash.reader.brief.list.ViewSheet(listKey = null, listName = "All lists") { open = false }
}

/** The Trending page: Hot (12 h), Top today, Top this week; stories in the feed lists' rows. */
@Composable
fun TrendingPage(a: AddFeedsActions) {
    var tab by remember { mutableIntStateOf(0) }
    val hours = listOf(12, 24, 24 * 7)[tab]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Trending", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        ViewButton()
    }
    Row(Modifier.padding(top = 4.dp)) {
        listOf("Hot", "Top today", "Top this week").forEachIndexed { i, t ->
            Column(Modifier.clip(AddLook.r(8)).clickable { tab = i }.padding(end = 18.dp)) {
                Text(t, style = MaterialTheme.typography.titleSmall, color = if (i == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                Box(Modifier.width(28.dp).height(2.dp).background(if (i == tab) MaterialTheme.colorScheme.primary else Color.Transparent))
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    val list = rememberTrending(hours)
    Column(Modifier.fillMaxWidth().padding(horizontal = 0.dp).then(Modifier.pinchToResizeList())) {
        if (list == null) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
        else if (list.isEmpty()) Text("Nothing yet for this window.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        else list.take(40).forEach { t -> StoryRow(t.item, t.source + if (t.sources > 1) " · ${t.sources} sites" else "") }
    }
    Text("Trending = stories covered by the most sites in Lede's catalogue, worked out on your phone. Pinch to change the size; ⋮ changes the layout, as in your feeds.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun PageTitle(text: String, sub: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The round Follow button: +, a tick when followed, or busy. */
@Composable
private fun FollowPill(e: FeedCatalogue.Entry, a: AddFeedsActions, onUnfollow: () -> Unit) {
    val followed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    val busy = e.url in LocalFollowing.current
    // Lede (8 Dec motion batch): + turns into the spinner and then the tick with a small pop (TKSubmitTransition's feel).
    androidx.compose.animation.AnimatedContent(
        targetState = when { busy -> 1; followed -> 2; else -> 0 },
        transitionSpec = { (androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.6f)) togetherWith androidx.compose.animation.fadeOut() },
        label = "followPill",
    ) { state ->
    when (state) {
        1 -> me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.padding(6.dp).size(24.dp), strokeWidth = 2.5.dp)
        // Lede (owner, 9 Dec): tapping the tick asks before unfollowing (it never unfollows straight away).
        // Lede (12 Dec): the follow buttons are nearly square in E-ink (Corner.Pill).
        2 -> Box(Modifier.size(36.dp).clip(me.ash.reader.brief.ui.Corner.Pill).border(1.5.dp, MaterialTheme.colorScheme.outline, me.ash.reader.brief.ui.Corner.Pill).clickable(onClickLabel = "Unfollow") { onUnfollow() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, contentDescription = "Following", modifier = Modifier.size(18.dp))
        }
        else -> Box(Modifier.size(36.dp).clip(me.ash.reader.brief.ui.Corner.Pill).background(MaterialTheme.colorScheme.primary).clickable { a.follow(e.url, e.title) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, contentDescription = "Follow", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
        }
    }
    }
}

/** Lede (owner, 6 Dec): the entry's picture: its own, or one looked up once and kept (see SourceDirectory.artwork). */
@Composable
private fun rememberArtwork(e: FeedCatalogue.Entry): String? {
    if (e.image != null) return e.image
    if (e.kind == FeedCatalogue.Kind.Site) return null // sites have their icons
    val context = LocalContext.current
    var art by remember(e.url) { mutableStateOf<String?>(null) }
    LaunchedEffect(e.url) { art = SourceDirectory.artwork(context, e) }
    return art
}

@Composable
private fun Avatar(title: String, size: Int = 40, url: String? = null, image: String? = null) {
    val context = LocalContext.current
    if (image != null) { // Lede (6 Dec): artwork or an avatar from a live search
        me.ash.reader.ui.component.base.RYAsyncImage(
            modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)),
            data = image,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
        return
    }
    val icon = remember(url) { url?.let { SiteIcons.get(context, it) } }
    if (icon != null) {
        androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)))
        return
    }
    // Lede (owner, 8 Dec): no packed icon (the 65,000 NewsBlur feeds, newer sites): the site's own icon is
    // fetched by its address, over the letter, which stays if there is none.
    val host = remember(url) { url?.let { u -> runCatching { Uri.parse(if ("://" in u) u else "https://$u").host.orEmpty().lowercase().removePrefix("www.") }.getOrDefault("") }.orEmpty() }
    val painter = coil3.compose.rememberAsyncImagePainter(model = me.ash.reader.brief.feeds.rememberDirectSiteIcon(host.ifEmpty { null })) // Lede (9 Dec): from the site itself, not DuckDuckGo
    val got = painter.state.collectAsState().value is coil3.compose.AsyncImagePainter.State.Success
    Box(Modifier.size(size.dp).clip(if (got) RoundedCornerShape((size / 4).dp) else CircleShape).background(if (got) Color.White else MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        if (!got) Text(title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        androidx.compose.foundation.Image(painter, contentDescription = null, modifier = Modifier.size((size * 0.8f).dp), contentScale = ContentScale.Fit)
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
        // Lede (19 Dec, step 7): a YouTube channel can be followed for its videos only, its Shorts only or its live streams only.
        if (!followed && me.ash.reader.brief.discover.YouTubeSearch.channelIdOfFeed(e.url) != null) {
            val channel = e.desc.takeIf { it.startsWith("By ") }?.substringAfter("By ")?.substringBefore(" · ") ?: e.title
            me.ash.reader.brief.discover.YouTubeSearch.ChannelPart.entries.forEach { part ->
                DropdownMenuItem(text = { Text(part.label) }, leadingIcon = { Icon(Icons.Outlined.Add, null) }, onClick = {
                    close(); me.ash.reader.brief.discover.YouTubeSearch.channelPartFeed(e.url, part)?.let { a.follow(it, "$channel · ${part.suffix}") }
                })
            }
        }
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
    var preview by remember(e.url, FeedPreview.version) { mutableStateOf(FeedPreview.cached(e.url)) }
    var previewFailed by remember(e.url) { mutableStateOf(false) } // Lede (19 Dec): stop the loading line when the site refuses (Reddit without a key)
    if (card) LaunchedEffect(e.url) { FeedPreview.load(context, e.url)?.let { preview = it } ?: run { previewFailed = true } } // shown at once from what is known, then fresh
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
                        onClick = { if (AddSelect.on && !card) { if (!isFollowed) AddSelect.toggle(e) } else a.open(AddPage.Site(e.url, e.title, e.desc)) },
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
                Avatar(e.title, size = if (sideways) 46 else 40, url = e.url, image = rememberArtwork(e))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(e.title, style = if (sideways) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge, fontWeight = if (sideways) FontWeight.Bold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (card && e.desc.isNotBlank()) Text(e.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (sideways) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Lede (owner, 19 Dec, step 3): a tick box while selecting; followed ones can't be ticked.
                if (AddSelect.on && !card) {
                    if (isFollowed) Icon(Icons.Outlined.Check, contentDescription = "Following", modifier = Modifier.padding(12.dp).size(20.dp), tint = MaterialTheme.colorScheme.outline)
                    else androidx.compose.material3.Checkbox(checked = AddSelect.isPicked(e.url), onCheckedChange = { AddSelect.toggle(e) })
                } else FollowPill(e, a) { confirmUnfollow = true }
            }
            HoldFollowMenu(e, a, menu, { confirmUnfollow = true }) { menu = false }
        }
        if (card) {
            val stories = preview?.items.orEmpty()
            if (preview == null && previewFailed) Unit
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
            } else if (preview == null) me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 8.dp))
            else if (sideways) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)) {
                    items(stories.take(3)) { story -> StoryCard(story) } // Lede (owner, 6 Dec): three here; the site page has the rest
                }
            } else {
                stories.take(3).forEach { StoryLine(it) }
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
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.fillMaxWidth().height(92.dp).clip(AddLook.r(10)), data = it.image, contentScale = ContentScale.Crop)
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
private fun StoryLine(it: FeedPreview.Item) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(AddLook.r(10)).clickable { openLink(context, it.link) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(it.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(FeedPreview.ago(it.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (it.image != null) {
            Spacer(Modifier.width(10.dp))
            me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.width(64.dp).height(46.dp).clip(AddLook.r(8)), data = it.image, contentScale = ContentScale.Crop)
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
        FeedCatalogue.Kind.Reddit -> "r/name, a subreddit link or !community@lemmy"
        FeedCatalogue.Kind.Podcast -> "an Apple Podcasts link or feed"
        FeedCatalogue.Kind.Newsletter -> "a Substack or newsletter link"
        FeedCatalogue.Kind.Bluesky -> "@name.bsky.social or a profile link"
        else -> "a link"
    }
    // Lede (owner, 6 Dec): one box per tab. Where the service has a public search it searches live
    // (YouTube, Reddit, newsletters, Bluesky, podcasts); a pasted link or handle can be followed straight away.
    val live = SourceDirectory.canSearch(kind)
    var query by remember(kind) { mutableStateOf("") }
    // Lede (owner, 19 Dec): set from Places & languages ("YouTube in Japan"); shown here so it can be undone.
    var setPlace by remember(kind) {
        mutableStateOf(when (kind) {
            FeedCatalogue.Kind.YouTube -> me.ash.reader.brief.discover.YouTubeSearch.countryOverride
            FeedCatalogue.Kind.Podcast -> PodcastDirectory.countryOverride
            else -> null
        })
    }
    setPlace?.let { code ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Places.flag(code) + "  Searching in " + Places.name(code), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                if (kind == FeedCatalogue.Kind.YouTube) me.ash.reader.brief.discover.YouTubeSearch.setCountry(null) else PodcastDirectory.countryOverride = null
                setPlace = null
            }) { Text("Use my country") }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (live) {
            androidx.compose.material3.OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text(if (kind == FeedCatalogue.Kind.Reddit) "Search communities, or paste a link" else "Search ${kind.label}, or paste $hint", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
        IconButton(onClick = { AddFeedsPrefs.setCards(context, !AddFeedsPrefs.cards) }) {
            Icon(if (AddFeedsPrefs.cards) Icons.Outlined.ViewList else Icons.Outlined.GridView, contentDescription = if (AddFeedsPrefs.cards) "Show as a list" else "Show as cards")
        }
    }
    if (kind == FeedCatalogue.Kind.Podcast) PodcastLanguageChip() // Lede (19 Dec, step 7)
    if (kind == FeedCatalogue.Kind.Newsletter && live && query.isNotBlank()) NewsletterPlatformChips() // Lede (19 Dec, step 7)
    if (live && query.isNotBlank() && kind == FeedCatalogue.Kind.YouTube) return YouTubeLive(query, a) // Lede (19 Dec): channels, videos, playlists, live
    if (live && query.isNotBlank()) return LiveResults(kind, query, a)
    // Lede (owner, 24 Dec): Communities. With nothing typed: places to start and the way into Reddit; the list of
    // subreddits follows only for someone who has a Reddit key (without one none of them can be followed: note 26).
    if (kind == FeedCatalogue.Kind.Reddit) { CommunitiesHome(a); if (!me.ash.reader.brief.discover.RedditKey.configured) return }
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
                    Text("Category", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(cat?.let { NewsBlurCatalogue.label(it) } ?: "All", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = catOpen, onDismissRequest = { catOpen = false }) {
                DropdownMenuItem(text = { Text("All") }, onClick = { cat = null; catOpen = false })
                cats.forEach { c -> DropdownMenuItem(text = { Text(NewsBlurCatalogue.label(c)) }, onClick = { cat = c; catOpen = false }) }
            }
        }
        if (kind == FeedCatalogue.Kind.Newsletter) {
            Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", "substack" to "Substack", "medium" to "Medium", "ghost" to "Ghost").forEach { (key, label) ->
                    me.ash.reader.brief.ui.LedeFilterChip(selected = platform == key, onClick = { platform = key }, label = { Text(label) })
                }
            }
            NewsletterByEmail()
        }
        val shown = remember(nbList, kind, cat, platform) { NewsBlurCatalogue.of(nbList, kind, cat, platform).take(40) }
        SectionTitle((if (kind == FeedCatalogue.Kind.Site) "Popular sites" else "Popular " + kind.label) + (cat?.let { " · " + NewsBlurCatalogue.label(it) } ?: ""))
        shown.forEach { e ->
            val readers = when { e.readers >= 1_000_000 -> "%.1fM".format(e.readers / 1_000_000f); e.readers >= 1000 -> "${e.readers / 1000}k"; else -> e.readers.toString() }
            SourceItem(e.copy(desc = listOf(e.desc, "$readers readers").filter { it.isNotBlank() }.joinToString(" · ")), a, card = AddFeedsPrefs.cards)
        }
        if (kind == FeedCatalogue.Kind.Podcast) PodcastResults(a, list)
        Text("Lists from NewsBlur's open catalogue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        return
    }
    val topics = remember(kind) { FeedCatalogue.ofKind(context, kind).map { it.category }.distinct() }
    Box(Modifier.padding(top = 8.dp)) {
        Surface(shape = AddLook.pill, color = addFill(), border = addBorder(), modifier = Modifier.clip(AddLook.pill).clickable { topicsOpen = true }) {
            Text("Topic: " + (topic?.let { categoryName(it) } ?: "All") + " ▾", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
        }
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = topicsOpen, onDismissRequest = { topicsOpen = false }) {
            DropdownMenuItem(text = { Text("All") }, onClick = { topic = null; topicsOpen = false })
            topics.forEach { c -> DropdownMenuItem(text = { Text(categoryName(c)) }, onClick = { topic = c; topicsOpen = false }) }
        }
    }
    if (kind == FeedCatalogue.Kind.Podcast) return PodcastResults(a, list) // Lede (6 Dec): Lede's picks and the country's top shows
    SectionTitle("Popular on " + kind.label)
    if (list.isEmpty()) Text("None in the list yet: add one with the box above.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    list.forEach { SourceItem(it, a, card = AddFeedsPrefs.cards) }
}

/**
 * Lede (6 Dec): live results in a source tab: a pasted link or handle first (Follow it as it is), then
 * what the service's search finds, each with its picture.
 */
@Composable
private fun LiveResults(kind: FeedCatalogue.Kind, query: String, a: AddFeedsActions) {
    var results by remember(kind) { mutableStateOf<List<FeedCatalogue.Entry>?>(null) }
    var problem by remember(kind) { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(kind, query, retry) {
        results = null; problem = null
        kotlinx.coroutines.delay(450) // after a pause in typing
        // Lede (owner, 19 Dec, step 3): what went wrong is kept, so it can be said instead of "nothing found".
        val got = SourceDirectory.searchChecked(kind, query)
        problem = got.problem
        results = got.list
    }
    var source by remember(kind) { mutableStateOf<String?>(null) } // Lede (24 Dec): Communities, the source chip chosen (null: all)
    val text = query.trim()
    val looksLikeLink = FeedSourceResolver.detect(text) != null || "://" in text || (text.contains('.') && !text.contains(' '))
    if (looksLikeLink) {
        SectionTitle("Add this")
        SourceItem(FeedCatalogue.Entry(text, text, "Follow what you pasted", FeedCatalogue.Category.World, "", "", kind), a, card = false)
    }
    if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink) CommunityChips(source) { source = it } // Lede (owner, 24 Dec): in place of the "needs a key" banner
    val found = results
    // Lede (owner, 19 Dec, board 4): Reddit's own results, then Lemmy's, each under its own heading.
    if (kind == FeedCatalogue.Kind.Reddit && found != null && found.isNotEmpty()) {
        // Lede (owner, 24 Dec): each source under its own heading, Reddit first (it only answers with a key).
        val groups = found.groupBy { me.ash.reader.brief.discover.Communities.sourceOf(it) }
        var shown = 0
        (listOf(me.ash.reader.brief.discover.Communities.REDDIT) + me.ash.reader.brief.discover.Communities.sources).forEach { name ->
            val rows = groups[name].orEmpty()
            if (rows.isNotEmpty() && (source == null || source == name)) {
                shown += rows.size; ResultsTitle("From $name")
                // Seen on the phone (24 Dec): Lemmy's 25 rows pushed every other source off the page. Under All each
                // source shows its first five; the rest are one tap away (that tap chooses the source's chip).
                val few = if (source == null) rows.take(5) else rows
                few.forEach { SourceItem(it, a, card = false) }
                if (few.size < rows.size) TextButton(onClick = { source = name }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("All ${rows.size} from $name") }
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
        found.isEmpty() && why != null && !(kind == FeedCatalogue.Kind.Reddit && me.ash.reader.brief.discover.RedditKey.needsKey) -> SourceProblem(kind.label, why) { retry++ }
        found.isEmpty() -> Text(if (kind == FeedCatalogue.Kind.Reddit) "No communities found for that." else "Nothing found on ${kind.label} for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        kind == FeedCatalogue.Kind.Podcast -> PodcastsInLanguage(found, a) // Lede (19 Dec, step 7)
        else -> found.forEach { SourceItem(it, a, card = false) }
    }
    }
    }
    if (kind == FeedCatalogue.Kind.Newsletter) NewsletterPlatformResults(text, looksLikeLink, a) // Lede (19 Dec, step 7)
    if (kind == FeedCatalogue.Kind.Reddit) BrowseRedditRow()
    // Reddit's search feed only answers with a key (24 Dec).
    if (kind == FeedCatalogue.Kind.Reddit && !looksLikeLink && me.ash.reader.brief.discover.RedditKey.configured) SaveSearchCard(
        "Follow Reddit posts about \"$text\"",
        "A feed of new posts across Reddit that match these words, newest first. Add -word to leave words out.",
    ) { a.follow("https://www.reddit.com/search.rss?sort=new&q=" + java.net.URLEncoder.encode(text, "UTF-8"), "Reddit: $text") }
    Text(
        when (kind) {
            FeedCatalogue.Kind.Podcast -> "Search: Apple's podcast directory, as GlassCast uses it."
            FeedCatalogue.Kind.YouTube -> "Search: YouTube's channel results."
            FeedCatalogue.Kind.Reddit -> "Search: Lemmy communities, Hacker News (feeds by hnrss.org), Mastodon tags (mastodon.social) and Stack Exchange." + if (me.ash.reader.brief.discover.RedditKey.configured) " Reddit with your app key." else ""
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
        YouTubeSearch.Type.entries.forEach { t -> me.ash.reader.brief.ui.LedeFilterChip(selected = c.type == t, onClick = { c.type = t }, label = { Text(t.label) }) }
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
            me.ash.reader.brief.ui.LedeFilterChip(selected = c.newest, onClick = { c.newest = !c.newest }, label = { Text("Newest first") })
            Box {
                me.ash.reader.brief.ui.LedeFilterChip(selected = c.within != YouTubeSearch.When.Any, onClick = { whenOpen = true }, label = { Text(c.within.label + " ▾") })
                me.ash.reader.brief.ui.BriefDropdownMenu(expanded = whenOpen, onDismissRequest = { whenOpen = false }) {
                    YouTubeSearch.When.entries.forEach { w -> DropdownMenuItem(text = { Text(w.label) }, onClick = { c.within = w; whenOpen = false }) }
                }
            }
            if (c.type == YouTubeSearch.Type.Videos) Box {
                me.ash.reader.brief.ui.LedeFilterChip(selected = c.length != YouTubeSearch.Length.Any, onClick = { lengthOpen = true }, label = { Text(c.length.label + " ▾") })
                me.ash.reader.brief.ui.BriefDropdownMenu(expanded = lengthOpen, onDismissRequest = { lengthOpen = false }) {
                    YouTubeSearch.Length.entries.forEach { l -> DropdownMenuItem(text = { Text(l.label) }, onClick = { c.length = l; lengthOpen = false }) }
                }
            }
            if (c.type == YouTubeSearch.Type.Videos) me.ash.reader.brief.ui.LedeFilterChip(selected = c.noShorts, onClick = { c.noShorts = !c.noShorts }, label = { Text("No Shorts") }) // Lede (step 7)
            }
            // Lede (19 Dec, step 7): search as a speaker of a language (YouTube ranks it first; there is no strict filter).
            if (videos) Box {
                me.ash.reader.brief.ui.LedeFilterChip(selected = c.language != null, onClick = { langOpen = true }, label = { Text("Language: " + (c.language?.let { Places.label(it) } ?: "phone's") + " ▾") })
                me.ash.reader.brief.ui.BriefDropdownMenu(expanded = langOpen, onDismissRequest = { langOpen = false }) {
                    DropdownMenuItem(text = { Text("The phone's language") }, onClick = { c.language = null; langOpen = false })
                    remember { (Places.pickedLangs(context) + Places.POPULAR).map { Places.base(it) }.distinct() }.forEach { l ->
                        DropdownMenuItem(text = { Text(Places.label(l)) }, onClick = { c.language = l; langOpen = false })
                    }
                }
            }
        }
    }
    var results by remember { mutableStateOf<List<FeedCatalogue.Entry>?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(query, c.type, c.newest, c.within, c.length, shortsMode, c.language, retry) {
        results = null; timedOut = false
        kotlinx.coroutines.delay(450) // after a pause in typing
        val found = kotlinx.coroutines.withTimeoutOrNull(25_000) { YouTubeSearch.search(query, c.type, sortNewest = c.newest, within = if (videos) c.within else YouTubeSearch.When.Any, length = if (c.type == YouTubeSearch.Type.Videos) c.length else YouTubeSearch.Length.Any, shorts = shortsMode, language = if (videos) c.language else null) }
        if (found == null) { timedOut = true; results = emptyList(); return@LaunchedEffect } // Lede (19 Dec, step 3): no endless loading
        results = if (found.isEmpty() && c.type == YouTubeSearch.Type.Channels) SourceDirectory.search(FeedCatalogue.Kind.YouTube, query) else found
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
        found.isEmpty() -> Text("Nothing found on YouTube for that" + (if (videos && (c.within != YouTubeSearch.When.Any || c.length != YouTubeSearch.Length.Any)) " with these filters." else "."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        e.image?.let { me.ash.reader.ui.component.base.RYAsyncImage(modifier = Modifier.fillMaxSize(), data = it, contentScale = ContentScale.Crop) }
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
        me.ash.reader.brief.ui.LedeFilterChip(
            selected = langs.isNotEmpty(), onClick = { open = true },
            label = { Text("Language: " + (if (langs.isEmpty()) "any" else langs.joinToString(", ") { Places.label(it) }) + " ▾") },
        )
        me.ash.reader.brief.ui.BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Any language") }, onClick = { PodcastLanguageChoice.chosen = emptySet(); open = false })
            if (saved.size > 1) DropdownMenuItem(text = { Text("Your languages (" + saved.joinToString(", ") { Places.label(it) } + ")") }, onClick = { PodcastLanguageChoice.chosen = saved.toSet(); open = false })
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
private fun PodcastsInLanguage(list: List<FeedCatalogue.Entry>, a: AddFeedsActions) {
    val context = LocalContext.current
    val langs = PodcastLanguageChoice.langs(context)
    if (langs.isEmpty()) { list.forEach { SourceItem(it, a, card = false) }; return }
    val checked by androidx.compose.runtime.produceState<Map<String, String?>?>(null, list, langs) {
        val gate = kotlinx.coroutines.sync.Semaphore(6)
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
        Text("Checking each show's language…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
        LoadingRows(2)
        return
    }
    fun labelled(e: FeedCatalogue.Entry) = got[e.url]?.let { e.copy(desc = Places.label(it) + " · " + e.desc) } ?: e
    val (kept, other) = list.partition { e -> got[e.url].let { if (it == null) ScriptGuess.mayBe(e.title + " " + e.desc, langs) else it in langs } }
    var showOthers by remember(list, langs) { mutableStateOf(false) }
    if (kept.isEmpty()) Text("None of these shows is in " + langs.joinToString(" or ") { Places.label(it) } + ".", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private object NewsletterChoice {
    var substack by mutableStateOf(true)
    var buttondown by mutableStateOf(true)
    var beehiiv by mutableStateOf(true)
}

@Composable
private fun NewsletterPlatformChips() {
    val c = NewsletterChoice
    Row(Modifier.padding(top = 10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        me.ash.reader.brief.ui.LedeFilterChip(selected = c.substack, onClick = { c.substack = !c.substack }, label = { Text("Substack") })
        me.ash.reader.brief.ui.LedeFilterChip(selected = c.buttondown, onClick = { c.buttondown = !c.buttondown }, label = { Text("Buttondown") })
        me.ash.reader.brief.ui.LedeFilterChip(selected = c.beehiiv, onClick = { c.beehiiv = !c.beehiiv }, label = { Text("Beehiiv") })
    }
}

/**
 * Lede (19 Dec, step 7): Buttondown and Beehiiv in the Letters tab. A pasted Beehiiv link is checked for a
 * feed; searches go through the owner's SearXNG. A Beehiiv newsletter without a feed offers email instead.
 */
@Composable
private fun NewsletterPlatformResults(term: String, pasted: Boolean, a: AddFeedsActions) {
    val c = NewsletterChoice
    val beehiivLink = remember(term) { NewsletterPlatforms.beehiivHome(term) }
    if (pasted) {
        if (beehiivLink != null) {
            ResultsTitle("Beehiiv")
            BeehiivRow(beehiivLink.substringAfter("//").substringBefore('.'), beehiivLink, null, a)
        }
        return
    }
    if (!c.buttondown && !c.beehiiv) return
    if (!me.ash.reader.brief.discover.OwnServices.searchReady) {
        ResultsTitle(listOfNotNull("Buttondown".takeIf { c.buttondown }, "Beehiiv".takeIf { c.beehiiv }).joinToString(" and "))
        Text(
            "These have no public search: Lede searches them through your own SearXNG (Advanced settings › Your own services). Pasting a newsletter's link works without it.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    if (c.buttondown) PlatformSection("Buttondown", term, a) { NewsletterPlatforms.buttondown(it) }
    if (c.beehiiv) PlatformSection("Beehiiv", term, a) { NewsletterPlatforms.beehiiv(it) }
}

@Composable
private fun PlatformSection(name: String, term: String, a: AddFeedsActions, search: suspend (String) -> List<NewsletterPlatforms.Found>) {
    var found by remember(term) { mutableStateOf<List<NewsletterPlatforms.Found>?>(null) }
    var problem by remember(term) { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(term, retry) {
        found = null; problem = null
        kotlinx.coroutines.delay(450)
        found = kotlinx.coroutines.withTimeoutOrNull(25_000) { runCatching { search(term) }.getOrElse { problem = it.message; emptyList() } } ?: run { problem = "No answer in 25 s"; emptyList() }
    }
    ResultsTitle(name)
    val list = found
    val why = problem
    when {
        list == null -> LoadingRows(2)
        list.isEmpty() && why != null -> SourceProblem(name, why) { retry++ }
        list.isEmpty() -> Text("Nothing found on $name for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> list.forEach { f ->
            if (f.feed != null) SourceItem(FeedCatalogue.Entry(f.title, f.feed, f.home.substringAfter("//") + " · has a feed", FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Newsletter), a, card = false)
            else BeehiivRow(f.title, f.home, false, a)
        }
    }
}

/** A Beehiiv newsletter: Follow when it has a feed, "By email" (Kill the Newsletter) when the writer hasn't turned one on. */
@Composable
private fun BeehiivRow(title: String, home: String, known: Boolean?, a: AddFeedsActions) {
    val context = LocalContext.current
    val feed by androidx.compose.runtime.produceState<String?>(null, home) { if (known != false) value = NewsletterPlatforms.beehiivFeed(home) ?: "" else value = "" }
    val f = feed
    if (f != null && f.isNotEmpty()) {
        SourceItem(FeedCatalogue.Entry(title, f, home.substringAfter("//") + " · has a feed", FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Newsletter), a, card = false)
        return
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(title, url = home)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (f == null) "Looking for its feed…" else "No feed: the writer hasn't turned it on",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (f != null) androidx.compose.material3.OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { openLink(context, "https://kill-the-newsletter.com/") }) { Text("By email") }
    }
}

/** Lede (6 Dec): Podcasts: Lede's picks and the country's top shows (search is in the tab's box). */
@Composable
private fun PodcastResults(a: AddFeedsActions, picks: List<FeedCatalogue.Entry>) {
    var top by remember { mutableStateOf<List<FeedCatalogue.Entry>>(emptyList()) }
    LaunchedEffect(Unit) { top = PodcastDirectory.top().map(PodcastDirectory::entryOf) }
    if (picks.isNotEmpty()) {
        ResultsTitle("Picked for Lede")
        picks.forEach { SourceItem(it, a, card = AddFeedsPrefs.cards && !AddSelect.on) }
    }
    if (top.isNotEmpty()) {
        ResultsTitle("Top podcasts " + (PodcastDirectory.countryOverride?.let { "in " + Places.name(it) } ?: "where you are"))
        PodcastsInLanguage(top, a) // Lede (19 Dec, step 7): only the chosen languages
    }
    Text("Charts: Apple's podcast directory, as GlassCast uses it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
}

/** A topic: its sub-groups (World, Languages) and each site with its newest stories in a sideways row. */
@Composable
fun TopicPage(id: String, a: AddFeedsActions) {
    val context = LocalContext.current
    val c = FeedCatalogue.Category.of(id)
    val all = remember(id) { FeedCatalogue.inCategory(context, c) }
    val groups = remember(id) { all.map { it.group }.filter { it.isNotBlank() }.distinct() }
    var sub by remember(id) { mutableStateOf<String?>(null) }
    var shown by remember(id, sub) { mutableIntStateOf(12) }
    val followed = LocalFollowed.current
    val list = remember(id, sub) { all.filter { sub == null || it.group == sub } }
    Text(categoryName(c), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
    // Lede (owner, 8 Dec): the topic's sites from NewsBlur's catalogue too, most followed first, under Lede's own picks.
    val nbAll by androidx.compose.runtime.produceState(NewsBlurCatalogue.loaded()) { value = NewsBlurCatalogue.all(context) }
    val more = remember(id, nbAll) {
        val have = all.map { FollowKey.of(it.url) }.toSet()
        nbAll.orEmpty().filter { it.kind == FeedCatalogue.Kind.Site && it.category == c && FollowKey.of(it.url) !in have }.sortedByDescending { it.readers }
    }
    var moreShown by remember(id) { mutableIntStateOf(20) }
    Text("%,d feeds".format(all.size + more.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (groups.size > 1) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<String?>(null) + groups).forEach { g ->
                val on = g == sub
                Surface(shape = AddLook.pill, color = if (on) MaterialTheme.colorScheme.primary else addFill(), border = if (on) null else addBorder(), modifier = Modifier.clip(AddLook.pill).clickable { sub = g }) {
                    Text(g ?: "All", style = MaterialTheme.typography.labelLarge, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    list.take(shown).forEachIndexed { i, e ->
        // The first sites show their newest stories in a sideways row; the rest load them when opened.
        SourceItem(e, a, card = true, sideways = true) // Lede (6 Dec): stories show at once from the snapshot
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
    if (list.size > shown) TextButton(onClick = { shown += 20 }) { Text("Show more (${list.size - shown})") }
    if (sub == null && more.isNotEmpty()) {
        SectionTitle("More in this topic")
        more.take(moreShown).forEach { e -> SourceItem(e.copy(desc = if (e.readers > 0) "%,d NewsBlur readers".format(e.readers) else e.desc), a, card = false) }
        if (more.size > moreShown) TextButton(onClick = { moreShown += 40 }) { Text("Show more (%,d)".format(more.size - moreShown)) }
        Text("From NewsBlur's open catalogue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    }
}

/** A site before following (Inoreader's site page): a big icon, how often it posts, its stories in Lede's rows. */
@Composable
fun SitePage(page: AddPage.Site, a: AddFeedsActions) {
    val context = LocalContext.current
    val entry = remember(page.url) { FeedCatalogue.all(context).firstOrNull { it.url == page.url } }
        ?: FeedCatalogue.Entry(page.title, page.url, page.desc, FeedCatalogue.Category.World, "", "en")
    var preview by remember(page.url, FeedPreview.version) { mutableStateOf(FeedPreview.cached(page.url)) }
    var failed by remember(page.url) { mutableStateOf(false) }
    LaunchedEffect(page.url) { val p = FeedPreview.load(context, page.url); if (p != null) preview = p; failed = p == null && preview == null }
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = { a.options(entry.url) }) { Text("Options…") }
        Spacer(Modifier.weight(1f))
        ViewButton()
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(entry.title, 96, url = entry.url, image = rememberArtwork(entry))
        Text(preview?.title?.ifBlank { null } ?: entry.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        val facts = listOf(
            preview?.perWeek?.takeIf { it > 0 }?.let { "$it articles/week" } ?: "",
            if (entry.full) "Full article" else "",
            preview?.items?.firstOrNull()?.date?.takeIf { it > 0 }?.let { if (System.currentTimeMillis() - it > 7 * 86_400_000L) "Updated ${FeedPreview.ago(it)}" else "Updated ${FeedPreview.ago(it)} ago" } ?: "", // Lede (19 Dec): no "10 Dec ago"
        ).filter { it.isNotBlank() }
        if (facts.isNotEmpty()) Text(facts.joinToString("  ·  ").uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        TextButton(onClick = { openLink(context, entry.url) }) { Text("Website ↗") }
    }
    Column(Modifier.fillMaxWidth().pinchToResizeList()) {
        when {
            preview != null -> preview!!.items.forEach { StoryRow(it, entry.title) }
            failed -> Text("Couldn't load its stories now. You can still follow it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            else -> me.ash.reader.brief.ui.BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
        }
    }
    Spacer(Modifier.height(12.dp))
}

/** Lede (6 Dec, after Inoreader): the site page's Follow, pinned at the bottom above the folder line. */
@Composable
fun SiteFollowBar(page: AddPage.Site, a: AddFeedsActions) {
    val context = LocalContext.current
    val entry = remember(page.url) { FeedCatalogue.all(context).firstOrNull { it.url == page.url } }
        ?: FeedCatalogue.Entry(page.title, page.url, page.desc, FeedCatalogue.Category.World, "", "en")
    val followed = FollowKey.isFollowed(entry.url, LocalFollowed.current)
    val busy = entry.url in LocalFollowing.current
    val unfollow = LocalUnfollow.current
    var confirm by remember { mutableStateOf(false) }
    me.ash.reader.ui.component.base.RYDialog(
        visible = confirm,
        onDismissRequest = { confirm = false },
        title = { Text("Unfollow ${entry.title}?") },
        text = { Text("Its articles are removed from Lede. You can follow it again any time.") },
        confirmButton = { TextButton(onClick = { confirm = false; unfollow(entry.url) }) { Text("Unfollow") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
    // Lede (8 Dec motion batch): Follow shrinks into a spinner, then opens out as Following (TKSubmitTransition).
    me.ash.reader.brief.motion.FollowMorphButton(
        followed = followed,
        busy = busy,
        onFollow = { a.follow(entry.url, entry.title) },
        onFollowedClick = { confirm = true },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Describe it: the AI suggests sites for what you describe; each is checked before it's shown. */
@Composable
fun DescribePane(a: AddFeedsActions) {
    // Lede (owner, 6 Dec): two steps. "Find feeds" looks in Lede's own list at once. "Search further"
    // is a button: the AI's picks (each home page searched for its feed) and the sources' own searches
    // (YouTube, Reddit, newsletters, Bluesky). No podcasts here; they have their own tab.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val text = remember { androidx.compose.foundation.text.input.TextFieldState() }
    var asked by remember { mutableStateOf("") }
    var fromLede by remember { mutableStateOf<List<FeedCatalogue.Entry>?>(null) }
    var further by remember { mutableStateOf<List<Pair<String, List<FeedCatalogue.Entry>>>?>(null) }
    var working by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var sources by remember { mutableStateOf(DescribeSource.chosen(context)) }
    var oneFolderNote by remember { mutableStateOf<String?>(null) }
    fun findInLede() {
        val wanted = text.text.toString().trim()
        if (wanted.isBlank()) return
        asked = wanted; further = null; note = null
        val words = wanted.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 && it !in DESCRIBE_STOP }
        fromLede = FeedCatalogue.all(context).map { e ->
            val lang = runCatching { java.util.Locale(e.language).getDisplayLanguage(java.util.Locale.ENGLISH) + " " + java.util.Locale(e.language).getDisplayLanguage(java.util.Locale(e.language)) }.getOrDefault("")
            val hay = (e.title + " " + e.desc + " " + lang + " " + e.region + " " + context.getString(e.category.title)).lowercase()
            e to words.count { it in hay }
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(10).map { it.first }
    }
    // Lede (owner, 19 Dec, plan step 3): each source shows as soon as it answers, with why when it doesn't.
    val parts = remember { androidx.compose.runtime.mutableStateListOf<DescribePart>() }
    fun run(part: DescribePart) {
        part.list = null; part.problem = null
        scope.launch {
            val got = kotlinx.coroutines.withTimeoutOrNull(part.limit) { runCatching { part.load() } }
            when {
                got == null -> { part.problem = "No answer in ${part.limit / 1000} s"; part.list = emptyList() }
                got.isFailure -> { part.problem = got.exceptionOrNull()?.message ?: "No answer"; part.list = emptyList() }
                else -> { val (list, why) = got.getOrThrow(); part.problem = why ?: if (list.isEmpty()) "Nothing found for \"$asked\"" else null; part.list = list }
            }
            if (parts.all { it.list != null }) {
                working = false
                note = if (parts.all { it.list.isNullOrEmpty() }) "Nothing more found. Try other words." else null
            }
        }
    }
    fun searchFurther() {
        val wanted = asked.ifBlank { return }
        if (working) return
        val summarizer = me.ash.reader.brief.ai.summarizerOf(context)
        val aiReady = summarizer.canGenerate()
        working = true; note = if (!aiReady && DescribeSource.Ai.key in sources) "Set up AI (Settings → AI) to also get sites suggested." else null; further = emptyList()
        parts.clear(); AddSelect.clear(); oneFolderNote = null
        fun on(src: DescribeSource) = src.key in sources
        // Lede (owner, 19 Dec, step 5): a Google News search for the words, as a saved search (editable later).
        if (on(DescribeSource.GoogleNews)) parts += DescribePart("Google News", 25_000) {
            val edition = me.ash.reader.brief.foryou.GoogleNews.edition(context)
            val url = me.ash.reader.brief.foryou.GoogleNews.searchFeed(wanted, edition)
            val n = Places.stories(url).size
            if (n == 0) emptyList<FeedCatalogue.Entry>() to null
            else listOf(FeedCatalogue.Entry("Google News: $wanted", url, "${edition.label} · $n stories now · a saved search", FeedCatalogue.Category.World, "", "")) to null
        }
        if (aiReady && on(DescribeSource.Ai)) parts += DescribePart("Sites the AI suggests", 120_000) {
            suspend fun ask(prompt: String): List<Triple<String, String, String>> {
                var answer = ""
                summarizer.runAction(prompt, "Find feeds", wanted).catch { }.collect { answer = it }
                return answer.lines().mapNotNull { line ->
                    // Lede (19 Dec, phone check): the AI sometimes numbers its lines ("10. Towards Data Science").
                    val parts = line.trim().trimStart('-', '*', '•', ' ').replace(Regex("^\\d+[.)]\\s*"), "").split("|").map { it.trim() }
                    if (parts.size >= 2 && parts[1].contains('.')) Triple(parts[0], parts[1], parts.getOrElse(2) { "" }) else null
                }.take(12)
            }
            suspend fun check(picks: List<Triple<String, String, String>>) = coroutineScope {
                picks.map { (name, url, why) ->
                    async {
                        FeedSourceResolver.candidates(url).take(6).firstNotNullOfOrNull { feed ->
                            FeedPreview.load(context, feed)?.let { FeedCatalogue.Entry(name, feed, why, FeedCatalogue.Category.World, "", "") }
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            val first = ask(DESCRIBE_PROMPT)
            var sites = check(first)
            if (sites.size < 4) sites = sites + check(ask(DESCRIBE_PROMPT_MORE + " Already tried: " + first.joinToString { it.second }))
            sites.distinctBy { FollowKey.of(it.url) } to null
        }
        listOf(
            DescribeSource.YouTube to FeedCatalogue.Kind.YouTube, DescribeSource.Reddit to FeedCatalogue.Kind.Reddit,
            DescribeSource.Newsletters to FeedCatalogue.Kind.Newsletter, DescribeSource.Bluesky to FeedCatalogue.Kind.Bluesky,
            DescribeSource.Podcasts to FeedCatalogue.Kind.Podcast,
        ).filter { on(it.first) }.forEach { (_, k) ->
            parts += DescribePart("On ${k.label}", 25_000) { SourceDirectory.searchChecked(k, wanted).let { it.list.take(4) to it.problem } }
        }
        val ownSearch = me.ash.reader.brief.discover.OwnServices.searchReady
        // Lede (owner, 19 Dec, step 5): Telegram channels about it, through the owner's SearXNG.
        if (ownSearch && on(DescribeSource.Telegram)) parts += DescribePart("On Telegram", 45_000) {
            val skip = setOf("s", "share", "joinchat", "addstickers", "proxy", "iv", "addlist")
            me.ash.reader.brief.discover.OwnServices.search("site:t.me $wanted").mapNotNull { r ->
                val name = me.ash.reader.brief.discover.TelegramFeed.channelOf(r.url)?.takeIf { it.lowercase() !in skip } ?: return@mapNotNull null
                FeedCatalogue.Entry("@$name", me.ash.reader.brief.feeds.WebFeed.addressOf("https://t.me/s/$name"), r.title.removeSuffix(" – Telegram").removeSuffix(" - Telegram").take(90), FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Telegram)
            }.distinctBy { it.title.lowercase() }.take(4) to null
        }
        // Lede (owner, 19 Dec, step 2): the web, through the owner's own SearXNG, when one is set.
        if (ownSearch && on(DescribeSource.Web)) parts += DescribePart("From the web", 45_000) {
            feedsOnSites(context, me.ash.reader.brief.discover.OwnServices.search(wanted)) to null
        }
        if (parts.isEmpty()) { working = false; further = null; note = "Pick at least one source." ; return }
        parts.forEach { run(it) }
    }
    // Lede (owner, 19 Dec, step 5): one folder from the best of every source. The AI ticks the ones that fit
    // (and names the folder); without a model, Select simply turns on and the owner ticks.
    fun oneFolder() {
        val all = parts.flatMap { it.list.orEmpty() }.distinctBy { it.url }
        if (all.isEmpty()) return
        val gn = all.firstOrNull { it.url.startsWith("https://news.google.com/rss/search") }
        AddSelect.clear()
        AddSelect.on = true
        AddSelect.folderHint = asked.replaceFirstChar { it.uppercase() }.take(40)
        AddSelect.topicWords = gn?.let { listOf(asked) }
        val summarizer = me.ash.reader.brief.ai.summarizerOf(context)
        if (!summarizer.canGenerate()) { oneFolderNote = "Tick the ones you want, then Make a folder."; return }
        oneFolderNote = "✦ The AI is picking the ones that fit best…"
        scope.launch {
            val listText = all.mapIndexed { i, e -> "${i + 1}. ${e.title} — ${e.desc.take(80)}" }.joinToString("\n")
            val picks = kotlinx.coroutines.withTimeoutOrNull(60_000) {
                summarizer.answer(
                    "You pick news and blog feeds. Reply with only the numbers of the best ones, separated by commas, nothing else.",
                    "Which of these (up to 6) fit \"$asked\" best?\n$listText",
                ).catch { }.lastOrNull()
            }?.let { Regex("\\d+").findAll(it).mapNotNull { m -> m.value.toIntOrNull()?.minus(1) }.filter { it in all.indices }.distinct().take(6).toList() }.orEmpty()
            val chosen = (listOfNotNull(gn) + picks.map { all[it] }).distinctBy { it.url }
            chosen.forEach { if (!AddSelect.isPicked(it.url)) AddSelect.picked.add(it) }
            val name = kotlinx.coroutines.withTimeoutOrNull(30_000) {
                summarizer.answer(
                    "You name folders in a news reader. Reply with only a short folder name of one to three words, nothing else.",
                    "A folder for: $asked",
                ).catch { }.lastOrNull()
            }?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '.', '*')?.takeIf { it.isNotBlank() && it.length <= 40 }
            if (name != null) { AddSelect.folderHint = name; AddSelect.folderHintByAi = true }
            oneFolderNote = if (picks.isEmpty()) "The AI couldn't pick; tick the ones you want, then Make a folder."
            else "✦ The AI ticked the ${chosen.size} that fit \"$asked\" best. Untick or tick others, then Make a folder."
        }
    }
    Text("Describe what you want to read. Lede looks in its own list first; you can then search further.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    Surface(shape = AddLook.r(16), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(Modifier.padding(14.dp).heightIn(min = 56.dp)) {
            BasicTextField(state = text, textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface), cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth())
            if (text.text.isEmpty()) Text("e.g. child psychiatry in India, or news in Spanish", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
        Surface(shape = AddLook.pill, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(AddLook.pill).clickable { findInLede() }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(6.dp))
                Text("Find feeds", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
    fromLede?.let { list ->
        SectionTitle("In Lede's list")
        if (list.isEmpty()) Text("Nothing in Lede's list for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        list.forEach { SourceItem(it, a, card = false) }
        if (further == null) {
            // Lede (owner, 19 Dec, step 5): choose where to look; the choice is remembered.
            val aiReady = remember { me.ash.reader.brief.ai.summarizerOf(context).canGenerate() }
            val own = me.ash.reader.brief.discover.OwnServices.searchReady
            fun why(src: DescribeSource): String? = when (src) {
                DescribeSource.Ai -> if (aiReady) null else "needs an AI model"
                DescribeSource.Telegram, DescribeSource.Web -> if (own) null else "needs SearXNG"
                else -> null
            }
            SectionTitle("Search further in")
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DescribeSource.entries.forEach { src ->
                    val off = why(src)
                    androidx.compose.material3.FilterChip(
                        selected = off == null && src.key in sources,
                        enabled = off == null,
                        onClick = { sources = if (src.key in sources) sources - src.key else sources + src.key; DescribeSource.save(context, sources) },
                        label = { Text(src.label + (off?.let { " · $it" } ?: "")) },
                    )
                }
            }
            val count = DescribeSource.entries.count { why(it) == null && it.key in sources }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.End) {
                androidx.compose.material3.Button(onClick = { searchFurther() }, enabled = count > 0, shape = me.ash.reader.brief.ui.ledeButtonShape()) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                    Text("Search $count " + if (count == 1) "source" else "sources")
                }
            }
        }
    }
    if (further != null && parts.isNotEmpty()) {
        val done = parts.count { it.list != null }
        if (done < parts.size) Text("$done of ${parts.size} sources done", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    }
    if (further != null) parts.forEach { part -> // further = null: a new "Find feeds" hides the last search's parts
        val list = part.list
        val why = part.problem
        ResultsTitle(part.title)
        when {
            list == null -> LoadingRows(2)
            list.isEmpty() && why != null -> SourceProblem(part.title.removePrefix("On "), why) { run(part) }
            else -> list.forEach { SourceItem(it, a, card = false) }
        }
    }
    if (further != null && parts.isNotEmpty() && parts.all { it.list != null } && parts.sumOf { it.list.orEmpty().size } > 1) {
        val hint = oneFolderNote
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 10.dp))
        else Surface(shape = AddLook.r(16), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).clip(AddLook.r(16)).clickable { oneFolder() }) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Make one folder from these", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("The AI ticks the best from every source and names the folder; you can change both", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp)) }
}

/** Lede (owner, 19 Dec, step 3): one source of Describe's "Search further", filled in when it answers. */
internal class DescribePart(val title: String, val limit: Long, val load: suspend () -> Pair<List<FeedCatalogue.Entry>, String?>) {
    var list by mutableStateOf<List<FeedCatalogue.Entry>?>(null)
    var problem by mutableStateOf<String?>(null)
}

private const val DESCRIBE_PROMPT =
    "You suggest RSS feeds to follow. From what the reader describes, list up to 12 real, well-known, currently active websites, " +
        "blogs, newsletters, YouTube channels or subreddits that publish on it. If the reader names a language or a country, " +
        "suggest sources written in that language or from that country. One per line, exactly as: Name | https://address | why, in under ten words. " +
        "Prefer the site's own RSS feed address when you know it; otherwise its home page. For a subreddit write r/name; for a YouTube channel its @handle link. No other text."

private const val DESCRIBE_PROMPT_MORE =
    "Suggest 12 more, different sources on the same subject, in the same format (Name | https://address | why). " +
        "Include smaller blogs, university or public broadcaster pages, Substack newsletters and subreddits. No other text."

private val DESCRIBE_STOP = setOf("the", "and", "for", "with", "about", "news", "want", "read", "like", "some", "from", "that", "this", "language", "articles", "stuff")


/**
 * Lede (owner, 8 Dec): any newsletter by email. Kill the Newsletter (kill-the-newsletter.com) gives a
 * private email address and a feed for it; subscribe with the address and the emails arrive as a feed.
 */
@Composable
private fun NewsletterByEmail() {
    val context = LocalContext.current
    Surface(shape = AddLook.r(18), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.padding(top = 12.dp).fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text("Get any newsletter by email", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(
                "Make a private address at Kill the Newsletter, subscribe to the newsletter with it, then paste the feed link it gives you in the box above.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(top = 4.dp),
            )
            androidx.compose.material3.FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { openLink(context, "https://kill-the-newsletter.com/") }, modifier = Modifier.padding(top = 8.dp)) { Text("Make an address") }
        }
    }
}

/** Lede (owner, 8 Dec): public Telegram channels, read from their public page (t.me/s/name); no login. */
@Composable
private fun TelegramPane(a: AddFeedsActions) {
    var name by remember { mutableStateOf("") }
    // Lede (19 Dec, Telegram batch 1): several channels (commas or spaces between them) make one feed.
    val channels = remember(name) { me.ash.reader.brief.discover.TelegramFeed.channelsOf(name) }
    Column(Modifier.padding(top = 12.dp)) {
        androidx.compose.material3.OutlinedTextField(
            value = name, onValueChange = { name = it },
            placeholder = { Text("Channel names or t.me links") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth(),
        )
        if (channels.isNotEmpty()) {
            val channel = channels.first()
            val label = channels.take(3).joinToString(", ") { "@$it" } + (if (channels.size > 3) " +${channels.size - 3}" else "")
            androidx.compose.material3.Button(shape = me.ash.reader.brief.ui.ledeButtonShape(),
                onClick = {
                    if (channels.size == 1) a.follow(me.ash.reader.brief.feeds.WebFeed.addressOf("https://t.me/s/$channel"), "@$channel")
                    else a.follow(me.ash.reader.brief.discover.TelegramFeed.addressOf(channels), "Telegram: $label")
                },
                modifier = Modifier.padding(top = 10.dp),
            ) { Text(if (channels.size == 1) "Follow @$channel" else "Follow ${channels.size} channels as one feed") }
            // Lede (owner, 19 Dec, step 6): the channel's card, and which posts to keep.
            var card by remember { mutableStateOf(false) }
            var keepFor by remember { mutableStateOf(false) }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (channels.size == 1) androidx.compose.material3.OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { card = true }) { Text("See the channel") }
                androidx.compose.material3.OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { keepFor = true }) { Text("Keep posts…") }
            }
            if (card) TelegramChannelCard(channel, a) { card = false }
            if (keepFor) KeepPostsDialog(channels, a) { keepFor = false }
            // Lede (owner, 19 Dec, step 2): the same channel through the owner's own RSSHub, when one is set.
            if (channels.size == 1) me.ash.reader.brief.discover.OwnServices.rsshubFeed("/telegram/channel/$channel")?.let { hub ->
                androidx.compose.material3.OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { a.follow(hub, "@$channel") }, modifier = Modifier.padding(top = 6.dp)) {
                    Text("Follow through your RSSHub")
                }
            }
            var words by remember { mutableStateOf("") }
            androidx.compose.material3.OutlinedTextField(
                value = words, onValueChange = { words = it },
                placeholder = { Text("Only posts about… (words, #hashtag, -leave out)") },
                singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
            if (words.isNotBlank()) {
                val parsed = remember(words) { me.ash.reader.brief.discover.TelegramFeed.wordsOf(words) }
                // One channel and plain words: Telegram's own search of that channel's page (t.me/s/name?q=…), as RSSHub
                // does; it reaches further back. Several channels, several word groups or left-out words: Lede reads the
                // channels' newest posts and keeps the matching ones on the phone.
                val simple = channels.size == 1 && parsed.none.isEmpty() && parsed.any.size == 1
                if (!parsed.isEmpty) SaveSearchCard(
                    if (channels.size == 1) "Follow @$channel posts about \"${words.trim()}\"" else "Follow posts about \"${words.trim()}\" in ${channels.size} channels",
                    if (simple) "Telegram searches the channel at every refresh; only matching posts come in."
                    else "Lede checks these channels' newest posts at every refresh and keeps the matching ones. Commas mean \"or\"; -word leaves posts out.",
                ) {
                    if (simple) a.follow(me.ash.reader.brief.feeds.WebFeed.addressOf("https://t.me/s/$channel?q=" + java.net.URLEncoder.encode(words.trim(), "UTF-8")), "@$channel: ${words.trim()}")
                    else a.follow(me.ash.reader.brief.discover.TelegramFeed.addressOf(channels, parsed), "Telegram: ${words.trim()}")
                }
            }
        }
        if (me.ash.reader.brief.discover.OwnServices.searchReady) TelegramChannelSearch(a)
        Text(
            "Public channels only. Lede reads each channel's public page from your phone, so no Telegram account is needed. Private groups can't be followed, and this is not a search of all of Telegram.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * Lede (owner, 19 Dec, step 2): finds public channels through the owner's SearXNG ("site:t.me" and the
 * words), keeping only addresses that name a channel. Shown only when a SearXNG address is set.
 */
@Composable
private fun TelegramChannelSearch(a: AddFeedsActions) {
    var words by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<FeedCatalogue.Entry>?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    val skip = setOf("joinchat", "addstickers", "addemoji", "share", "proxy", "socks", "login", "contact", "iv", "setlanguage", "addtheme", "boost")
    androidx.compose.material3.OutlinedTextField(
        value = words, onValueChange = { words = it },
        placeholder = { Text("Find channels about… (your SearXNG)") },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    if (words.isBlank()) return
    LaunchedEffect(words, retry) {
        found = null; problem = null
        kotlinx.coroutines.delay(600)
        runCatching { me.ash.reader.brief.discover.OwnServices.search("site:t.me " + words.trim()) }
            .onSuccess { results ->
                found = results.mapNotNull { r ->
                    val name = me.ash.reader.brief.discover.TelegramFeed.channelOf(r.url)?.takeIf { it.lowercase() !in skip } ?: return@mapNotNull null
                    FeedCatalogue.Entry("@$name", me.ash.reader.brief.feeds.WebFeed.addressOf("https://t.me/s/$name"), r.title.removeSuffix(" – Telegram").removeSuffix(" - Telegram").take(90), FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Telegram)
                }.distinctBy { it.title.lowercase() }
            }
            .onFailure { problem = it.message ?: "No answer"; found = emptyList() }
    }
    ResultsTitle("Channels")
    val list = found
    val why = problem
    when {
        list == null -> LoadingRows()
        why != null -> SourceProblem("Your SearXNG", why) { retry++ }
        list.isEmpty() -> Text("No public channels found for that.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> list.take(12).forEach { if (AddSelect.on) SourceItem(it, a, card = false) else TelegramChannelRow(it, a) } // Lede (step 6): picture, size and pace; tap for the card
    }
}

/**
 * Lede (owner, 8 Dec, after NewsBlur and Inoreader): Google News as feeds: its sections (World, India,
 * Business...) or any search, in a chosen edition (language and region).
 */
@Composable
fun GoogleNewsPane(a: AddFeedsActions) {
    val context = LocalContext.current
    var term by remember { mutableStateOf("") }
    val edition = me.ash.reader.brief.foryou.GoogleNews.edition(context)
    Column(Modifier.padding(top = 12.dp)) {
        androidx.compose.material3.OutlinedTextField(
            value = term, onValueChange = { term = it },
            placeholder = { Text("Follow a search, e.g. \"medical education\"") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth(),
        )
        if (term.isNotBlank()) androidx.compose.material3.Button(shape = me.ash.reader.brief.ui.ledeButtonShape(),
            onClick = { a.follow(me.ash.reader.brief.foryou.GoogleNews.searchFeed(term.trim(), edition), "Google News: " + term.trim()) },
            modifier = Modifier.padding(top = 10.dp),
        ) { Text("Follow this search") }
        SectionTitle("Sections · " + edition.label)
        me.ash.reader.brief.foryou.GoogleNews.Section.entries.forEach { sec ->
            SourceItem(
                FeedCatalogue.Entry(title = "Google News: " + sec.label, url = me.ash.reader.brief.foryou.GoogleNews.sectionFeed(sec, edition), desc = sec.desc, category = FeedCatalogue.Category.World, region = "", language = edition.lang),
                a, card = false,
            )
        }
    }
}
