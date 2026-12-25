package me.ash.reader.brief.ai

import me.ash.reader.ui.component.base.NamedRadioButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.InWindowAlertDialog

/**
 * Lede (owner, 21 Dec, mock-up "ai-titles"): the AI titles card in Settings › AI. One row that opens in place: which
 * titles are rewritten in lists, what counts as teasing or long, and the two prompts (Plain, Shorter).
 */
@Composable
fun AiTitlesSettings() {
    val context = LocalContext.current
    val at = AiTitles
    at.init(context)
    var open by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AiTitles.Kind?>(null) }
    SettingItem(
        title = "AI titles",
        desc = "${at.mode.label} · clearer headlines in lists. Tap the AI mark to see the original",
        icon = Icons.Outlined.AutoFixHigh,
        onClick = { open = !open },
    ) {}
    AnimatedVisibility(open) {
        Column {
            AiTitles.Mode.entries.forEach { m ->
                SettingItem(title = m.label, desc = m.desc, onClick = { at.pickMode(context, m) }) {
                    NamedRadioButton(selected = at.mode == m, onClick = { at.pickMode(context, m) })
                }
            }
            SettingItem(title = "Teasing titles → Plain", desc = "Questions, \"here's why\", all capitals", onClick = { at.pickPlainOn(context, !at.plainOn) }) {
                RYSwitch(activated = at.plainOn) { at.pickPlainOn(context, !at.plainOn) }
            }
            SettingItem(title = "Long titles → Shorter", desc = "Longer than ${at.words} words", onClick = { at.pickShortOn(context, !at.shortOn) }) {
                RYSwitch(activated = at.shortOn) { at.pickShortOn(context, !at.shortOn) }
            }
            if (at.shortOn) Slider(
                value = at.words.toFloat(), onValueChange = { at.pickWords(context, it.toInt()) },
                valueRange = 8f..24f, steps = 15, modifier = Modifier.padding(horizontal = 24.dp),
            )
            SettingItem(title = "Plain · what the AI is asked", desc = if (at.plainPrompt == AiTitles.PROMPT) "To say what happened, without teasing. Tap to read or change it" else at.plainPrompt, onClick = { editing = AiTitles.Kind.Plain }) {}
            SettingItem(title = "Shorter · what the AI is asked", desc = if (at.shortPrompt == AiTitles.SHORT_PROMPT) "To keep who did what within the limit. Tap to read or change it" else at.shortPrompt, onClick = { editing = AiTitles.Kind.Shorter }) {}
            Text(
                "A folder or a feed can have its own choice in its options. A story with only a headline is left alone.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
    editing?.let { kind ->
        var prompt by remember(kind) { mutableStateOf(if (kind == AiTitles.Kind.Plain) at.plainPrompt else at.shortPrompt) }
        InWindowAlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (kind == AiTitles.Kind.Plain) "Plain · the prompt" else "Shorter · the prompt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(prompt, { prompt = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_instruction)) }, minLines = 4, shape = RoundedCornerShape(Corner.Small), modifier = Modifier.fillMaxWidth())
                    if (kind == AiTitles.Kind.Shorter) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_words_is_the_limit_set_on), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(enabled = prompt.isNotBlank(), onClick = { at.pickPrompt(context, kind, prompt); editing = null }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save)) } },
            dismissButton = { TextButton(onClick = { at.pickPrompt(context, kind, null); editing = null }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede_s_wording)) } },
        )
    }
}
