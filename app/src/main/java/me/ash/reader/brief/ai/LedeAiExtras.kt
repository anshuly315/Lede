package me.ash.reader.brief.ai

import kotlinx.coroutines.sync.withLock
import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.core.content.edit
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.sync.Mutex
import me.ash.reader.brief.ui.Corner
import me.ash.reader.ui.component.base.Subtitle
import org.jsoup.Jsoup

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface LedeAiDependencies {
    fun summarizer(): GemmaSummarizer
}

internal fun summarizerOf(context: Context): GemmaSummarizer =
    EntryPointAccessors.fromApplication(context.applicationContext, LedeAiDependencies::class.java).summarizer()

/**
 * Lede (from Artifact): summary styles, chips under an article's summary. Artifact's prompts were
 * on its server, so these are Lede's own; each can be edited in Settings → AI actions.
 */
/** [says]: what it gives you, for its row in Settings. */
enum class SummaryStyle(val label: String, val prompt: String, val says: String = "") {
    Normal("Normal", ""),
    Simple(
        "Simple", // Lede (owner, 9 Dec): was "Explain like I'm 5"
        "Explain this article as if to a curious five-year-old: very short sentences, everyday words, one simple comparison. At most 6 sentences. Keep the facts right.",
        "As if told to a five-year-old: short sentences, everyday words",
    ),
    Emoji(
        "Playful", // Lede (owner, 9 Dec): was "Emoji"
        "Summarise this article in 4 to 6 short bullet points, each starting with one fitting emoji. Plain words, facts from the article only.",
        "Four to six short points, each with an emoji",
    ),
    Bullets(
        "Bullet points",
        "Summarise this article as 5 short bullet points, most important first. One fact per bullet, no introduction.",
        "Five short points, the most important first",
    ),
    OtherSide(
        "Other side",
        "Give the other side of this story: what would people who disagree with the article's main view or framing say? Use only points the article mentions or that follow plainly from it, in 3 to 5 bullet points. If the article already gives both sides, say so and sum each side up in one line.",
        "What people who disagree with the article would say",
    );

    companion object {
        private const val PREFS = "lede_summary_styles"
        private fun prefs(c: Context) = c.applicationContext.ledePrefs(PREFS)

        /** The words sent to the AI for [style]: your edit, else Lede's. */
        fun promptOf(context: Context, style: SummaryStyle): String =
            prefs(context).getString(style.name, null)?.takeIf { it.isNotBlank() } ?: style.prompt

        fun setPrompt(context: Context, style: SummaryStyle, prompt: String?) =
            prefs(context).edit { if (prompt.isNullOrBlank() || prompt.trim() == style.prompt) remove(style.name) else putString(style.name, prompt.trim()) }

        fun edited(context: Context, style: SummaryStyle) = prefs(context).contains(style.name)

        /** The line under its name in Settings: what it gives you, or your own words, whole, once you changed them. */
        fun line(context: Context, style: SummaryStyle): String = if (edited(context, style)) promptOf(context, style) else style.says
    }
}

/**
 * Lede (from Artifact): "Rewrite clickbait title". The AI writes a plain title from the article;
 * it replaces the title in lists and on the reading page, marked "AI title" (tap the mark for the
 * original). Kept by article id in prefs `lede_ai_titles`.
 */
object AiTitles {
    private const val PREFS = "lede_ai_titles"
    private val titles: SnapshotStateMap<String, String> = mutableStateMapOf()
    /** Articles whose original title is shown for now (the mark was tapped). */
    val showingOriginal: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    /** Articles being rewritten now. */
    val working: SnapshotStateMap<String, Boolean> = mutableStateMapOf()
    private var ready = false

    const val PROMPT =
        "Rewrite this article's headline as a plain, accurate headline that says what actually happened, without teasing, questions, hype or clickbait. Under 14 words. Use only facts from the article. Reply with the headline only, no quotes."

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(PREFS)

