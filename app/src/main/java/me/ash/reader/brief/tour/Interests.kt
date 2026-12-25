package me.ash.reader.brief.tour

import me.ash.reader.brief.ui.pickAny
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import me.ash.reader.brief.ui.selectedLook
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import org.json.JSONArray
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImagePainter
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import me.ash.reader.brief.feeds.add.AddFeedsPrefs
import me.ash.reader.brief.feeds.add.SourceDirectory
import me.ash.reader.brief.foryou.ForYouStore
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.foldsOpen

/**
 * Lede (owner, 8 Dec; mock-up "Startup B · chips" with the tick list of "Startup D" as Review): the tour's
 * "What do you read about?" page. Interests are pills you tap on and off; each one stands for up to 15 feeds
 * (sites, newsletters, YouTube, podcasts, Reddit) from NewsBlur's own onboarding catalogue (MIT), packed
 * as assets/interests.json by tools/make_interests.py. Next follows the ticked feeds, each interest into a
 * folder of its own name (YouTube channels and podcasts go to their own folders, as everywhere), adds the
 * interests to Discover, and leads Add feeds' More topics with them. Reddit feeds start unticked.
 * This replaced TopicPicker (twelve topics, three feeds each, from Lede's own catalogue).
 */
object Interests {
    class Feed(val url: String, val title: String, val kind: String)
    class Interest(val key: String, val name: String, val feeds: List<Feed>)

    /** The made-up first pill: three feeds from each of five interests, in one folder. */
    const val MIX = "mix"
    private const val MIX_NAME = "A little of everything"
    /** How many pills show before "N more". */
    const val FIRST = 10 // owner, 8 Dec 22:45: at least ten on the page

    @Volatile private var cache: List<Interest>? = null

