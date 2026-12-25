package me.ash.reader.brief.ai

import me.ash.reader.brief.ui.plainMessage
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Headphones
import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import dagger.hilt.android.EntryPointAccessors
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.ui.ext.showToast
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.ui.text.TextStyle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.PageWindowBars
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch

/** Lede: Learn a language. The chosen language and level, and the saved words. */
object LearnPrefs {
    private const val PREFS = "lede_learn"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_LEVEL = "level"
    private const val KEY_ENGLISH = "show_english"
    private const val KEY_WORDS = "words"

    val LEVELS = listOf("Beginner", "Intermediate", "Advanced")

    private fun prefs(c: Context) = c.ledePrefs(PREFS)

    fun language(c: Context): String = prefs(c).getString(KEY_LANGUAGE, null) ?: "es"
    fun setLanguage(c: Context, tag: String) = prefs(c).edit { putString(KEY_LANGUAGE, tag) }
    fun level(c: Context): Int = prefs(c).getInt(KEY_LEVEL, 0).coerceIn(0, 2)
    fun setLevel(c: Context, level: Int) = prefs(c).edit { putInt(KEY_LEVEL, level) }
    fun showEnglish(c: Context): Boolean = prefs(c).getBoolean(KEY_ENGLISH, true)
    fun setShowEnglish(c: Context, on: Boolean) = prefs(c).edit { putBoolean(KEY_ENGLISH, on) }

    fun words(c: Context): List<SavedWord> =
        runCatching {
            val a = JSONArray(prefs(c).getString(KEY_WORDS, "[]"))
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                SavedWord(o.getString("w"), o.optString("m"), o.optString("l", "es"), o.optString("s"), o.optString("a"), o.optLong("t"))
            }
        }.getOrDefault(emptyList())

    private fun write(c: Context, list: List<SavedWord>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("w", it.word).put("m", it.meaning).put("l", it.language).put("s", it.sentence).put("a", it.article).put("t", it.time))
        }
        prefs(c).edit { putString(KEY_WORDS, a.toString()) }
    }

    fun save(c: Context, word: SavedWord) =
        write(c, listOf(word) + words(c).filterNot { it.word.equals(word.word, true) && it.language == word.language })

    fun remove(c: Context, word: SavedWord) =
        write(c, words(c).filterNot { it.word.equals(word.word, true) && it.language == word.language })
}

data class SavedWord(
    val word: String,
    val meaning: String,
    val language: String,
    val sentence: String,
    val article: String,
    val time: Long,
)

/** Speaks in the language being learnt, with its own speech engine connection (separate from Read aloud). */
class LearnSpeaker(private val context: Context) {
    private var ready = false
    private val pending = mutableListOf<Pair<String, String>>()
    private val tts: TextToSpeech =
        TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) pending.forEach { (t, l) -> speak(t, l, queue = true) }
            pending.clear()
        }

    var slow = false

    fun speak(text: String, tag: String, queue: Boolean = false) {
        if (!ready) {
            pending += text to tag
            return
        }
        val result = tts.setLanguage(Locale.forLanguageTag(tag))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            context.showToast(
                "Your speech engine has no ${LedeLanguages.englishName(tag)} voice. Add it in the engine's settings (for Google: Speech Recognition & Synthesis)."
            )
            return
        }
        tts.setSpeechRate(if (slow) 0.8f else 1f)
        tts.speak(text, if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, "lede-learn-${text.hashCode()}")
    }

    fun stop() = tts.stop()

    val speaking: Boolean get() = ready && tts.isSpeaking

    fun shutdown() = tts.shutdown()
}

/** One paragraph: the English it came from and the learner's version, filled in as the AI writes. */
@Stable
class LearnParagraph(val english: String) {
    var learnt by mutableStateOf("")
}

/** The article rewritten in the language being learnt, at the chosen level. */
@Stable
class LearnSession {
    enum class Status { Idle, Running, Done, Failed }

    var status by mutableStateOf(Status.Idle)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var title by mutableStateOf("")
        private set
    val paragraphs = mutableStateListOf<LearnParagraph>()
    var done by mutableIntStateOf(0)
        private set
    private var job: Job? = null