    fun init(context: Context) {
        if (ready) return
        ready = true
        prefs(context).all.forEach { (k, v) -> if (v is String) titles[k] = v }
        loadPlain(context)
    }

    /** The AI title of [articleId], unless its original is being shown. */
    fun get(articleId: String?): String? = articleId?.takeIf { showingOriginal[it] != true }?.let { titles[it] }

    fun has(articleId: String?): Boolean = articleId != null && titles.containsKey(articleId)

    fun toggleOriginal(articleId: String) { showingOriginal[articleId] = showingOriginal[articleId] != true }

    fun forget(context: Context, articleId: String) {
        titles.remove(articleId)
        prefs(context).edit { remove(articleId) }
    }

    // Lede (owner, 21 Dec, mock-up "ai-titles"): AI titles for the app, a folder, a feed or one story. Two prompts kept
    // apart: Plain (a teasing headline says what happened) and Shorter (a long headline is cut to a word limit); a
    // headline that needs both gets both in one request. Replaces "Plain headlines" and "Rewrite clickbait title".
    enum class Kind { Plain, Shorter }
    enum class Mode(val label: String, val desc: String) {
        Off("Off", "Only when you ask (hold a story)"),
        Needs("Only titles that need it", "Teasing ones, and ones longer than the limit"),
        Every("Every title", "Slow on a busy list with an on-device model"),
    }
    const val SHORT_PROMPT =
        "Shorten this article's headline to at most {words} words. Keep who did what and any number that matters. No teasing, no questions. Use only facts from the article. Reply with the headline only, no quotes."
    private const val SETTINGS = "lede_ai_title_settings"
    var mode by androidx.compose.runtime.mutableStateOf(Mode.Off); private set
    var plainOn by androidx.compose.runtime.mutableStateOf(true); private set
    var shortOn by androidx.compose.runtime.mutableStateOf(true); private set
    var words by androidx.compose.runtime.mutableStateOf(14); private set
    var plainPrompt by androidx.compose.runtime.mutableStateOf(PROMPT); private set
    var shortPrompt by androidx.compose.runtime.mutableStateOf(SHORT_PROMPT); private set
    /** A folder's or a feed's own choice ("group:id", "feed:id"): on or off; none means the same as the app. */
    private val scopes = mutableStateMapOf<String, Boolean>()
    /** Changes with every setting, so list rows look again. */
    var stamp by androidx.compose.runtime.mutableStateOf(0); private set
    private val tried = HashSet<String>()
    private val queue = Mutex()

    private fun settings(c: Context) = c.applicationContext.ledePrefs(SETTINGS)
    private fun changed() { tried.clear(); stamp++ }

    fun loadPlain(context: Context) {
        val p = settings(context)
        // The old "Plain headlines" switch becomes "Only titles that need it".
        mode = p.getString("mode", null)?.let { name -> Mode.entries.firstOrNull { it.name == name } }
            ?: if (prefs(context).getBoolean("__plain", false)) Mode.Needs else Mode.Off
        plainOn = p.getBoolean("plainOn", true)
        shortOn = p.getBoolean("shortOn", true)
        words = p.getInt("words", 14)
        plainPrompt = p.getString("plainPrompt", null) ?: PROMPT
        shortPrompt = p.getString("shortPrompt", null) ?: SHORT_PROMPT
        p.all.forEach { (k, v) -> if (v is Boolean && (k.startsWith("feed:") || k.startsWith("group:"))) scopes[k] = v }
    }
    fun pickMode(context: Context, m: Mode) { mode = m; settings(context).edit { putString("mode", m.name) }; changed() }
    fun pickPlainOn(context: Context, on: Boolean) { plainOn = on; settings(context).edit { putBoolean("plainOn", on) }; changed() }
    fun pickShortOn(context: Context, on: Boolean) { shortOn = on; settings(context).edit { putBoolean("shortOn", on) }; changed() }
    fun pickWords(context: Context, n: Int) { words = n; settings(context).edit { putInt("words", n) }; changed() }
    /** [text] null brings Lede's wording back. */
    fun pickPrompt(context: Context, kind: Kind, text: String?) {
        val clean = text?.trim()?.takeIf { it.isNotEmpty() }
        if (kind == Kind.Plain) plainPrompt = clean ?: PROMPT else shortPrompt = clean ?: SHORT_PROMPT
        settings(context).edit { val key = if (kind == Kind.Plain) "plainPrompt" else "shortPrompt"; if (clean == null) remove(key) else putString(key, clean) }
        changed()
    }
    fun scope(key: String): Boolean? = scopes[key]
    /** A folder's or a feed's own choice as its sheet lists it: 0 same as the app, 1 on, 2 off. */
    fun scopePick(own: Boolean?): Int = when (own) { null -> 0; true -> 1; false -> 2 }
    /** The choice kept for pick [i] of that list (none for "same as the app"). */
    fun scopeFor(i: Int): Boolean? = when (i) { 1 -> true; 2 -> false; else -> null }
    fun pickScope(context: Context, key: String, on: Boolean?) {
        if (on == null) { scopes.remove(key); settings(context).edit { remove(key) } } else { scopes[key] = on; settings(context).edit { putBoolean(key, on) } }
        changed()
    }

