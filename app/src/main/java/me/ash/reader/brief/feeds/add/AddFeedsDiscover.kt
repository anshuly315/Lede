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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.rss.RssHelper
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.backup.ledePrefs
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.ImageBitmap
import coil3.compose.AsyncImagePainter
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.discover.OwnServices
import me.ash.reader.brief.discover.RedditKeyDialog
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.foryou.ForYouStore
import me.ash.reader.brief.intel.StoryClusters
import me.ash.reader.brief.list.ViewSheet
import me.ash.reader.brief.media.PictureFinder
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.domain.service.AccountService
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.page.home.flow.ArticleItem
import org.json.JSONArray
import org.json.JSONObject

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
    /** Lede (owner, 25 Dec): follow a page without RSS, and be told of its new stories or not. */
    val followPage: (url: String, title: String, notify: Boolean) -> Unit = { url, title, _ -> follow(url, title) },
    /** Whether the feed with exactly this address is followed (one page can hold several lists). */
    val isFollowed: (url: String) -> Boolean = { false },
    /** Unfollows the feed with exactly this address, and no other of its site. */
    val unfollow: (url: String) -> Unit = {},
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
    /** Lede (owner, 26 Dec): Communities opens as the list he approved; its View button shows cards, and that is remembered. */
    var communityCards by mutableStateOf(false)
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
        val p = context.applicationContext.ledePrefs(FILE)
        order = TopicOrder.entries.firstOrNull { it.name == p.getString("order", null) } ?: TopicOrder.Popular
        cards = p.getBoolean("cards", true)
        communityCards = p.getBoolean("community_cards", false)
        suggested = p.getBoolean("suggested", false)
        frontTrending = p.getBoolean("front_trending", true)
        trending = TrendingSource.entries.firstOrNull { it.name == p.getString("trending", null) } ?: TrendingSource.Catalogue
        tiles = p.getString("tiles", null)?.split(',')?.mapNotNull { id -> FeedCatalogue.Category.entries.firstOrNull { it.id == id } }
        ready = true
    }

    fun setOrder(context: Context, value: TopicOrder) {
        order = value
        context.applicationContext.ledePrefs(FILE).edit { putString("order", value.name) }
    }

    fun setFrontTrending(context: Context, on: Boolean) {
        frontTrending = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("front_trending", on) }
    }

    fun setTrending(context: Context, value: TrendingSource) {
        trending = value
        context.applicationContext.ledePrefs(FILE).edit { putString("trending", value.name) }
    }

    fun setTiles(context: Context, value: List<FeedCatalogue.Category>?) {
        tiles = value
        context.applicationContext.ledePrefs(FILE).edit { if (value == null) remove("tiles") else putString("tiles", value.joinToString(",") { it.id }) }
    }

    fun setSuggested(context: Context, value: Boolean) {
        suggested = value
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("suggested", value) }
    }

    fun setCards(context: Context, value: Boolean) {
        cards = value
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("cards", value) }
    }

    fun setCommunityCards(context: Context, value: Boolean) {
        communityCards = value
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("community_cards", value) }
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
    private val reasons = ConcurrentHashMap<String, String>()
    /** Lede (26 Dec): why a subreddit's posts didn't come, in a sentence ("Open RSS has no r/spcae. Is the name right?"); null: nothing to say. */
    fun whyNot(url: String): String? = reasons[url]
    private val gate = Semaphore(6)
    private val turns = ConcurrentHashMap<String, Mutex>() // Lede (24 Dec): one fetch per address; a second asker waits for the first
    private val img = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    @Volatile private var started = false
    private var saveJob: Job? = null
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Bumped when the snapshot or remembered stories arrive, so open pages redraw. */
    var version by mutableIntStateOf(0)
        private set

    private fun previewOf(o: JSONObject): Preview {
        val arr = o.optJSONArray("i") ?: JSONArray()
        val items = List(arr.length()) { k ->
            val i = arr.getJSONArray(k)
            Item(i.optString(0), i.optString(1), i.optString(2).takeIf { it.startsWith("http") }, i.optLong(3), i.optString(4))
        }
        return Preview(o.optString("t"), o.optString("d"), items, o.optInt("w"))
    }

    private fun jsonOf(p: Preview) = JSONObject().put("t", p.title).put("d", p.desc).put("w", p.perWeek).put(
        "i", JSONArray(p.items.map { JSONArray(listOf(it.title, it.link, it.image ?: "", it.date, it.summary)) }),
    )

    private fun savedFile(context: Context) = File(context.applicationContext.filesDir, "addfeeds_previews.json")

    /** Reads the packed snapshot and the stories remembered from earlier visits (once, off the main thread). */
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        io.launch {
            runCatching {
                val text = packedAsset(app, "feed_snapshot.json") // Lede (8 Dec): the build drops the .gz ending
                val feeds = JSONObject(text).getJSONObject("feeds")
                feeds.keys().forEach { k -> known.putIfAbsent(k, previewOf(feeds.getJSONObject(k))) }
            }
            runCatching {
                val saved = JSONObject(savedFile(app).readText())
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
                val saved = runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject())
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
            val saved = runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject())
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
        return turns.getOrPut(url) { Mutex() }.withLock { loadOnce(context, url) }
    }

    private suspend fun loadOnce(context: Context, url: String): Preview? {
        cache[url]?.let { return it }
        if (failed[url] == true) return known[url]
        return gate.withPermit {
            cache[url] ?: withContext(Dispatchers.IO) {
                runCatching {
                    val helper = EntryPointAccessors.fromApplication(context.applicationContext, FeedPreviewDependencies::class.java).rssHelper()
                    val link = FeedSourceResolver.resolve(url)
                    // Lede (24 Dec): the first megabyte is enough for twelve stories; see FeedHead. Anything it can't read goes the old way.
                    val feed = FeedHead.read(context, link) ?: helper.searchFeed(link).feed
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
                            image = image?.takeIf { it.startsWith("http") } ?: LedeYouTube.thumbnail(e.link), // YouTube: the video's picture
                            date = (e.publishedDate ?: e.updatedDate)?.time ?: 0L,
                            summary = (e.description?.takeIf { it.type == "text/plain" }?.value ?: html).replace(Regex("<[^>]+>"), " ").replace(Regex("&[a-z#0-9]+;"), " ").replace(Regex("\\s+"), " ").trim().take(220),
                        )
                    }.sortedByDescending { it.date }
                    val dated = items.filter { it.date > 0 }
                    // Lede (26 Dec): Open RSS brings some of a subreddit's posts, three at a time, and no pace can be told from them.
                    val perWeek = if (dated.size >= 2 && !RedditRoutes.onlySome(context, link)) {
                        val span = (dated.first().date - dated.last().date).coerceAtLeast(if (RedditRoutes.covers(link)) 3_600_000L else 86_400_000L) // a subreddit really can post hundreds a day (26 Dec); others: at least a day, so a batch posted at once isn't "hundreds a day"
                        ((dated.size - 1) * 7.0 * 86_400_000 / span).toInt().coerceAtLeast(if (dated.isNotEmpty()) 1 else 0)
                    } else 0
                    Preview(feed.title?.trim().orEmpty(), feed.description?.trim().orEmpty(), items, perWeek)
                }.onFailure {
                    // Lede (26 Dec): a subreddit may be asked for again: RedditRoutes knows when, and why it didn't come.
                    if (runCatching { RedditRoutes.covers(FeedSourceResolver.resolve(url)) }.getOrDefault(false)) it.message?.let { why -> reasons[url] = why } else failed[url] = true
                }.onSuccess { reasons.remove(url) }.getOrNull()?.also { cache[url] = it; keep(context, url, it) } ?: known[url]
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
            else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(ms))
        }
    }

    fun howOften(p: Preview?): String = when {
        p == null || p.perWeek <= 0 -> ""
        p.perWeek >= 14 -> "~${p.perWeek / 7} a day"
        else -> "~${p.perWeek} a week"
    }
}

