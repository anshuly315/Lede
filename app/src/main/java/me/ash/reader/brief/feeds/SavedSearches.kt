package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.net.URLDecoder
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import me.ash.reader.brief.app.goesOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.discover.TelegramFeed
import me.ash.reader.brief.feeds.add.Places
import me.ash.reader.brief.foryou.GoogleNews
import me.ash.reader.brief.foryou.TopicFolders
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.material3.IconButton
import me.ash.reader.brief.discover.RedditKey
import me.ash.reader.brief.discover.ResearchFeed
import me.ash.reader.brief.discover.YouTubeSearch
import me.ash.reader.domain.service.RssService

/**
 * Lede (owner, 19 Dec, step 4, saved-searches-mockup, "use your picks, build pause too"): one editor for
 * every kind of saved search Lede makes (Google News searches, YouTube searches, Reddit post searches,
 * Telegram channel searches, topic folders), one list of them all, and Pause.
 *
 * A saved search is an ordinary feed whose address holds the search. Editing changes that address in
 * place (as "Change feed address" does), so the stories already in it, read marks, folder and
 * notifications stay. No database change. Paused feeds are kept by id in prefs "lede_paused"; refresh
 * skips them (LocalRssService).
 */
object Paused {
    private const val FILE = "lede_paused"
    @Volatile private var ids: Set<String> = emptySet()
    var version by mutableIntStateOf(0); private set
    private var app: Context? = null

    fun init(c: Context) {
        app = c.applicationContext
        ids = c.ledePrefs(FILE).getStringSet("ids", emptySet()).orEmpty().toSet()
    }

    fun isPaused(feedId: String?) = feedId != null && feedId in ids

    fun set(feedId: String, paused: Boolean) {
        ids = if (paused) ids + feedId else ids - feedId
        app?.ledePrefs(FILE)?.edit()?.putStringSet("ids", ids)?.apply()
        version++
    }

    /** Lede (owner, 26 Dec): a whole folder at once, in one write. */
    fun setAll(feedIds: Collection<String>, paused: Boolean) {
        ids = if (paused) ids + feedIds else ids - feedIds.toSet()
        app?.ledePrefs(FILE)?.edit()?.putStringSet("ids", ids)?.apply()
        version++
    }
}

object SavedSearches {
    enum class Kind(val label: String, val colour: Color, val letter: String) {
        GoogleNews("Google News", Color(0xFF4285F4), "G"),
        YouTube("YouTube", Color(0xFFE62117), "▶"),
        Reddit("Reddit", Color(0xFFFF4500), "r/"),
        Telegram("Telegram", Color(0xFF229ED9), "✈"),
        Research("Research papers", Color(0xFF1F6E8C), "Sci"), // Lede (owner, 23 Dec): new papers on a subject (ResearchFeed)
    }

    /** What a saved search looks for. [days] 0 = any time. [edition] only for Google News. */
    data class Spec(
        val kind: Kind,
        val any: List<String>,
        val none: List<String>,
        val days: Int = 0,
        val channels: List<String> = emptyList(),
        val edition: GoogleNews.Edition? = null,
        val where: String = "",
        /** Research papers only: preprints (not yet peer reviewed) come along with the journals' papers. */
        val preprints: Boolean = true,
    )

    private const val GN = "https://news.google.com/rss/search?"
    private const val YT_MARK = "#lede-search=yt"

