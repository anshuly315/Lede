package me.ash.reader.brief.feeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import me.ash.reader.brief.ai.summarizerOf
import androidx.compose.foundation.layout.ExperimentalLayoutApi

private const val SYSTEM = "You suggest short display names for news feeds in a reader app. " +
    "Reply with exactly three names, one per line, nothing else: no numbers, quotes or notes. " +
    "Each under 22 characters. Keep the publisher's name when it helps tell feeds apart, drop slogans and lists of topics."

/**
 * Lede (owner, 21 Dec, note 29, board 1 D): under a long feed name in Rename, "Shorter names": the AI suggests three;
 * tapping one fills the box, and nothing changes until Save. Only shown when an AI (online or on the phone) is set up.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShorterNames(name: String, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val ai = remember { runCatching { summarizerOf(context) }.getOrNull() }
    if (ai == null || !runCatching { ai.canGenerate() }.getOrDefault(false)) return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var names by remember { mutableStateOf<List<String>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    TextButton(
        enabled = !busy,
        onClick = {
            busy = true; failed = false
            scope.launch {
                val answer = runCatching { ai.answer(SYSTEM, name).lastOrNull() }.getOrNull().orEmpty()
                names = answer.lines()
                    .map { it.trim().trimStart('-', '*', '•', ' ').replace(Regex("^\\d+[.)]\\s*"), "").trim('"', '\'', ' ') }
                    .filter { it.isNotBlank() && it.length <= 40 && !it.equals(name, true) }
                    .distinct().take(3)
                failed = names.isEmpty()
                busy = false
            }
        },
        shape = me.ash.reader.brief.ui.ledeButtonShape(),
        modifier = Modifier.padding(top = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            else Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_shorter_names), Modifier.padding(start = 8.dp))
        }
    }
    if (failed) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_suggestions_this_time), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (names.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { n -> SuggestionChip(onClick = { onPick(n) }, label = { Text(n, maxLines = 1) }) }
    }
}
