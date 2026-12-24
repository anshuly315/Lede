package me.ash.reader.brief.foryou

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.input.ImeAction
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeFilterChip

/**
 * Lede (owner, 19 Dec: "build all three, google news only", topic-folders-mockup boards 1–4): a Discover
 * topic made into a folder on the Feeds page. The folder holds one Google News search feed for the words
 * (any of them, minus the left-out ones), so it only ever gets matching articles, and pulling down in the
 * folder refreshes just that folder. The AI suggests the folder's name.
 *
 * What is kept here, in prefs "lede_topic_folders", is only which folders are topic folders and their
 * words (for the ✦ line on the Feeds page and the list in Discover options). The folder and feed are
 * ordinary ones: no database change.
 */
data class TopicFolder(val groupId: String, val name: String, val words: List<String>, val leaveOut: List<String>)

object TopicFolders {
    private const val FILE = "lede_topic_folders"
    /** Bumped on each change, so the Feeds page and Discover redraw. */
    var version by mutableIntStateOf(0); private set
    private var cache: Map<String, TopicFolder>? = null

    private fun prefs(c: Context) = c.applicationContext.ledePrefs(FILE)

    fun all(c: Context): Map<String, TopicFolder> {
        cache?.let { return it }
        val list = runCatching {
            val a = JSONArray(prefs(c).getString("folders", "[]"))
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                fun arr(k: String) = o.optJSONArray(k)?.let { x -> (0 until x.length()).map { x.optString(it) } }.orEmpty()
                TopicFolder(o.optString("group"), o.optString("name"), arr("words"), arr("out"))
            }
        }.getOrDefault(emptyList())
        return list.associateBy { it.groupId }.also { cache = it }
    }

    fun of(c: Context, groupId: String): TopicFolder? = all(c)[groupId]

    fun add(c: Context, f: TopicFolder) {
        val next = all(c) + (f.groupId to f)
        val a = JSONArray()
        next.values.forEach { t ->
            a.put(JSONObject().put("group", t.groupId).put("name", t.name).put("words", JSONArray(t.words)).put("out", JSONArray(t.leaveOut)))
        }
        prefs(c).edit().putString("folders", a.toString()).apply()
        cache = next
        version++
    }

    /** The Google News search for [words] (any of them) without [leaveOut]: `udaipur OR rajasthan -cricket`. */
    fun query(words: List<String>, leaveOut: List<String>): String {
        fun q(w: String) = w.trim().let { if (' ' in it) "\"$it\"" else it }
        val any = words.filter { it.isNotBlank() }.joinToString(" OR ") { q(it) }
        val out = leaveOut.filter { it.isNotBlank() }.joinToString(" ") { "-" + q(it) }
        return listOf(any, out).filter { it.isNotBlank() }.joinToString(" ")
    }

    /** The name used when the AI can't suggest one: "Udaipur · Rajasthan". */
    fun plainName(words: List<String>) = words.take(3).joinToString(" · ") { w -> w.trim().replaceFirstChar { it.uppercase() } }

    /** The ✦ line a topic folder shows instead of its feed count. */
    fun line(f: TopicFolder) = "✦ " + f.words.joinToString(" · ") { it.lowercase() }
}

/** Lede (owner, 19 Dec): after a topic is added in Discover, offer to make a folder for it. */
@Composable
fun MakeFolderPrompt(topic: String, onMake: () -> Unit, onDismiss: () -> Unit) {
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Make a folder for \"$topic\"?") },
        text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_a_folder_on_the_feeds_page)) },
        confirmButton = { TextButton(onClick = onMake) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_folder)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_not_now)) } },
    )
}

