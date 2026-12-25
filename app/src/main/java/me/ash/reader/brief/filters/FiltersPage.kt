@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.filters

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.rememberPressFeel
import androidx.compose.runtime.rememberCoroutineScope
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import me.ash.reader.brief.ui.StatTile
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.LocalContentColor
import me.ash.reader.brief.ui.Button // Brief You
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.content.Intent
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.filters.FilterLogEntry
import me.ash.reader.brief.filters.FilterReason
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.ui.page.common.ExtraName
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.service.AccountService
import me.ash.reader.brief.filters.BriefFilters
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.component.base.TextFieldDialog
import androidx.compose.foundation.text.input.rememberTextFieldState
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.theme.palette.onLight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.LaunchedEffect
import java.time.LocalDate
import java.time.YearMonth
import me.ash.reader.brief.ai.FewerTopicsCard
import me.ash.reader.brief.search.SettingsLazyColumn
import me.ash.reader.brief.search.SettingsSearch

@HiltViewModel
class FiltersViewModel
@Inject
constructor(val filters: BriefFilters, private val accountService: AccountService) : ViewModel() {
    private val _applied = MutableStateFlow<Int?>(null)
    val applied: StateFlow<Int?> = _applied.asStateFlow()

    init {
        // Drop entries for articles that were deleted since the app started.
        viewModelScope.launch { runCatching { filters.prune() } }
    }

    fun undo(entry: FilterLogEntry) {
        viewModelScope.launch { runCatching { filters.undo(entry) } }
    }

    fun resetUndone() {
        viewModelScope.launch { runCatching { filters.resetExemptions() } }
    }

    fun clearLog() {
        viewModelScope.launch { filters.clearLog() }
    }

    private val _watchedFound = MutableStateFlow<Int?>(null)
    /** How many new watched articles Apply now found on the Watched tab. */
    val watchedFound: StateFlow<Int?> = _watchedFound.asStateFlow()

    fun watchNow() {
        _watchedFound.value = null
        viewModelScope.launch {
            val before = WatchedWords.log.size
            runCatching { filters.apply(accountService.getCurrentAccountId()) }
            _watchedFound.value = (WatchedWords.log.size - before).coerceAtLeast(0)
        }
    }

    fun applyNow() {
        _applied.value = null
        viewModelScope.launch {
            _applied.value = runCatching { filters.apply(accountService.getCurrentAccountId()) }.getOrDefault(0)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltersPage(onBack: () -> Unit, viewModel: FiltersViewModel = hiltViewModel()) {
    val keywords = viewModel.filters.mutedKeywords.collectAsStateValue()
    val dupes = viewModel.filters.hideDuplicates.collectAsStateValue()
    val applied = viewModel.applied.collectAsStateValue()
    val log = viewModel.filters.log.collectAsStateValue()
    val undoneCount = viewModel.filters.exemptCount.collectAsStateValue()
    val context = LocalContext.current

    var addDialogVisible by rememberSaveable { mutableStateOf(false) }
    var addWatchedVisible by rememberSaveable { mutableStateOf(false) }
    // Watched (0) or Muted (1); Muted, on the left, first.
    var tab by rememberSaveable { mutableStateOf(1) }
    // Lede (26 Dec): what the settings search leads to may be on the other tab.
    val wanted = SettingsSearch.target
    val watchedName = stringResource(R.string.filters_watched)
    LaunchedEffect(wanted) { if (wanted != null) tab = if (wanted == watchedName) 0 else 1 }
    val watched = WatchedWords.words
    val watchedLog = WatchedWords.log
    val watchedFound = viewModel.watchedFound.collectAsStateValue()
    // Older days are grouped by reason (duplicate stories, then each keyword), each group closed
    // until tapped; an open group shows a few articles at a time. Today's are always shown.
    var openGroups by rememberSaveable { mutableStateOf(setOf<String>()) }
    var shownInGroup by remember { mutableStateOf(mapOf<String, Int>()) }
    // Earlier days sit under their month; every month starts closed. // Brief You
    var openMonths by rememberSaveable { mutableStateOf(setOf<String>()) }
    val mutedCount = log.count { it.reason == FilterReason.MutedKeyword }
    val duplicateCount = log.count { it.reason == FilterReason.Duplicate }
    // The filtered articles, newest first, under Today / Yesterday / a date.
    // Duplicates of one story are grouped under it.
    val days =
        remember(log) {
            log.sortedByDescending { it.at }.groupBy { dayOf(it.at) }.mapValues { logRows(it.value) }
        }

    // Read You's settings-page scaffold (deprecated by Read You, but all of Read You's settings
    // pages still use it), so this page looks like the others.
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor =
            MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            // One list: the header (title, tiles, tabs), then the chosen tab's part.
            SettingsLazyColumn { // Brief You: scrolls to a setting picked in the settings search
                item {
                    DisplayText(text = stringResource(R.string.filters_settings), desc = "")
                    Spacer(Modifier.height(8.dp))
                    // At a glance: what the filters have caught recently.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.NotificationsOff,
                            onClick = { tab = 1 },
                            value = mutedCount.toString(),
                            label = pluralStringResource(R.plurals.filters_stat_muted, mutedCount),
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.ContentCopy,
                            onClick = { tab = 1 },
                            value = duplicateCount.toString(),
                            label =
                                pluralStringResource(R.plurals.filters_stat_duplicates, duplicateCount),
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Visibility,
                            onClick = { tab = 0 },
                            value = watchedLog.size.toString(),
                            label = pluralStringResource(R.plurals.filters_stat_watched, watchedLog.size),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    // Muted on the left, watched on the right.
                    FilterTabs(page = tab) { tab = it }
                    Spacer(Modifier.height(8.dp))
                }
                if (tab == 0) {
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.filters_watched),
                    )
                    Spacer(Modifier.height(8.dp))
                    // Watched words, the opposite of muted ones, in a card like theirs: the words
                    // as tertiary chips with an eye (tap one to stop watching it) and Add.
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(Corner.Tile),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ShapeIcon(Icons.Outlined.Visibility, MaterialShapes.Cookie7Sided)
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = stringResource(R.string.filters_watched),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = watched.size.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                watched.forEach { word ->
                                    InputChip(
                                        selected = false,
                                        onClick = { WatchedWords.remove(context, word) },
                                        label = { Text(word) },
                                        shape = CircleShape,
                                        trailingIcon = {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.filters_remove, word),
                                                modifier = Modifier.size(InputChipDefaults.IconSize),
                                            )
                                        },
                                    )
                                }
                                AssistChip(
                                    onClick = { addWatchedVisible = true },
                                    label = { Text(stringResource(R.string.filters_add)) },
                                    shape = CircleShape,
                                    colors =
                                        AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                    border = null,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(AssistChipDefaults.IconSize),
                                        )
                                    },
                                )
                            }
                            if (watched.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.filters_watched_none),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            // Look through recent articles now, with what it found next to the button.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = viewModel::watchNow,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(stringResource(R.string.filters_apply_now))
                                }
                                watchedFound?.let {
                                    Spacer(Modifier.width(12.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = pluralStringResource(R.plurals.filters_watched_found, it, it),
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(if (watchedLog.isEmpty()) 28.dp else 20.dp))
                }
                // Recently watched, laid out like Recently filtered: today's articles in full,
                // earlier days under their date with one closed row per word and its count.
                if (watchedLog.isNotEmpty()) {
                    item(key = "watched-head") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Subtitle(modifier = Modifier.weight(1f), text = stringResource(R.string.filters_watched_log))
                            TextButton(onClick = { WatchedWords.clearLog() }) {
                                Text(stringResource(R.string.filters_log_clear))
                            }
                        }
                    }
                    val openWatched = { entry: WatchedEntry ->
                        context.startActivity(
                            Intent(context, MainActivity::class.java).putExtra(ExtraName.ARTICLE_ID, entry.articleId)
                        )
                    }
                    val watchedDays = watchedLog.groupBy { dayOf(it.at) }
                    val todayDay = LocalDate.now().toEpochDay()
                    watchedDays[todayDay]?.let { rows ->
                        item(key = "watched-day-$todayDay") {
                            Text(
                                text = dayLabel(todayDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.animateItem().padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
                            )
                        }
                        itemsIndexed(rows, key = { _, it -> "watched-today-${it.articleId}" }) { index, entry ->
                            Box(Modifier.animateItem()) {
                                WatchedLogCard(entry, groupShape(index, rows.size)) { openWatched(entry) }
                            }
                        }
                    }
                    watchedDays.filterKeys { it != todayDay }.forEach { (day, dayRows) ->
                        item(key = "watched-day-$day") {
                            Text(
                                text = dayLabel(day),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.animateItem().padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
                            )
                        }
                        dayRows.groupBy { it.word }.forEach { (word, rows) ->
                            val key = "watch-$day-$word"
                            val isOpen = key in openGroups
                            item(key = "group-$key") {
                                ReasonGroupRow(
                                    title = stringResource(R.string.filters_group_keyword, word),
                                    count = rows.size,
                                    open = isOpen,
                                    modifier = Modifier.animateItem(),
                                    onClick = {
                                        openGroups = if (isOpen) openGroups - key else openGroups + key
                                        if (isOpen) shownInGroup = shownInGroup - key
                                    },
                                )
                            }
                            if (isOpen) {
                                val shown = rows.take(shownInGroup[key] ?: GROUP_PAGE)
                                itemsIndexed(shown, key = { _, it -> "$key-${it.articleId}" }) { index, entry ->
                                    Box(Modifier.animateItem()) {
                                        WatchedLogCard(entry, groupShape(index, shown.size)) { openWatched(entry) }
                                    }
                                }
                                val more = rows.size - shown.size
                                if (more > 0) {
                                    item(key = "more-$key") {
                                        TextButton(
                                            onClick = { shownInGroup = shownInGroup + (key to shown.size + GROUP_PAGE * 4) },
                                            modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp),
                                        ) {
                                            Text(stringResource(R.string.filters_show_more, more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "watched-end") { Spacer(Modifier.height(28.dp)) }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(Corner.Card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            ShapeIcon(Icons.Outlined.Info, MaterialShapes.Cookie4Sided, tonal = true)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.filters_watched_desc),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
                } else {
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.filters_keywords),
                    )
                    Spacer(Modifier.height(8.dp))
                    // The muted keywords in one card: a header with how many, the words as
                    // removable chips with an Add chip at the end, and Apply now at the bottom.
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(Corner.Tile),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                      Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ShapeIcon(Icons.Outlined.NotificationsOff, MaterialShapes.Cookie7Sided)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.filters_keywords),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = keywords.size.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            keywords.forEach { word ->
                                InputChip(
                                    selected = false,
                                    onClick = { viewModel.filters.removeKeyword(word) },
                                    label = { Text(word) },
                                    shape = CircleShape,
                                    trailingIcon = {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription =
                                                stringResource(R.string.filters_remove, word),
                                            modifier = Modifier.size(InputChipDefaults.IconSize),
                                        )
                                    },
                                )
                            }
                            AssistChip(
                                onClick = { addDialogVisible = true },
                                label = { Text(stringResource(R.string.filters_add)) },
                                shape = CircleShape,
                                colors =
                                    AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                border = null,
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                                    )
                                },
                            )
                        }
                        if (keywords.isEmpty()) {
                            Text(
                                text = stringResource(R.string.filters_none),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        // Run the filters now, with what they caught next to the button.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = viewModel::applyNow,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(stringResource(R.string.filters_apply_now))
                            }
                            applied?.let {
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = pluralStringResource(R.plurals.filters_caught, it, it),
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                      }
                    }
                    FewerTopicsCard() // Lede: "See fewer on this topic", with Undo
                    Spacer(Modifier.height(if (undoneCount > 0) 12.dp else 24.dp))
                    // Articles brought back with Undo are skipped from then on; this lets the
                    // filters catch them again.
                    if (undoneCount > 0) {
                        SettingItem(
                            title = stringResource(R.string.filters_reset_undone),
                            desc =
                                pluralStringResource(
                                    R.plurals.filters_reset_undone_desc,
                                    undoneCount,
                                    undoneCount,
                                ),
                            onClick = viewModel::resetUndone,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
                item {
                    Subtitle(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = stringResource(R.string.filters_duplicates),
                    )
                    Spacer(Modifier.height(8.dp))
                    // The switch in its own card, with its icon on an Expressive shape.
                    Surface(
                        onClick = { viewModel.filters.setHideDuplicates(!dupes) },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(Corner.Card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ShapeIcon(Icons.Outlined.ContentCopy, MaterialShapes.Cookie4Sided)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.filters_dupes),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.filters_dupes_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            RYSwitch(activated = dupes, label = stringResource(R.string.filters_dupes)) { viewModel.filters.setHideDuplicates(!dupes) }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Subtitle(
                            modifier = Modifier.weight(1f),
                            text = stringResource(R.string.filters_log),
                        )
                        if (log.isNotEmpty()) {
                            TextButton(onClick = viewModel::clearLog) {
                                Text(stringResource(R.string.filters_log_clear))
                            }
                        }
                    }
                    if (log.isEmpty()) {
                        Text(
                            text = stringResource(R.string.filters_log_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    }
                }
                val open = { articleId: String ->
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .putExtra(ExtraName.ARTICLE_ID, articleId)
                    )
                }
                // One day's filtered articles: duplicates grouped under the story that was kept.
                fun dayRows(day: Long, entries: List<LogRow>, header: Boolean) {
                    if (header) {
                        item(key = "day-$day") {
                            Text(
                                text = dayLabel(day),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
                            )
                        }
                    }
                    itemsIndexed(entries, key = { _, it -> it.key }) { index, row ->
                        Box(Modifier.animateItem()) {
                        when (row) {
                            is LogRow.Single ->
                                FilterLogCard(
                                    entry = row.entry,
                                    shape = groupShape(index, entries.size),
                                    onOpen = { open(row.entry.articleId) },
                                    onUndo = { viewModel.undo(row.entry) },
                                )
                            is LogRow.Duplicates ->
                                DuplicateGroupCard(
                                    group = row,
                                    shape = groupShape(index, entries.size),
                                    onOpen = open,
                                    onUndo = { viewModel.undo(it) },
                                )
                        }
                        }
                    }
                }
                val today = LocalDate.now().toEpochDay()
                val earlier = days.filterKeys { it != today }
                val todayRows = days[today]
                if (todayRows != null) {
                    dayRows(today, todayRows, header = true)
                } else if (earlier.isNotEmpty()) {
                    item(key = "nothing-today") {
                        Text(
                            text = stringResource(R.string.filters_nothing_today),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    }
                }
                // Earlier days: a row per month (closed to start), opening to a row per day, and a
                // day opening to its articles. Neighbouring closed rows join into one group. // Brief You
                val months = earlier.entries.groupBy { YearMonth.from(LocalDate.ofEpochDay(it.key)) }.entries.toList()
                if (months.isNotEmpty()) {
                    item(key = "earlier-label") {
                        Text(
                            text = stringResource(R.string.filters_earlier),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 8.dp),
                        )
                    }
                }
                fun filteredIn(rows: List<LogRow>) = rows.sumOf { if (it is LogRow.Duplicates) it.copies.size else 1 }
                months.forEachIndexed { mi, (month, monthDays) ->
                    val monthKey = month.toString()
                    val monthOpen = monthKey in openMonths
                    // The run of closed months this row belongs to (an open month stands alone).
                    var from = mi
                    while (from > 0 && months[from - 1].key.toString() !in openMonths) from--
                    var to = mi
                    while (to < months.lastIndex && months[to + 1].key.toString() !in openMonths) to++
                    val shape = if (monthOpen) groupShape(0, 1) else groupShape(mi - from, to - from + 1)
                    item(key = "month-$monthKey") {
                        FilterRow(
                            title = monthLabel(month),
                            count = monthDays.sumOf { (_, rows) -> filteredIn(rows) },
                            open = monthOpen,
                            shape = shape,
                            modifier = Modifier.animateItem(),
                            onClick = { openMonths = if (monthOpen) openMonths - monthKey else openMonths + monthKey },
                        )
                    }
                    if (monthOpen) {
                        item(key = "month-gap-$monthKey") { Spacer(Modifier.height(10.dp)) }
                        monthDays.forEachIndexed { di, (day, entries) ->
                            val dayKey = "day-$day"
                            val dayOpen = dayKey in openGroups
                            item(key = "daygroup-$day") {
                                FilterRow(
                                    title = dayLabel(day),
                                    count = filteredIn(entries),
                                    open = dayOpen,
                                    shape = if (dayOpen) groupShape(0, 1) else groupShape(di, monthDays.size),
                                    raised = true,
                                    label = LocalDate.ofEpochDay(day).dayOfMonth.toString(),
                                    modifier = Modifier.animateItem(),
                                    onClick = {
                                        openGroups = if (dayOpen) openGroups - dayKey else openGroups + dayKey
                                        if (dayOpen) shownInGroup = shownInGroup - dayKey
                                    },
                                )
                            }
                            if (dayOpen) {
                                item(key = "daygap-$day") { Spacer(Modifier.height(6.dp)) }
                                val shown = entries.take(shownInGroup[dayKey] ?: GROUP_PAGE)
                                itemsIndexed(shown, key = { _, it -> "$dayKey-" + it.key }) { index, row ->
                                    Box(Modifier.animateItem()) {
                                        val cardShape = groupShape(index, shown.size)
                                        when (row) {
                                            is LogRow.Single ->
                                                FilterLogCard(
                                                    entry = row.entry,
                                                    shape = cardShape,
                                                    onOpen = { open(row.entry.articleId) },
                                                    onUndo = { viewModel.undo(row.entry) },
                                                )
                                            is LogRow.Duplicates ->
                                                DuplicateGroupCard(
                                                    group = row,
                                                    shape = cardShape,
                                                    onOpen = open,
                                                    onUndo = { viewModel.undo(it) },
                                                )
                                        }
                                    }
                                }
                                val more = entries.size - shown.size
                                if (more > 0) {
                                    item(key = "more-$dayKey") {
                                        TextButton(
                                            onClick = { shownInGroup = shownInGroup + (dayKey to shown.size + GROUP_PAGE * 4) },
                                            modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp),
                                        ) {
                                            Text(stringResource(R.string.filters_show_more, more))
                                        }
                                    }
                                }
                                item(key = "dayend-$day") { Spacer(Modifier.height(6.dp)) }
                            }
                        }
                        item(key = "month-end-$monthKey") { Spacer(Modifier.height(10.dp)) }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(Corner.Card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            ShapeIcon(Icons.Outlined.Info, MaterialShapes.Cookie4Sided, tonal = true)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.filters_intro),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
                }
            }
        },
    )

    if (addWatchedVisible) {
        val draft = rememberTextFieldState()
        TextFieldDialog(
            textFieldState = draft,
            visible = true,
            title = stringResource(R.string.filters_add_watched),
            icon = Icons.Outlined.Visibility,
            placeholder = stringResource(R.string.filters_add_hint),
            confirmText = stringResource(R.string.filters_add),
            onDismissRequest = { addWatchedVisible = false },
            onConfirm = { word ->
                if (word.isNotBlank()) WatchedWords.add(context, word.trim())
                addWatchedVisible = false
            },
        )
    }
    // Only composed while open, so it starts empty every time.
    if (addDialogVisible) {
        val draft = rememberTextFieldState()
        TextFieldDialog(
            textFieldState = draft,
            visible = true,
            title = stringResource(R.string.filters_add_keyword),
            icon = Icons.Outlined.NotificationsOff,
            placeholder = stringResource(R.string.filters_add_hint),
            confirmText = stringResource(R.string.filters_add),
            onDismissRequest = { addDialogVisible = false },
            onConfirm = { word ->
                if (word.isNotBlank()) viewModel.filters.addKeyword(word.trim())
                addDialogVisible = false
            },
        )
    }
}
