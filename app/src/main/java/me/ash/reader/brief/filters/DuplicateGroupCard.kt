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
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.graphics.shapes.RoundedPolygon
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.asOneOfSeveral
import me.ash.reader.brief.ui.foldsOpen

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from FiltersPage.kt, which had grown to 1391 lines.

/**
 * The two tabs, muted on the left and watched on the right, as one joined pill (the chosen half
 * filled, its icon with it), like the app's other joined buttons.
 */
@Composable
internal fun FilterTabs(page: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        listOf(
                Triple(Icons.Outlined.NotificationsOff, R.string.filters_tab_muted, 1),
                Triple(Icons.Outlined.Visibility, R.string.filters_tab_watched, 0),
            )
            .forEachIndexed { position, (icon, label, index) ->
                val selected = page == index
                val outer = Group.Outer
                val inner = Group.Inner
                val color by
                    androidx.compose.animation.animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        label = "tab",
                    )
                Surface(
                    selected = selected,
                    onClick = { onSelect(index) },
                    color = color,
                    contentColor =
                        if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape =
                        if (position == 0) RoundedCornerShape(outer, inner, inner, outer)
                        else RoundedCornerShape(inner, outer, outer, inner),
                    modifier = Modifier.weight(1f).height(48.dp).asOneOfSeveral(),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
    }
}

/** One watched article: its title and feed, on the eye's shape; tap to open it. */
@Composable
internal fun WatchedLogCard(entry: WatchedEntry, shape: RoundedCornerShape, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.5.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.size(36.dp)
                        .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie7Sided.toShape()))
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                // Like a filtered article's row: the word as a small chip, then the feed.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = stringResource(R.string.filters_reason_watched, entry.word),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.filters_from_feed, entry.feedName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

/** One filtered article: its title, the feed and why it was filtered, and Undo. */
@Composable
internal fun FilterLogCard(
    entry: FilterLogEntry,
    shape: RoundedCornerShape,
    onOpen: () -> Unit,
    onUndo: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.5.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Why it was filtered, at a glance: a muted word or a duplicate story.
            val muted = entry.reason == FilterReason.MutedKeyword
            Box(
                modifier =
                    Modifier.size(36.dp)
                        .clip(me.ash.reader.brief.list.ledeBadgeShape((if (muted) MaterialShapes.Cookie7Sided else MaterialShapes.Cookie4Sided).toShape()))
                        .background(
                            if (muted) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (muted) Icons.Outlined.NotificationsOff else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint =
                        if (muted) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Why it was filtered, as a small chip.
                    Surface(
                        color =
                            if (muted) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor =
                            if (muted) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text =
                                when (entry.reason) {
                                    FilterReason.MutedKeyword ->
                                        stringResource(R.string.filters_reason_muted, entry.detail)
                                    FilterReason.Duplicate ->
                                        stringResource(
                                            R.string.filters_reason_duplicate,
                                            entry.detailFeed ?: entry.detail,
                                        )
                                },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    // The feed this copy came from (the chip names the feed that had it first).
                    Text(
                        text = stringResource(R.string.filters_from_feed, entry.feedName) + " · " + timeOf(entry.at), // Brief You: when it was filtered
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
                    )
                }
                // For a duplicate: the original story it repeats.
                if (entry.reason == FilterReason.Duplicate && entry.detailFeed != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.filters_original_story, entry.detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onUndo) {
                Icon(
                    Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = stringResource(R.string.filters_log_undo),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** A row of the filtered list: one muted article, or the hidden copies of one story. */
internal sealed interface LogRow {
    val key: String

    data class Single(val entry: FilterLogEntry) : LogRow {
        override val key: String
            get() = entry.articleId
    }

    data class Duplicates(
        val originalTitle: String,
        val originalFeed: String?,
        val originalId: String?,
        val copies: List<FilterLogEntry>,
    ) : LogRow {
        override val key: String
            get() = "dupes-" + copies.first().articleId
    }
}

/** A day's filtered articles as rows: duplicates of the same story together, in list order. */
internal fun logRows(entries: List<FilterLogEntry>): List<LogRow> {
    val groups = LinkedHashMap<Any, MutableList<FilterLogEntry>>()
    for (entry in entries) {
        val key: Any =
            if (entry.reason == FilterReason.Duplicate) Triple(entry.detailId, entry.detailFeed, entry.detail)
            else entry.articleId
        groups.getOrPut(key) { mutableListOf() } += entry
    }
    return groups.values.map { list ->
        val first = list.first()
        if (first.reason == FilterReason.Duplicate) {
            LogRow.Duplicates(
                originalTitle = first.detail,
                originalFeed = first.detailFeed,
                originalId = first.detailId,
                copies = list,
            )
        } else {
            LogRow.Single(first)
        }
    }
}

/**
 * The story that was published first (its feed and title; tap to open it, when known), with the
 * copies that were marked as read under it: each with its feed, and Undo.
 */
@Composable
internal fun DuplicateGroupCard(
    group: LogRow.Duplicates,
    shape: RoundedCornerShape,
    onOpen: (String) -> Unit,
    onUndo: (FilterLogEntry) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.5.dp),
    ) {
        Column {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .then(
                            if (group.originalId != null) Modifier.clickable { onOpen(group.originalId) }
                            else Modifier
                        )
                        .padding(start = 14.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier.size(36.dp)
                            .clip(me.ash.reader.brief.list.ledeBadgeShape(MaterialShapes.Cookie4Sided.toShape()))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                            group.originalFeed?.let { stringResource(R.string.filters_kept_unread_from, it) }
                                ?: stringResource(R.string.filters_kept_unread),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = group.originalTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            group.copies.forEach { copy ->
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clickable { onOpen(copy.articleId) }
                            .padding(start = 62.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // The hidden copy: which feed it came from, and its own title.
                    Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.filters_hidden_from, copy.feedName) + " · " + timeOf(copy.at), // when it was hidden
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = copy.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Undo on a soft round background.
                    IconButton(
                        onClick = { onUndo(copy) },
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = stringResource(R.string.filters_log_undo),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** "Earlier (12)": opens and closes the filtered articles of the days before today. */
/** A reason's filtered articles on an earlier day, closed: its name, how many, and an arrow. */
@Composable
internal fun ReasonGroupRow(title: String, count: Int, open: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "group arrow")
    Surface(
        onClick = onClick,
        color = if (open) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (open) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(Corner.Card),
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp).foldsOpen(open, onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = turn },
            )
        }
    }
}

/**
 * A month or a day in the log: a calendar icon on a cookie, the name, how many were filtered and an
 * arrow. Neighbours join into a group by [shape]; [raised] is the paler tone used for days. // Brief You
 */
@Composable
internal fun FilterRow(
    title: String,
    count: Int,
    open: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    label: String? = null, // Brief You: the day's date number on its icon (months keep the calendar)
    onClick: () -> Unit,
) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "filter row arrow")
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color =
            when {
                open -> scheme.secondaryContainer
                raised -> scheme.surfaceContainerHigh
                else -> scheme.surfaceContainer
            },
        contentColor = if (open) scheme.onSecondaryContainer else scheme.onSurface,
        shape = shape,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.5.dp).foldsOpen(open, onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapeIcon(Icons.Outlined.CalendarMonth, MaterialShapes.Cookie7Sided, tonal = open, label = label)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = stringResource(R.string.filters_n_filtered, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (open) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                )
            }
            Box(
                modifier =
                    Modifier.size(32.dp)
                        .clip(CircleShape)
                        .background(if (open) scheme.onSecondaryContainer.copy(alpha = 0.16f) else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.graphicsLayer { rotationZ = turn })
            }
        }
    }
}

/** How many articles an opened group shows at first ("Show more" adds more). */
internal const val GROUP_PAGE = 5

/** An icon on a small Expressive shape, for the cards on this page. */
@Composable
internal fun ShapeIcon(
    icon: ImageVector,
    shape: RoundedPolygon,
    tonal: Boolean = false,
    label: String? = null, // Brief You: a number on the shape instead of the icon (days in the log)
) {
    Box(
        modifier =
            Modifier.size(40.dp)
                .clip(me.ash.reader.brief.list.ledeBadgeShape(shape.toShape())) // Lede (owner, 24 Dec): a square tile in E-ink, a circle in Classic
                .background(
                    if (tonal) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.1f)
                    else MaterialTheme.colorScheme.secondaryContainer
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                color = if (tonal) LocalContentColor.current else MaterialTheme.colorScheme.onSecondaryContainer,
            )
        } else {
            Icon(
                icon,
                contentDescription = null,
                tint = if (tonal) LocalContentColor.current else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Big corners on the outside of a group, small ones between its cards. */
internal fun groupShape(position: Int, size: Int): RoundedCornerShape =
    me.ash.reader.brief.ui.groupShape(position, size)

/** The day a time falls on, as days since the epoch in the phone's time zone. */
internal fun dayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()

/** The time of day a filtered article was caught, in the phone's own style (14:32 or 2:32 PM). */
private fun timeOf(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

/** "November 2026". */
internal fun monthLabel(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()) + " " + month.year

@Composable
internal fun dayLabel(day: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when (day) {
        today -> stringResource(R.string.filters_today)
        today - 1 -> stringResource(R.string.filters_yesterday)
        else ->
            LocalDate.ofEpochDay(day)
                .format(
                    DateTimeFormatter.ofLocalizedDate(
                        FormatStyle.MEDIUM
                    )
                )
    }
}
