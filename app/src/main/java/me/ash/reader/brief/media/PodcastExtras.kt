package me.ash.reader.brief.media

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rometools.rome.feed.synd.SyndEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.brief.ui.BriefLoading
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs
import java.net.HttpURLConnection
import java.net.URL
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.motion.SkeletonLines
import me.ash.reader.brief.net.LedeHttp

/**
 * Lede (owner, 8 Dec): an episode's chapters and transcript, from the Podcasting 2.0 tags in its feed
 * (<podcast:chapters url>, <podcast:transcript url type>). Their addresses are noted when the feed is
 * read (prefs `lede_podcast_extras`, only for episodes that have them) and the files are fetched when
 * you open them in the player. Tapping a chapter or a transcript line jumps there.
 */
object PodcastExtras {
    class Chapter(val startMs: Long, val title: String)
    class Line(val startMs: Long?, val text: String)

    private const val FILE = "lede_podcast_extras"
    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)

    /**
     * Called for every entry as its feed is read. The note waits in memory until the entry is known to have become
     * an article, as ArticleMedia does.
     *
     * Lede (24 Dec): feed reading gives every entry a new id on every refresh, and only a new story's id is ever
     * stored. Notes used to be written at once under all of those ids, so every refresh of a podcast added one
     * useless note per episode; at 1,500 notes the file was emptied, and the chapters and transcripts of episodes
     * already on the phone were gone for good (their notes are only written in the refresh that brings them in).
     */
    fun found(context: Context, articleId: String, entry: SyndEntry) {
        runCatching {
            val tags = entry.foreignMarkup.orEmpty().filter { it.namespacePrefix == "podcast" }
            if (tags.isEmpty()) return
            val chapters = tags.firstOrNull { it.name == "chapters" }?.getAttributeValue("url").orEmpty()
            val rank = listOf("vtt", "srt", "subrip", "json", "html", "plain")
            val transcript = tags.filter { it.name == "transcript" && !it.getAttributeValue("url").isNullOrBlank() }
                .minByOrNull { t -> rank.indexOfFirst { it in t.getAttributeValue("type").orEmpty().lowercase() }.let { if (it < 0) 99 else it } }
            if (chapters.isBlank() && transcript == null) return
            val note = listOf(chapters, transcript?.getAttributeValue("url").orEmpty(), transcript?.getAttributeValue("type").orEmpty()).joinToString("\n")
            synchronized(pending) { pending[articleId] = note to 0 }
            flushLater(context.applicationContext)
        }
    }

    private val pending = LinkedHashMap<String, Pair<String, Int>>() // article id -> its note and how often it was tried
    private var flushJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Which of these ids are articles now; null when that can't be told yet. Tests put their own answer here. */
    internal var existing: suspend (List<String>) -> Set<String>? = { ids ->
        ArticleMedia.articles?.let { dao -> runCatching { ids.chunked(500).flatMap { dao.existingIds(it) }.toSet() }.getOrNull() }
    }

    private fun flushLater(context: Context) {
        synchronized(pending) {
            flushJob?.cancel()
            flushJob = scope.launch { delay(FLUSH_DELAY_MS); flush(context) }
        }
    }

    /** Writes the notes of entries that became articles; the others are tried twice more, then dropped. */
    internal suspend fun flush(context: Context) {
        val batch = synchronized(pending) { pending.toMap() }
        if (batch.isEmpty()) return
        val kept = existing(batch.keys.toList()) ?: return
        val ready = batch.filterKeys { it in kept }
        if (ready.isNotEmpty()) {
            val p = prefs(context)
            val edit = p.edit()
            ready.forEach { (id, note) -> edit.putString(id, note.first) }
            // Too many: the notes of articles that are gone make room (and the useless ones older builds wrote); the rest stay.
            val all = p.all.keys + ready.keys
            if (all.size > MAX_NOTES) existing(all.toList())?.let { alive -> all.filterNot { it in alive }.forEach { edit.remove(it) } }
            edit.apply()
        }
        val again = synchronized(pending) {
            batch.forEach { (id, tried) ->
                if (pending[id] !== tried) return@forEach // noted again meanwhile: left for its own round
                if (id in kept || tried.second + 1 >= FLUSH_TRIES) pending.remove(id) else pending[id] = tried.first to tried.second + 1
            }
            pending.isNotEmpty()
        }
        if (again) flushLater(context)
    }

    private const val FLUSH_DELAY_MS = 5_000L
    private const val FLUSH_TRIES = 3
    internal const val MAX_NOTES = 1500

    private fun note(context: Context, articleId: String): List<String> = prefs(context).getString(articleId, null)?.split('\n').orEmpty()
    fun hasChapters(context: Context, articleId: String) = note(context, articleId).getOrNull(0).orEmpty().isNotBlank()
    fun hasTranscript(context: Context, articleId: String) = note(context, articleId).getOrNull(1).orEmpty().isNotBlank()

    private fun fetch(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", LedeHttp.APP)
        return c.inputStream.bufferedReader().use { it.readText() }.also { c.disconnect() }
    }

    suspend fun chapters(context: Context, articleId: String): List<Chapter> = withContext(Dispatchers.IO) {
        val url = note(context, articleId).getOrNull(0).orEmpty()
        if (url.isBlank()) return@withContext emptyList()
        runCatching {
            val arr = JSONObject(fetch(url)).getJSONArray("chapters")
            List(arr.length()) { i -> arr.getJSONObject(i).let { Chapter((it.optDouble("startTime", 0.0) * 1000).toLong(), it.optString("title").ifBlank { "Chapter ${i + 1}" }) } }
                .filter { true }
        }.getOrDefault(emptyList())
    }

    suspend fun transcript(context: Context, articleId: String): List<Line> = withContext(Dispatchers.IO) {
        val n = note(context, articleId)
        val url = n.getOrNull(1).orEmpty()
        if (url.isBlank()) return@withContext emptyList()
        runCatching { parseTranscript(fetch(url), n.getOrNull(2).orEmpty().lowercase()) }.getOrDefault(emptyList())
    }

    private val stamp = Regex("(?:(\\d+):)?(\\d{1,2}):(\\d{2})[.,](\\d{1,3})\\s*-->")
    private fun ms(m: MatchResult) = ((m.groupValues[1].toLongOrNull() ?: 0) * 3600 + m.groupValues[2].toLong() * 60 + m.groupValues[3].toLong()) * 1000 + m.groupValues[4].padEnd(3, '0').toLong()
    private fun bare(s: String) = s.replace(Regex("<[^>]+>"), "").replace("&amp;", "&").replace("&nbsp;", " ").replace("&#39;", "'").replace("&quot;", "\"").trim()

    internal fun parseTranscript(text: String, type: String): List<Line> {
        val body = text.trimStart('\uFEFF', ' ', '\n', '\r')
        return when {
            "json" in type || body.startsWith("{") -> {
                val seg = JSONObject(body).getJSONArray("segments")
                List(seg.length()) { i -> seg.getJSONObject(i).let { s -> Line((s.optDouble("startTime", 0.0) * 1000).toLong(), listOf(s.optString("speaker"), s.optString("body")).filter { it.isNotBlank() }.joinToString(": ")) } }
            }
            stamp.containsMatchIn(body) -> { // WebVTT or SRT: cues become lines, joined into one for every half minute or so
                val cues = body.replace("\r", "").split(Regex("\n\\s*\n")).mapNotNull { block ->
                    val m = stamp.find(block) ?: return@mapNotNull null
                    val words = block.substring(m.range.last + 1).substringAfter('\n', "").lines().joinToString(" ") { bare(it) }.trim()
                    if (words.isBlank()) null else ms(m) to words
                }
                val out = ArrayList<Line>()
                var start = -1L; val sb = StringBuilder()
                for ((t, w) in cues) {
                    if (start < 0) start = t
                    if (sb.isNotEmpty()) sb.append(' ')
                    sb.append(w)
                    if (t - start > 25_000 && w.lastOrNull() in listOf('.', '?', '!') || t - start > 45_000) { out += Line(start, sb.toString()); sb.clear(); start = -1 }
                }
                if (sb.isNotEmpty()) out += Line(start.coerceAtLeast(0), sb.toString())
                out
            }
            else -> body.replace(Regex("(?i)<br\\s*/?>|</p>"), "\n").lines().map { bare(it) }.filter { it.isNotBlank() }.map { Line(null, it) }
        }
    }
}