    fun stop() {
        job?.cancel()
        if (status == Status.Running) status = if (done > 0) Status.Done else Status.Idle
    }

    fun start(scope: CoroutineScope, summarizer: GemmaSummarizer, articleTitle: String?, html: String, tag: String, level: Int) {
        job?.cancel()
        paragraphs.clear()
        done = 0
        error = null
        title = ""
        status = Status.Running
        job =
            scope.launch {
                try {
                    val blocks =
                        withContext(Dispatchers.Default) {
                            Jsoup.parseBodyFragment(html).body().select(BLOCKS)
                                .filter { it.select(BLOCKS).size == 1 }
                                .map { it.text().trim() }
                                .filter { it.length >= 25 }
                                .take(MAX_PARAGRAPHS)
                        }
                    val items = buildList {
                        if (!articleTitle.isNullOrBlank()) add(articleTitle)
                        addAll(blocks)
                    }
                    if (items.isEmpty()) {
                        error = "This article has no text to learn from."
                        status = Status.Failed
                        return@launch
                    }
                    val hasTitle = !articleTitle.isNullOrBlank()
                    val body = items.drop(if (hasTitle) 1 else 0)
                    body.forEach { paragraphs += LearnParagraph(it) }
                    // Index 0 is the title (if any); paragraphs follow from 1.
                    val numbered = items.mapIndexed { i, t -> (if (hasTitle) i else i + 1) to t }
                    val batches = mutableListOf<MutableList<Pair<Int, String>>>()
                    var size = 0
                    for (item in numbered) {
                        val limit = if (batches.size <= 1) 500 else 1_400
                        if (batches.isEmpty() || size + item.second.length > limit) {
                            batches += mutableListOf<Pair<Int, String>>()
                            size = 0
                        }
                        batches.last() += item
                        size += item.second.length
                    }
                    val system = systemPrompt(LedeLanguages.englishName(tag), level)
                    val filled = mutableSetOf<Int>()
                    fun apply(out: String, finished: Boolean, allowed: Set<Int>) {
                        val marks = MARKER.findAll(out).toList()
                        for ((k, m) in marks.withIndex()) {
                            val last = k == marks.lastIndex
                            val idx = m.groupValues[1].toIntOrNull() ?: continue
                            if (idx !in allowed) continue
                            val end = if (last) out.length else marks[k + 1].range.first
                            val text = out.substring(m.range.last + 1, end).trim()
                            if (text.isBlank()) continue
                            if (idx == 0) title = text
                            else paragraphs.getOrNull(idx - 1)?.learnt = text
                            if (!last || finished) filled += idx
                        }
                        done = filled.size
                    }
                    for (batch in batches) {
                        val allowed = batch.map { it.first }.toSet()
                        val prompt = batch.joinToString("\n") { "[${it.first}] ${it.second}" }
                        var out = ""
                        summarizer.answer(system, prompt).collect {
                            out = it
                            apply(out, finished = false, allowed)
                        }
                        apply(out, finished = true, allowed)
                    }
                    status = if (filled.isEmpty()) Status.Failed else Status.Done
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    error = e.plainMessage(e.javaClass.simpleName)
                    status = Status.Failed
                }
            }
    }

    companion object {
        private const val BLOCKS = "p, h2, h3, h4, li, blockquote, figcaption"
        private const val MAX_PARAGRAPHS = 14
        private val MARKER = Regex("""(?m)^\s*\[(\d+)]\s*""")

        fun systemPrompt(language: String, level: Int): String {
            val rule =
                when (level) {
                    0 -> "The reader is a beginner: use short, simple sentences (under 12 words each), the most common words and mostly the present tense. You may leave out minor details, but keep the facts right."
                    1 -> "The reader is at an intermediate level: use clear everyday language with simple past and future tenses, and keep the main details."
                    else -> "The reader is advanced: translate faithfully and naturally, as a native news writer would."
                }
            return "You help an English speaker learn $language by reading the news. The user sends " +
                "paragraphs, each starting with a number in square brackets. Rewrite every paragraph in " +
                "$language and reply with the same numbers in square brackets, one paragraph after each " +
                "number, in the same order. $rule Keep names and numbers accurate. Reply only with the " +
                "numbered paragraphs, with no notes or English."
        }

        fun wordPrompt(language: String): String =
            "You are a friendly $language tutor for an English speaker. The user gives a $language word " +
                "and the sentence it came from. Reply in English in exactly this form, three lines:\n" +
                "Meaning: <the meaning here, a few words>\n" +
                "Grammar: <word type; for a verb, its infinitive and tense; for a noun, its gender if the language has one>\n" +
                "Example: <a short, simple $language sentence using the word> = <its English>"
    }
}

