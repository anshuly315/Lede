package me.ash.reader.brief.readaloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.ui.BriefSlider
import me.ash.reader.brief.ui.FilledTonalButton
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.SheetTitle
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYSwitch

/**
 * Lede: Settings → Read aloud → Pronunciation, as a sheet: add a word and how it should sound, for
 * every voice. Leaving "Say it as" empty skips the word. [onTry] reads a rule out to check it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PronunciationSheet(onTry: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    Pronunciation.init(context)
    val scheme = MaterialTheme.colorScheme
    var adding by remember { mutableStateOf(false) }
    var word by remember { mutableStateOf("") }
    var sayAs by remember { mutableStateOf("") }
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp).verticalScroll(rememberScrollState())) {
            SheetTitle(
                "Pronunciation",
                "Tell every voice how to say a name or a word. Rules change only what you hear, never the article. Leave \"Say it as\" empty to skip a word.",
            )
            FilledTonalButton(onClick = { word = ""; sayAs = ""; adding = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Add, null)
                Spacer(Modifier.width(6.dp))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add_a_word))
            }
            Spacer(Modifier.height(14.dp))
            if (Pronunciation.rules.isEmpty()) {
                Surface(shape = me.ash.reader.brief.ui.groupShape(0, 1), color = scheme.surfaceContainerHigh) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.RecordVoiceOver, null, tint = scheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_rules_yet), style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Add a name a voice gets wrong and type how it should sound, like \"Nguyen\" → \"Win\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Group.Gap)) {
                    Pronunciation.rules.forEachIndexed { i, r ->
                        Surface(shape = me.ash.reader.brief.ui.groupShape(i, Pronunciation.rules.size), color = scheme.surfaceContainerHigh) {
                            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.word, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (r.sayAs.isBlank()) "Skipped" else "Said as “${r.sayAs}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                                if (r.sayAs.isNotBlank()) IconButton(onClick = { onTry(r.sayAs) }) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Hear it") }
                                IconButton(onClick = { Pronunciation.remove(context, r) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
    RYDialog(
        visible = adding,
        onDismissRequest = { adding = false },
        title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add_a_word)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_word_or_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sayAs, onValueChange = { sayAs = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_say_it_as)) }, placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_empty_skip_it)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = word.isNotBlank(), onClick = { Pronunciation.add(context, word, sayAs); adding = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) }
        },
        dismissButton = { TextButton(onClick = { adding = false }) { Text(androidx.compose.ui.res.stringResource(android.R.string.cancel)) } },
    )
}

/**
 * Lede: Settings → Read aloud → Equalizer, as a sheet: on or off, the presets as a joined row, and
 * five bands to set by hand (moving one switches to Custom). [onTry] reads a test sentence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEqSheet(onTry: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    VoiceEq.init(context)
    val scheme = MaterialTheme.colorScheme
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp).verticalScroll(rememberScrollState())) {
            SheetTitle("Equalizer", "Shapes how read aloud sounds, for every voice. Off, voices play unchanged.")
            Surface(shape = me.ash.reader.brief.ui.groupShape(0, 1), color = scheme.surfaceContainerHigh, onClick = { VoiceEq.setEnabled(context, !VoiceEq.enabled) }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_equalizer), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    RYSwitch(activated = VoiceEq.enabled, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_equalizer)) { VoiceEq.setEnabled(context, !VoiceEq.enabled) }
                }
            }
            Spacer(Modifier.height(14.dp))
            val presets = VoiceEq.Preset.entries
            // Two joined rows of three.
            presets.chunked(3).forEachIndexed { row, chunk ->
                JoinedChoices(
                    count = chunk.size,
                    selected = chunk.indexOf(VoiceEq.preset).takeIf { VoiceEq.enabled } ?: -1,
                    onPick = { VoiceEq.setPreset(context, chunk[it]) },
                ) { i, on -> JoinedLabel(chunk[i].label, on) }
                if (row == 0) Spacer(Modifier.height(Group.Gap))
            }
            Spacer(Modifier.height(16.dp))
            val gains = VoiceEq.gains()
            VoiceEq.bandLabels.forEachIndexed { band, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$label Hz", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                    BriefSlider(
                        value = gains[band],
                        onValueChange = { VoiceEq.setBand(context, band, it) },
                        valueRange = -VoiceEq.MAX_DB..VoiceEq.MAX_DB,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        (if (gains[band] > 0) "+" else "") + "%.1f".format(gains[band]),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(44.dp).padding(start = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onTry, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_test))
                }
                OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { VoiceEq.reset(context) }, modifier = Modifier.weight(1f)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reset)) }
            }
        }
    }
}
