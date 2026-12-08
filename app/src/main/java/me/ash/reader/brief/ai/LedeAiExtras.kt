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
enum class SummaryStyle(val label: String, val prompt: String) {
    Normal("Normal", ""),
    Simple(
        "Explain like I'm 5",
        "Explain this article as if to a curious five-year-old: very short sentences, everyday words, one simple comparison. At most 6 sentences. Keep the facts right.",
    ),
    Emoji(
        "Emoji",
        "Summarise this article in 4 to 6 short bullet points, each starting with one fitting emoji. Plain words, facts from the article only.",
    ),
    Bullets(
        "Bullet points",
        "Summarise this article as 5 short bullet points, most important first. One fact per bullet, no introduction.",
    ),
    Poem(
        "Poem",
        "Retell what this article reports as a short rhyming poem of 8 lines. Keep every fact true to the article; invent nothing.",
    ),
    OtherSide(
        "Other side",
        "Give the other side of this story: what would people who disagree with the article's main view or framing say? Use only points the article mentions or that follow plainly from it, in 3 to 5 bullet points. If the article already gives both sides, say so and sum each side up in one line.",
    );

    companion object {
        private const val PREFS = "lede_summary_styles"
        private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** The words sent to the AI for [style]: your edit, else Lede's. */
        fun promptOf(context: Context, style: SummaryStyle): String =
            prefs(context).getString(style.name, null)?.takeIf { it.isNotBlank() } ?: style.prompt

        fun setPrompt(context: Context, style: SummaryStyle, prompt: String?) =
            prefs(context).edit { if (prompt.isNullOrBlank() || prompt.trim() == style.prompt) remove(style.name) else putString(style.name, prompt.trim()) }

        fun edited(context: Context, style: SummaryStyle) = prefs(context).contains(style.name)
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

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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

    fun rewrite(context: Context, scope: kotlinx.coroutines.CoroutineScope, article: ArticleWithFeed) {
        init(context)
        val id = article.article.id
        if (working[id] == true) return
        val summarizer = summarizerOf(context)
        if (!summarizer.canGenerate()) {
            android.widget.Toast.makeText(context, "Set up AI first (Settings → AI).", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        working[id] = true
        scope.launch {
            var latest = ""
            val text = buildString {
                append(article.article.shortDescription)
                article.article.fullContent?.let { append("\n\n").append(it) }
            }.ifBlank { article.article.title }
            summarizer.runAction(PROMPT, article.article.title, text)
                .catch { latest = "" }
                .collect { latest = it }
            working.remove(id)
            val clean = latest.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '“', '”', '*', '#', ' ')
            if (!clean.isNullOrBlank()) {
                titles[id] = clean
                showingOriginal.remove(id)
                prefs(context).edit { putString(id, clean) }
            } else {
                android.widget.Toast.makeText(context, "The AI couldn't rewrite this title.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Lede (owner, 8 Dec, toolbox idea after Pintxos): Plain headlines. With the switch on (Advanced →
    // Reading and AI), titles that look like clickbait are rewritten by themselves as they show in a
    // list, one at a time, quietly (no toasts); the "AI title" mark still shows the original on tap.
    var plain by androidx.compose.runtime.mutableStateOf(false); private set
    private val tried = HashSet<String>()
    private val queue = kotlinx.coroutines.sync.Mutex()
    fun loadPlain(context: Context) { plain = prefs(context).getBoolean("__plain", false) }
    fun setPlain(context: Context, on: Boolean) { plain = on; prefs(context).edit { putBoolean("__plain", on) } }

    private val BAIT = Regex(
        "\\?$|^(this|these|here'?s|why|how|what|you|watch|meet)\\b|you won'?t|will (shock|blow)|can'?t believe|the reason|what happened next|secret|everything you need|number \\d+|\\bthis is\\b|!{1,}$",
        RegexOption.IGNORE_CASE,
    )
    fun looksLikeBait(title: String): Boolean = BAIT.containsMatchIn(title.trim()) || title.count { it.isUpperCase() } > title.length * 0.6 && title.length > 12

    fun auto(context: Context, article: ArticleWithFeed) {
        if (!plain) return
        val id = article.article.id
        if (titles.containsKey(id) || id in tried || !looksLikeBait(article.article.title)) return
        tried += id
        val summarizer = summarizerOf(context)
        if (!summarizer.canGenerate()) return
        kotlinx.coroutines.MainScope().launch {
            queue.withLock {
                working[id] = true
                var latest = ""
                val text = buildString {
                    append(article.article.shortDescription)
                    article.article.fullContent?.let { append("\n\n").append(it) }
                }.ifBlank { article.article.title }
                runCatching { summarizer.runAction(PROMPT, article.article.title, text).catch { latest = "" }.collect { latest = it } }
                working.remove(id)
                val clean = latest.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.trim('"', '“', '”', '*', '#', ' ')
                if (!clean.isNullOrBlank() && clean.length < 160) { titles[id] = clean; prefs(context).edit { putString(id, clean) } }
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

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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
            text = { Text("Use the original title") },
            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Undo, null, modifier = Modifier.size(iconSize)) },
            onClick = { AiTitles.forget(context, id); onItemClick?.invoke() },
        )
    } else {
        DropdownMenuItem(
            text = { Text("Rewrite clickbait title") },
            leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null, modifier = Modifier.size(iconSize)) },
            onClick = {
                AiTitles.rewrite(context, kotlinx.coroutines.MainScope(), articleWithFeed)
                onItemClick?.invoke()
            },
        )
    }
    DropdownMenuItem(
        text = { Text("See fewer on this topic") },
        leadingIcon = { Icon(Icons.Outlined.RemoveCircleOutline, null, modifier = Modifier.size(iconSize)) },
        onClick = {
            FewerTopics.add(context, articleWithFeed.article.title)
            android.widget.Toast.makeText(context, "You'll see fewer stories like this on the Front page and Discover. Undo in Filters.", android.widget.Toast.LENGTH_LONG).show()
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
    androidx.compose.foundation.layout.Column(Modifier.padding(top = 12.dp)) {
        me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Seeing fewer of")
        androidx.compose.material3.Surface(
            color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            androidx.compose.foundation.layout.Column(Modifier.padding(vertical = 8.dp)) {
                all.forEach { (key, title) ->
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                            Text(title, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(key, style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.TextButton(onClick = { FewerTopics.remove(context, key) }) { Text("Undo") }
                    }
                }
                Text(
                    "These stories sink to the bottom of the Front page and Discover. Feed lists are never hidden.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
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
    androidx.compose.material3.Surface(
        onClick = { if (!working) AiTitles.toggleOriginal(articleId) },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = androidx.compose.material3.MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp),
    ) {
        Text(
            when { working -> "Rewriting…"; original -> "Original"; else -> "AI title" },
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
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
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("length", null)
                ?.let { n -> entries.firstOrNull { it.name == n } } ?: Short
        fun set(context: Context, length: SummaryLength) {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString("length", length.name) }
            version++
        }
    }
}
