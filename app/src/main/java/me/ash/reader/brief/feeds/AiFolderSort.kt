package me.ash.reader.brief.feeds

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.data.BriefArticleDao
import me.ash.reader.brief.feeds.add.FeedCatalogue
import me.ash.reader.brief.feeds.add.FollowAliases
import me.ash.reader.brief.feeds.add.FollowKey
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.service.AccountService
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.di.ApplicationScope
import me.ash.reader.ui.ext.getDefaultGroupId
import me.ash.reader.brief.backup.ledePrefs
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Lede (owner, 10 Dec): AI sorts feeds into folders. Nothing moves without the review sheet
 * (AiFolderSortUi.kt), except feeds added later when the owner turns on "File new feeds by themselves".
 *
 * How a folder is picked for a feed, cheapest first:
 * 1. Lede's own catalogue: a feed followed from Add feeds already has a topic (no AI, works offline).
 * 2. The AI the app already uses (GemmaSummarizer: the on-device model, or the online provider when it is
 *    on), given the feed's name, site and newest headlines plus the existing folder names, so it prefers
 *    those and only names a few new ones. A feed it can't place is "not sure" and stays where it is.
 *
 * Moves go through the account's repository (addGroup / moveFeed), the same calls as moving a feed by hand,
 * so services with server-side folders get the change too. Fever accounts can't move feeds
 * ([available] is false there). No database change: the two switches live in prefs "lede_ai_folder_sort".
 */
@Singleton
class AiFolderSorter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val appScope: CoroutineScope,
    private val ai: GemmaSummarizer,
    private val rssService: RssService,
    private val accountService: AccountService,
    private val briefArticleDao: BriefArticleDao,
) {
    enum class Scope { Unsorted, All }

    enum class Source { Catalogue, Ai }

    /** One feed and where it would go. [folder] null: not sure, it stays where it is. */
    data class Pick(
        val feed: Feed,
        val currentGroupId: String,
        val folder: String?,
        val source: Source?,
        /** A few of the headlines the AI was shown (or the catalogue topic), to say why. */
        val why: String,
    )

    /** What one Move did, so Put back can undo it. */
    data class Moved(val moves: List<Pair<Feed, String>>, val createdGroupIds: List<String>, val folders: Int)

    private val prefs get() = context.ledePrefs("lede_ai_folder_sort")

    /** Whether this account can move feeds between folders (not Fever). */
    fun available(): Boolean = runCatching { rssService.get().moveSubscription }.getOrDefault(false)

    /** Whether an AI is set up (on-device model imported or an online provider on). Without it only catalogue feeds are sorted. */
    fun aiReady(): Boolean = runCatching { ai.canGenerate() }.getOrDefault(false)

    /** "File new feeds by themselves": offered after the first sort, off by default. */
    var autoFile: Boolean
        get() = prefs.getBoolean("auto_file", false)
        set(value) = prefs.edit().putBoolean("auto_file", value).apply()

    var sortedOnce: Boolean
        get() = prefs.getBoolean("sorted_once", false)
        set(value) = prefs.edit().putBoolean("sorted_once", value).apply()

    /** The names of the folders (not the main one), for the review sheet's "your folder" and Change. */
    suspend fun folderNames(): List<String> = withContext(Dispatchers.IO) {
        val defaultId = defaultGroupId()
        // An empty folder (its last feed unfollowed) isn't offered: it would only steer the AI.
        rssService.get().queryAllGroupWithFeeds().filter { it.group.id != defaultId && it.feeds.isNotEmpty() }.map { it.group.name }
    }

    fun defaultGroupId(): String = accountService.getCurrentAccountId().getDefaultGroupId()

    /**
     * Suggests a folder for each feed in [scope]. [progress] gets (done, total) as feeds are read.
     * Feeds whose suggestion is the folder they are already in are left out.
     */
    suspend fun suggest(scope: Scope, progress: (Int, Int) -> Unit = { _, _ -> }): List<Pick> = withContext(Dispatchers.IO) {
        val all = rssService.get().queryAllGroupWithFeeds()
        val defaultId = defaultGroupId()
        // Empty folders are left out, so the AI isn't steered towards a folder with nothing in it.
        val folders = all.filter { it.group.id != defaultId && it.feeds.isNotEmpty() }.map { it.group }
        val feeds = all.flatMap { it.feeds }
            .filter { !it.url.startsWith("briefyou://") } // Saved Articles stays where it is
            .filter { scope == Scope.All || it.groupId == defaultId }
        if (feeds.isEmpty()) return@withContext emptyList()

        val picks = LinkedHashMap<String, Pick>()
        // 1. The catalogue.
        val topics = catalogueTopics()
        feeds.forEach { f ->
            val cat = topics[FollowKey.of(f.url)] ?: return@forEach
            val title = context.getString(cat.title)
            picks[f.id] = Pick(f, f.groupId, matchFolder(title, folders) ?: title, Source.Catalogue, "Lede's catalogue: $title")
        }
        progress(picks.size, feeds.size)

        // 2. The AI, in batches (the on-device model takes a short prompt; online providers take more).
        val rest = feeds.filter { it.id !in picks }
        if (rest.isNotEmpty() && aiReady()) {
            val batch = if (ai.online.active()) 25 else 6
            val known = (folders.map { it.name } + picks.values.mapNotNull { it.folder }).distinct().toMutableList()
            rest.chunked(batch).forEach { chunk ->
                val lines = chunk.map { f -> f to headlines(f) }
                val answer = runCatching { ai.folderSuggestions(SYSTEM, prompt(known, lines)).lastOrNull() }.getOrNull().orEmpty()
                val byNumber = parse(answer)
                lines.forEachIndexed { i, (f, heads) ->
                    // The main folder's own name means "no folder": treat it as not sure.
                    val raw = byNumber[i + 1]?.takeUnless { n -> all.any { it.group.id == defaultId && it.group.name.equals(n, true) } }
                    val name = raw?.let { matchFolder(it, folders) ?: known.firstOrNull { k -> k.equals(it, true) } ?: it }
                    if (name != null && known.none { it.equals(name, true) }) known += name
                    picks[f.id] = Pick(f, f.groupId, name, if (name != null) Source.Ai else null, heads.take(3).joinToString(" · ").ifBlank { f.url.hostOnly() })
                }
                progress(picks.size, feeds.size)
            }
        }
        rest.filter { it.id !in picks }.forEach { picks[it.id] = Pick(it, it.groupId, null, null, it.url.hostOnly()) }

        // Already in the right folder: nothing to do.
        val nameOf = all.associate { it.group.id to it.group.name }
        picks.values.filter { p -> p.folder == null || !p.folder.equals(nameOf[p.currentGroupId], true) }
    }

    /**
     * Moves each pick (with a folder) into it, making folders that don't exist yet. Returns what was done, for Put back.
     */
    suspend fun apply(picks: List<Pick>): Moved = withContext(Dispatchers.IO) {
        val repo = rssService.get()
        val groups = repo.queryAllGroupWithFeeds().map { it.group }
        val created = mutableListOf<String>()
        val moves = mutableListOf<Pair<Feed, String>>()
        val byFolder = picks.filter { it.folder != null }.groupBy { it.folder!!.trim() }
        byFolder.forEach { (name, list) ->
            val gid = groups.firstOrNull { it.name.equals(name, true) }?.id
                ?: repo.addGroup(list.first().feed, name).also { created += it }
            list.forEach { p ->
                if (p.feed.groupId == gid) return@forEach
                runCatching { repo.moveFeed(p.feed.groupId, p.feed.copy(groupId = gid)) }
                    .onSuccess { moves += p.feed.copy(groupId = gid) to p.feed.groupId }
            }
        }
        sortedOnce = true
        if (created.isNotEmpty()) madeFolders = madeFolders + created
        Moved(moves, created, byFolder.size)
    }

    /** Lede (owner, 14 Dec): ids of the folders the AI sort or auto-filing made, so they can go once empty. */
    private var madeFolders: Set<String>
        get() = prefs.getStringSet("made_folders", emptySet()).orEmpty()
        set(value) = prefs.edit().putStringSet("made_folders", value.toSet()).apply()

    /**
     * Lede (owner, 14 Dec): removes folders the AI made that have no feeds left (their last feed was
     * unfollowed or moved out). Only an empty folder, never the main one; a folder made by hand is never touched.
     */
    fun tidyMadeFolders() {
        val ids = madeFolders
        if (ids.isEmpty()) return
        appScope.launch(Dispatchers.IO) {
            runCatching {
                val repo = rssService.get()
                val all = repo.queryAllGroupWithFeeds()
                val defaultId = defaultGroupId()
                val keep = ids.filter { id ->
                    val g = all.firstOrNull { it.group.id == id } ?: return@filter false
                    if (g.feeds.isEmpty() && id != defaultId) { runCatching { repo.deleteGroup(g.group) }.isFailure } else true
                }
                madeFolders = keep.toSet()
            }
        }
    }

    /** Put back: every feed to the folder it came from; folders this move made are removed once empty. */
    suspend fun undo(moved: Moved) = withContext(Dispatchers.IO) {
        val repo = rssService.get()
        moved.moves.forEach { (now, from) -> runCatching { repo.moveFeed(now.groupId, now.copy(groupId = from)) } }
        val after = repo.queryAllGroupWithFeeds()
        moved.createdGroupIds.forEach { id ->
            // Only an empty folder: deleting a folder also deletes the feeds in it.
            val g = after.firstOrNull { it.group.id == id } ?: return@forEach
            if (g.feeds.isEmpty()) runCatching { repo.deleteGroup(g.group) }
        }
    }

    /**
     * After a feed is followed into the default folder: with "File new feeds by themselves" on, files it
     * where it belongs and tells [say] where. Off, or not sure: nothing happens.
     */
    fun afterFollow(feedUrl: String, targetGroupId: String?, say: (String) -> Unit) {
        if (!autoFile || !available() || targetGroupId != defaultGroupId()) return
        appScope.launch {
            runCatching {
                kotlinx.coroutines.delay(1_500) // the new feed's first articles, for its headlines
                val key = FollowKey.of(feedUrl)
                val picks = suggest(Scope.Unsorted).filter { FollowKey.of(it.feed.url) == key && it.folder != null }
                if (picks.isEmpty()) return@launch
                apply(picks)
                withContext(Dispatchers.Main) { say("Filed ${picks.first().feed.label()} in ${picks.first().folder}") }
            }
        }
    }

    // ---- helpers ----

    private fun catalogueTopics(): Map<String, FeedCatalogue.Category> {
        val out = HashMap<String, FeedCatalogue.Category>()
        val entries = runCatching { FeedCatalogue.all(context) }.getOrDefault(emptyList())
            .filter { it.category != FeedCatalogue.Category.Languages } // a language is no subject: leave those to the AI
        val byKey = entries.associateBy { FollowKey.of(it.url) }
        byKey.forEach { (k, e) -> out[k] = e.category }
        // A YouTube @handle and the like follow under another address.
        runCatching { FollowAliases.all(context) }.getOrDefault(emptyMap()).forEach { (entryKey, feedUrl) ->
            byKey[entryKey]?.let { out[FollowKey.of(feedUrl)] = it.category }
        }
        return out
    }

    /** An existing folder for [name]: the same name, or one whose name contains it as a word ("World" → "World news"). */
    private fun matchFolder(name: String, folders: List<Group>): String? {
        val n = name.trim().lowercase()
        folders.firstOrNull { it.name.trim().lowercase() == n }?.let { return it.name }
        return folders.firstOrNull { g -> g.name.lowercase().split(' ', '&', ',', '/').any { it.trim() == n } }?.name
    }

    private suspend fun headlines(feed: Feed): List<String> =
        runCatching {
            briefArticleDao.queryForGistByFeedId(feed.accountId, feed.id, unreadOnly = false, starredOnly = false, limit = 8)
                .map { it.article.title.trim().take(110) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())

    private fun prompt(folders: List<String>, feeds: List<Pair<Feed, List<String>>>): String = buildString {
        append("Existing folders: ").append(if (folders.isEmpty()) "(none yet)" else folders.joinToString(", ")).append('\n')
        append("Feeds:\n")
        feeds.forEachIndexed { i, (f, heads) ->
            append(i + 1).append(". ").append(f.label().take(80)).append(" (").append(f.url.hostOnly()).append(")\n")
            if (heads.isNotEmpty()) append("   Headlines: ").append(heads.joinToString("; ")).append('\n')
        }
    }

    private fun String.hostOnly(): String =
        removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/')

    companion object {
        private val SYSTEM =
            "You sort a person's RSS feeds into folders for a news reader app. The user lists their existing " +
                "folders, then numbered feeds, each with its name, web site and recent headlines. Choose one folder " +
                "for every feed. Use an existing folder whenever it fits. If none fits, name a new folder: a short, " +
                "common subject of one to three words in Title Case, such as Science, Medicine, Technology, Football " +
                "or Food. Reuse the same new name for feeds on the same subject and keep new folders few. If you " +
                "cannot tell what a feed is about, write ? for it. Reply with exactly one line per feed in the form " +
                "number: folder, in order, and nothing else."

        /** "3: Science" → 3 to "Science"; "?" and empty answers are left out. */
        internal fun parse(answer: String): Map<Int, String> {
            val line = Regex("""^\s*[*\-]?\s*(\d{1,3})\s*[:.)\-–]\s*(.+?)\s*$""")
            return answer.lines().mapNotNull { l ->
                val m = line.find(l) ?: return@mapNotNull null
                val name = m.groupValues[2].trim().trim('*', '"', '\'', '`', '.', ' ').take(30).trim()
                if (name.isEmpty() || name == "?" || name.equals("unknown", true) || name.equals("none", true)) null
                else m.groupValues[1].toInt() to name
            }.toMap()
        }
    }
}

/** A feed's name, or its site (danluu.com) when the feed has no title of its own. */
fun Feed.label(): String =
    name.ifBlank { url.removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/') }

/** For places that aren't screens with a view model (Add feeds' follow, the Feeds page card). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AiFolderSortEntryPoint {
    fun aiFolderSorter(): AiFolderSorter
}

fun aiFolderSorter(context: Context): AiFolderSorter =
    EntryPointAccessors.fromApplication(context.applicationContext, AiFolderSortEntryPoint::class.java).aiFolderSorter()