    fun all(context: Context): List<Interest> =
        cache ?: runCatching {
            val arr = JSONArray(context.applicationContext.assets.open("interests.json").bufferedReader().use { it.readText() })
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val fs = o.getJSONArray("feeds")
                Interest(o.getString("key"), o.getString("name"), (0 until fs.length()).map { j -> fs.getJSONObject(j).let { Feed(it.getString("u"), it.getString("t"), it.optString("k", "rss")) } })
            }
            val mix = listOf("technology", "science", "food & cooking", "arts & culture", "travel")
                .flatMap { k -> list.firstOrNull { it.key == k }?.feeds.orEmpty().filter { it.kind != "reddit" }.take(3) }
            listOf(Interest(MIX, MIX_NAME, mix)) + list
        }.getOrDefault(emptyList()).also { cache = it }

    /** Ticked unless the owner says otherwise: everything but Reddit (its feeds are often refused, and vary most). */
    fun tickedByDefault(feed: Feed) = feed.kind != "reddit"

    fun mark(interest: Interest, feed: Feed) = interest.key + "|" + feed.url

    /** The feeds of [interest] that will be followed, given the marks the owner flipped in Review. */
    fun ticked(interest: Interest, flipped: Set<String>): List<Feed> =
        interest.feeds.filter { tickedByDefault(it) != (mark(interest, it) in flipped) }

    fun kindLabel(kind: String) = when (kind) {
        "youtube" -> "YouTube"; "reddit" -> "Reddit"; "podcast" -> "Podcast"; "newsletter" -> "Newsletter"; else -> "Site"
    }

    fun icon(key: String): ImageVector = when (key) {
        MIX -> Icons.Outlined.Shuffle
        "technology", "data science & analytics" -> Icons.Outlined.Memory
        "science" -> Icons.Outlined.Science
        "psychology & mental health", "philosophy" -> Icons.Outlined.Psychology
        "finance", "business", "economics", "real estate", "cryptocurrency & web3", "entrepreneurship & startups" -> Icons.Outlined.Savings
        "food & cooking" -> Icons.Outlined.Restaurant
        "travel" -> Icons.Outlined.Flight
        "sports" -> Icons.Outlined.SportsSoccer
        "news & politics", "internet culture & social media" -> Icons.Outlined.Public
        "health & fitness", "wellness & self-care", "relationships & dating", "parenting" -> Icons.Outlined.FavoriteBorder
        "books & reading", "education" -> Icons.AutoMirrored.Outlined.MenuBook
        "film & television", "entertainment", "comedy & humor", "anime & manga", "true crime" -> Icons.Outlined.Movie
        "music" -> Icons.Outlined.MusicNote
        "gaming" -> Icons.Outlined.SportsEsports
        "photography" -> Icons.Outlined.PhotoCamera
        "space & astronomy" -> Icons.Outlined.RocketLaunch
        "history", "religion & spirituality" -> Icons.Outlined.HistoryEdu
        "environment & sustainability", "weather & climate", "agriculture" -> Icons.Outlined.Eco
        "home & garden", "architecture", "lifestyle" -> Icons.Outlined.Home
        "pets & animals" -> Icons.Outlined.Pets
        "law & legal", "military & defense" -> Icons.Outlined.Gavel
        "design", "arts & culture", "diy & crafts", "fashion & beauty", "hobbies & collections" -> Icons.Outlined.Palette
        "automotive" -> Icons.Outlined.DirectionsCar
        else -> Icons.Outlined.Tag
    }

    private val colours = longArrayOf(0xFF2D7FF9, 0xFF1F8A4C, 0xFFD9363E, 0xFFB7791F, 0xFFD9662B, 0xFF0E8FA8, 0xFF6D4BD8, 0xFF37474F, 0xFFC2185B, 0xFF5D4037, 0xFF7B1FA2, 0xFF00897B, 0xFF3949AB)
    fun colour(interest: Interest, index: Int): Color = if (interest.key == MIX) Color(0xFF0A1E4A) else Color(colours[index % colours.size])

    /** Lede's own topic that an interest stands nearest to (for Add feeds' More topics), if any. */
    private fun category(key: String): FeedCatalogue.Category? = when (key) {
        "technology" -> FeedCatalogue.Category.Tech
        "science" -> FeedCatalogue.Category.Science
        "psychology & mental health" -> FeedCatalogue.Category.Focus
        "finance", "business", "economics" -> FeedCatalogue.Category.Money
        "food & cooking" -> FeedCatalogue.Category.Food
        "travel" -> FeedCatalogue.Category.Travel
        "sports" -> FeedCatalogue.Category.Sport
        "news & politics" -> FeedCatalogue.Category.World
        "health & fitness" -> FeedCatalogue.Category.Health
        "books & reading" -> FeedCatalogue.Category.Books
        "film & television" -> FeedCatalogue.Category.Movies
        "music" -> FeedCatalogue.Category.Music
        "gaming" -> FeedCatalogue.Category.Gaming
        "photography" -> FeedCatalogue.Category.Photography
        "space & astronomy" -> FeedCatalogue.Category.Space
        "environment & sustainability", "weather & climate" -> FeedCatalogue.Category.Planet
        "arts & culture" -> FeedCatalogue.Category.Arts
        "fashion & beauty" -> FeedCatalogue.Category.Fashion
        "home & garden" -> FeedCatalogue.Category.Home
        "comedy & humor" -> FeedCatalogue.Category.Humor
        "cryptocurrency & web3" -> FeedCatalogue.Category.Crypto
        "entrepreneurship & startups" -> FeedCatalogue.Category.Startups
        else -> null
    }

    /**
     * Follows the ticked feeds of [chosen] (four at a time, so a slow site holds up only its own line), adds
     * the interests to Discover and to the front of More topics. [follow] gets the folder's name and the
     * feed's address, and answers with what went wrong, or null.
     */
    fun apply(context: Context, chosen: List<Interest>, flipped: Set<String>, follow: (folder: String, url: String, done: (String?) -> Unit) -> Unit) {
        val app = context.applicationContext
        val real = chosen.filter { it.key != MIX }
        if (real.isNotEmpty()) {
            val now = ForYouStore.topics(app)
            ForYouStore.setTopics(app, (now + real.map { it.name }).distinct())
            AddFeedsPrefs.init(app)
            val tiles = (real.mapNotNull { category(it.key) } + AddFeedsPrefs.tiles.orEmpty()).distinct()
            AddFeedsPrefs.setTiles(app, tiles)
        }
        val scope = MainScope() // outlives the tour
        val gate = Semaphore(4)
        val seen = HashSet<String>()
        chosen.forEach { interest ->
            ticked(interest, flipped).filter { seen.add(it.url) }.forEach { feed ->
                scope.launch {
                    gate.withPermit {
                        val done = CompletableDeferred<Unit>()
                        follow(interest.name, feed.url) { done.complete(Unit) }
                        done.await()
                    }
                }
            }
        }
    }
}

