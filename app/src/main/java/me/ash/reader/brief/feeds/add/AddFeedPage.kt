package me.ash.reader.brief.feeds.add

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.foundation.horizontalScroll

import me.ash.reader.brief.ui.Corner
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AssistChip
import me.ash.reader.brief.ui.Button // Brief You
import me.ash.reader.brief.ui.BriefDropdownMenu // Brief You
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeState
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel

/**
 * Add Feed as one full page (Follow sources and Add Feed in one): one box that searches the ready-made list as you type and also takes a pasted
 * link, `r/subreddit` or `@youtubechannel` (with a paste button), the category grid, the group the
 * feed goes into, and Add Feed / Import OPML. Add Feed hands the address to the same found-feed
 * step as before (SubscribeViewModel.searchFeed), which shows the feed's settings. Brief You.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddFeedPage(
    viewModel: SubscribeViewModel,
    state: SubscribeState.Input,
    openFile: (Array<String>) -> Unit,
    close: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val uiState = viewModel.subscribeUiState.collectAsStateValue()
    val groups by viewModel.groupsFlow.collectAsState()
    val linkState = state.linkState
    val query = linkState.text.toString()
    val fetching = state is SubscribeState.Fetching

    // Lede: the category tile that is open (shows its sites in place), if any.
    var openTile by rememberSaveable { mutableStateOf<String?>(null) }
    var platformHint by remember { mutableStateOf<String?>(null) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var resolving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val groupId = picked ?: groups.firstOrNull()?.id
    val groupName = groups.firstOrNull { it.id == groupId }?.name ?: ""

    // A group made from the dropdown is selected as soon as it appears in the list.
    var knownGroups by remember { mutableStateOf(groups.map { it.id }.toSet()) }
    var waitingForNewGroup by remember { mutableStateOf(false) }
    LaunchedEffect(groups) {
        if (waitingForNewGroup) {
            groups.firstOrNull { it.id !in knownGroups }?.let {
                picked = it.id
                waitingForNewGroup = false
            }
        }
        knownGroups = groups.map { it.id }.toSet()
    }

    fun submit(text: String) {
        if (fetching || resolving || text.isBlank()) return
        error = null
        focusManager.clearFocus()
        scope.launch {
            resolving = true
            val link = runCatching { FeedSourceResolver.resolve(text) }
            resolving = false
            link.onFailure { error = it.message }
            link.onSuccess {
                AddFeedPrefs.pendingGroupId = groupId
                linkState.edit { replace(0, length, it) }
                viewModel.searchFeed()
            }
        }
    }

    // Lede: Follow adds the feed straight into the chosen group; a long press opens the options first.
    var followingNow by remember { mutableStateOf(setOf<String>()) }
    val toast: (String) -> Unit = { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show() }
    fun follow(text: String) {
        if (text.isBlank() || text in followingNow) return
        followingNow = followingNow + text
        val name = groupName
        scope.launch {
            val link = runCatching { FeedSourceResolver.resolve(text) }.getOrElse {
                followingNow = followingNow - text
                toast(it.message ?: "Couldn't find a feed there")
                return@launch
            }
            viewModel.quickFollow(link, groupId) { problem ->
                followingNow = followingNow - text
                toast(problem ?: "Following, in $name")
            }
        }
    }

    val followed by viewModel.followedKeys.collectAsState()
    androidx.compose.runtime.CompositionLocalProvider(LocalFollowed provides followed, LocalFollowing provides followingNow) {
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = close) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                    Text(
                        stringResource(R.string.add_page_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                ) {
                    // The one box: search the list, or paste a link / r/name / @channel.
                    Surface(
                        shape = RoundedCornerShape(Corner.Tile),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 18.dp, end = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                BasicTextField(
                                    state = linkState,
                                    readOnly = fetching || resolving,
                                    lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    onKeyboardAction = KeyboardActionHandler { submit(query) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (query.isEmpty()) {
                                    Text(
                                        stringResource(R.string.add_page_search_hint),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    pasteFromClipboard(context)?.let { text ->
                                        error = null
                                        linkState.edit { replace(0, length, text) }
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = stringResource(R.string.add_page_paste))
                            }
                        }
                    }
                    if (fetching || resolving) {
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                    }
                    val message = error ?: (state as? SubscribeState.Idle)?.errorMessage
                    if (!message.isNullOrBlank()) {
                        Text(
                            message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }

                    if (query.isBlank()) {
                        // Lede: platform shortcuts. Each fills the box with how that platform's link starts.
                        PlatformShortcuts(
                            onPick = { prefix, hint ->
                                platformHint = hint
                                error = null
                                linkState.edit { replace(0, length, prefix) }
                            },
                        )
                    }
                    platformHint?.takeIf { query.isNotBlank() }?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    if (query.isBlank()) {
                        Text(
                            stringResource(R.string.add_page_browse),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                        )
                        CategoryTiles(
                            open = openTile,
                            onToggle = { openTile = if (openTile == it) null else it },
                            onAdd = { follow(it) },
                            onOptions = { submit(it) },
                        )
                        Text(
                            stringResource(R.string.add_page_independent),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Results(query = query, onAdd = { follow(it) }, onOptions = { submit(it) })
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Group and buttons stay at the bottom, in reach of the thumb.
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    GroupPicker(
                        groups = groups,
                        selectedId = groupId,
                        selectedName = groupName,
                        onPick = { picked = it },
                        onCreate = {
                            knownGroups = groups.map { it.id }.toSet()
                            waitingForNewGroup = true
                            viewModel.showNewGroupDialog()
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { submit(query) },
                            enabled = query.isNotBlank() && !fetching && !resolving,
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Text(stringResource(R.string.add_page_add))
                        }
                        if (state is SubscribeState.Idle && state.importFromOpmlEnabled) {
                            OutlinedButton(
                                onClick = {
                                    openFile(arrayOf(me.ash.reader.ui.ext.MimeType.ANY))
                                    close()
                                },
                                modifier = Modifier.height(52.dp),
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.import_from_opml))
                            }
                        }
                    }
                }
            }
        }
    }

    // The name box for "Create new group" (the dropdown's last entry).
    val newGroupName = rememberTextFieldState()
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { newGroupName.text.toString() }.collect { viewModel.inputNewGroup(it) }
    }
    LaunchedEffect(uiState.newGroupDialogVisible) {
        if (!uiState.newGroupDialogVisible) newGroupName.edit { replace(0, length, "") }
    }
    TextFieldDialog(
        textFieldState = newGroupName,
        visible = uiState.newGroupDialogVisible,
        title = stringResource(R.string.create_new_group),
        icon = Icons.Outlined.CreateNewFolder,
        placeholder = stringResource(R.string.name),
        onDismissRequest = {
            waitingForNewGroup = false
            viewModel.hideNewGroupDialog()
        },
        onConfirm = { viewModel.addNewGroup() },
    )
    } // Lede: LocalFollowed
}

private fun pasteFromClipboard(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}

@Composable
private fun PickerChip(
    value: String,
    options: List<String>,
    label: @Composable (String) -> String,
    selected: String,
    onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(onClick = { open = true }, label = { Text(value, maxLines = 1) }, trailingIcon = {
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
        })
        BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    trailingIcon = { if (option == selected) Icon(Icons.Outlined.Check, contentDescription = null) },
                    onClick = {
                        open = false
                        onPick(option)
                    },
                )
            }
        }
    }
}

private val categoryIcons: Map<FeedCatalogue.Category, ImageVector> =
    mapOf(
        FeedCatalogue.Category.World to Icons.Outlined.Public,
        FeedCatalogue.Category.Money to Icons.Outlined.BusinessCenter,
        FeedCatalogue.Category.Tech to Icons.Outlined.Devices,
        FeedCatalogue.Category.Science to Icons.Outlined.Science,
        FeedCatalogue.Category.Health to Icons.Rounded.Favorite,
        FeedCatalogue.Category.Medicine to Icons.Outlined.MedicalServices,
        FeedCatalogue.Category.Focus to Icons.Outlined.Psychology,
        FeedCatalogue.Category.Planet to Icons.Outlined.Eco,
        FeedCatalogue.Category.LongReads to Icons.Outlined.AutoStories,
        FeedCatalogue.Category.Arts to Icons.Outlined.Palette,
        FeedCatalogue.Category.Uplifting to Icons.Outlined.WbSunny,
        FeedCatalogue.Category.Sport to Icons.Outlined.SportsSoccer,
        FeedCatalogue.Category.Local to Icons.Outlined.Newspaper,
        FeedCatalogue.Category.Languages to Icons.Outlined.Translate,
    )

/**
 * Lede: the categories as tinted tiles, two to a row, every third row one wide tile. Tapping a
 * tile opens it across the full width with its sites (and, for World news and Other languages,
 * a row of chips to pick the region or language). Colours come from the current Material You
 * scheme, so the tiles follow Colour & style.
 */
