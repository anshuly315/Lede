package me.ash.reader.ui.page.home.feeds.drawer.group

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.ui.draw.clip // Brief You
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue // Brief You
import androidx.compose.runtime.setValue // Brief You
import androidx.compose.runtime.mutableStateOf // Brief You
import androidx.compose.runtime.remember // Brief You
import androidx.compose.foundation.clickable // Brief You
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.foundation.layout.FlowRow
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.RenameDialog
import me.ash.reader.ui.component.base.RYSelectionChip
import me.ash.reader.ui.ext.*
import me.ash.reader.ui.interaction.alphaIndicationClickable
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import me.ash.reader.brief.feeds.FeedIconDialog
import me.ash.reader.brief.feeds.FolderIconRequest
import me.ash.reader.brief.feeds.GroupColourPicker
import me.ash.reader.brief.feeds.GroupIconQuickRow
import me.ash.reader.brief.feeds.GroupIconTile
import me.ash.reader.brief.feeds.GroupIcons
import me.ash.reader.brief.feeds.FolderMore
import me.ash.reader.brief.feeds.FolderSheetMix
import me.ash.reader.brief.feeds.GroupColourStoriesRow
import me.ash.reader.brief.feeds.TopicFolderSearchCard
import me.ash.reader.brief.list.OwnLookRow
import me.ash.reader.brief.ui.OptionSheet
import me.ash.reader.brief.ui.OptionSheetDialogs
import me.ash.reader.brief.ui.SheetHeader
import me.ash.reader.brief.ui.SheetSwitch