/** One interest as a pill. */
@Composable
private fun InterestPill(interest: Interests.Interest, index: Int, on: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    val pill = RoundedCornerShape(if (paper) 4.dp else if (classic) 10.dp else 20.dp)
    val tint = if (paper) scheme.onSurface else Interests.colour(interest, index)
    Row(
        Modifier.heightIn(min = 36.dp).clip(pill).background(if (on) scheme.primary else if (paper || classic) Color.Transparent else scheme.surfaceContainerHigh)
            .border(1.dp, if (on) scheme.primary else if (paper) scheme.onSurface.copy(alpha = 0.55f) else scheme.outlineVariant, pill)
            .pickAny(on, onClick).padding(start = 8.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(if (paper) 3.dp else 8.dp)).background(if (on) scheme.onPrimary.copy(alpha = 0.22f) else tint), contentAlignment = Alignment.Center) {
            Icon(if (on) Icons.Rounded.Check else Interests.icon(interest.key), contentDescription = null, tint = if (on) scheme.onPrimary else if (paper) scheme.surface else Color.White, modifier = Modifier.size(15.dp))
        }
        Text(interest.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = if (on) scheme.onPrimary else scheme.onSurface, modifier = Modifier.padding(start = 7.dp))
    }
}

/**
 * The pills on the tour page: the first few, any others already picked, and "N more", which opens all
 * fifty in a sheet. Few enough that the page keeps the tour's big shape and title without scrolling.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun InterestPills(chosen: Set<String>, onToggle: (String) -> Unit) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var showAll by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val shown = all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        shown.forEach { interest -> InterestPill(interest, all.indexOf(interest), interest.key in chosen) { onToggle(interest.key) } }
        if (all.size > shown.size) {
            Row(Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(20.dp)).clickable { showAll = true }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${all.size - shown.size} more", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = scheme.primary)
            }
        }
    }
    if (showAll) {
        SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
        ModalBottomSheet(onDismissRequest = { showAll = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_all_interests), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_tap_the_ones_you_read_about), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    all.forEachIndexed { i, interest -> InterestPill(interest, i, interest.key in chosen) { onToggle(interest.key) } }
                }
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) { TextButton(onClick = { showAll = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_done)) } }
        }
    }
}

/** The "N interests · N feeds" card with Review; the tour pins it above its buttons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterestSummary(chosen: Set<String>, flipped: Set<String>, onFlip: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var review by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    val picked = all.filter { it.key in chosen }
    if (picked.isNotEmpty()) {
        val count = picked.flatMap { Interests.ticked(it, flipped) }.distinctBy { it.url }.size
        val card = RoundedCornerShape(if (paper) 4.dp else if (classic) 10.dp else 18.dp)
        Row(
            modifier.fillMaxWidth().clip(card).background(if (paper || classic) Color.Transparent else scheme.surfaceContainerHigh)
                .border(1.dp, if (paper) scheme.onSurface.copy(alpha = 0.55f) else scheme.outlineVariant, card)
                .clickable { review = true }.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row {
                picked.take(5).forEachIndexed { i, interest ->
                    Box(
                        Modifier.offset(x = (-8 * i).dp).size(28.dp).clip(RoundedCornerShape(if (paper) 3.dp else 9.dp))
                            .background(if (paper) scheme.onSurface else Interests.colour(interest, all.indexOf(interest))).border(2.dp, scheme.surface, RoundedCornerShape(if (paper) 3.dp else 9.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Interests.icon(interest.key), contentDescription = null, tint = if (paper) scheme.surface else Color.White, modifier = Modifier.size(15.dp)) }
                }
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text("${picked.size} ${if (picked.size == 1) "interest" else "interests"} · $count ${if (count == 1) "feed" else "feeds"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_each_gets_its_own_folder), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            TextButton(onClick = { review = true }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_review)) }
        }
    }
    if (review) {
        SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
        ModalBottomSheet(onDismissRequest = { review = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            var open by remember { mutableStateOf(picked.firstOrNull()?.key) }
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_review_your_feeds), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_untick_what_you_do_not_want), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 2.dp, bottom = 8.dp))
            LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding()) {
                picked.forEach { interest ->
                    item(key = "i:" + interest.key) {
                        val n = Interests.ticked(interest, flipped).size
                        Row(Modifier.fillMaxWidth().clickable { open = if (open == interest.key) null else interest.key }.foldsOpen(open == interest.key) { open = if (open == interest.key) null else interest.key }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(if (paper) 4.dp else 11.dp)).background(if (paper) scheme.onSurface else Interests.colour(interest, all.indexOf(interest))), contentAlignment = Alignment.Center) {
                                Icon(Interests.icon(interest.key), contentDescription = null, tint = if (paper) scheme.surface else Color.White, modifier = Modifier.size(19.dp))
                            }
                            Text(interest.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                            Text("$n of ${interest.feeds.size}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            Icon(if (open == interest.key) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    item(key = "f:" + interest.key) {
                        AnimatedVisibility(visible = open == interest.key) {
                            Column {
                                interest.feeds.forEach { feed ->
                                    val mark = Interests.mark(interest, feed)
                                    val on = Interests.tickedByDefault(feed) != (mark in flipped)
                                    Row(Modifier.fillMaxWidth().pickAny(on) { onFlip(mark) }.padding(start = 22.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        FeedIcon(feed)
                                        Column(Modifier.weight(1f).padding(start = 14.dp, top = 6.dp, bottom = 6.dp)) {
                                            Text(feed.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(Interests.kindLabel(feed.kind), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                        }
                                        Checkbox(checked = on, onCheckedChange = null, modifier = Modifier.size(48.dp)) // the row is the box
                                    }
                                }
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 68.dp, end = 20.dp), color = scheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
                item { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) { TextButton(onClick = { review = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_done)) } } }
            }
        }
    }
}

/** Feed addresses on these hosts belong to a hosting company, not to the feed's own site: no site icon to fetch. */
private val hostingHosts = listOf(
    "feedburner.com", "megaphone.fm", "simplecast.com", "libsyn.com", "art19.com", "buzzsprout.com", "anchor.fm", "podbean.com",
    "transistor.fm", "acast.com", "omnycontent.com", "omny.fm", "audioboom.com", "soundcloud.com", "spreaker.com", "captivate.fm",
    "redcircle.com", "blubrry.com", "pinecast.com", "fireside.fm", "rss.com", "podtrac.com", "feedpress.me", "feedpress.com",
    "pippa.io", "whooshkaa.com", "apple.com", "spotify.com", "googleusercontent.com",
)

