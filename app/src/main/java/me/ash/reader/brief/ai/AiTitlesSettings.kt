package me.ash.reader.brief.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.selectedLookClip
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook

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
        desc = "${at.mode.label} · rewrites teasing or long headlines in lists. Tap the AI title mark for the original",
        icon = Icons.Outlined.AutoFixHigh,
        onClick = { open = !open },
    ) {}
    AnimatedVisibility(open) {
        Column {
            AiTitles.Mode.entries.forEach { m ->
                SettingItem(title = m.label, desc = m.desc, onClick = { at.pickMode(context, m) }) {
                    RadioButton(selected = at.mode == m, onClick = { at.pickMode(context, m) })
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
            SettingItem(title = "Plain · the prompt", desc = at.plainPrompt, descMaxLines = 2, onClick = { editing = AiTitles.Kind.Plain }) {}
            SettingItem(title = "Shorter · the prompt", desc = at.shortPrompt, descMaxLines = 2, onClick = { editing = AiTitles.Kind.Shorter }) {}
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

/** A folder's or a feed's own AI titles choice ([key]: "group:id" or "feed:id"): Same as the app, On, Off. */
@Composable
fun AiTitlesScopeRow(key: String?, what: String) {
    key ?: return
    val context = LocalContext.current
    AiTitles.init(context)
    val own = AiTitles.scope(key)
    val chosen = when (own) { null -> 0; true -> 1; false -> 2 }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("AI titles in this $what", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Same as the app", "On", "Off").forEachIndexed { i, name ->
                val on = chosen == i
                Box(
                    Modifier.weight(if (i == 0) 1.6f else 1f).height(40.dp)
                        .selectedLookClip(on, RoundedCornerShape(Corner.Small))
                        .clickable {
                            LedeHaptics.tap()
                            AiTitles.pickScope(context, key, when (i) { 1 -> true; 2 -> false; else -> null })
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                        fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on),
                    )
                }
            }
        }
    }
}
