package me.ash.reader.brief.feeds.add

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.ash.reader.brief.feeds.add.FeedCatalogue.Category
import me.ash.reader.brief.foryou.ForYouFetcher
import me.ash.reader.brief.foryou.GoogleNews

/**
 * Lede (owner, 8 Dec 23:34): Explore topics shows ten cards, and they are the topics most in the
 * news in the world right now, the busiest first.
 *
 * How it is judged, without a server: the app reads Google News' Top stories in three English
 * editions (United States, United Kingdom, India) and its seven sections. Each top story is put
 * under the topics it belongs to: the section Google itself lists it in, or the words in its
 * headline ("rocket", "box office", "chatbot"); a story that fits nothing counts as World news. A
 * story that leads in all three editions counts three times. The topics are ordered by how many top
 * stories they hold; ties go to the topic mentioned more often in the sections' other headlines,
 * then to the fixed order below.
 *
 * Looked up when Add feeds opens (at most once every three hours) and by the daily Wi-Fi refresh;
 * the last answer is kept, and with no answer yet the fixed order is used.
 */
object ExploreTrending {
    const val SHOWN = 10
    private const val FILE = "lede_add_feeds"
    private const val MAX_AGE = 3 * 60 * 60 * 1000L

    /** Every topic that has a drawn cover, in the order used when nothing is known yet. */
    val topics = listOf(
        Category.World, Category.Tech, Category.Sport, Category.Movies, Category.Money, Category.Health, Category.Science,
        Category.Ai, Category.Gaming, Category.Music, Category.Food, Category.Travel, Category.Space, Category.Books,
    )

    /** The topics Google News has a section for. */
    private val sections = mapOf(
        Category.World to GoogleNews.Section.World,
        Category.Money to GoogleNews.Section.Business,
        Category.Tech to GoogleNews.Section.Technology,
        Category.Science to GoogleNews.Section.Science,
        Category.Health to GoogleNews.Section.Health,
        Category.Movies to GoogleNews.Section.Entertainment,
        Category.Sport to GoogleNews.Section.Sports,
    )

    /** Words and phrases in a headline that put it under a topic (whole words, any case). World has none: it is the rest. */
    private val words: Map<Category, List<String>> = mapOf(
        Category.Ai to listOf("ai", "artificial intelligence", "openai", "chatgpt", "chatbot", "chatbots", "nvidia", "deepmind", "anthropic", "machine learning", "agi"),
        Category.Space to listOf("nasa", "spacex", "isro", "esa", "rocket", "astronaut", "astronauts", "moon", "lunar", "mars", "asteroid", "comet", "telescope", "galaxy", "spacecraft", "starship", "space station", "eclipse", "meteor", "black hole", "exoplanet", "artemis"),
        Category.Gaming to listOf("gaming", "video game", "video games", "playstation", "ps5", "xbox", "nintendo", "esports", "gta", "fortnite", "minecraft", "call of duty", "pokemon", "roblox", "game awards"),
        Category.Music to listOf("music", "album", "song", "songs", "singer", "concert", "grammy", "grammys", "spotify", "rapper", "musician", "band", "k pop", "kpop", "billboard", "world tour"),
        Category.Books to listOf("book", "books", "novel", "novelist", "author", "booker", "bestseller", "memoir", "literature", "literary", "library"),
        Category.Food to listOf("food", "restaurant", "restaurants", "recipe", "recipes", "chef", "michelin", "cuisine", "cooking", "coffee", "wine", "dining"),
        Category.Travel to listOf("travel", "tourism", "tourist", "tourists", "airline", "airlines", "flight", "flights", "airport", "airports", "visa", "cruise", "hotel", "hotels", "passport"),
        Category.Movies to listOf("film", "films", "movie", "movies", "box office", "netflix", "trailer", "oscar", "oscars", "bollywood", "hollywood", "tv", "actor", "actress", "disney", "hbo", "emmy", "emmys", "cannes", "streaming"),
        Category.Sport to listOf("football", "soccer", "cricket", "nba", "nfl", "mlb", "nhl", "ufc", "tennis", "olympic", "olympics", "fifa", "world cup", "premier league", "champions league", "ipl", "f1", "formula 1", "grand prix", "golf", "rugby", "boxing", "wimbledon", "test match", "odi", "t20"),
        Category.Money to listOf("stocks", "stock market", "markets", "shares", "inflation", "economy", "sensex", "nifty", "wall street", "nasdaq", "federal reserve", "interest rate", "interest rates", "rbi", "gdp", "tariff", "tariffs", "earnings", "ipo", "bitcoin", "crypto", "rupee", "recession", "budget"),
        Category.Health to listOf("health", "hospital", "hospitals", "vaccine", "vaccines", "virus", "outbreak", "cancer", "disease", "doctors", "medical", "flu", "covid", "measles", "diabetes", "obesity", "nhs", "fda", "surgery"),
        Category.Tech to listOf("tech", "apple", "iphone", "google", "microsoft", "android", "samsung", "smartphone", "software", "cyberattack", "hack", "hackers", "meta", "chip", "chips", "semiconductor", "startup", "tiktok"),
        Category.Science to listOf("scientists", "study finds", "research", "researchers", "physics", "fossil", "fossils", "dinosaur", "climate", "species", "nobel", "quantum", "dna", "archaeologists"),
    )