@Composable
private fun CategoryTiles(open: String?, onToggle: (String) -> Unit, onAdd: (String) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val cats = FeedCatalogue.Category.entries
    // Rows of 2, 2, 1 (wide), repeating.
    val rows = mutableListOf<List<FeedCatalogue.Category>>()
    var i = 0
    var step = 0
    while (i < cats.size) {
        val n = if (step % 3 == 2) 1 else 2
        rows += cats.subList(i, minOf(i + n, cats.size))
        i += n
        step++
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            val opened = row.firstOrNull { it.id == open }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { cat ->
                    Tile(
                        cat,
                        strong = cats.indexOf(cat) % 3 == 0,
                        isOpen = cat == opened,
                        onClick = { onToggle(cat.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            // Lede: the open tile's sites unfold under its row (and fold back up), the row itself stays put.
            // The last category shown is remembered so the list still has content while it folds away.
            var shown by remember { mutableStateOf<FeedCatalogue.Category?>(null) }
            if (opened != null) shown = opened
            androidx.compose.animation.AnimatedVisibility(
                visible = opened != null,
                enter = androidx.compose.animation.expandVertically(
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 380f),
                    expandFrom = Alignment.Top,
                ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)),
                exit = androidx.compose.animation.shrinkVertically(
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 500f),
                    shrinkTowards = Alignment.Top,
                ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
            ) {
                shown?.let { cat ->
                    OpenTile(cat, remember(cat) { FeedCatalogue.inCategory(context, cat) }, onClose = { onToggle(cat.id) }, onAdd = onAdd, onOptions = onOptions)
                }
            }
        }
    }
}

@Composable
private fun Tile(cat: FeedCatalogue.Category, strong: Boolean, isOpen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val count = remember(cat) { FeedCatalogue.count(context, cat) }
    val lit = strong || isOpen
    // Lede: colours ease between the plain and the open look instead of switching in one frame.
    val bg by androidx.compose.animation.animateColorAsState(
        when {
            isOpen -> MaterialTheme.colorScheme.primary
            strong -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }, androidx.compose.animation.core.tween(220), label = "tileBg")
    val fg by androidx.compose.animation.animateColorAsState(
        when {
            isOpen -> MaterialTheme.colorScheme.onPrimary
            lit -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }, androidx.compose.animation.core.tween(220), label = "tileFg")
    val sub = fg.copy(alpha = 0.75f)
    // Lede: the tile presses in a little under the finger and springs back.
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.95f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 600f), label = "tilePress")
    Surface(
        shape = RoundedCornerShape(Corner.Tile),
        color = bg,
        modifier = modifier
            .height(92.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(Corner.Tile))
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick),
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(14.dp)) {
            Icon(categoryIcons.getValue(cat), contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            Column {
                Text(stringResource(cat.title), style = MaterialTheme.typography.titleSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.add_page_sites_count, count), style = MaterialTheme.typography.bodySmall, color = sub)
            }
        }
    }
}