/** Under the player's buttons: Chapters and Transcript, when the episode's feed gives them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastExtrasRow(articleId: String, positionMs: Long, onSeek: (Long) -> Unit) {
    val context = LocalContext.current
    val chapters = remember(articleId) { PodcastExtras.hasChapters(context, articleId) }
    val transcript = remember(articleId) { PodcastExtras.hasTranscript(context, articleId) }
    if (!chapters && !transcript) return
    var open by remember(articleId) { mutableStateOf(0) } // 1 chapters, 2 transcript
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
        if (chapters) TextButton(onClick = { open = 1 }) {
            Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp)); Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_chapters), modifier = Modifier.padding(start = 6.dp))
        }
        if (transcript) TextButton(onClick = { open = 2 }) {
            Icon(Icons.Outlined.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp)); Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_transcript), modifier = Modifier.padding(start = 6.dp))
        }
    }
    if (open == 0) return
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = { open = 0 }) {
        val lines by produceState<List<Pair<Long?, String>>?>(null, articleId, open) {
            value = if (open == 1) PodcastExtras.chapters(context, articleId).map { it.startMs to it.title }
                else PodcastExtras.transcript(context, articleId).map { it.startMs to it.text }
        }
        val list = lines
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text(if (open == 1) "Chapters" else "Transcript", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            when {
                list == null -> SkeletonLines(6) // Lede (9 Dec, #25)
                list.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_couldn_t_load_it_from_the), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                else -> {
                    val now = list.indexOfLast { (t, _) -> t != null && t <= positionMs }
                    val state = rememberLazyListState()
                    LaunchedEffect(list) { if (now > 1) state.scrollToItem(now - 1) }
                    LazyColumn(state = state, modifier = Modifier.fillMaxWidth()) {
                        itemsIndexed(list) { i, (t, text) ->
                            Row(Modifier.fillMaxWidth().then(if (t != null) Modifier.clickable { onSeek(t) } else Modifier).padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                                if (t != null) Text(me.ash.reader.brief.player.formatTime(t), style = MaterialTheme.typography.labelMedium,
                                    color = if (i == now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(56.dp).padding(top = 2.dp))
                                Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = if (i == now) FontWeight.SemiBold else null, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