    private val BAIT = Regex(
        "\\?$|^(this|these|here'?s|why|how|what|you|watch|meet)\\b|you won'?t|will (shock|blow)|can'?t believe|the reason|what happened next|secret|everything you need|number \\d+|\\bthis is\\b|!{1,}$",
        RegexOption.IGNORE_CASE,
    )
    fun looksLikeBait(title: String): Boolean = BAIT.containsMatchIn(title.trim()) || title.count { it.isUpperCase() } > title.length * 0.6 && title.length > 12
    private fun wordCount(title: String): Int = title.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    // The old full-text column: nothing writes it any more, but an article kept from an older version can still
    // have it, and then the new title is checked against that text too.
    @Suppress("DEPRECATION")
    private fun storyText(article: ArticleWithFeed): String = buildString {
        append(article.article.shortDescription)
        article.article.fullContent?.let { append("\n\n").append(it) }
    }
    /** Only a headline (no text to keep the new title true to): nothing is rewritten, as with summaries. */
    private fun headlineOnly(text: String, title: String): Boolean =
        Jsoup.parse(text).text().replace(title, "").trim().length < 120
    private fun promptFor(plain: Boolean, short: Boolean): String =
        listOfNotNull(plainPrompt.takeIf { plain }, shortPrompt.replace("{words}", words.toString()).takeIf { short }).joinToString("\n")

    private suspend fun write(summarizer: GemmaSummarizer, article: ArticleWithFeed, prompt: String, text: String): String? {
        var latest = ""
        runCatching { summarizer.runAction(prompt, article.article.title, text).catch { latest = "" }.collect { latest = it } }
        return latest.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '\u201c', '\u201d', '*', '#', ' ')?.takeIf { it.isNotBlank() && it.length < 160 }
    }

    fun rewrite(context: Context, scope: CoroutineScope, article: ArticleWithFeed, kind: Kind = Kind.Plain) {
        init(context)
        val id = article.article.id
        if (working[id] == true) return
        val summarizer = summarizerOf(context)
        if (!summarizer.canGenerate()) {
            me.ash.reader.brief.motion.ledeToast(context, "Set up AI first (Settings → AI).")
            return
        }
        val text = storyText(article)
        if (headlineOnly(text, article.article.title)) {
            me.ash.reader.brief.motion.ledeToast(context, "This story is only a headline here, so there is nothing to write a title from.")
            return
        }
        working[id] = true
        scope.launch {
            val clean = write(summarizer, article, promptFor(kind == Kind.Plain, kind == Kind.Shorter), text)
            working.remove(id)
            if (clean != null) {
                titles[id] = clean
                showingOriginal.remove(id)
                prefs(context).edit { putString(id, clean) }
            } else {
                me.ash.reader.brief.motion.ledeToast(context, "The AI couldn't rewrite this title.")
            }
        }
    }

    /** As a story shows in a list: rewritten by itself when the app's, its folder's or its feed's choice says so. */
    fun auto(context: Context, article: ArticleWithFeed) {
        val own = scopes["feed:${article.feed.id}"] ?: scopes["group:${article.feed.groupId}"]
        if (own == false || (own == null && mode == Mode.Off)) return
        val id = article.article.id
        if (titles.containsKey(id) || id in tried) return
        val title = article.article.title
        val bait = plainOn && looksLikeBait(title)
        val long = shortOn && wordCount(title) > words
        val every = mode == Mode.Every
        if (!bait && !long && !every) return
        val text = storyText(article)
        if (headlineOnly(text, title)) return
        tried += id
        val summarizer = summarizerOf(context)
        if (!summarizer.canGenerate()) return
        MainScope().launch {
            queue.withLock {
                working[id] = true
                val clean = write(summarizer, article, promptFor(bait || !long, long), text)
                working.remove(id)
                if (clean != null) { titles[id] = clean; prefs(context).edit { putString(id, clean) } }
            }
        }
    }

    /** Titles of articles that are gone. */
    fun sweep(context: Context, exists: Set<String>) {
        init(context)
        val gone = titles.keys.filter { it !in exists }
        if (gone.isEmpty()) return
        gone.forEach { titles.remove(it) }
        prefs(context).edit { gone.forEach { remove(it) } }
    }
}