    private fun dec(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun params(url: String): List<Pair<String, String>> =
        url.substringAfter('?', "").substringBefore('#').split('&').filter { '=' in it }.map { it.substringBefore('=') to it.substringAfter('=') }

    private fun param(url: String, key: String) = params(url).firstOrNull { it.first == key }?.second?.let { dec(it) }

    /** `udaipur OR "lake city" -cricket` → any [udaipur, lake city], none [cricket]. Without OR, the words are one phrase. */
    private fun split(q: String): Pair<List<String>, List<String>> {
        val tokens = Regex("-?\"[^\"]+\"|\\S+").findAll(q).map { it.value }.toList()
        val any = mutableListOf<String>()
        val none = mutableListOf<String>()
        val cur = mutableListOf<String>()
        fun push() { cur.joinToString(" ").takeIf { it.isNotBlank() }?.let { any += it }; cur.clear() }
        tokens.forEach { t ->
            when {
                t == "OR" || t == "|" -> push()
                t.startsWith("-") && t.length > 1 -> none += t.drop(1).trim('"')
                else -> cur += t.trim('"')
            }
        }
        push()
        return any to none
    }

    private fun quote(w: String) = w.trim().let { if (' ' in it) "\"$it\"" else it }

    private fun join(any: List<String>, none: List<String>): String {
        val a = any.filter { it.isNotBlank() }
        val pos = if (a.size == 1) a[0].trim() else a.joinToString(" OR ") { quote(it) }
        val neg = none.filter { it.isNotBlank() }.joinToString(" ") { "-" + quote(it) }
        return listOf(pos, neg).filter { it.isNotBlank() }.joinToString(" ")
    }

    private fun gnEdition(url: String): GoogleNews.Edition? {
        val hl = param(url, "hl") ?: return null
        val gl = param(url, "gl") ?: return null
        return GoogleNews.Edition.entries.firstOrNull { it.hl == hl && it.region == gl }
    }

    /** The search a feed's address holds, or null for an ordinary feed. */
    fun parse(url: String?): Spec? {
        url ?: return null
        return when {
            url.startsWith(GN) -> {
                var q = param(url, "q") ?: return null
                var days = 0
                Regex("\\s*when:(\\d+)([dh])").find(q)?.let { m ->
                    days = m.groupValues[1].toIntOrNull()?.let { if (m.groupValues[2] == "h") 1 else it } ?: 0
                    q = q.replace(m.value, "")
                }
                val (any, none) = split(q)
                val e = gnEdition(url)
                val where = e?.label ?: listOfNotNull(param(url, "gl"), param(url, "hl")).joinToString(" · ")
                Spec(Kind.GoogleNews, any, none, days, edition = e, where = where)
            }
            url.contains(YT_MARK) -> {
                val q = dec(url.substringAfter("search_query=").substringBefore('#').substringBefore('&'))
                val tokens = Regex("-?\"[^\"]+\"|\\S+").findAll(q).map { it.value }.toList()
                val none = tokens.filter { it.startsWith("-") && it.length > 1 }.map { it.drop(1).trim('"') }
                val any = tokens.filterNot { it.startsWith("-") && it.length > 1 }.map { it.trim('"') }
                Spec(Kind.YouTube, any, none, url.substringAfter("&days=", "").substringBefore('&').toIntOrNull() ?: 0)
            }
            Regex("^https://(www\\.|old\\.)?reddit\\.com/(r/[^/]+/)?search\\.(rss|json)").containsMatchIn(url) -> {
                val (any, none) = split(param(url, "q") ?: return null)
                val sub = Regex("reddit\\.com/(r/[^/]+)/").find(url)?.groupValues?.get(1)
                Spec(Kind.Reddit, any, none, where = sub ?: "All of Reddit")
            }
            ResearchFeed.handles(url) -> {
                val w = ResearchFeed.wordsOf(url) ?: return null
                Spec(Kind.Research, w.any, w.none, where = researchWhere(w.preprints), preprints = w.preprints)
            }
            TelegramFeed.handles(url) -> {
                val after = url.substringAfter("#lede-tg=")
                val channels = after.substringBefore('&').split('+').filter { it.isNotBlank() }
                fun part(k: String) = after.split('&').firstOrNull { it.startsWith("$k=") }?.substringAfter('=')?.let { dec(it) }
                    ?.split('|')?.filter { it.isNotBlank() }.orEmpty()
                Spec(Kind.Telegram, part("w"), part("x"), channels = channels, where = "${channels.size} channel" + if (channels.size == 1) "" else "s")
            }
            else -> null
        }
    }

    /** The feed's new address for [s]; [old] supplies what the editor doesn't change (Reddit's other parts). */
    fun addressOf(s: Spec, old: String, edition: GoogleNews.Edition? = s.edition): String = when (s.kind) {
        Kind.GoogleNews -> {
            val q = join(s.any, s.none) + (if (s.days > 0) " when:${s.days}d" else "")
            val tail = if (edition != null) "hl=${edition.hl}&gl=${edition.region}&ceid=${edition.ceid}"
            else params(old).filter { it.first != "q" }.joinToString("&") { it.first + "=" + it.second }
            GN + "q=" + enc(q) + "&" + tail
        }
        Kind.YouTube -> YouTubeSearch.SavedSearch.addressOf(
            (s.any.map { quote(it) } + s.none.map { "-" + quote(it) }).joinToString(" "), s.days.toLong(),
            YouTubeSearch.SavedSearch.shortsOf(old), YouTubeSearch.SavedSearch.languageOf(old), // Lede (step 7): kept on edit
        )
        Kind.Reddit -> {
            val base = old.substringBefore('?')
            val rest = params(old).filter { it.first != "q" }.joinToString("") { "&" + it.first + "=" + it.second }
            "$base?q=" + enc(join(s.any, s.none)) + rest
        }
        Kind.Telegram -> TelegramFeed.addressOf(s.channels, TelegramFeed.Words(s.any.map { it.lowercase() }, s.none.map { it.lowercase() }), TelegramFeed.Keep.of(old))
        Kind.Research -> ResearchFeed.addressOf(ResearchFeed.Words(s.any, s.none, s.preprints))
    }

    fun researchWhere(preprints: Boolean) = if (preprints) "Journals and preprints" else "Journals only"

    /** "Any of: a · b · Leave out: c · India · हिन्दी", for the sheet's card. */
    fun describe(s: Spec): String = buildList {
        if (s.kind == Kind.Telegram) add(s.channels.joinToString(" ") { "@$it" })
        if (s.any.isNotEmpty()) add((if (s.kind == Kind.YouTube) "Words: " else "Any of: ") + s.any.joinToString(" · "))
        if (s.none.isNotEmpty()) add("Leave out: " + s.none.joinToString(" · "))
        if (s.kind == Kind.GoogleNews || s.kind == Kind.Reddit) s.where.takeIf { it.isNotBlank() }?.let { add(it) }
        if (s.kind == Kind.Research) add(researchWhere(s.preprints))
        if (s.days > 0) add(daysLabel(s.days))
    }.joinToString("\n")

    fun daysLabel(d: Int) = when (d) { 0 -> "Any time"; 1 -> "Past day"; 7 -> "Past week"; 30 -> "Past month"; else -> "Past $d days" }

    /** A name Lede made itself ("Google News: x") follows the new words; a name the owner or the AI gave stays. */
    fun renamed(name: String, s: Spec): String {
        val prefix = listOf("Google News: ", "YouTube: ", "Reddit: ", "Telegram: ", "Research: ").firstOrNull { name.startsWith(it) } ?: return name
        return prefix + s.any.joinToString(" · ").ifBlank { name.removePrefix(prefix) }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Deps {
        fun rssService(): RssService
    }

    internal fun service(c: Context) = EntryPointAccessors.fromApplication(c.applicationContext, Deps::class.java).rssService().get()

    /** Saves [spec] into [feed] (and, for Google News, follows it in [extra] editions too, beside it). */
    suspend fun save(c: Context, feed: Feed, spec: Spec, extra: List<GoogleNews.Edition> = emptyList()) = withContext(Dispatchers.IO) {
        val service = service(c)
        val url = addressOf(spec, feed.url)
        if (url != feed.url || renamed(feed.name, spec) != feed.name) service.changeFeedUrl(feed.copy(url = url, name = renamed(feed.name, spec)))
        if (extra.isNotEmpty()) Places.follow(c, extra.map { e -> addressOf(spec, feed.url, e) to "${feed.name} · ${e.label.substringAfter(" · ")}" }, feed.groupId)
        runCatching { service.doSyncOneTime(feedId = feed.id) }
    }
}

/** The card at the top of a saved search's sheet (hold it on the Feeds page). Nothing for ordinary feeds. */
@Composable
fun SavedSearchCard(feed: Feed?) {
    val spec = remember(feed?.url) { SavedSearches.parse(feed?.url) } ?: return
    feed ?: return
    val v = Paused.version
    val paused = Paused.isPaused(feed.id)
    var editing by remember { mutableStateOf(false) }
    SearchCard("✦ SAVED SEARCH" + if (paused) " · PAUSED" else "", SavedSearches.describe(spec)) {
        Button(onClick = { editing = true }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edit_search)) }
        OutlinedButton(onClick = { Paused.set(feed.id, !paused) }, shape = ledeButtonShape()) { Text(if (paused) "Resume" else "Pause") }
    }
    if (editing) EditSearchDialog(listOf(feed), spec, topicGroup = null) { editing = false }
}