@Composable
private fun OpenTile(
    cat: FeedCatalogue.Category,
    entries: List<FeedCatalogue.Entry>,
    onClose: () -> Unit,
    onAdd: (String) -> Unit,
    onOptions: (String) -> Unit,
) {
    val groups = remember(cat) { entries.map { it.group }.filter { it.isNotEmpty() }.distinct() }
    var group by rememberSaveable(cat) { mutableStateOf(groups.firstOrNull() ?: "") }
    Surface(
        shape = RoundedCornerShape(Corner.Tile),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(categoryIcons.getValue(cat), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(cat.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            if (groups.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
                ) {
                    groups.forEach { g ->
                        val label = if (cat == FeedCatalogue.Category.Languages) me.ash.reader.brief.ai.LedeLanguages.englishName(g) else g
                        val on = g == group
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { group = g },
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            // Lede: switching region or language crossfades the list instead of swapping it in one frame.
            androidx.compose.animation.AnimatedContent(
                targetState = group,
                transitionSpec = {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 60)) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) using
                        androidx.compose.animation.SizeTransform(clip = false)
                },
                label = "siteGroup",
            ) { g ->
                Column {
                    (if (groups.isEmpty()) entries else entries.filter { it.group == g }).forEach { e ->
                        SiteRow(e, onContainer = true, onOptions = { onOptions(e.url) }) { onAdd(e.url) }
                    }
                }
            }
        }
    }
}

