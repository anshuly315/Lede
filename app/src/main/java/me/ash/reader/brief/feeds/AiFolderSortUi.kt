package me.ash.reader.brief.feeds

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.component.FeedIcon
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.IconButton
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.foldsOpen

/**
 * Lede (owner, 10 Dec, canvas boards AiSortEntry / AiSortReview): the "Sort into folders" part of the Feeds
 * sort panel, the review sheet it opens, and the Put back bar after a move. Logic: [AiFolderSorter].
 */
@Composable
fun AiSortSection(groups: List<GroupWithFeed>) {
    val context = LocalContext.current
    val sorter = remember { aiFolderSorter(context) }
    if (!remember { sorter.available() }) return // Fever: feeds can't be moved from the phone
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val defaultId = remember { sorter.defaultGroupId() }
    val unsorted = groups.firstOrNull { it.group.id == defaultId }?.feeds?.count { !it.url.startsWith("briefyou://") } ?: 0
    val aiReady = remember { sorter.aiReady() }
    var open by remember { mutableStateOf(false) }
    var autoFile by remember { mutableStateOf(sorter.autoFile) }
    var sortedOnce by remember { mutableStateOf(sorter.sortedOnce) }
    var moved by remember { mutableStateOf<AiFolderSorter.Moved?>(null) }

    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(if (paper) 4.dp else 11.dp))
                    .then(if (paper) Modifier.border(1.dp, scheme.onSurface, RoundedCornerShape(4.dp)) else Modifier.background(scheme.primary)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = if (paper) scheme.onSurface else scheme.onPrimary, modifier = Modifier.size(20.dp)) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_sort_into_folders), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        unsorted == 0 -> "Every feed is in a folder. AI can still suggest better ones; you check before anything moves."
                        unsorted == 1 -> "1 feed isn't in a folder. AI suggests one; you check before anything moves."
                        else -> "$unsorted feeds aren't in a folder. AI suggests one for each; you check before anything moves."
                    } + if (!aiReady) " Without AI set up, only feeds from Lede's catalogue are sorted." else "",
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { open = true }, modifier = Modifier.padding(top = 10.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_suggest_folders)) }
            }
        }
        if (sortedOnce) {
            HorizontalDivider(Modifier.padding(start = 48.dp, top = 12.dp, bottom = 8.dp), color = if (paper) scheme.onSurface.copy(alpha = 0.4f) else scheme.outlineVariant)
            Row(Modifier.padding(start = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_file_new_feeds_by_themselves), style = MaterialTheme.typography.bodyMedium)
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_a_feed_you_add_to_the), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                Switch(checked = autoFile, onCheckedChange = { autoFile = it; sorter.autoFile = it })
            }
        }
    }

    if (open) AiSortSheet(
        sorter = sorter,
        startScope = if (unsorted > 0) AiFolderSorter.Scope.Unsorted else AiFolderSorter.Scope.All,
        unsortedCount = unsorted,
        allCount = groups.sumOf { g -> g.feeds.count { !it.url.startsWith("briefyou://") } },
        onDone = { result -> open = false; if (result != null) { moved = result; sortedOnce = true } },
    )

    moved?.let { m ->
        val scope = rememberCoroutineScope()
        LaunchedEffect(m) { delay(8_000); if (moved === m) moved = null }
        Popup(alignment = Alignment.BottomCenter) {
            Row(
                Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 96.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)).background(scheme.inverseSurface).padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val n = m.moves.size
                Text(
                    if (n == 0) "Nothing was moved" else "Moved $n feed${if (n == 1) "" else "s"} into ${m.folders} folder${if (m.folders == 1) "" else "s"}",
                    color = scheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                )
                if (n > 0) TextButton(onClick = { moved = null; scope.launch { sorter.undo(m) } }) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_put_back), color = scheme.inversePrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** The review sheet: suggestions grouped by folder; tick, rename, change, then Move. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSortSheet(
    sorter: AiFolderSorter,
    startScope: AiFolderSorter.Scope,
    unsortedCount: Int,
    allCount: Int,
    onDone: (AiFolderSorter.Moved?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    val cardShape = RoundedCornerShape(if (paper) 6.dp else if (classic) 12.dp else 20.dp)
    val scope = rememberCoroutineScope()
    var sortScope by remember { mutableStateOf(startScope) }
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(0 to 0) }
    var applying by remember { mutableStateOf(false) }
    val picks = remember { mutableStateListOf<AiFolderSorter.Pick>() }
    val chosen = remember { mutableStateMapOf<String, String?>() } // feed id -> folder (null: stays)
    val ticked = remember { mutableStateMapOf<String, Boolean>() }
    val renamed = remember { mutableStateMapOf<String, String>() } // new folder name -> what the owner typed
    var existing by remember { mutableStateOf(listOf<String>()) }
    var changeFor by remember { mutableStateOf<AiFolderSorter.Pick?>(null) }
    var renameFor by remember { mutableStateOf<String?>(null) }
    var notSureOpen by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(sortScope) {
        loading = true; picks.clear(); chosen.clear(); ticked.clear(); renamed.clear()
        job?.cancel()
        job = scope.launch {
            existing = runCatching { sorter.folderNames() }.getOrDefault(emptyList())
            val found = runCatching { sorter.suggest(sortScope) { d, t -> progress = d to t } }.getOrDefault(emptyList())
            picks.addAll(found)
            found.forEach { chosen[it.feed.id] = it.folder; ticked[it.feed.id] = it.folder != null }
            loading = false
        }
    }

    fun folderOf(p: AiFolderSorter.Pick): String? = chosen[p.feed.id]?.let { renamed[it] ?: it }
    val placed = picks.filter { chosen[it.feed.id] != null }
    val notSure = picks.filter { chosen[it.feed.id] == null }
    val toMove = placed.count { ticked[it.feed.id] == true }

    ModalBottomSheet(onDismissRequest = { job?.cancel(); onDone(null) }, sheetState = me.ash.reader.brief.ui.rememberFullSheetState()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ai_suggestion), style = MaterialTheme.typography.labelMedium, color = scheme.primary, modifier = Modifier.padding(start = 6.dp))
            }
            Text(
                if (loading) "Reading your feeds…" else if (placed.isEmpty()) "Nothing to move" else "Sort ${placed.size} feed${if (placed.size == 1) "" else "s"} into folders",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp),
            )
            val fromCatalogue = picks.count { it.source == AiFolderSorter.Source.Catalogue }
            val fromAi = picks.count { it.source == AiFolderSorter.Source.Ai }
            Text(
                if (loading) (if (progress.second > 0) "${progress.first} of ${progress.second} feeds" else "Starting…")
                else if (placed.isEmpty()) "Every feed here already sits in a folder that fits, or the AI wasn't sure."
                else listOfNotNull(
                    if (fromCatalogue > 0) "$fromCatalogue matched from Lede's catalogue" else null,
                    if (fromAi > 0) "$fromAi read by AI" else null,
                ).joinToString(", ") + ". Nothing moves until you tap Move.",
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScopeChip("Not in a folder ($unsortedCount)", sortScope == AiFolderSorter.Scope.Unsorted) { sortScope = AiFolderSorter.Scope.Unsorted }
                ScopeChip("All feeds ($allCount)", sortScope == AiFolderSorter.Scope.All) { sortScope = AiFolderSorter.Scope.All }
            }
            if (loading) LinearProgressIndicator(
                progress = { if (progress.second == 0) 0f else progress.first / progress.second.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }

        // Grouped here, in composition, so the lazy list never re-reads `chosen` against a stale `placed`.
        val byFolder = placed.mapNotNull { p -> folderOf(p)?.let { it to p } }.groupBy({ it.first }, { it.second })
        LazyColumn(Modifier.weight(1f, fill = false).padding(top = 12.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            byFolder.forEach { (folder, list) ->
                item(key = "f-$folder") {
                    val isNew = existing.none { it.equals(folder, true) }
                    Column(
                        Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(cardShape)
                            .then(if (paper || classic) Modifier.border(1.dp, if (paper) scheme.onSurface else scheme.outlineVariant, cardShape) else Modifier.background(scheme.surfaceContainerLow))
                            .padding(vertical = 4.dp),
                    ) {
                        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isNew) Icons.Outlined.CreateNewFolder else Icons.Outlined.Folder, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                            Text(folder, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (isNew) "new folder" else "your folder",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNew) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp).then(if (isNew) Modifier.clip(RoundedCornerShape(8.dp)).background(scheme.tertiaryContainer).padding(horizontal = 6.dp, vertical = 2.dp) else Modifier),
                            )
                            if (isNew) IconButton(onClick = { renameFor = folder }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Rename folder", tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Text("${list.size} feed${if (list.size == 1) "" else "s"}", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
                        }
                        list.forEach { p ->
                            PickRow(p, ticked[p.feed.id] == true, onTick = { ticked[p.feed.id] = it }, onChange = { changeFor = p })
                        }
                    }
                }
            }
            if (notSure.isNotEmpty()) item(key = "not-sure") {
                Column(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(cardShape).background(scheme.surfaceContainerHighest.copy(alpha = if (paper) 0f else 1f))) {
                    Row(Modifier.fillMaxWidth().clickable { notSureOpen = !notSureOpen }.foldsOpen(notSureOpen) { notSureOpen = !notSureOpen }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Text("Not sure (${notSure.size}) · stay where they are", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(start = 10.dp))
                        Icon(if (notSureOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = scheme.onSurfaceVariant)
                    }
                    AnimatedVisibility(notSureOpen) {
                        Column { notSure.forEach { p -> PickRow(p, null, onTick = {}, onChange = { changeFor = p }) } }
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
            if (!loading && placed.isNotEmpty()) Text(
                "Tap a feed to pick another folder", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = { job?.cancel(); onDone(null) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_not_now)) }
                Button(
                    shape = me.ash.reader.brief.ui.ledeButtonShape(),
                    onClick = {
                        applying = true
                        val chosenPicks = placed.filter { ticked[it.feed.id] == true }.map { it.copy(folder = folderOf(it)) }
                        scope.launch { val r = runCatching { sorter.apply(chosenPicks) }.getOrNull(); applying = false; onDone(r) }
                    },
                    enabled = !loading && !applying && toMove > 0,
                    modifier = Modifier.weight(1.6f).heightIn(min = 48.dp),
                ) { Text(if (applying) "Moving…" else "Move $toMove feed${if (toMove == 1) "" else "s"}") }
            }
        }
    }

    changeFor?.let { p ->
        val options = (existing + placed.mapNotNull { folderOf(it) }).distinctBy { it.lowercase() }
        var typed by remember(p) { mutableStateOf("") }
        InWindowAlertDialog(
            onDismissRequest = { changeFor = null },
            title = { Text(p.feed.label(), maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(options) { name ->
                        Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (name.equals(folderOf(p), true)) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { chosen[p.feed.id] = name; ticked[p.feed.id] = true; changeFor = null }.padding(vertical = 12.dp, horizontal = 8.dp))
                    }
                    item {
                        OutlinedTextField(typed, { typed = it.take(30) }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_new_folder)) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                    item {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_leave_where_it_is), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { chosen[p.feed.id] = null; ticked[p.feed.id] = false; changeFor = null }.padding(vertical = 12.dp, horizontal = 8.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = typed.isNotBlank(), onClick = { chosen[p.feed.id] = typed.trim(); ticked[p.feed.id] = true; changeFor = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_new_folder)) }
            },
            dismissButton = { TextButton(onClick = { changeFor = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }

    renameFor?.let { old ->
        var typed by remember(old) { mutableStateOf(old) }
        InWindowAlertDialog(
            onDismissRequest = { renameFor = null },
            title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_rename_folder)) },
            text = { OutlinedTextField(typed, { typed = it.take(30) }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = typed.isNotBlank(), onClick = {
                    // Every feed shown under this name follows the new one.
                    picks.forEach { p -> if (folderOf(p) == old) chosen[p.feed.id] = typed.trim() }
                    renameFor = null
                }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_rename)) }
            },
            dismissButton = { TextButton(onClick = { renameFor = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
}

@Composable
private fun PickRow(p: AiFolderSorter.Pick, ticked: Boolean?, onTick: (Boolean) -> Unit, onChange: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = onChange).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        FeedIcon(feedName = p.feed.label(), iconUrl = p.feed.icon, size = 30.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(p.feed.label(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (p.source) { AiFolderSorter.Source.Ai -> "AI · ${p.why}"; else -> p.why },
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (ticked != null) Checkbox(checked = ticked, onCheckedChange = onTick)
    }
}

@Composable
private fun ScopeChip(label: String, on: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(if (paper) 4.dp else 999.dp)
    Text(
        label, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
        color = if (on) (if (paper) scheme.surface else scheme.onSecondaryContainer) else scheme.onSurfaceVariant,
        modifier = Modifier.clip(shape)
            .background(if (on) (if (paper) scheme.onSurface else scheme.secondaryContainer) else Color.Transparent)
            .border(if (on && !paper) 2.dp else 1.dp, if (on) (if (paper) scheme.onSurface else scheme.primary) else scheme.outlineVariant, shape)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp),
    )
}