/** The same card on a topic folder's sheet: its words, for every search in it. */
@Composable
fun TopicFolderSearchCard(groupId: String?) {
    val context = LocalContext.current
    groupId ?: return
    val v = TopicFolders.version
    val folder = remember(groupId, v) { TopicFolders.of(context, groupId) } ?: return
    val feeds = remember { mutableStateListOf<Feed>() }
    LaunchedEffect(groupId, v) {
        feeds.clear()
        val all = withContext(Dispatchers.IO) { runCatching { SavedSearches.service(context).pullFeeds().first() }.getOrNull() }
        all?.firstOrNull { it.group.id == groupId }?.feeds?.filter { SavedSearches.parse(it.url)?.kind == SavedSearches.Kind.GoogleNews }?.let { feeds.addAll(it) }
    }
    if (feeds.isEmpty()) return
    val pv = Paused.version
    val paused = feeds.all { Paused.isPaused(it.id) }
    var editing by remember { mutableStateOf(false) }
    val first = SavedSearches.parse(feeds.first().url) ?: return // Lede (audit, 24 Dec, BUG-02): a feed moved in by hand is not a saved search; no header rather than a crash
    val spec = first.copy(any = folder.words, none = folder.leaveOut)
    SearchCard(
        "✦ TOPIC FOLDER" + if (paused) " · PAUSED" else "",
        SavedSearches.describe(spec) + if (feeds.size > 1) "\n${feeds.size} searches inside" else "",
    ) {
        Button(onClick = { editing = true }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edit_search)) }
        OutlinedButton(onClick = { feeds.forEach { Paused.set(it.id, !paused) } }, shape = ledeButtonShape()) { Text(if (paused) "Resume" else "Pause") }
    }
    if (editing) EditSearchDialog(feeds.toList(), spec, topicGroup = groupId) { editing = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchCard(title: String, body: String, buttons: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(top = 4.dp))
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
        }
    }
}