/** Lede: one site — a letter avatar, its name and one-line description, and a Follow pill. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun SiteRow(e: FeedCatalogue.Entry, onContainer: Boolean = false, onOptions: () -> Unit = {}, onFollow: () -> Unit) {
    val isFollowed = FollowKey.isFollowed(e.url, LocalFollowed.current) // Lede: already followed → "Following"
    val busy = e.url in LocalFollowing.current
    val fg = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val sub = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).combinedClickable(enabled = !isFollowed && !busy, onLongClick = onOptions, onClick = onFollow).padding(vertical = 8.dp, horizontal = 2.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(Corner.Inner + 4.dp),
            color = if (onContainer) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    e.title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (onContainer) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (e.desc.isNotEmpty()) {
                Text(e.desc, style = MaterialTheme.typography.bodySmall, color = sub, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (isFollowed) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Following", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else if (busy) {
            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.padding(end = 18.dp).size(22.dp), strokeWidth = 2.5.dp)
        } else
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(50)).combinedClickable(onLongClick = onOptions, onClick = onFollow),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.add_page_follow), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun Results(query: String, onAdd: (String) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val detected = remember(query) { FeedSourceResolver.detect(query) }
    val found = remember(query) { FeedCatalogue.find(context, query) }
    val looksLikeAddress = remember(query) { query.trim().let { it.startsWith("http", true) || ('.' in it && ' ' !in it) } }

    Column {
        if (detected != null) {
            val heading =
                when (detected.kind) {
                    FeedSourceResolver.Kind.Reddit -> stringResource(R.string.add_page_hint_reddit)
                    FeedSourceResolver.Kind.YouTube -> stringResource(R.string.add_page_hint_youtube)
                    FeedSourceResolver.Kind.YouTubePlaylist -> stringResource(R.string.add_page_hint_playlist)
                    FeedSourceResolver.Kind.Substack -> "Substack newsletter"
                    FeedSourceResolver.Kind.Medium -> "Medium writer or publication"
                    FeedSourceResolver.Kind.Mastodon -> "Mastodon account"
                    FeedSourceResolver.Kind.Bluesky -> "Bluesky account"
                    FeedSourceResolver.Kind.Podcast -> "Podcast"
                }
            val icon =
                when (detected.kind) {
                    FeedSourceResolver.Kind.Reddit, FeedSourceResolver.Kind.Mastodon, FeedSourceResolver.Kind.Bluesky -> Icons.Outlined.Forum
                    FeedSourceResolver.Kind.YouTube, FeedSourceResolver.Kind.YouTubePlaylist -> Icons.Outlined.PlayCircle
                    FeedSourceResolver.Kind.Podcast -> Icons.Outlined.Podcasts
                    else -> Icons.Outlined.Newspaper
                }
            ResultRow(icon, heading, detected.title, busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query) }
        } else if (looksLikeAddress) {
            ResultRow(Icons.Outlined.RssFeed, stringResource(R.string.add_page_hint_site), query.trim(), busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query) }
        }
        found.forEach { e -> SiteRow(e, onOptions = { onOptions(e.url) }) { onAdd(e.url) } }
        if (found.isEmpty() && detected == null && !looksLikeAddress) {
            Text(
                stringResource(R.string.add_page_no_results),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            )
        }
        // Lede: not in the list — try it as a website, or look for its feed on the web.
        if (detected == null && !looksLikeAddress && query.isNotBlank()) {
            val guess = query.trim().lowercase().filter { it.isLetterOrDigit() || it == '-' }
            if (guess.length >= 2) {
                ResultRow(Icons.Outlined.RssFeed, "Try $guess.com", "Look for a feed on that website", busy = "$guess.com" in LocalFollowing.current, onLong = { onOptions("$guess.com") }) { onAdd("$guess.com") }
            }
            ResultRow(Icons.Outlined.Search, "Search the web for \"${query.trim()}\"", "Find its feed address, then paste it above") {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(query.trim() + " rss feed", "UTF-8")),
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ResultRow(icon: ImageVector, title: String, subtitle: String, busy: Boolean = false, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).combinedClickable(enabled = !busy, onLongClick = onLong, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                if (busy) androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                else Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun GroupPicker(
    groups: List<Group>,
    selectedId: String?,
    selectedName: String,
    onPick: (String) -> Unit,
    onCreate: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableStateOf(0.dp) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(modifier = Modifier.onSizeChanged { anchorWidth = with(density) { it.width.toDp() } }) {
        Surface(
            shape = RoundedCornerShape(Corner.Small),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(Corner.Small)).clickable { open = true },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.add_page_group), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(selectedName, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
            }
        }
        BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.width(anchorWidth)) {
            groups.forEach { g ->
                DropdownMenuItem(
                    text = { Text(g.name) },
                    leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    trailingIcon = { if (g.id == selectedId) Icon(Icons.Outlined.Check, contentDescription = null) },
                    onClick = {
                        open = false
                        onPick(g.id)
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.create_new_group), color = MaterialTheme.colorScheme.primary) },
                leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    open = false
                    onCreate()
                },
            )
        }
    }
}


/** Lede: the platforms you can follow, as a row of chips; a tap starts the link for you. */
@Composable
private fun PlatformShortcuts(onPick: (prefix: String, hint: String) -> Unit) {
    val items =
        listOf(
            Triple("Blogs", "https://", "Type or paste the blog's address; Lede finds its feed."),
            Triple("Podcasts", "https://podcasts.apple.com/", "Paste the show's Apple Podcasts link, or the podcast's own feed address."),
            Triple("YouTube", "@", "Type the channel's @handle, or paste a channel, video or playlist link."),
            Triple("Reddit", "r/", "Type the subreddit's name after r/ (or u/ for a person)."),
            Triple("Substack", "https://", "Paste the newsletter's link, such as name.substack.com."),
            Triple("Medium", "https://medium.com/@", "Type the writer's name after @, or paste a publication link."),
            Triple("Mastodon", "@", "Type the full handle, such as @name@mastodon.social."),
            Triple("Bluesky", "https://bsky.app/profile/", "Type the handle after profile/, such as name.bsky.social."),
        )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (name, prefix, hint) ->
            AssistChip(onClick = { onPick(prefix, hint) }, label = { Text(name) })
        }
    }
}

/** Lede: the addresses being followed right now (their Follow shows a spinner). */
private val LocalFollowing = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }
