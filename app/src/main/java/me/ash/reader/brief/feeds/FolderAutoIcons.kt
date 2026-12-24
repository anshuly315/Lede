package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.lastOrNull
import me.ash.reader.brief.backup.ledePrefs

/**
 * Lede (owner, 21 Dec, tablet sidebar): a folder with no icon of its own wears one picked for its name, so the folded
 * sidebar shows a different icon for each folder instead of the same folder drawing down the strip.
 *
 * The pick comes from [SymbolIcons] (the same set the folder icon picker offers). Common names are matched by word,
 * with no AI; the rest are asked of the AI in one go when it is on. An icon you chose ([GroupIcons]) always wins: the
 * picks are kept apart from yours, in their own file, and never written over your choice.
 */
object FolderAutoIcons {
    private const val PREFS = "folder_auto_icons"

    /** Group id → symbol name, observed by the sidebar. */
    val picks = mutableStateMapOf<String, String>()
    private var loaded = false
    private val asked = mutableSetOf<String>()

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(PREFS)

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        prefs(context).all.forEach { (k, v) -> if (v is String && SymbolIcons.isKnown(SymbolIcons.PREFIX + v)) picks[k] = v }
    }

    /** The drawing for a folder: your own symbol, else the picked one, else null (the caller draws a folder). */
    fun iconFor(groupId: String): ImageVector? =
        SymbolIcons.of(GroupIcons.icons[groupId]) ?: picks[groupId]?.let { SymbolIcons.of(SymbolIcons.PREFIX + it) }

    // Word → symbol. First match in the name wins; words are matched whole, in any case.
    private val WORDS: List<Pair<List<String>, String>> = listOf(
        listOf("health", "medical", "medicine", "wellbeing", "wellness") to "health",
        listOf("fitness", "gym", "running", "workout") to "fitness",
        listOf("ai", "llm", "ml", "robot", "robots") to "smart_toy",
        listOf("tech", "technology", "gadgets", "computing", "computers", "hardware") to "computer",
        listOf("android", "mobile", "phones", "phone", "ios", "apple") to "phone",
        listOf("code", "coding", "dev", "developer", "developers", "programming", "software") to "code",
        listOf("linux", "terminal", "selfhosted", "homelab", "opensource") to "terminal",
        listOf("security", "privacy", "infosec", "cyber") to "security",
        listOf("science", "research", "physics", "chemistry", "biology") to "science",
        listOf("space", "astronomy", "nasa") to "rocket",
        listOf("mind", "psychology", "mental") to "psychology",
        listOf("news", "headlines", "daily", "newspaper", "newspapers") to "newspaper",
        listOf("world", "international", "global", "india", "us", "uk") to "public",
        listOf("politics", "policy", "election", "elections", "government") to "campaign",
        listOf("law", "legal", "court", "courts") to "law",
        listOf("money", "finance", "personal", "investing", "economy", "economics") to "money",
        listOf("business", "startups", "startup", "markets", "market") to "trending_up",
        listOf("stocks", "crypto", "trading") to "candlestick_chart",
        listOf("work", "career", "jobs", "productivity") to "work",
        listOf("education", "school", "learning", "study", "university") to "school",
        listOf("books", "book", "reading", "literature", "writing") to "book",
        listOf("stories", "fiction", "longreads", "longform", "essays", "magazines") to "stories",
        listOf("ideas", "blogs", "blog", "thinking") to "lightbulb",
        listOf("games", "gaming", "game") to "games",
        listOf("movies", "movie", "film", "films", "cinema") to "movie",
        listOf("tv", "television", "shows", "series") to "tv",
        listOf("video", "videos", "youtube", "watch") to "video",
        listOf("music", "songs", "albums") to "music",
        listOf("podcast", "podcasts", "listen", "audio") to "podcast",
        listOf("photo", "photos", "photography", "camera") to "camera",
        listOf("art", "arts", "design", "culture", "creative") to "palette",
        listOf("sport", "sports", "football", "cricket", "soccer", "nba", "f1") to "sport",
        listOf("food", "cooking", "recipes", "recipe", "kitchen", "eating") to "food",
        listOf("travel", "trips", "places") to "travel",
        listOf("outdoors", "hiking", "explore") to "explore",
        listOf("cars", "car", "auto", "autos", "motoring", "ev", "evs") to "car",
        listOf("climate", "environment", "green", "energy") to "eco",
        listOf("nature", "wildlife", "garden", "gardening") to "nature",
        listOf("weather") to "weather",
        listOf("pets", "dogs", "cats", "animals") to "pets",
        listOf("home", "house", "interiors") to "home",
        listOf("diy", "maker", "makers", "crafts") to "diy",
        listOf("fashion", "style", "clothes") to "fashion",
        listOf("shopping", "shop") to "shopping",
        listOf("deals", "offers", "sales") to "deals",
        listOf("newsletters", "newsletter", "mail", "email") to "mail",
        listOf("community", "forums", "forum", "reddit", "social") to "forum",
        listOf("language", "languages", "words", "hindi") to "language",
        listOf("trending", "popular", "top") to "trending_up",
        listOf("saved", "later", "bookmarks") to "bookmark",
        listOf("favourites", "favorites", "faves") to "favorite",
    )

    /** A symbol for [name] by its words, or null. */
    fun byWords(name: String): String? {
        val words = name.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotBlank() }.toSet()
        return WORDS.firstOrNull { (keys, _) -> keys.any { it in words } }?.second
    }

    private fun store(context: Context, groupId: String, symbol: String) {
        picks[groupId] = symbol
        prefs(context).edit().putString(groupId, symbol).apply()
    }

    /**
     * Picks icons for the [folders] (id to name) that have neither your own icon nor a pick yet: by words first, then
     * one AI request for the rest (when the AI is on). Each folder is asked about once per app run.
     */
    suspend fun fill(context: Context, folders: List<Pair<String, String>>) = withContext(Dispatchers.Main) {
        load(context)
        GroupIcons.load(context)
        val open = folders.filter { (id, _) -> GroupIcons.icons[id] == null && picks[id] == null && asked.add(id) }
        if (open.isEmpty()) return@withContext
        val rest = mutableListOf<Pair<String, String>>()
        open.forEach { (id, name) -> byWords(name)?.let { store(context, id, it) } ?: rest.add(id to name) }
        if (rest.isEmpty()) return@withContext
        val ai = runCatching { me.ash.reader.brief.ai.summarizerOf(context) }.getOrNull() ?: return@withContext
        if (!runCatching { ai.canGenerate() }.getOrDefault(false)) return@withContext
        val names = SymbolIcons.all.map { it.first }.filter { it != "folder" }
        val system = "You choose an icon for each folder of an RSS reader. Allowed icon names: ${names.joinToString(", ")}. " +
            "Reply with one line per folder, exactly \"folder name: icon name\", using only the allowed icon names. No other text."
        val answer = runCatching { ai.answer(system, rest.joinToString("\n") { it.second }).lastOrNull() }.getOrNull().orEmpty()
        val byName = rest.associate { it.second.trim().lowercase() to it.first }
        answer.lines().forEach { line ->
            val folder = line.substringBeforeLast(':').trim().trim('-', '*', '"', ' ').lowercase()
            val icon = line.substringAfterLast(':').trim().trim('.', '"', '`', ' ').lowercase()
            val id = byName[folder] ?: return@forEach
            if (icon in names) store(context, id, icon)
        }
    }
}
