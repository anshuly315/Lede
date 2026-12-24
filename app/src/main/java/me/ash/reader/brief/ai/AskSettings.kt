package me.ash.reader.brief.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialog
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.ui.LedeFilterChip
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.Subtitle

/**
 * Lede (owner, 23 Dec): AI settings, "Ask about it": what an answer is read from ([AskReach]) and, for a search
 * outside the feeds, which places are asked ([AskSource]), each with its switch.
 */
@Composable
fun AskSourcesSection() {
    val context = LocalContext.current
    var reach by remember { mutableStateOf(AskReach.of(context)) }
    var dialog by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) } // redraws the switches
    Subtitle(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), text = "Ask about it")
    SettingGroup {
        SettingItem(
            title = "Answers read from",
            desc = reach.label + ". " + reach.about,
            icon = Icons.Outlined.TravelExplore,
            onClick = { dialog = true },
        ) {}
        if (reach == AskReach.Web) {
            tick.let { }
            AskSource.entries.forEach { source ->
                val on = source.on(context)
                val flip: () -> Unit = { source.set(context, !on); tick++ }
                SettingItem(
                    title = source.label,
                    desc = source.about,
                    icon = when (source) {
                        AskSource.GoogleNews, AskSource.BingNews -> Icons.Outlined.Newspaper
                        AskSource.Wikipedia -> Icons.AutoMirrored.Outlined.MenuBook
                        AskSource.Studies -> Icons.Outlined.Science
                        AskSource.Gemini -> Icons.Outlined.AutoAwesome
                    },
                    onClick = flip,
                ) { RYSwitch(activated = on) { flip() } }
            }
        }
    }
    Text(
        if (reach == AskReach.Web)
            "A search sends the names in the article and a few words of its headline to the places switched on. The article's text and your question are not sent to them. Pages behind a paywall or a human check are left out."
        else "Every answer says under it what was read, and which of its numbers and quotes were not found there.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
    RadioDialog(
        visible = dialog,
        title = "Answers read from",
        options = AskReach.entries.map { r ->
            RadioDialogOption(text = r.label, selected = reach == r) { AskReach.set(context, r); reach = r }
        },
    ) { dialog = false }
}

/** The same choice as chips over the question box, so it can be changed for one question. */
@Composable
fun AskReachChips(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var reach by remember { mutableStateOf(AskReach.of(context)) }
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(AskReach.Article to "Article", AskReach.Feeds to "My feeds", AskReach.Web to "Web").forEach { (r, label) ->
            LedeFilterChip(
                selected = reach == r,
                onClick = { AskReach.set(context, r); reach = r },
                label = { Text(label) },
            )
        }
    }
}
