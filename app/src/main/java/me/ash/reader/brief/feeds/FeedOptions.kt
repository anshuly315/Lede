package me.ash.reader.brief.feeds

import me.ash.reader.brief.ui.pickOne
import androidx.compose.foundation.layout.padding
import me.ash.reader.brief.ui.selectedLookClip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import me.ash.reader.R
import me.ash.reader.brief.ui.SheetActions
import me.ash.reader.brief.ui.SheetSection
import me.ash.reader.brief.ui.SheetTile
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.RYSelectionChip
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook

/**
 * A feed's settings, in the app's sheet design: how it opens and notifies as three tiles in one
 * row (lit when on), its group as one sideways row of chips, then the two actions side by side
 * ([clear], [remove]). Used by Add a feed (which has no actions). A feed's own sheet is [FeedSheetMix]
 * since 24 Dec; a folder's "More" page uses [SettingTiles] and [GroupChips] from here.
 */
@Composable
fun FeedOptions(
    fullContent: Boolean,
    browser: Boolean,
    notification: Boolean,
    onFullContent: () -> Unit,
    onBrowser: () -> Unit,
    onNotification: () -> Unit,
    groups: List<Group>,
    selectedGroupId: String,
    onGroupClick: (String) -> Unit,
    onAddNewGroup: () -> Unit,
    showGroup: Boolean = true,
    isMoveToGroup: Boolean = false,
    clear: Pair<String, () -> Unit>? = null,
    remove: Pair<String, () -> Unit>? = null,
) {
    Column {
        SettingTiles(
            fullContent = fullContent,
            browser = browser,
            notification = notification,
            onFullContent = onFullContent,
            onBrowser = onBrowser,
            onNotification = onNotification,
        )
        if (showGroup) {
            Spacer(Modifier.height(20.dp))
            SheetSection(stringResource(if (isMoveToGroup) R.string.move_to_group else R.string.add_to_group))
            GroupChips(groups, selectedGroupId, onGroupClick, onAddNewGroup)
        }
        if (clear != null) {
            Spacer(Modifier.height(20.dp))
            SheetActions(clear, remove)
        }
    }
}

/**
 * Full content, In browser and Notify as tiles. With a value they switch; with null (a group's
 * sheet) they only act, and the group asks before applying to all its feeds.
 */
@Composable
fun SettingTiles(
    fullContent: Boolean?,
    browser: Boolean?,
    notification: Boolean?,
    onFullContent: () -> Unit,
    onBrowser: () -> Unit,
    onNotification: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        SheetTile(Icons.AutoMirrored.Outlined.Article, stringResource(R.string.sheet_full_content), fullContent, onFullContent, Modifier.weight(1f))
        SheetTile(Icons.Outlined.OpenInBrowser, stringResource(R.string.sheet_browser), browser, onBrowser, Modifier.weight(1f))
        SheetTile(Icons.Outlined.Notifications, stringResource(R.string.sheet_notify), notification, onNotification, Modifier.weight(1f))
    }
}

/**
 * The groups as chips that wrap onto as many lines as they need, so every group is in view without
 * scrolling (Lede: it was one sideways row), and a round + for a new group at the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupChips(
    groups: List<Group>,
    selectedGroupId: String,
    onGroupClick: (String) -> Unit,
    onAddNewGroup: (() -> Unit)? = null,
) {
    // Lede (owner, 22 Dec, mock-up move-to-folder, pick B): the same choice boxes as the rest of the sheet, three across,
    // so the folder picker follows Classic, Expressive and E-ink as they do (it was a row of pills).
    val cells: List<Group?> = groups + (if (onAddNewGroup != null) listOf<Group?>(null) else emptyList())
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(3).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { g ->
                    val on = g != null && g.id == selectedGroupId
                    Box(
                        modifier = Modifier.weight(1f).height(40.dp)
                            .selectedLookClip(on, RoundedCornerShape(Corner.Small))
                            .then(
                                if (g == null) Modifier.clickable { LedeHaptics.tap(); onAddNewGroup?.invoke() }
                                else Modifier.pickOne(on) { LedeHaptics.tap(); onGroupClick(g.id) }
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            g?.name ?: "+ New",
                            style = MaterialTheme.typography.labelLarge, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on),
                        )
                    }
                }
                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Fades the row's start and end out while there's more to scroll that way. */
private fun Modifier.fadingEdgesHorizontal(state: LazyListState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val edge = 32.dp.toPx()
            if (state.canScrollBackward) {
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = edge),
                    blendMode = BlendMode.DstIn,
                    size = size.copy(width = edge),
                )
            }
            if (state.canScrollForward) {
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - edge, endX = size.width),
                    topLeft = Offset(size.width - edge, 0f),
                    blendMode = BlendMode.DstIn,
                    size = size.copy(width = edge),
                )
            }
        }