internal fun openTrendLink(context: Context, link: String) = openLink(context, link)

internal fun openLink(context: Context, link: String) {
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
            val words = runCatching { ForYouStore.topics(context) }.getOrDefault(emptyList()).joinToString(" ").lowercase()
            all.sortedByDescending { c -> if (c.id in words || c.name.lowercase() in words) 1 else 0 }
        }
    }
}

@Composable
internal fun categoryName(c: FeedCatalogue.Category) = stringResource(c.title)

/** The box on the start page: tapping it opens the search page; the small button pastes a copied link. */
@Composable
fun AddFeedsSearchBox(onPaste: (() -> Unit)? = null, onClick: () -> Unit) {
    Surface(shape = AddLook.r(14), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().height(50.dp).clip(AddLook.r(14)).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 6.dp)) {
            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_search_sites_or_paste_a_link), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onPaste != null) Box(
                Modifier.size(36.dp).addTile(AddLook.r(10)).clickable(onClick = onPaste),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste a link", modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
internal fun SectionTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        // Lede (owner, 24 Dec): a heading that can be tapped is 48 dp tall to the finger (it was cut off at 44). The
        // words stay where they were (2 + 12 dp above them, as the 14 before); what follows sits 4 dp lower.
        if (onAction != null) Modifier.padding(top = 2.dp).clip(AddLook.r(8)).clickable(onClick = onAction).heightIn(min = 48.dp)
        else Modifier.padding(top = 14.dp, bottom = 8.dp).clip(AddLook.r(8)),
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
        private fun prefs(c: Context) = c.ledePrefs("lede_describe")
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
        if (action != null && onAction != null) OutlinedButton(onClick = onAction, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(action) }
    }
}