/** The word under [offset] in [text], with where it starts, or null on a space or a mark. */
private fun wordAt(text: String, offset: Int): String? {
    if (text.isEmpty()) return null
    val o = offset.coerceIn(0, text.length - 1)
    fun part(c: Char) = c.isLetterOrDigit() || c == '\'' || c == '’' || c == '-' || Character.getType(c) == Character.NON_SPACING_MARK.toInt() || Character.getType(c) == Character.COMBINING_SPACING_MARK.toInt()
    if (!part(text[o])) return null
    var s = o
    var e = o
    while (s > 0 && part(text[s - 1])) s--
    while (e < text.length - 1 && part(text[e + 1])) e++
    return text.substring(s, e + 1).trim('\'', '’', '-').takeIf { it.isNotBlank() }
}

/** The sentence around [word] in [text], for the meaning to fit how it is used. */
private fun sentenceWith(text: String, word: String): String =
    text.split(Regex("(?<=[.!?।])\\s+")).firstOrNull { it.contains(word) }?.trim() ?: text.take(200)

/** Text whose words can be tapped; saved words are underlined. */
@Composable
private fun TappableText(
    text: String,
    saved: Set<String>,
    style: TextStyle,
    onWord: (String) -> Unit,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val accent = MaterialTheme.colorScheme.primary
    val annotated: AnnotatedString =
        remember(text, saved, accent) {
            buildAnnotatedString {
                append(text)
                if (saved.isNotEmpty()) {
                    Regex("[\\p{L}\\p{M}'’-]+").findAll(text).forEach { m ->
                        if (m.value.lowercase() in saved) {
                            addStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline), m.range.first, m.range.last + 1)
                        }
                    }
                }
            }
        }
    Text(
        text = annotated,
        style = style,
        onTextLayout = { layout = it },
        modifier =
            Modifier.pointerInput(text) {
                detectTapGestures { pos ->
                    val l = layout ?: return@detectTapGestures
                    wordAt(text, l.getOffsetForPosition(pos))?.let(onWord)
                }
            },
    )
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface LearnDependencies {
    fun summarizer(): GemmaSummarizer
}