/** Edit search: words, words to leave out, where (Google News), how recent, a preview. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditSearchDialog(feeds: List<Feed>, start: SavedSearches.Spec, topicGroup: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val kind = start.kind
    val any = remember { mutableStateListOf<String>().apply { addAll(start.any) } }
    val none = remember { mutableStateListOf<String>().apply { addAll(start.none) } }
    val channels = remember { mutableStateListOf<String>().apply { addAll(start.channels) } }
    var days by remember { mutableIntStateOf(start.days) }
    var preprints by remember { mutableStateOf(start.preprints) } // Lede (23 Dec): research papers only
    val editions = remember {
        mutableStateListOf<GoogleNews.Edition>().apply { start.edition?.let { add(it) } }
    }
    val suggestions = remember { mutableStateListOf<String>() }
    var saving by remember { mutableStateOf(false) }
    val spec = start.copy(any = any.toList(), none = none.toList(), channels = channels.toList(), days = days, edition = editions.firstOrNull() ?: start.edition,
        preprints = preprints, where = if (kind == SavedSearches.Kind.Research) SavedSearches.researchWhere(preprints) else start.where)
    val canSave = !saving && (any.isNotEmpty() || (kind == SavedSearches.Kind.Telegram && channels.isNotEmpty())) &&
        (kind != SavedSearches.Kind.Telegram || channels.isNotEmpty())

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edit_search), style = MaterialTheme.typography.headlineSmall)
                Text(
                    kind.label + (if (topicGroup != null) " · topic folder" else "") + if (feeds.size > 1) " · ${feeds.size} searches" else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (kind == SavedSearches.Kind.Telegram) {
                    Label("CHANNELS")
                    Chips(channels, "Channel", danger = false) { t -> TelegramFeed.channelOf(t)?.let { c -> if (channels.none { it.equals(c, true) }) channels.add(c) } }
                }
                Label(
                    when (kind) {
                        SavedSearches.Kind.YouTube -> "WORDS"
                        SavedSearches.Kind.Telegram -> "POSTS MENTIONING ANY OF (EMPTY = ALL POSTS)"
                        SavedSearches.Kind.Research -> "TITLE OR ABSTRACT HAS ANY OF"
                        else -> "MUST MENTION ANY OF"
                    },
                )
                Chips(any, "Word", danger = false) { t -> t.split(',').map { it.trim() }.filter { it.isNotBlank() && it !in any }.forEach { any.add(it) } }

                // The AI only suggests (tap to add), as in topic folders. Google News only.
                if (kind == SavedSearches.Kind.GoogleNews) {
                    LaunchedEffect(any.toList()) {
                        suggestions.clear()
                        if (any.isEmpty()) return@LaunchedEffect
                        delay(900)
                        val ai = me.ash.reader.brief.ai.summarizerOf(context)
                        if (!ai.canGenerate()) return@LaunchedEffect
                        val answer = withTimeoutOrNull<String?>(25_000) {
                            ai.answer(
                                "You suggest news search words. Reply with only up to three more words or short phrases, separated by commas, nothing else.",
                                "Other words for news about: " + any.joinToString(", "),
                            ).lastOrNull()  // the whole reply (it streams), as in Places
                        }
                        answer?.lineSequence()?.firstOrNull { it.isNotBlank() }?.split(',', '،', '、')?.map { it.trim().trim('"', '.', '*') }
                            ?.filter { s -> s.isNotBlank() && s.length < 40 && any.none { it.equals(s, true) } }
                            ?.take(3)?.let { suggestions.addAll(it) }
                    }
                    if (suggestions.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_also), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterVertically))
                        suggestions.toList().forEach { s ->
                            FilterChip(selected = false, onClick = { any.add(s); suggestions.remove(s) }, label = { Text("＋ $s") })
                        }
                    }
                }

                Label("LEAVE OUT")
                Chips(none, "Word", danger = true) { t -> t.split(',').map { it.trim().removePrefix("-") }.filter { it.isNotBlank() && it !in none }.forEach { none.add(it) } }

                if (kind == SavedSearches.Kind.GoogleNews && start.edition != null) {
                    Label("WHERE")
                    val choices = GoogleNews.Edition.entries.filter { it.region == start.edition.region }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        choices.forEach { e ->
                            val on = e in editions
                            FilterChip(
                                selected = on,
                                onClick = { if (on) { if (editions.size > 1) editions.remove(e) } else editions.add(e) },
                                label = { Text(e.label) },
                            )
                        }
                    }
                    if (editions.size > 1) Hint("Each extra place becomes a search of its own beside this one.")
                }

                if (kind == SavedSearches.Kind.GoogleNews || kind == SavedSearches.Kind.YouTube) {
                    Label("ONLY RECENT")
                    val opts = if (kind == SavedSearches.Kind.GoogleNews) listOf(0, 7, 1) else listOf(0, 7, 30)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        opts.forEach { d -> FilterChip(selected = days == d, onClick = { days = d }, label = { Text(SavedSearches.daysLabel(d)) }) }
                    }
                }

                if (kind == SavedSearches.Kind.Research) {
                    Hint("All the words of one entry must be there; put an entry in \"quotes\" to look for it as a phrase.")
                    Label("FROM")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(true, false).forEach { p -> FilterChip(selected = preprints == p, onClick = { preprints = p }, label = { Text(SavedSearches.researchWhere(p)) }) }
                    }
                    if (preprints) Hint("Preprints have not been peer reviewed; each is marked as one.")
                }

                if (kind == SavedSearches.Kind.GoogleNews) {
                    var preview by remember { mutableStateOf<List<Places.Story>?>(null) }
                    val url = SavedSearches.addressOf(spec, feeds.first().url)
                    LaunchedEffect(url) {
                        preview = null
                        if (spec.any.isEmpty()) return@LaunchedEffect
                        delay(700)
                        preview = runCatching { Places.stories(url) }.getOrDefault(emptyList())
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp)) {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_preview), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        Text(preview?.let { "${it.size} stories now" } ?: "Looking…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    preview?.take(2)?.forEach { s ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Column(Modifier.padding(10.dp)) {
                                Text(s.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (s.source.isNotBlank()) Text(s.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Hint("Stories already in it stay, read marks too.")
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = canSave,
                        shape = ledeButtonShape(),
                        onClick = {
                            saving = true
                            // Lede (audit, 26 Dec, F93): the save goes on when the box is closed meanwhile: a topic folder's
                            // searches are saved one after another, and Cancel or Back left the first ones changed and the rest not.
                            val save = context.goesOn {
                                runCatching {
                                    feeds.forEachIndexed { i, f ->
                                        val own = SavedSearches.parse(f.url) ?: return@forEachIndexed
                                        // In a topic folder each search keeps its own place; only the first follows the Where chips.
                                        val s = if (topicGroup != null) own.copy(any = spec.any, none = spec.none, days = spec.days, edition = if (i == 0) spec.edition else own.edition) else spec
                                        SavedSearches.save(context, f, s, if (i == 0) editions.drop(1) else emptyList())
                                    }
                                    if (topicGroup != null) TopicFolders.of(context, topicGroup)?.let { TopicFolders.add(context, it.copy(words = spec.any, leaveOut = spec.none)) }
                                }.fold({ "Search saved · refreshing it" }, { "Couldn't save: " + (it.message ?: "error") })
                            }
                            scope.launch {
                                save.join()
                                saving = false
                                onDismiss()
                            }
                        },
                    ) { Text(if (saving) "Saving…" else "Save") }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))

/** Chips with ✕, and "＋ Word" that opens a small box. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(items: MutableList<String>, addLabel: String, danger: Boolean, onAdd: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.toList().forEach { w ->
            InputChip(
                selected = !danger,
                onClick = { items.remove(w) },
                label = { Text(if (addLabel == "Channel") "@$w" else w, color = if (danger) MaterialTheme.colorScheme.error else Color.Unspecified) },
                trailingIcon = { Icon(Icons.Outlined.Close, "Remove $w", Modifier.size(16.dp)) },
            )
        }
        if (!adding) FilterChip(selected = false, onClick = { adding = true }, label = { Text("＋ $addLabel") })
    }
    if (adding) {
        fun done() { if (text.isNotBlank()) onAdd(text.trim()); text = ""; adding = false }
        OutlinedTextField(
            value = text, onValueChange = { text = it }, singleLine = true,
            placeholder = { Text(if (addLabel == "Channel") "@name or t.me link" else "Commas between several") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { done() }),
            trailingIcon = { TextButton(onClick = { done() }, shape = ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add)) } },
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
    }
}

/** "Saved searches · N" under the Add feeds grid; nothing when there are none. */
@Composable
fun SavedSearchesLine() {
    val context = LocalContext.current
    val groups by remember { runCatching { SavedSearches.service(context).pullFeeds() }.getOrDefault(emptyFlow()) }.collectAsState(initial = emptyList())
    val list = groups.flatMap { g -> g.feeds.mapNotNull { f -> SavedSearches.parse(f.url)?.let { Triple(f, it, g.group.name) } } }
    if (list.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Surface(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.ManageSearch, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_saved_searches), style = MaterialTheme.typography.titleSmall)
                Text("${list.size} · change their words, pause them", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (open) SavedSearchesList(list) { open = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedSearchesList(list: List<Triple<Feed, SavedSearches.Spec, String>>, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<Pair<Feed, SavedSearches.Spec>?>(null) }
    val pv = Paused.version
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
                Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_saved_searches), style = MaterialTheme.typography.headlineSmall)
                }
                Text(
                    "${list.size} " + (if (list.size == 1) "search" else "searches") + " · they bring in new stories at every refresh. Tap one to edit; hold it to pause or resume.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                list.forEach { (f, s, folder) ->
                    val paused = Paused.isPaused(f.id)
                    val needsKey = s.kind == SavedSearches.Kind.Reddit && RedditKey.needsKey
                    Row(
                        Modifier.fillMaxWidth()
                            .combinedClickable(onClick = { editing = f to s }, onLongClick = { Paused.set(f.id, !paused) })
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(s.kind.colour.copy(alpha = if (paused) 0.4f else 1f)), contentAlignment = Alignment.Center) {
                            Text(s.kind.letter, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (paused) 0.55f else 1f))
                            Text(
                                listOfNotNull(
                                    s.kind.label,
                                    s.where.takeIf { it.isNotBlank() },
                                    folder.takeIf { it.isNotBlank() }?.let { "in $it" },
                                    "paused".takeIf { paused },
                                    "not refreshing: needs your key".takeIf { needsKey && !paused },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (needsKey && !paused) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (paused) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_paused), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    editing?.let { (f, s) -> EditSearchDialog(listOf(f), s, topicGroup = null) { editing = null } }
}
