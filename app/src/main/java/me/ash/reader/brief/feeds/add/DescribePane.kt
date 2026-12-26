package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.ui.plainMessage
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
import kotlinx.coroutines.CoroutineScope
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalResources
import java.net.URLEncoder
import java.util.Locale
import me.ash.reader.brief.discover.Communities
import me.ash.reader.brief.discover.LemmyProvider
import me.ash.reader.brief.discover.OwnServices
import me.ash.reader.brief.discover.RedditKeyOffer
import me.ash.reader.brief.discover.RedditOldCopyLine
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.discover.Redlisten
import me.ash.reader.brief.discover.TelegramFeed
import me.ash.reader.brief.feeds.WebFeed
import me.ash.reader.brief.foryou.GoogleNews
import me.ash.reader.brief.motion.FollowMorphButton
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.ui.component.base.RYDialog

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from AddFeedsDiscover.kt, which had grown to 1950 lines.

/**
 * Lede (19 Dec, step 7): Buttondown and Beehiiv in the Letters tab. A pasted Beehiiv link is checked for a
 * feed; searches go through the owner's SearXNG. A Beehiiv newsletter without a feed offers email instead.
 */
@Composable
internal fun NewsletterPlatformResults(term: String, pasted: Boolean, a: AddFeedsActions) {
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
    if (!OwnServices.searchReady) {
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
        found = kotlinx.coroutines.withTimeoutOrNull(25_000) { runCatching { search(term) }.getOrElse { problem = it.plainMessage("No answer"); emptyList() } } ?: run { problem = "No answer in 25 s"; emptyList() }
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
        if (f != null) OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { openLink(context, "https://kill-the-newsletter.com/") }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_by_email)) }
    }
}

/** Lede (6 Dec): Podcasts: Lede's picks and the country's top shows (search is in the tab's box). */
@Composable
internal fun PodcastResults(a: AddFeedsActions, picks: List<FeedCatalogue.Entry>) {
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
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_charts_apple_s_podcast_directory_as), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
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
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_d_feeds).format(all.size + more.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (groups.size > 1) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<String?>(null) + groups).forEach { g ->
                val on = g == sub
                Surface(shape = AddLook.pill, color = if (on) MaterialTheme.colorScheme.primary else addFill(), border = if (on) null else addBorder(), modifier = Modifier.clip(AddLook.pill).pickOne(on) { sub = g }) {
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
        if (more.size > moreShown) TextButton(onClick = { moreShown += 40 }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_show_more_d).format(more.size - moreShown)) }
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_from_newsblur_s_open_catalogue), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    }
}