/**
 * Lede (from Artifact): "See fewer on this topic". The topic is the story's main words (the same
 * matching the Briefing's story groups use); stories sharing them sink to the bottom of the Front
 * page and Discover. Feed lists are never hidden. Undo in Filters. Prefs `lede_fewer`.
 */
object FewerTopics {
    private const val PREFS = "lede_fewer"
    private val topics: SnapshotStateMap<String, String> = mutableStateMapOf() // words key -> the title it came from
    private var ready = false

    private val STOP = setOf(
        "the", "a", "an", "and", "or", "of", "to", "in", "on", "for", "with", "at", "by", "from", "as", "is", "are", "was", "were",
        "be", "has", "have", "had", "it", "its", "this", "that", "after", "over", "into", "about", "new", "says", "say", "said", "will",
        "could", "would", "can", "how", "why", "what", "who", "when", "where", "more", "than", "not", "but", "up", "out", "his", "her",
        "their", "they", "we", "you", "i", "he", "she", "amid", "against", "vs", "us",
    )

    /** The main words of a title (lower case, no small words). */
    fun wordsOf(title: String): Set<String> =
        title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 && it !in STOP }.toSet()

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(PREFS)

    fun init(context: Context) {
        if (ready) return
        ready = true
        prefs(context).all.forEach { (k, v) -> if (v is String) topics[k] = v }
    }

    fun all(): Map<String, String> = topics.toMap()

    fun add(context: Context, title: String) {
        init(context)
        val words = wordsOf(title).sorted().take(6)
        if (words.size < 2) return
        val key = words.joinToString(" ")
        topics[key] = title
        prefs(context).edit { putString(key, title) }
    }

    fun remove(context: Context, key: String) {
        topics.remove(key)
        prefs(context).edit { remove(key) }
    }

    /** Whether [title] is on a topic you see fewer of: it shares half (and at least 2) of a topic's words. */
    fun isFewer(title: String): Boolean {
        if (topics.isEmpty()) return false
        val w = wordsOf(title)
        return topics.keys.any { key ->
            val k = key.split(' ').toSet()
            val shared = k.count { it in w }
            shared >= 2 && shared * 2 >= k.size
        }
    }

    /** [items] with the topics you see fewer of moved to the end (order otherwise kept). */
    fun <T> sink(items: List<T>, title: (T) -> String): List<T> {
        if (topics.isEmpty()) return items
        val (fewer, rest) = items.partition { isFewer(title(it)) }
        return rest + fewer
    }
}