    private var ready = false
    private var all by mutableStateOf(topics)
    private var checkedAt = 0L
    private val lock = Mutex()

    /** The ten cards to show, the busiest topic first. */
    fun order(context: Context): List<Category> {
        if (!ready) {
            val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val kept = p.getString("explore_order", null)?.split(',')?.mapNotNull { id -> topics.firstOrNull { it.id == id } }.orEmpty()
            all = (kept + topics).distinct() // a topic added since the last look-up joins at the end
            checkedAt = p.getLong("explore_at", 0L)
            ready = true
        }
        return all.take(SHOWN)
    }

    /** Looks again when the last answer is older than three hours (or [force]); keeps the last answer when offline. */
    suspend fun refresh(context: Context, force: Boolean = false) = lock.withLock {
        order(context)
        val now = System.currentTimeMillis()
        if (!force && now - checkedAt in 0 until MAX_AGE) return@withLock
        val (top, bySection) = coroutineScope {
            val tops = listOf(GoogleNews.Edition.UsEnglish, GoogleNews.Edition.UkEnglish, GoogleNews.Edition.IndiaEnglish).map { e ->
                async { ForYouFetcher.fetchUrl(GoogleNews.sectionFeed(GoogleNews.Section.Top, e), "").take(40).map { it.title } }
            }
            val secs = sections.map { (topic, s) ->
                async { topic to ForYouFetcher.fetchUrl(GoogleNews.sectionFeed(s, GoogleNews.Edition.World), "").take(40).map { it.title } }
            }
            tops.awaitAll().flatten() to secs.awaitAll().toMap()
        }
        if (top.size < 10) return@withLock // no connection, or Google answered with nothing: keep what we had
        all = rank(top, bySection)
        checkedAt = now
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            putString("explore_order", all.joinToString(",") { it.id })
            putLong("explore_at", now)
        }
    }

    private fun plain(headline: String) = " " + headline.lowercase().replace(Regex("[^\\p{L}\\p{Nd}]+"), " ").trim() + " "

    private fun byWords(plainHeadline: String): Set<Category> =
        words.filterValues { list -> list.any { plainHeadline.contains(" $it ") } }.keys

    /**
     * The order of all the topics from [top] (top stories' headlines, one entry per edition a story
     * leads in) and [bySection] (each section's headlines). No Android in here, so it can be tested.
     */
    fun rank(top: List<String>, bySection: Map<Category, List<String>>): List<Category> {
        val inSection = bySection.mapValues { (_, list) -> list.map(::plain).toSet() }
        val stories = HashMap<Category, Int>()
        top.forEach { headline ->
            val p = plain(headline)
            val found = inSection.filterValues { p in it }.keys + byWords(p)
            (found.ifEmpty { setOf(Category.World) }).forEach { stories[it] = (stories[it] ?: 0) + 1 }
        }
        // Ties: how often the topic comes up in the other sections' headlines.
        val mentions = HashMap<Category, Int>()
        inSection.forEach { (section, list) ->
            list.forEach { p -> byWords(p).forEach { if (it != section) mentions[it] = (mentions[it] ?: 0) + 1 } }
        }
        return topics.sortedWith(compareByDescending<Category> { stories[it] ?: 0 }.thenByDescending { mentions[it] ?: 0 }.thenBy { topics.indexOf(it) })
    }
}
