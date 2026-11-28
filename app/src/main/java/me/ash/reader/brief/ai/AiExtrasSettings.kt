package me.ash.reader.brief.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede: under the AI actions list: the template library, the Auto AI action (run when an article
 * opens) and the AI's picks after each refresh.
 */
@Composable
fun AiExtrasSection() {
    val context = LocalContext.current
    AiActions.init(context)
    val actions by AiActions.list.collectAsState()
    var templates by remember { mutableStateOf(false) }
    var autoDialog by remember { mutableStateOf(false) }
    var autoLabel by remember { mutableStateOf(AiActions.autoLabel(context)) }
    var picks by remember { mutableStateOf(AiActions.picksAfterRefresh(context)) }
    var star by remember { mutableStateOf(AiActions.starPicks(context)) }
    var boxDialog by remember { mutableStateOf(false) } // Lede
    SummaryBox.init(context)

    Spacer(Modifier.height(16.dp))
    me.ash.reader.brief.ui.SettingGroup {
        SettingItem(
            title = "Browse templates",
            desc = "Ready-made actions to add with one tap: explain, check claims, clinical takeaways, study design and more",
            icon = Icons.AutoMirrored.Outlined.LibraryBooks,
            onClick = { templates = true },
        ) {}
    }
    me.ash.reader.ui.component.base.Subtitle(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), text = "Automatic")
    me.ash.reader.brief.ui.SettingGroup {
        SettingItem( // Lede: the summary box under the headline
            title = "Where the AI summary shows",
            desc = SummaryBox.mode.label + " · " + SummaryBox.mode.desc,
            icon = Icons.Outlined.AutoAwesome,
            onClick = { boxDialog = true },
        ) {}
        SettingItem(
            title = "Auto AI action",
            desc = "When an article opens: $autoLabel",
            icon = Icons.Outlined.AutoAwesome,
            onClick = { autoDialog = true },
        ) {}
        SettingItem(
            title = "AI picks after each refresh",
            desc = "After new articles come in, the AI picks up to 6 from today worth your time (Briefing → Worth reading)",
            icon = Icons.Outlined.ThumbUp,
            onClick = { picks = !picks; AiActions.setPicksAfterRefresh(context, picks) },
        ) { RYSwitch(activated = picks) { picks = !picks; AiActions.setPicksAfterRefresh(context, picks) } }
        if (picks) {
            SettingItem(
                title = "Star the picks",
                desc = "Also star the picked articles, so they wait in Starred",
                icon = Icons.Outlined.Star,
                onClick = { star = !star; AiActions.setStarPicks(context, star) },
            ) { RYSwitch(activated = star) { star = !star; AiActions.setStarPicks(context, star) } }
        }
    }
    Text(
        "Both use the AI you chose (on the phone, or your online provider and its key). Summaries are saved with the article, so opening one again is instant.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )

    RadioDialog(
        visible = boxDialog,
        title = "Where the AI summary shows",
        options = SummaryBoxMode.entries.map { m ->
            RadioDialogOption(text = m.label, selected = SummaryBox.mode == m) { SummaryBox.setMode(context, m) }
        },
    ) { boxDialog = false }

    RadioDialog(
        visible = autoDialog,
        title = "When an article opens",
        options =
            listOf(
                RadioDialogOption(text = "Nothing", selected = AiActions.autoAction(context) == "") { AiActions.setAutoAction(context, "") },
                RadioDialogOption(text = "Open the summary", selected = AiActions.autoAction(context) == AiActions.AUTO_SUMMARY) {
                    AiActions.setAutoAction(context, AiActions.AUTO_SUMMARY)
                },
            ) +
                actions.map { a ->
                    RadioDialogOption(text = "Summary + ${a.name}", selected = AiActions.autoAction(context) == a.id) { AiActions.setAutoAction(context, a.id) }
                },
    ) {
        autoDialog = false
        autoLabel = AiActions.autoLabel(context)
    }

    if (templates) {
        Dialog(onDismissRequest = { templates = false }) {
            Surface(shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.heightIn(max = 620.dp).padding(vertical = 16.dp)) {
                    Text("Templates", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
                    Text(
                        "Tap + to add one to your actions; you can edit it afterwards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        AiActions.templates.forEach { (group, list) ->
                            Text(
                                group,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp),
                            )
                            list.forEach { t ->
                                val added = actions.any { it.name.equals(t.name, true) }
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(t.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    IconButton(enabled = !added, onClick = { AiActions.addTemplate(context, t) }) {
                                        Icon(if (added) Icons.Outlined.Check else Icons.Outlined.Add, if (added) "Added" else "Add ${t.name}")
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { templates = false }) { Text("Done") }
                    }
                }
            }
        }
    }
}