/**
 * Lede (owner, 19 Dec, board 2): the New topic folder sheet. [picked] starts selected. Tapping a topic adds
 * its words; words can be added or left out; the AI suggests a name ([suggestName]), which can be retyped
 * or asked again. [onMake] gets the name, the words and the left-out words.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TopicFolderSheet(
    topics: List<String>,
    picked: List<String>,
    edition: String,
    suggestName: suspend (List<String>) -> String?,
    onMake: (name: String, words: List<String>, leaveOut: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var chosen by remember { mutableStateOf(picked.toSet()) }
    var words by remember { mutableStateOf(picked.map { it.trim() }) }
    var leaveOut by remember { mutableStateOf(listOf<String>()) }
    var name by remember { mutableStateOf("") }
    var nameByAi by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var nameTouched by remember { mutableStateOf(false) }
    var newWord by remember { mutableStateOf("") }
    var newOut by remember { mutableStateOf("") }
    var ask by remember { mutableIntStateOf(0) }
    // The AI's name for the words (again when ↻ is tapped); the words themselves when it can't.
    LaunchedEffect(words, ask) {
        if (nameTouched && ask == 0) return@LaunchedEffect
        if (words.isEmpty()) { name = ""; return@LaunchedEffect }
        naming = true
        kotlinx.coroutines.delay(400)
        val s = runCatching { suggestName(words) }.getOrNull()?.trim()?.trim('"', '.', '*')?.takeIf { it.isNotBlank() && it.length <= 40 }
        name = s ?: TopicFolders.plainName(words)
        nameByAi = s != null
        naming = false
    }
    SheetDepth.Track()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_new_topic_folder), style = MaterialTheme.typography.titleLarge)
            Label("From your topics")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                topics.forEach { t ->
                    val on = t in chosen
                    LedeFilterChip(selected = on, onClick = {
                        chosen = if (on) chosen - t else chosen + t
                        words = if (on) words.filterNot { it.equals(t, true) } else (words + t).distinctBy { it.lowercase() }
                    }, label = { Text(t) })
                }
            }
            Label("Must mention any of")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
                words.forEach { w ->
                    InputChip(
                        selected = true,
                        onClick = { words = words - w; chosen = chosen.filterNot { it.equals(w, true) }.toSet() },
                        label = { Text(w) },
                        trailingIcon = { Icon(Icons.Outlined.Close, "Remove", Modifier.size(18.dp)) },
                    )
                }
            }
            WordBox("Add a word", newWord, { newWord = it }) { w -> if (w.isNotBlank() && words.none { it.equals(w, true) }) words = words + w.trim(); newWord = "" }
            Label("Leave out")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                leaveOut.forEach { w ->
                    InputChip(selected = false, onClick = { leaveOut = leaveOut - w }, label = { Text(w) }, trailingIcon = { Icon(Icons.Outlined.Close, "Remove", Modifier.size(18.dp)) })
                }
            }
            WordBox("Leave out a word", newOut, { newOut = it }) { w -> if (w.isNotBlank() && leaveOut.none { it.equals(w, true) }) leaveOut = leaveOut + w.trim(); newOut = "" }
            Label("Name")
            OutlinedTextField(
                value = name, onValueChange = { name = it; nameTouched = true; nameByAi = false },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text(if (naming) "✦ The AI is naming it…" else if (nameByAi) "✦ Named by AI · tap ↻ for another" else "Type a name, or tap ↻ to ask the AI") },
                trailingIcon = { IconButton(onClick = { nameTouched = false; ask++ }, enabled = words.isNotEmpty() && !naming) { Icon(Icons.Outlined.Refresh, "Another name") } },
            )
            Label("Where they come from")
            Text("Google News search · $edition. Pull down in the folder to get new articles.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                Spacer(Modifier.padding(start = 8.dp))
                Button(
                    onClick = { onMake(name.trim().ifBlank { TopicFolders.plainName(words) }, words, leaveOut) },
                    enabled = words.isNotEmpty() && !naming,
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_folder)) }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
}

@Composable
private fun WordBox(hint: String, value: String, onValue: (String) -> Unit, onAdd: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValue, singleLine = true,
        placeholder = { Text(hint) },
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onAdd(value) }),
        trailingIcon = if (value.isNotBlank()) ({ TextButton(onClick = { onAdd(value) }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add)) } }) else null,
    )
}