/** Lede: the AI rows of an article's long-press menu in lists (Rewrite clickbait title, See fewer on this topic). */
@Composable
fun LedeAiMenuItems(articleWithFeed: ArticleWithFeed, iconSize: DpSize, onItemClick: (() -> Unit)?) {
    val context = LocalContext.current
    AiTitles.init(context)
    val id = articleWithFeed.article.id
    HorizontalDivider()
    if (AiTitles.has(id)) {
        DropdownMenuItem(
            text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_the_original_title)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Undo, null, modifier = Modifier.size(iconSize)) },
            onClick = { AiTitles.forget(context, id); onItemClick?.invoke() },
        )
    } else {
        // Lede (owner, 21 Dec, mock-up "ai-titles"): the two kinds of rewrite.
        AiTitles.Kind.entries.forEach { kind ->
            DropdownMenuItem(
                text = { Text(if (kind == AiTitles.Kind.Plain) "Rewrite title · plain" else "Rewrite title · shorter") },
                leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null, modifier = Modifier.size(iconSize)) },
                onClick = {
                    AiTitles.rewrite(context, MainScope(), articleWithFeed, kind)
                    onItemClick?.invoke()
                },
            )
        }
    }
    DropdownMenuItem(
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_see_fewer_on_this_topic)) },
        leadingIcon = { Icon(Icons.Outlined.RemoveCircleOutline, null, modifier = Modifier.size(iconSize)) },
        onClick = {
            FewerTopics.add(context, articleWithFeed.article.title)
            me.ash.reader.brief.motion.ledeToast(context, "You'll see fewer stories like this on the Front page and Discover. Undo in Filters.", long = true)
            onItemClick?.invoke()
        },
    )
}

/** Lede: the topics you see fewer of, in Filters, each with Undo. Nothing shows while there are none. */
@Composable
fun FewerTopicsCard() {
    val context = LocalContext.current
    FewerTopics.init(context)
    val all = FewerTopics.all()
    if (all.isEmpty()) return
    Column(Modifier.padding(top = 12.dp)) {
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Seeing fewer of")
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(Corner.Tile),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(Modifier.padding(vertical = 8.dp)) {
                all.forEach { (key, title) ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { FewerTopics.remove(context, key) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_undo)) }
                    }
                }
                Text(
                    "These stories sink to the bottom of the Front page and Discover. Feed lists are never hidden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Lede: the small "AI title" mark beside a rewritten title; a tap shows the original (and back). */
@Composable
fun AiTitleMark(articleId: String) {
    val working = AiTitles.working[articleId] == true
    val original = AiTitles.showingOriginal[articleId] == true
    Surface(
        onClick = { if (!working) AiTitles.toggleOriginal(articleId) },
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp),
    ) {
        Text(
            when { working -> "Rewriting…"; original -> "Original"; else -> "AI title" },
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/**
 * Lede: how long an article summary is. Short (the default): the gist and 3 points. Standard: the
 * gist, 5 points and why it matters. Detailed: the full summary as the AI instructions describe it.
 */
enum class SummaryLength(val label: String, val instruction: String?) {
    Short(
        "Short",
        "Summarise this news article for a busy reader. Write exactly: one line starting with **The gist:** and one sentence, then 3 bullet points of one short sentence each. Facts from the article only. No headings, no other text.",
    ),
    Standard(
        "Standard",
        "Summarise this news article. Write: one line starting with **The gist:** and one or two sentences; then 5 bullet points of one sentence each, most important first; then one line starting with **Why it matters:**. Facts from the article only. No other text.",
    ),
    Detailed("Detailed", null);

    companion object {
        private const val PREFS = "lede_summary_length"
        var version by androidx.compose.runtime.mutableIntStateOf(0)
            private set
        fun current(context: Context): SummaryLength =
            context.applicationContext.ledePrefs(PREFS).getString("length", null)
                ?.let { n -> entries.firstOrNull { it.name == n } } ?: Short
        fun set(context: Context, length: SummaryLength) {
            context.applicationContext.ledePrefs(PREFS).edit { putString("length", length.name) }
            version++
        }
    }
}
