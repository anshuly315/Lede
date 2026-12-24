package me.ash.reader.brief.feeds.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import me.ash.reader.brief.motion.SheetDepth

/**
 * Lede (owner, 6 Dec): "Options…" on a site page opens this sheet over the same page (it used to jump
 * to Read You's options step): which folder, the full article, notifications, then Follow.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FollowOptionsSheet(
    url: String,
    groups: List<Pair<String, String>>,
    groupId: String?,
    onDismiss: () -> Unit,
    onFollow: (groupId: String?, fullContent: Boolean, notify: Boolean) -> Unit,
) {
    var group by remember { mutableStateOf(groupId) }
    var full by remember { mutableStateOf(false) }
    var notify by remember { mutableStateOf(false) }
    SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding()) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow_options), style = MaterialTheme.typography.titleLarge)
            Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(16.dp))
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_folder), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { (id, name) -> FilterChip(selected = group == id, onClick = { group = id }, label = { Text(name) }) }
            }
            Spacer(Modifier.height(8.dp))
            OptionRow("Full article", "Fetch the whole article, not just the feed's summary", full) { full = it }
            OptionRow("Notify me", "A notification when this site posts", notify) { notify = it }
            Spacer(Modifier.height(16.dp))
            Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { onFollow(group, full, notify) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_follow)) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OptionRow(title: String, desc: String, on: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = set)
    }
}