@Composable
fun GroupOptionDrawer(
    drawerState: SheetSwitch = me.ash.reader.brief.ui.rememberSheetSwitch(), // Brief You: Material 3 sheet
    viewModel: GroupOptionViewModel = hiltViewModel(),
    content: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val groupOptionUiState = viewModel.groupOptionUiState.collectAsStateValue()
    val group = groupOptionUiState.group
    val toastString = stringResource(R.string.rename_toast, groupOptionUiState.newName)
    // Brief You: the group's icon, chosen like a feed's (a Material icon, an image, or back to the folder).
    var showIconDialog by remember { mutableStateOf(false) } // Brief You
    val iconScope = rememberCoroutineScope() // Brief You
    val imagePicker = // Brief You
        androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> // Brief You
            val id = group?.id // Brief You
            if (uri != null && id != null) iconScope.launch { // Brief You
                runCatching { GroupIcons.setImage(context, id, uri) }.onFailure { context.showToast(it.message) } // Brief You
            } // Brief You
        } // Brief You
    // Lede (owner, 14 Dec): the held folder's menu card asks for the full icon picker with "All icons".
    if (showIconDialog || FolderIconRequest.open) OptionSheetDialogs { // Brief You: above the sheet
        FeedIconDialog( // Brief You
            onSymbol = { n -> group?.id?.let { GroupIcons.setSymbol(context, it, n) } }, // Brief You: Material icons
            onEmoji = { e -> group?.id?.let { GroupIcons.setEmoji(context, it, e) } }, // Brief You: or any emoji
            current = group?.id?.let { GroupIcons.icons[it] }, // Brief You
            onImage = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, // Brief You
            onWebsiteIcon = { group?.id?.let { GroupIcons.clear(context, it) } }, // Brief You
            onDismiss = { showIconDialog = false; FolderIconRequest.open = false }, // Brief You
            resetLabel = stringResource(R.string.group_icon_folder), // Brief You
            resetIcon = Icons.Outlined.Folder, // Brief You
            header = { GroupColourPicker(group?.id, inDialog = true) }, // Lede (owner, 13 Dec): colour beside the icon
        ) // Brief You
    } // Brief You

    // Brief You: the app's Material 3 sheet (was Read You's Material 2 one), in the app's sheet design.
    OptionSheet(drawerState) { // Brief You
        SheetHeader( // Brief You
            icon = { GroupIconTile(group?.id.orEmpty(), Modifier.clip(RoundedCornerShape(16.dp)).clickable { showIconDialog = true }, size = 48.dp) }, // Brief You: tap to change
            title = { // Brief You: tap the name to rename
                Text( // Brief You
                    modifier = Modifier.alphaIndicationClickable { if (viewModel.rssService.get().updateSubscription) viewModel.showRenameDialog() }, // Brief You
                    text = group?.name ?: stringResource(R.string.unknown), // Brief You
                    style = MaterialTheme.typography.titleLarge, // Brief You
                    color = MaterialTheme.colorScheme.onSurface, // Brief You
                    maxLines = 1, // Brief You
                    overflow = TextOverflow.Ellipsis, // Brief You
                ) // Brief You
            }, // Brief You
            subtitle = { // Brief You
                Text( // Brief You
                    text = stringResource(R.string.group_option_tips), // Brief You
                    style = MaterialTheme.typography.bodyMedium, // Brief You
                    color = MaterialTheme.colorScheme.onSurfaceVariant, // Brief You
                ) // Brief You
            }, // Brief You
        ) // Brief You
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { // Brief You
            TopicFolderSearchCard(group?.id) // Lede (owner, 19 Dec, step 4): a topic folder's words, Edit search, Pause
            // Lede (owner, 13 Dec): the folder's look first: its colour, its icon (quick picks and More), the stories switch.
            // Lede (owner, 24 Dec, "no repeats"): opened from the folder's long-press box, which has Colour and Icon, the
            // page leaves them out and keeps only the stories switch; opened on its own it keeps them (see FolderMore).
            if (FolderMore.fromCard) GroupColourStoriesRow(group?.id, Modifier.padding(bottom = 16.dp))
            else GroupColourPicker(group?.id, iconRow = { GroupIconQuickRow(group?.id) { showIconDialog = true } })
            OwnLookRow(group?.id?.let { "group:$it" }) // Brief You (Lede): "Own look · Reset"
            // Lede (owner, 24 Dec): the rest in the feed sheet's pieces. Each of the three asks before applying to all its
            // feeds, and so does a move; AI titles is the folder's own choice (21 Dec).
            FolderSheetMix(
                groupId = group?.id,
                onFullContent = { viewModel.showAllParseFullContentDialog() },
                onBrowser = { viewModel.showAllOpenInBrowserDialog() },
                onNotification = { viewModel.showAllAllowNotificationDialog() },
                others = if (viewModel.rssService.get().moveSubscription) groupOptionUiState.groups.filter { it.id != group?.id } else emptyList(),
                onMoveTo = { viewModel.showAllMoveToGroupDialog(it) },
                clear = stringResource(R.string.clear_articles) to { viewModel.showClearDialog() },
                remove = if (viewModel.rssService.get().deleteSubscription && group?.id != context.currentAccountId.getDefaultGroupId()) stringResource(R.string.delete_group) to { viewModel.showDeleteDialog() } else null,
            )
        } // Brief You
    } // Brief You
    content() // Brief You

    OptionSheetDialogs { // Brief You: above the sheet
    ClearGroupDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    DeleteGroupDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    AllAllowNotificationDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    AllParseFullContentDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    AllOpenInBrowserDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    AllMoveToGroupDialog(
        groupName = group?.name ?: "",
        onConfirm = { scope.launch { drawerState.hide() } })
    RenameDialog(
        visible = groupOptionUiState.renameDialogVisible,
        value = groupOptionUiState.newName,
        onValueChange = {
            viewModel.inputNewName(it)
        },
        onDismissRequest = {
            viewModel.hideRenameDialog()
        },
        onConfirm = {
            viewModel.rename { // Lede (audit, 26 Dec, F07): said once it is done
                scope.launch { drawerState.hide() }
                context.showToast(toastString)
            }
        }
    )
    } // Brief You
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Preset(
    viewModel: GroupOptionViewModel,
    group: Group?,
    context: Context,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        RYSelectionChip(
            modifier = Modifier,
            content = stringResource(R.string.allow_notification),
            selected = false,
            selectedIcon = {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = stringResource(R.string.allow_notification),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp),
                )
            },
        ) {
            viewModel.showAllAllowNotificationDialog()
        }
        RYSelectionChip(
            modifier = Modifier,
            content = stringResource(R.string.parse_full_content),
            selected = false,
            selectedIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Article,
                    contentDescription = stringResource(R.string.parse_full_content),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp),
                )
            },
        ) {
            viewModel.showAllParseFullContentDialog()
        }
        RYSelectionChip(
            modifier = Modifier,
            content = stringResource(R.string.open_in_browser),
            selected = false,
            selectedIcon = {
                Icon(
                    imageVector = Icons.Outlined.OpenInBrowser,
                    contentDescription = stringResource(R.string.open_in_browser),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp),
                )
            },
        ) {
            viewModel.showAllOpenInBrowserDialog()
        }
        RYSelectionChip(
            modifier = Modifier,
            content = stringResource(R.string.clear_articles),
            selected = false,
        ) {
            viewModel.showClearDialog()
        }
        if (viewModel.rssService.get().deleteSubscription && group?.id != context.currentAccountId.getDefaultGroupId()) {
            RYSelectionChip(
                modifier = Modifier,
                content = stringResource(R.string.delete_group),
                selected = false,
            ) {
                viewModel.showDeleteDialog()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowGroups(
    groupOptionUiState: GroupOptionUiState,
    group: Group?,
    groupOptionViewModel: GroupOptionViewModel,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        groupOptionUiState.groups.forEach {
            if (it.id != group?.id) {
                RYSelectionChip(
                    modifier = Modifier,
                    content = it.name,
                    selected = false,
                ) {
                    groupOptionViewModel.showAllMoveToGroupDialog(it)
                }
            }
        }
    }
}

@Composable
private fun LazyRowGroups(
    groupOptionUiState: GroupOptionUiState,
    group: Group?,
    groupOptionViewModel: GroupOptionViewModel,
) {
    LazyRow {
        items(groupOptionUiState.groups) {
            if (it.id != group?.id) {
                RYSelectionChip(
                    modifier = Modifier,
                    content = it.name,
                    selected = false,
                ) {
                    groupOptionViewModel.showAllMoveToGroupDialog(it)
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
    }
}