/**
 * Lede: Learn a language from the article you are reading (article ⋮ → Learn a language). The AI
 * rewrites it in Spanish, Portuguese, French, German or Hindi at your level, with the English under
 * each paragraph (two columns on a wide screen). Tap a word for its meaning and sound, save it,
 * and listen to a paragraph or the whole piece.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(articleTitle: String?, html: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val summarizer = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, LearnDependencies::class.java).summarizer()
    }
    val speaker = remember { LearnSpeaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    val session = remember { LearnSession() }
    var language by remember { mutableStateOf(LearnPrefs.language(context)) }
    var level by remember { mutableIntStateOf(LearnPrefs.level(context)) }
    var showEnglish by remember { mutableStateOf(LearnPrefs.showEnglish(context)) }
    var slow by remember { mutableStateOf(false) }
    var savedTick by remember { mutableIntStateOf(0) }
    val saved = remember(savedTick, language) {
        LearnPrefs.words(context).filter { it.language == language }.map { it.word.lowercase() }.toSet()
    }
    var word by remember { mutableStateOf<Pair<String, String>?>(null) } // word to sentence
    var showSaved by remember { mutableStateOf(false) }
    val canGenerate = remember { summarizer.canGenerate() }

    LaunchedEffect(language, level) {
        if (canGenerate) session.start(scope, summarizer, articleTitle, html, language, level)
    }
    LaunchedEffect(slow) { speaker.slow = slow }

    Dialog(
        onDismissRequest = { session.stop(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        PageWindowBars()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                // Top bar
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { session.stop(); onDismiss() }) { Icon(Icons.Outlined.Close, "Close") }
                    Text(
                        if (showSaved) "Saved words" else "Learn " + LedeLanguages.englishName(language),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showSaved = !showSaved }) {
                        Icon(if (showSaved) Icons.Outlined.School else Icons.Outlined.Bookmarks, if (showSaved) "Back to the article" else "Saved words")
                    }
                }
                if (showSaved) {
                    SavedWordsList(speaker = speaker, modifier = Modifier.weight(1f), onChange = { savedTick++ })
                    return@Column
                }
                // Language and level
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LedeLanguages.LEARNABLE.forEach { tag ->
                        FilterChip(
                            selected = language == tag,
                            onClick = { language = tag; LearnPrefs.setLanguage(context, tag) },
                            label = { Text(LedeLanguages.englishName(tag)) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LearnPrefs.LEVELS.forEachIndexed { i, name ->
                        FilterChip(
                            selected = level == i,
                            onClick = { level = i; LearnPrefs.setLevel(context, i) },
                            label = { Text(name) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_english_under_each_paragraph), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    RYSwitch(activated = showEnglish, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_english_under_each_paragraph), onClick = { showEnglish = !showEnglish; LearnPrefs.setShowEnglish(context, showEnglish) })
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_slower_voice), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    RYSwitch(activated = slow, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_slower_voice), onClick = { slow = !slow })
                }
                Spacer(Modifier.height(8.dp))

                if (!canGenerate) {
                    Text(
                        "Learning uses the AI. Download the on-device model in Settings → AI features, or turn on an online provider there.",
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    return@Column
                }

                val learntCount = session.paragraphs.count { it.learnt.isNotBlank() }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when (session.status) {
                            LearnSession.Status.Running -> "Writing it for you… $learntCount of ${session.paragraphs.size}"
                            LearnSession.Status.Failed -> session.error ?: "The AI's answer couldn't be used. Try again."
                            else -> "Tap any word for its meaning"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (session.status == LearnSession.Status.Failed) {
                        TextButton(onClick = { session.start(scope, summarizer, articleTitle, html, language, level) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_try_again)) }
                    } else if (learntCount > 0) {
                        TextButton(onClick = {
                            if (speaker.speaking) speaker.stop()
                            else {
                                val all = listOf(session.title) + session.paragraphs.map { it.learnt }
                                all.filter { it.isNotBlank() }.forEachIndexed { i, t -> speaker.speak(t, language, queue = i > 0) }
                            }
                        }) {
                            Icon(Icons.Outlined.Headphones, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_listen))
                        }
                    }
                }
                if (session.status == LearnSession.Status.Running) {
                    BriefLinearProgress(
                        progress = { (learntCount.toFloat() / session.paragraphs.size.coerceAtLeast(1)).coerceAtLeast(0.04f) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                BoxWithConstraints(Modifier.weight(1f)) {
                    val wide = maxWidth > 600.dp
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (session.title.isNotBlank() || !articleTitle.isNullOrBlank()) {
                            item {
                                Column {
                                    if (session.title.isNotBlank()) {
                                        TappableText(session.title, saved, MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)) {
                                            word = it to session.title
                                        }
                                    }
                                    if (showEnglish && !articleTitle.isNullOrBlank()) {
                                        Text(articleTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        itemsIndexed(session.paragraphs) { _, p ->
                            ParagraphCard(
                                p = p,
                                wide = wide,
                                showEnglish = showEnglish,
                                saved = saved,
                                onWord = { w -> word = w to p.learnt },
                                onSpeak = { speaker.speak(p.learnt, language) },
                            )
                        }
                        item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
                    }
                }
            }
        }

        word?.let { (w, sentence) ->
            WordSheet(
                word = w,
                sentence = sentence,
                language = language,
                article = articleTitle.orEmpty(),
                summarizer = summarizer,
                speaker = speaker,
                isSaved = w.lowercase() in saved,
                onSavedChange = { savedTick++ },
                onDismiss = { word = null },
            )
        }
    }
}

@Composable
private fun ParagraphCard(
    p: LearnParagraph,
    wide: Boolean,
    showEnglish: Boolean,
    saved: Set<String>,
    onWord: (String) -> Unit,
    onSpeak: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(Corner.Card))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp)
    ) {
        val learnt: @Composable (Modifier) -> Unit = { m ->
            Box(m) {
                if (p.learnt.isBlank()) {
                    Text("…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    TappableText(p.learnt, saved, MaterialTheme.typography.bodyLarge, onWord)
                }
            }
        }
        val english: @Composable (Modifier) -> Unit = { m ->
            Text(p.english, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = m)
        }
        if (wide && showEnglish) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                learnt(Modifier.weight(1f))
                english(Modifier.weight(1f))
            }
        } else {
            learnt(Modifier)
            if (showEnglish) {
                Spacer(Modifier.height(8.dp))
                english(Modifier)
            }
        }
        if (p.learnt.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onSpeak) { Icon(Icons.Outlined.Headphones, "Listen to this paragraph") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordSheet(
    word: String,
    sentence: String,
    language: String,
    article: String,
    summarizer: GemmaSummarizer,
    speaker: LearnSpeaker,
    isSaved: Boolean,
    onSavedChange: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var meaning by remember(word) { mutableStateOf("") }
    var saved by remember(word) { mutableStateOf(isSaved) }
    LaunchedEffect(word) {
        speaker.speak(word, language)
        runCatching {
            summarizer.answer(
                LearnSession.wordPrompt(LedeLanguages.englishName(language)),
                "Word: $word\nSentence: ${sentenceWith(sentence, word)}",
            ).collect { meaning = it }
        }.onFailure { if (it is CancellationException) throw it; meaning = "Couldn't get the meaning: ${it.plainMessage()}" }
    }
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { speaker.speak(word, language) }) { Icon(Icons.Outlined.Headphones, "Say the word") }
                IconButton(onClick = {
                    if (saved) {
                        LearnPrefs.remove(context, SavedWord(word, "", language, "", "", 0))
                    } else {
                        LearnPrefs.save(context, SavedWord(word, meaning.trim(), language, sentenceWith(sentence, word), article, System.currentTimeMillis()))
                        context.showToast("Saved to your words")
                    }
                    saved = !saved
                    onSavedChange()
                }) {
                    Icon(if (saved) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd, if (saved) "Remove from saved words" else "Save word")
                }
            }
            Text(LedeLanguages.englishName(language), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                meaning.ifBlank { "Looking it up…" },
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(16.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_in_the_article), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sentenceWith(sentence, word), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { speaker.speak(sentenceWith(sentence, word), language) }) {
                    Icon(Icons.Outlined.Headphones, "Listen to the sentence")
                }
            }
        }
    }
}

/** The words saved while learning, newest first, by language. Tap to hear one. */
@Composable
fun SavedWordsList(speaker: LearnSpeaker?, modifier: Modifier = Modifier, onChange: () -> Unit = {}) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val words = remember(tick) { LearnPrefs.words(context) }
    var filter by remember { mutableStateOf<String?>(null) }
    val langs = remember(words) { words.map { it.language }.distinct() }
    val shown = words.filter { filter == null || it.language == filter }
    Column(modifier) {
        if (langs.size > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_all)) })
                langs.forEach { l ->
                    FilterChip(selected = filter == l, onClick = { filter = l }, label = { Text(LedeLanguages.englishName(l)) })
                }
            }
        }
        if (shown.isEmpty()) {
            Text(
                "No saved words yet. In Learn a language, tap a word and then the bookmark to keep it here.",
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(shown, key = { _, w -> w.language + w.word }) { _, w ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(enabled = speaker != null) { speaker?.speak(w.word, w.language) }
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(w.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Text(LedeLanguages.englishName(w.language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (w.meaning.isNotBlank()) Text(w.meaning, style = MaterialTheme.typography.bodyMedium)
                        if (w.sentence.isNotBlank()) {
                            Text(w.sentence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { LearnPrefs.remove(context, w); tick++; onChange() }) {
                        Icon(Icons.Outlined.Delete, "Remove ${w.word}")
                    }
                }
            }
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

/** Settings → Languages → Saved words. */
@Composable
fun SavedWordsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { LearnSpeaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    RYScaffold(
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            Column {
                DisplayText(text = "Saved words", desc = "")
                SavedWordsList(speaker = speaker, modifier = Modifier.weight(1f))
            }
        },
    )
}