/** A source's problem as a card: Reddit's missing key gets "Add a key", anything else Retry. */
@Composable
internal fun SourceProblem(label: String, problem: String, onRetry: () -> Unit) {
    var keyOpen by remember { mutableStateOf(false) }
    if (problem.contains("app key", ignoreCase = true)) ProblemCard("Reddit needs an app key", "Lemmy still works", "Add a key") { keyOpen = true }
    else if (problem.startsWith("Nothing found")) ProblemCard(problem, "Try fewer or other words")
    else ProblemCard("$label didn't answer", problem, "Retry", onRetry)
    if (keyOpen) RedditKeyDialog { keyOpen = false }
}

/**
 * Lede (owner, 19 Dec, step 2): web results (from the owner's SearXNG) turned into followable sites: each
 * site's home page is checked for a feed, as Describe does with the AI's picks; sites without one are dropped.
 */
internal suspend fun feedsOnSites(context: Context, results: List<OwnServices.WebResult>, max: Int = 8): List<FeedCatalogue.Entry> = coroutineScope {
    results.distinctBy { runCatching { URI(it.url).host.removePrefix("www.") }.getOrDefault(it.url) }.take(max + 4).map { r ->
        async {
            val host = runCatching { URI(r.url).host }.getOrNull() ?: return@async null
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
    } else LazyRow(state = row, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    fun briefArticleDao(): BriefArticleDao
    fun accountService(): AccountService
}

private val trendingCache = mutableStateOf<Pair<TrendingSource, List<Trend>>?>(null)

/** Groups stories about the same thing; the most-covered first. */
private fun clusterTrends(items: List<Triple<FeedPreview.Item, String, String>>): List<Trend> {
    val recent = items.filter { it.first.date > System.currentTimeMillis() - 7L * 86_400_000 }
    val toks = recent.map { StoryClusters.tokens(it.first.title) }
    val parent = IntArray(recent.size) { it }
    fun find(x: Int): Int { var r = x; while (parent[r] != r) r = parent[r]; return r }
    for (i in recent.indices) for (j in i + 1 until recent.size) {
        if (find(i) != find(j) && StoryClusters.similar(toks[i], toks[j])) parent[find(i)] = find(j)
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
        val since = Date(System.currentTimeMillis() - 3L * 86_400_000)
        deps.briefArticleDao().queryRecentForFilters(deps.accountService().getCurrentAccountId(), since, 600).map { a ->
            Triple(
                FeedPreview.Item(a.article.title, a.article.link, FeedContent.listImage(a.article.img, a.article.link), a.article.date.time, a.article.shortDescription.take(220)),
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
            RYAsyncImage(modifier = Modifier.size(64.dp).clip(AddLook.r(8)), data = t.item.image, contentScale = ContentScale.Crop)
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
internal fun StoryRow(item: FeedPreview.Item, site: String, find: Boolean = false) {
    val context = LocalContext.current
    ArticleItem(
        feedName = site,
        title = item.title,
        shortDescription = item.summary,
        timeString = FeedPreview.ago(item.date),
        imgData = rememberStoryPicture(item, find),
        isUnread = true,
        onClick = { openLink(context, item.link) },
    )
}

/** Lede (owner, 26 Dec): a story's picture; with [find], for a feed that never sends one, the picture its page gives for sharing. */
@Composable
internal fun rememberStoryPicture(item: FeedPreview.Item, find: Boolean): String? {
    if (item.image != null || !find) return item.image
    val context = LocalContext.current
    return androidx.compose.runtime.produceState<String?>(null, item.link) { value = PictureFinder.forPreview(context.applicationContext, item.link) }.value
}

/** Lede (6 Dec): ⋮ at the top of the site and Trending pages opens the View menu of the feed lists. */
@Composable
internal fun ViewButton() {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "View") }
    if (open) ViewSheet(listKey = null, listName = "All lists") { open = false }
}

/** The Trending page: Hot (12 h), Top today, Top this week; stories in the feed lists' rows. */
@Composable
fun TrendingPage(a: AddFeedsActions) {
    var tab by remember { mutableIntStateOf(0) }
    val hours = listOf(12, 24, 24 * 7)[tab]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_trending), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
        if (list == null) BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
        else if (list.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_yet_for_this_window), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        else list.take(40).forEach { t -> StoryRow(t.item, t.source + if (t.sources > 1) " · ${t.sources} sites" else "") }
    }
    Text(androidx.compose.ui.res.stringResource(if (me.ash.reader.brief.ui.style.BriefLook.pinchResize) me.ash.reader.R.string.lede_t_trending_stories_covered_by_the_most else me.ash.reader.R.string.lede_t_trending_stories_covered_plain), // Lede (25 Dec): the pinch is named only while its switch is on
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun PageTitle(text: String, sub: String? = null) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The round Follow button: +, a tick when followed, or busy. */
@Composable
internal fun FollowPill(e: FeedCatalogue.Entry, a: AddFeedsActions, onUnfollow: () -> Unit) {
    val followed = FollowKey.isFollowed(e.url, LocalFollowed.current)
    val busy = e.url in LocalFollowing.current
    // Lede (8 Dec motion batch): + turns into the spinner and then the tick with a small pop (TKSubmitTransition's feel).
    AnimatedContent(
        targetState = when { busy -> 1; followed -> 2; else -> 0 },
        transitionSpec = { (androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.6f)) togetherWith androidx.compose.animation.fadeOut() },
        label = "followPill",
    ) { state ->
    when (state) {
        1 -> BriefCircularProgress(modifier = Modifier.padding(6.dp).size(24.dp), strokeWidth = 2.5.dp)
        // Lede (owner, 9 Dec): tapping the tick asks before unfollowing (it never unfollows straight away).
        // Lede (12 Dec): the follow buttons are nearly square in E-ink (Corner.Pill).
        2 -> Box(Modifier.size(36.dp).clip(Corner.Pill).border(1.5.dp, MaterialTheme.colorScheme.outline, Corner.Pill).clickable(onClickLabel = "Unfollow") { onUnfollow() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, contentDescription = "Following", modifier = Modifier.size(18.dp))
        }
        else -> Box(Modifier.size(36.dp).clip(Corner.Pill).background(MaterialTheme.colorScheme.primary).clickable { a.follow(e.url, e.title) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, contentDescription = "Follow", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
        }
    }
    }
}

/** Lede (owner, 6 Dec): the entry's picture: its own, or one looked up once and kept (see SourceDirectory.artwork). */
@Composable
internal fun rememberArtwork(e: FeedCatalogue.Entry): String? {
    if (e.image != null) return e.image
    if (e.kind == FeedCatalogue.Kind.Site) return null // sites have their icons
    val context = LocalContext.current
    var art by remember(e.url) { mutableStateOf<String?>(null) }
    LaunchedEffect(e.url) { art = SourceDirectory.artwork(context, e) }
    return art
}

@Composable
internal fun Avatar(title: String, size: Int = 40, url: String? = null, image: String? = null) {
    val context = LocalContext.current
    if (image != null) { // Lede (6 Dec): artwork or an avatar from a live search
        RYAsyncImage(
            modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)),
            data = image,
            contentScale = ContentScale.Crop,
        )
        return
    }
    val icon = remember(url) { url?.let { SiteIcons.get(context, it) } }
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)))
        return
    }
    // Lede (owner, 8 Dec): no packed icon (the 65,000 NewsBlur feeds, newer sites): the site's own icon is
    // fetched by its address, over the letter, which stays if there is none.
    val host = remember(url) { url?.let { u -> runCatching { Uri.parse(if ("://" in u) u else "https://$u").host.orEmpty().lowercase().removePrefix("www.") }.getOrDefault("") }.orEmpty() }
    val painter = coil3.compose.rememberAsyncImagePainter(model = me.ash.reader.brief.feeds.rememberDirectSiteIcon(host.ifEmpty { null })) // Lede (9 Dec): from the site itself, not DuckDuckGo
    val got = painter.state.collectAsState().value is AsyncImagePainter.State.Success
    Box(Modifier.size(size.dp).clip(if (got) RoundedCornerShape((size / 4).dp) else CircleShape).background(if (got) Color.White else MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        if (!got) Text(title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        Image(painter, contentDescription = null, modifier = Modifier.size((size * 0.8f).dp), contentScale = ContentScale.Fit)
    }
}

/** Lede: the packed site icons, read once each. */
object SiteIcons {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private var have: Set<String>? = null

    fun get(context: Context, url: String): ImageBitmap? {
        val host = runCatching { Uri.parse(if ("://" in url) url else "https://$url").host.orEmpty().lowercase().removePrefix("www.") }.getOrDefault("")
        if (host.isEmpty() || host in missing) return null
        cache[host]?.let { return it }
        val names = have ?: (runCatching { context.assets.list("site_icons")?.toSet() }.getOrNull() ?: emptySet()).also { have = it }
        val bmp = if ("$host.webp" in names) runCatching {
            context.assets.open("site_icons/$host.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull() else null
        if (bmp == null) missing += host else cache[host] = bmp
        return bmp
    }
}