/** The site a feed address belongs to ("feeds.arstechnica.com/…" → "arstechnica.com"), or null when it only names a hosting company. */
private fun siteOf(url: String): String? {
    val host = runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
    val site = listOf("www.", "feeds.", "feed.", "rss.", "api.").fold(host) { h, p -> h.removePrefix(p) }
    return site.takeIf { it.contains('.') && hostingHosts.none { h -> it == h || it.endsWith(".$h") } }
}

/** The icons packed for these feeds (assets/interest_icons, made by tools/fetch_interest_icons.py on GitHub), read once each. */
private object InterestIcons {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()
    private var have: Set<String>? = null

    /** The same name the script gives: the first 12 hex characters of the SHA-1 of the feed's address. */
    private fun name(url: String) =
        MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(12) + ".webp"

    fun get(context: Context, url: String): ImageBitmap? {
        val file = name(url)
        cache[file]?.let { return it }
        val names = have ?: (runCatching { context.assets.list("interest_icons")?.toSet() }.getOrNull() ?: emptySet()).also { have = it }
        if (file !in names) return null
        return runCatching { context.assets.open("interest_icons/$file").use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()?.also { cache[file] = it }
    }
}

/**
 * Lede (owner, 8 Dec: "icons were not present", then "get icons for all"): a feed's icon in Review. First
 * the one packed with the app (the channel's avatar, the podcast's artwork, the site's icon). Where none
 * was found: YouTube and Reddit get their own mark; everything else its site's icon, fetched by the site's
 * name, over a tile with the feed's first letter (a microphone for podcasts).
 */
@Composable
private fun FeedIcon(feed: Interests.Feed) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(if (paper) 3.dp else 9.dp)
    val box = Modifier.size(34.dp).clip(shape)
    val context = LocalContext.current
    val packed = remember(feed.url) { InterestIcons.get(context, feed.url) }
    if (packed != null) {
        Image(
            packed, contentDescription = null, modifier = box, contentScale = ContentScale.Crop,
            colorFilter = if (paper) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
        )
        return
    }
    // Not packed (Reddit and Substack refuse GitHub's computers): the phone asks for the picture itself, the way
    // Add feeds does for its own picks (SourceDirectory.artwork: the community's icon, the newsletter's picture,
    // the channel's avatar), and remembers the answer.
    val grey = if (paper) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    val looked by androidx.compose.runtime.produceState<String?>(null, feed.url) {
        val kind = when (feed.kind) {
            "youtube" -> FeedCatalogue.Kind.YouTube
            "reddit" -> FeedCatalogue.Kind.Reddit
            "newsletter" -> FeedCatalogue.Kind.Newsletter
            else -> null
        }
        value = kind?.let {
            runCatching {
                SourceDirectory.artwork(
                    context, FeedCatalogue.Entry(title = feed.title, url = feed.url, desc = "", category = FeedCatalogue.Category.World, region = "", language = "", kind = it),
                )
            }.getOrNull()
        }
    }
    if (looked != null) {
        val shown = coil3.compose.rememberAsyncImagePainter(model = looked)
        if (shown.state.collectAsState().value is AsyncImagePainter.State.Success) {
            Image(shown, contentDescription = null, modifier = box, contentScale = ContentScale.Crop, colorFilter = grey)
            return
        }
        Image(shown, contentDescription = null, modifier = Modifier.size(1.dp)) // keeps the fetch going
    }
    when (feed.kind) {
        "youtube" -> Box(box.background(if (paper) scheme.onSurface else Color(0xFFE53935)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = if (paper) scheme.surface else Color.White, modifier = Modifier.size(22.dp))
        }
        "reddit" -> Box(box.background(if (paper) scheme.onSurface else Color(0xFFFF4500)), contentAlignment = Alignment.Center) {
            Text("r/", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (paper) scheme.surface else Color.White)
        }
        else -> {
            val site = remember(feed.url) { siteOf(feed.url) }
            val painter = coil3.compose.rememberAsyncImagePainter(model = me.ash.reader.brief.feeds.rememberDirectSiteIcon(site)) // Lede (9 Dec): from the site itself, not DuckDuckGo
            val got = site != null && painter.state.collectAsState().value is AsyncImagePainter.State.Success
            Box(box.background(if (got) Color.White else scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                if (!got) {
                    if (feed.kind == "podcast") Icon(Icons.Outlined.Mic, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    else Text(feed.title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•", style = MaterialTheme.typography.titleSmall, color = scheme.onSecondaryContainer)
                }
                if (site != null) Image(
                    painter, contentDescription = null, modifier = Modifier.size(if (got) 26.dp else 1.dp), contentScale = ContentScale.Fit,
                    colorFilter = if (paper) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                )
            }
        }
    }
}

/**
 * Lede (owner, 9 Dec): the tour's topics as tiles in two columns (icon tile + name), using the one
 * selected look. The most popular come first; "All N topics" at the end unfolds the rest in place.
 * The grid fills the space it is given and scrolls inside it.
 */
/**
 * Lede (owner, 9 Dec): the topics as two columns of tiles. Folded, the popular topics fill the space down
 * to the buttons exactly: as many rows as fit, each stretched a little so no gap is left, then "All N
 * topics". Unfolded, every topic in a scrolling grid.
 */
@Composable
fun InterestTiles(chosen: Set<String>, onToggle: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val shape = TourCardShape
    val gap = 8.dp
    @Composable
    fun Tile(interest: Interests.Interest, height: Dp, m: Modifier) {
        val on = interest.key in chosen
        val index = all.indexOf(interest)
        val tint = if (BriefStyle.paper) scheme.onSurface else Interests.colour(interest, index)
        Row(
            m.height(height).clip(shape)
                .background(scheme.surfaceContainerHigh, shape)
                .selectedLook(on, shape, hairline = false)
                .pickAny(on) { LedeHaptics.tick(); onToggle(interest.key) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(if (BriefStyle.paper) 4.dp else 12.dp)).background(tint), contentAlignment = Alignment.Center) {
                Icon(if (on) Icons.Rounded.Check else Interests.icon(interest.key), contentDescription = null, tint = if (BriefStyle.paper) scheme.surface else Color.White, modifier = Modifier.size(22.dp))
            }
            Text(
                interest.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = SelectedLook.weight(on),
                color = SelectedLook.content(on),
                maxLines = 2,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
    if (expanded) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(LocalTourColumns.current),
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            items(all.size, key = { all[it].key }) { i -> Tile(all[i], 68.dp, Modifier.fillMaxWidth()) }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val moreHeight = 52.dp
        val room = maxHeight - moreHeight - gap - 10.dp // Lede: 10 dp kept clear above the page dots
        // Lede (wide screens): 3 or 4 tiles a row on an open foldable or a tablet, at most 4 rows, the tiles
        // stretching to fill the height so there is no gap above "All N topics".
        val cols = LocalTourColumns.current
        val rows = (((room + gap) / ((if (cols > 2) 84.dp else 64.dp) + gap)).toInt()).coerceIn(1, if (cols > 2) 4 else 8)
        val tile = ((room - gap * (rows - 1)) / rows).coerceAtMost(if (cols > 2) 150.dp else 92.dp)
        val popular = all.take(Interests.FIRST)
        // Popular first; extra rows (on a tall screen) take the next topics, and picks from the full list stay in view.
        val shown = (popular + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct().take(rows * cols)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            shown.chunked(cols).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    pair.forEach { Tile(it, tile, Modifier.weight(1f)) }
                    repeat(cols - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(moreHeight).clip(shape).background(scheme.surfaceContainerHigh).clickable { expanded = true }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text("All ${all.size} topics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.primary)
                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = scheme.primary, modifier = Modifier.padding(start = 4.dp).size(20.dp))
            }
        }
    }
}