/** A site before following (Inoreader's site page): a big icon, how often it posts, its stories in Lede's rows. */
@Composable
fun SitePage(page: AddPage.Site, a: AddFeedsActions) {
    val context = LocalContext.current
    val entry = remember(page.url) { FeedCatalogue.all(context).firstOrNull { it.url == page.url } ?: Communities.starters.firstOrNull { it.url == page.url } }
        ?: FeedCatalogue.Entry(page.title, page.url, page.desc, FeedCatalogue.Category.World, "", "en",
            kind = if (LemmyProvider.communityOf(page.url) != null || RedditRoutes.covers(page.url)) FeedCatalogue.Kind.Reddit else FeedCatalogue.Kind.Site, // Lede (owner, 26 Dec): with its own icon
            image = Communities.HN_ICON.takeIf { Communities.isHackerNews(page.url) })
    var preview by remember(page.url, FeedPreview.version) { mutableStateOf(FeedPreview.cached(page.url)) }
    var failed by remember(page.url) { mutableStateOf(false) }
    LaunchedEffect(page.url, Redlisten.hasKey) { failed = false; val p = FeedPreview.load(context, page.url); if (p != null) preview = p; failed = p == null && preview == null } // with a key a subreddit may come after all
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = { a.options(entry.url) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_options)) }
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
        TextButton(onClick = { openLink(context, entry.url) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_website)) }
        RedditOldCopyLine(entry.url) // Lede (26 Dec): Open RSS had only posts of weeks ago
    }
    Column(Modifier.fillMaxWidth().pinchToResizeList()) {
        when {
            preview != null -> preview!!.items.forEach { StoryRow(it, entry.title, find = Communities.isHackerNews(entry.url)) }
            failed -> {
                    Text(FeedPreview.whyNot(page.url) ?: androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_couldn_t_load_its_stories_now), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                RedditKeyOffer(entry.url)
            }
            else -> BriefLinearProgress(Modifier.fillMaxWidth().padding(vertical = 12.dp))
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
    RYDialog(
        visible = confirm,
        onDismissRequest = { confirm = false },
        title = { Text("Unfollow ${entry.title}?") },
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_its_articles_are_removed_from_lede)) },
        confirmButton = { TextButton(onClick = { confirm = false; unfollow(entry.url) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_unfollow)) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
    // Lede (8 Dec motion batch): Follow shrinks into a spinner, then opens out as Following (TKSubmitTransition).
    FollowMorphButton(
        followed = followed,
        busy = busy,
        onFollow = { a.follow(entry.url, entry.title) },
        onFollowedClick = { confirm = true },
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/**
 * Lede (26 Dec): what was described and what was found for it, held by the page the tab is on: a look at one find used to throw
 * the others away, and the AI and seven searches had to be asked again.
 */
internal class DescribeKept(val scope: CoroutineScope) {
    val text = TextFieldState()
    val asked = mutableStateOf("")
    val fromLede = mutableStateOf<List<FeedCatalogue.Entry>?>(null)
    val further = mutableStateOf<List<Pair<String, List<FeedCatalogue.Entry>>>?>(null)
    val working = mutableStateOf(false)
    val note = mutableStateOf<String?>(null)
    val oneFolderNote = mutableStateOf<String?>(null)
    val parts = androidx.compose.runtime.mutableStateListOf<DescribePart>()
}

/** Describe it: the AI suggests sites for what you describe; each is checked before it's shown. */
@Composable
internal fun DescribePane(a: AddFeedsActions, kept: DescribeKept) {
    // Lede (owner, 6 Dec): two steps. "Find feeds" looks in Lede's own list at once. "Search further"
    // is a button: the AI's picks (each home page searched for its feed) and the sources' own searches
    // (YouTube, Reddit, newsletters, Bluesky). No podcasts here; they have their own tab.
    val context = LocalContext.current
    val localResources = LocalResources.current // Lede (audit, 24 Dec, Lint): text read this way follows a language or size change
    val scope = kept.scope
    val text = kept.text
    var asked by kept.asked
    var fromLede by kept.fromLede
    var further by kept.further
    var working by kept.working
    var note by kept.note
    var sources by remember { mutableStateOf(DescribeSource.chosen(context)) }
    var oneFolderNote by kept.oneFolderNote
    fun findInLede() {
        val wanted = text.text.toString().trim()
        if (wanted.isBlank()) return
        asked = wanted; further = null; note = null
        val words = wanted.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 && it !in DESCRIBE_STOP }
        fromLede = FeedCatalogue.all(context).map { e ->
            val lang = runCatching { Locale(e.language).getDisplayLanguage(Locale.ENGLISH) + " " + Locale(e.language).getDisplayLanguage(Locale(e.language)) }.getOrDefault("")
            val hay = (e.title + " " + e.desc + " " + lang + " " + e.region + " " + localResources.getString(e.category.title)).lowercase()
            e to words.count { it in hay }
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(10).map { it.first }
    }
    // Lede (owner, 19 Dec, plan step 3): each source shows as soon as it answers, with why when it doesn't.
    val parts = kept.parts
    fun run(part: DescribePart) {
        part.list = null; part.problem = null
        scope.launch {
            val got = kotlinx.coroutines.withTimeoutOrNull(part.limit) { runCatching { part.load() } }
            when {
                got == null -> { part.problem = "No answer in ${part.limit / 1000} s"; part.list = emptyList() }
                got.isFailure -> { part.problem = got.exceptionOrNull()?.plainMessage("No answer") ?: "No answer"; part.list = emptyList() }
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
            val edition = GoogleNews.edition(context)
            val url = GoogleNews.searchFeed(wanted, edition)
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
        val ownSearch = OwnServices.searchReady
        // Lede (owner, 19 Dec, step 5): Telegram channels about it, through the owner's SearXNG.
        if (ownSearch && on(DescribeSource.Telegram)) parts += DescribePart("On Telegram", 45_000) {
            val skip = setOf("s", "share", "joinchat", "addstickers", "proxy", "iv", "addlist")
            OwnServices.search("site:t.me $wanted").mapNotNull { r ->
                val name = TelegramFeed.channelOf(r.url)?.takeIf { it.lowercase() !in skip } ?: return@mapNotNull null
                FeedCatalogue.Entry("@$name", WebFeed.addressOf("https://t.me/s/$name"), r.title.removeSuffix(" – Telegram").removeSuffix(" - Telegram").take(90), FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Telegram)
            }.distinctBy { it.title.lowercase() }.take(4) to null
        }
        // Lede (owner, 19 Dec, step 2): the web, through the owner's own SearXNG, when one is set.
        if (ownSearch && on(DescribeSource.Web)) parts += DescribePart("From the web", 45_000) {
            feedsOnSites(context, OwnServices.search(wanted)) to null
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
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_describe_what_you_want_to_read), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    Surface(shape = AddLook.r(16), color = addFill(), border = addBorder(), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(Modifier.padding(14.dp).heightIn(min = 56.dp)) {
            BasicTextField(state = text, textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface), cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth())
            if (text.text.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_e_g_child_psychiatry_in_india), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
        Surface(shape = AddLook.pill, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(AddLook.pill).clickable { findInLede() }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(6.dp))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_find_feeds), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
    fromLede?.let { list ->
        SectionTitle("In Lede's list")
        if (list.isEmpty()) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_in_lede_s_list_for), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        list.forEach { SourceItem(it, a, card = false) }
        if (further == null) {
            // Lede (owner, 19 Dec, step 5): choose where to look; the choice is remembered.
            val aiReady = remember { me.ash.reader.brief.ai.summarizerOf(context).canGenerate() }
            val own = OwnServices.searchReady
            fun why(src: DescribeSource): String? = when (src) {
                DescribeSource.Ai -> if (aiReady) null else "needs an AI model"
                DescribeSource.Telegram, DescribeSource.Web -> if (own) null else "needs SearXNG"
                else -> null
            }
            SectionTitle("Search further in")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DescribeSource.entries.forEach { src ->
                    val off = why(src)
                    FilterChip(
                        selected = off == null && src.key in sources,
                        enabled = off == null,
                        onClick = { sources = if (src.key in sources) sources - src.key else sources + src.key; DescribeSource.save(context, sources) },
                        label = { Text(src.label + (off?.let { " · $it" } ?: "")) },
                    )
                }
            }
            val count = DescribeSource.entries.count { why(it) == null && it.key in sources }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.End) {
                Button(onClick = { searchFurther() }, enabled = count > 0, shape = me.ash.reader.brief.ui.ledeButtonShape()) {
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
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_one_folder_from_these), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_ai_ticks_the_best_from), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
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
internal fun NewsletterByEmail() {
    val context = LocalContext.current
    Surface(shape = AddLook.r(18), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.padding(top = 12.dp).fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_get_any_newsletter_by_email), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(
                "Make a private address at Kill the Newsletter, subscribe to the newsletter with it, then paste the feed link it gives you in the box above.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(top = 4.dp),
            )
            FilledTonalButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { openLink(context, "https://kill-the-newsletter.com/") }, modifier = Modifier.padding(top = 8.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_an_address)) }
        }
    }
}

/** Lede (owner, 8 Dec): public Telegram channels, read from their public page (t.me/s/name); no login. */
@Composable
internal fun TelegramPane(a: AddFeedsActions) {
    var name by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    // Lede (19 Dec, Telegram batch 1): several channels (commas or spaces between them) make one feed.
    val channels = remember(name) { TelegramFeed.channelsOf(name) }
    Column(Modifier.padding(top = 12.dp)) {
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_channel_names_or_t_me_links)) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth(),
        )
        if (channels.isNotEmpty()) {
            val channel = channels.first()
            val label = channels.take(3).joinToString(", ") { "@$it" } + (if (channels.size > 3) " +${channels.size - 3}" else "")
            Button(shape = me.ash.reader.brief.ui.ledeButtonShape(),
                onClick = {
                    if (channels.size == 1) a.follow(WebFeed.addressOf("https://t.me/s/$channel"), "@$channel")
                    else a.follow(TelegramFeed.addressOf(channels), "Telegram: $label")
                },
                modifier = Modifier.padding(top = 10.dp),
            ) { Text(if (channels.size == 1) "Follow @$channel" else "Follow ${channels.size} channels as one feed") }
            // Lede (owner, 19 Dec, step 6): the channel's card, and which posts to keep.
            var card by remember { mutableStateOf(false) }
            var keepFor by remember { mutableStateOf(false) }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (channels.size == 1) OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { card = true }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_see_the_channel)) }
                OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { keepFor = true }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_keep_posts)) }
            }
            if (card) TelegramChannelCard(channel, a) { card = false }
            if (keepFor) KeepPostsDialog(channels, a) { keepFor = false }
            // Lede (owner, 19 Dec, step 2): the same channel through the owner's own RSSHub, when one is set.
            if (channels.size == 1) OwnServices.rsshubFeed("/telegram/channel/$channel")?.let { hub ->
                OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { a.follow(hub, "@$channel") }, modifier = Modifier.padding(top = 6.dp)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_through_your_rsshub))
                }
            }
            var words by remember { mutableStateOf("") }
            OutlinedTextField(
                value = words, onValueChange = { words = it },
                placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_only_posts_about_words_hashtag_leave)) },
                singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
            if (words.isNotBlank()) {
                val parsed = remember(words) { TelegramFeed.wordsOf(words) }
                // One channel and plain words: Telegram's own search of that channel's page (t.me/s/name?q=…), as RSSHub
                // does; it reaches further back. Several channels, several word groups or left-out words: Lede reads the
                // channels' newest posts and keeps the matching ones on the phone.
                val simple = channels.size == 1 && parsed.none.isEmpty() && parsed.any.size == 1
                if (!parsed.isEmpty) SaveSearchCard(
                    if (channels.size == 1) "Follow @$channel posts about \"${words.trim()}\"" else "Follow posts about \"${words.trim()}\" in ${channels.size} channels",
                    if (simple) "Telegram searches the channel at every refresh; only matching posts come in."
                    else "Lede checks these channels' newest posts at every refresh and keeps the matching ones. Commas mean \"or\"; -word leaves posts out.",
                ) {
                    if (simple) a.follow(WebFeed.addressOf("https://t.me/s/$channel?q=" + URLEncoder.encode(words.trim(), "UTF-8")), "@$channel: ${words.trim()}")
                    else a.follow(TelegramFeed.addressOf(channels, parsed), "Telegram: ${words.trim()}")
                }
            }
        }
        if (OwnServices.searchReady) TelegramChannelSearch(a)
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
    OutlinedTextField(
        value = words, onValueChange = { words = it },
        placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_find_channels_about_your_searxng)) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    if (words.isBlank()) return
    LaunchedEffect(words, retry) {
        found = null; problem = null
        kotlinx.coroutines.delay(600)
        runCatching { OwnServices.search("site:t.me " + words.trim()) }
            .onSuccess { results ->
                found = results.mapNotNull { r ->
                    val name = TelegramFeed.channelOf(r.url)?.takeIf { it.lowercase() !in skip } ?: return@mapNotNull null
                    FeedCatalogue.Entry("@$name", WebFeed.addressOf("https://t.me/s/$name"), r.title.removeSuffix(" – Telegram").removeSuffix(" - Telegram").take(90), FeedCatalogue.Category.World, "", "", FeedCatalogue.Kind.Telegram)
                }.distinctBy { it.title.lowercase() }
            }
            .onFailure { problem = it.plainMessage("No answer"); found = emptyList() }
    }
    ResultsTitle("Channels")
    val list = found
    val why = problem
    when {
        list == null -> LoadingRows()
        why != null -> SourceProblem("Your SearXNG", why) { retry++ }
        list.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_public_channels_found_for_that), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    var term by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    val edition = GoogleNews.edition(context)
    Column(Modifier.padding(top = 12.dp)) {
        OutlinedTextField(
            value = term, onValueChange = { term = it },
            placeholder = { Text("Follow a search, e.g. \"medical education\"") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth(),
        )
        if (term.isNotBlank()) Button(shape = me.ash.reader.brief.ui.ledeButtonShape(),
            onClick = { a.follow(GoogleNews.searchFeed(term.trim(), edition), "Google News: " + term.trim()) },
            modifier = Modifier.padding(top = 10.dp),
        ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_this_search)) }
        SectionTitle("Sections · " + edition.label)
        GoogleNews.Section.entries.forEach { sec ->
            SourceItem(
                FeedCatalogue.Entry(title = "Google News: " + sec.label, url = GoogleNews.sectionFeed(sec, edition), desc = sec.desc, category = FeedCatalogue.Category.World, region = "", language = edition.lang),
                a, card = false,
            )
        }
    }
}
