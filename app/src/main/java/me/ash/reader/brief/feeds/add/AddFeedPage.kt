package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.motion.bubbleReveal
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
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp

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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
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
    // Lede (12 Dec, phone check): the page is drawn in a Dialog, a window of its own; the focus and keyboard
    // that matter are that window's, so they are picked up inside the Dialog below (the ones here are the app's).
    val inDialog = remember { DialogInput() }
    val scope = rememberCoroutineScope()
    val uiState = viewModel.subscribeUiState.collectAsStateValue()
    val groups by viewModel.groupsFlow.collectAsState()
    val linkState = state.linkState
    val query = linkState.text.toString()
    val fetching = state is SubscribeState.Fetching


    // Lede: the topic pill that is open (its card shows its sites), if any.
    var openTile by rememberSaveable { mutableStateOf<String?>(null) }
    var platformHint by remember { mutableStateOf<String?>(null) }
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    var resolving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var noFeedFor by remember { mutableStateOf<String?>(null) } // Lede (12 Dec): the typed site that has no feed
    var webSeed by remember { mutableStateOf<String?>(null) } // Lede (12 Dec): handed to "Follow any website"
    var askFolder by remember { mutableStateOf(false) } // Lede (19 Dec, step 3): "Make a folder" for the ticked results
    var followedNow by remember { mutableStateOf(emptySet<String>()) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { AddSelect.clear() } }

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

    // Lede: Follow adds the feed straight into the chosen group, then offers Undo.
    var followingNow by remember { mutableStateOf(setOf<String>()) }
    var undo by remember { mutableStateOf<UndoBar?>(null) }
    LaunchedEffect(undo?.id) {
        if (undo != null) {
            kotlinx.coroutines.delay(5_000)
            undo = null
        }
    }
    val toast: (String) -> Unit = { me.ash.reader.brief.motion.ledeToast(context, it) }
    val followingOne = stringResource(R.string.add_page_following_one)
    val followingMany = stringResource(R.string.add_page_following_many)

    /** Follows [text]; with [onResult] the caller handles the outcome (the feed address, or null), else a single Undo bar shows. */
    fun follow(text: String, title: String, intoGroup: String? = null, fullContent: Boolean = false, notify: Boolean = false, onProblem: ((String) -> Unit)? = null, folderName: String? = null, onResult: ((String?) -> Unit)? = null) {
        if (text.isBlank() || text in followingNow) return
        followingNow = followingNow + text
        val targetGroup = intoGroup ?: groupId // Lede (Batch D): "Follow into folder"
        val name = groups.firstOrNull { it.id == targetGroup }?.name ?: groupName
        scope.launch {
            val link = runCatching { FeedSourceResolver.resolve(text) }.getOrElse {
                followingNow = followingNow - text
                if (onResult != null) onResult(null) else toast(it.message ?: "Couldn't find a feed there")
                return@launch
            }
            // Lede (19 Dec, step 3): [folderName] follows into that folder, made once when the first feed goes there.
            viewModel.quickFollow(link, if (folderName != null) null else targetGroup, fullContent, notify, folderName = folderName) { problem, feedLink ->
                followingNow = followingNow - text
                if (problem == null) FollowAliases.put(context, text, feedLink ?: link) // Lede (6 Dec)
                // Lede (10 Dec): "File new feeds by themselves" (AI folder sort) moves it where it fits.
                if (problem == null && feedLink != null) me.ash.reader.brief.feeds.aiFolderSorter(context).afterFollow(feedLink, targetGroup, toast)
                when {
                    onResult != null -> onResult(feedLink)
                    problem != null && onProblem != null -> onProblem(problem) // Lede (12 Dec): the Add box shows it, with "Make a feed from this page"
                    problem != null || feedLink == null -> toast(problem ?: "Couldn't follow this")
                    else -> undo = UndoBar(followingOne.format(title, name), listOf(feedLink))
                }
            }
        }
    }

    fun followAll(entries: List<FeedCatalogue.Entry>, followed: Set<String>) {
        val todo = entries.filter { !FollowKey.isFollowed(it.url, followed) && it.url !in followingNow }
        if (todo.isEmpty()) return
        val name = groupName
        var left = todo.size
        val links = mutableListOf<String>()
        todo.forEach { e ->
            follow(e.url, e.title, null, onResult = { link ->
                link?.let(links::add)
                left--
                if (left == 0) {
                    if (links.isEmpty()) toast("Couldn't follow these")
                    else undo = UndoBar(followingMany.format(links.size, name), links.toList())
                }
            })
        }
    }

    /** Lede (owner, 19 Dec, plan step 3): the ticked results, into the folder below or a new folder [folderName]. */
    fun followPicked(entries: List<FeedCatalogue.Entry>, folderName: String?, then: (() -> Unit)? = null) {
        val todo = entries.filter { !FollowKey.isFollowed(it.url, followedNow) && it.url !in followingNow }
        if (todo.isEmpty()) return
        val name = folderName ?: groupName
        var left = todo.size
        val links = mutableListOf<String>()
        todo.forEach { e ->
            follow(e.url, e.title, null, folderName = folderName, onResult = { link ->
                link?.let(links::add)
                left--
                if (left == 0) {
                    if (links.isEmpty()) toast("Couldn't follow these")
                    else { undo = UndoBar(followingMany.format(links.size, name), links.toList()); then?.invoke() }
                }
            })
        }
    }

    fun addTyped() {
        val text = query.trim()
        if (text.isBlank() || fetching || resolving) return
        AddFeedsRecent.add(context, text) // Lede (9 Dec): kept in Recent
        // Lede (12 Dec, phone check): the keyboard stayed up over the result ("No feed found"); hide it and let go of the box.
        inDialog.letGo()
        noFeedFor = null
        follow(text, text, onProblem = { problem ->
            inDialog.letGo()
            error = problem
            // Lede (owner, 12 Dec): a site with no feed at all can still be followed as a web page.
            if (problem == me.ash.reader.infrastructure.rss.RssHelper.NO_FEED) noFeedFor = text
        })
    }

    val followedRaw by viewModel.followedKeys.collectAsState()
    val followedFeeds by viewModel.followedFeeds.collectAsState()
    // Lede (6 Dec): YouTube @handles and the like follow under another address; count those as followed too.
    val aliases = remember(followedFeeds) { FollowAliases.match(context, followedFeeds) }
    val followed = remember(followedRaw, aliases) { followedRaw + aliases.keys }
    followedNow = followed
    LaunchedEffect(Unit) { FeedPreview.start(context) } // Lede (6 Dec): the packed snapshot and remembered stories, read early
    // Lede (Batch D): the pages inside Add feeds (start, search, topic, site, trending, all topics).
    val pages = remember { androidx.compose.runtime.mutableStateListOf<AddPage>() }
    val page = pages.lastOrNull() ?: AddPage.Start
    var startTab by rememberSaveable { mutableStateOf(0) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var searchFocused by remember { mutableStateOf(false) } // Lede (owner, 6 Dec evening): the topics fold as soon as the box is tapped
    // Lede (adaptive UI, 9 Dec): on a window 960 dp wide or more, the start page shows two columns (the box and the
    // source buttons on the left, the topics on the right), capped at 1140 dp; everything else stays one column.
    val ledeWindowWidth = me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.widthDp
    val ledeTwo = ledeWindowWidth >= me.ash.reader.brief.ui.adaptive.LedeWidth.TwoColumnMin && page == AddPage.Start && startTab == 0 && query.isBlank() && !searchFocused
    // Lede (owner, 6 Dec): the box is on the start page; Medium, Mastodon and paste put text in it and focus it.
    fun focusSearch() { scope.launch { kotlinx.coroutines.delay(120); runCatching { searchFocus.requestFocus() } } }
    LaunchedEffect(page) { if (page == AddPage.Search) { pages.remove(AddPage.Search); focusSearch() } }
    var optionsFor by remember { mutableStateOf<String?>(null) }
    val actions = AddFeedsActions(
        follow = { url, title -> follow(url, title) },
        followInto = { url, title, g -> follow(url, title, g) },
        options = { optionsFor = it }, // Lede (owner, 6 Dec): a sheet on this page, not the old options step
        open = { pages.add(it) },
        groups = groups,
        groupId = groupId,
        pickGroup = { picked = it },
    )
    // Lede (owner, 9 Dec): every way out (Back, the back arrow, a back swipe, Import OPML) shrinks the page back into
    // the + button it grew from: the opening played in reverse. A back swipe shrinks it with the finger.
    val bubble = me.ash.reader.brief.motion.rememberBubbleReveal()
    var closing by remember { mutableStateOf(false) }
    fun closeAnimated() {
        if (closing) return
        closing = true
        scope.launch { bubble.close(); close() }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalFollowed provides followed, LocalFollowing provides followingNow, LocalUnfollow provides { url -> viewModel.unfollowEntry(aliases[FollowKey.of(url)] ?: url) }) {
    Dialog(
        onDismissRequest = { closeAnimated() }, // Lede (owner, 9 Dec): was close
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        inDialog.focus = LocalFocusManager.current // Lede (12 Dec): this window's own
        // Lede (21 Dec, phone check): this window has its own status bar; its icons were white on the light page.
        val dialogView = androidx.compose.ui.platform.LocalView.current
        val lightPage = MaterialTheme.colorScheme.background.luminance() > 0.5f
        androidx.compose.runtime.SideEffect {
            (dialogView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, dialogView).apply {
                    isAppearanceLightStatusBars = lightPage
                    isAppearanceLightNavigationBars = lightPage
                }
            }
        }
        inDialog.keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        // Lede (owner, 9 Dec): Back on the start page closes it, the circle following the swipe; registered first,
        // so the page's own Back steps (a sub-page, the box, a source tab) still come before it.
        androidx.activity.compose.PredictiveBackHandler(enabled = !closing) { progress ->
            try {
                progress.collect { e -> bubble.seek(e.progress) }
                closeAnimated()
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                scope.launch { bubble.reopen() }
                throw e
            }
        }
        Surface(modifier = Modifier.fillMaxSize().bubbleReveal(bubble), color = MaterialTheme.colorScheme.background) { // Lede (8 Dec motion batch): grows out of the + button
            me.ash.reader.brief.motion.HoldMenuHost { // Lede: the hold menu inside this window too (a dialog is a window of its own)
            Column(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                // Top bar, with Import OPML in the corner.
                Row(
                    modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.activity.compose.BackHandler(enabled = pages.isNotEmpty()) { pages.removeAt(pages.lastIndex) } // Lede (Batch D)
                    IconButton(onClick = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) else closeAnimated() }) { // Lede (9 Dec): shrinks back
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                    Text(
                        stringResource(R.string.add_page_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                    if (state is SubscribeState.Idle && state.importFromOpmlEnabled) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                openFile(arrayOf(me.ash.reader.ui.ext.MimeType.ANY))
                                closeAnimated() // Lede (9 Dec): shrinks back
                            },
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.import_from_opml))
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(androidx.compose.runtime.key(page) { rememberScrollState() }).padding(horizontal = 16.dp + if (ledeTwo) ((ledeWindowWidth - 1140.dp) / 2).coerceAtLeast(0.dp) else me.ash.reader.brief.ui.adaptive.ledeSidePadding(me.ash.reader.brief.ui.adaptive.LedeWidth.Form)) // Lede (adaptive UI, phase 3): centred on wider windows, scrolls full width (1140 dp in two columns)
                ) {
                    // Lede (Batch D): the start page and the other pages; the search page is the box below.
                    when (val p = page) {
                        AddPage.Start, AddPage.Search -> { // Lede (owner, 6 Dec): one page; the search happens in place
                    // Lede (adaptive UI): one Row in both layouts; the box is always the first thing in its first column,
                    // so it keeps its focus when the page goes from two columns to one.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) { // Lede
                    Column(Modifier.weight(1f)) { // Lede
                    // The box (search the list, or paste a link / r/name / @channel) and Add feed beside it.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = AddLook.pill,
                            color = addFill(), border = addBorder(), // Lede (8 Dec): by look
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    BasicTextField(
                                        state = linkState,
                                        readOnly = fetching || resolving,
                                        lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        onKeyboardAction = KeyboardActionHandler { AddFeedsRecent.add(context, query); inDialog.letGo() }, // Lede (9 Dec): kept in Recent
                                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).onFocusChanged { searchFocused = it.isFocused }, // Lede: typing here searches in place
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
                                if (query.isEmpty()) {
                                    IconButton(
                                        onClick = {
                                            pasteFromClipboard(context)?.let { text ->
                                                error = null
                                                linkState.edit { replace(0, length, text) }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.ContentPaste, contentDescription = stringResource(R.string.add_page_paste), modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            error = null
                                            platformHint = null
                                            linkState.edit { replace(0, length, "") }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close), modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        AddFeedButton(
                            enabled = query.isNotBlank() && !fetching && !resolving,
                            busy = query.trim() in followingNow || fetching || resolving,
                            onClick = { addTyped() },
                            onLongClick = { if (query.isNotBlank()) optionsFor = query.trim() }, // Lede: the Options card on this page
                        )
                    }
                    if (fetching || resolving) {
                        me.ash.reader.brief.ui.BriefLinearProgress(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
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

                    // Lede (owner, 12 Dec): no feed on that site: make one from the page instead (Follow any website).
                    noFeedFor?.takeIf { it == query.trim() }?.let { site ->
                        androidx.compose.material3.OutlinedButton(shape = me.ash.reader.brief.ui.ledeButtonShape(),
                            onClick = {
                                // Lede (12 Dec, phone check): the box kept its focus and the keyboard covered Web page
                                // until Back was pressed twice; let go of both first, then open Web page.
                                inDialog.letGo()
                                searchFocused = false
                                webSeed = site
                                noFeedFor = null; error = null
                                linkState.edit { replace(0, length, "") }
                                startTab = 7
                            },
                            modifier = Modifier.padding(top = 8.dp),
                        ) { Text("Make a feed from this page") }
                    }
                    // Lede (owner, 6 Dec): the platform chips that sat here are now buttons on the start page.
                    platformHint?.takeIf { query.isNotBlank() }?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    androidx.activity.compose.BackHandler(enabled = query.isNotEmpty()) { error = null; platformHint = null; linkState.edit { replace(0, length, "") } }
                    Spacer(Modifier.height(10.dp))
                    // Typing gently folds the source buttons and topics away; clearing the box brings them back.
                    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
                    val nbContext = androidx.compose.ui.platform.LocalContext.current
                    androidx.compose.runtime.LaunchedEffect(Unit) { NewsBlurCatalogue.all(nbContext) } // Lede (8 Dec): so the search covers it
                    androidx.activity.compose.BackHandler(enabled = searchFocused && query.isEmpty()) { focusManager.clearFocus() }
                    if (ledeTwo) { SourceButtons(startTab) { pick -> startTab = pick }; PopularBelow(onTopic = { c -> pages.add(AddPage.Topic(c.id)) }, onFollow = { e -> follow(e.url, e.title) }, onOptions = { optionsFor = it }) } else { // Lede (emulator test, 9 Dec): popular topics and sites fill the left column // Lede (adaptive UI): the topics go in the right column
                    androidx.compose.animation.AnimatedVisibility(
                        visible = query.isBlank() && !searchFocused,
                        enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick)),
                    ) {
                        Column {
                                SourceButtons(startTab) { pick ->
                                    startTab = pick
                                }
                                androidx.activity.compose.BackHandler(enabled = startTab != 0) { startTab = 0 }
                                LaunchedEffect(startTab) { AddSelect.clear() } // Lede (19 Dec, step 3): ticks belong to one tab
                                if (startTab == 0) me.ash.reader.brief.feeds.SavedSearchesLine() // Lede (owner, 19 Dec, step 4)
                                when (startTab) {
                                    0 -> DiscoverHome(actions)
                                    1 -> DescribePane(actions)
                                    7 -> WebFeedPane(actions, webSeed) // Lede (6 Dec): follow a page without RSS
                                    8 -> PlacesPane(actions) { startTab = it } // Lede (8 Dec); owner, 19 Dec: Places & languages in place of Countries
                                    else -> SourceTab(
                                        listOf(FeedCatalogue.Kind.YouTube, FeedCatalogue.Kind.Reddit, FeedCatalogue.Kind.Podcast, FeedCatalogue.Kind.Newsletter, FeedCatalogue.Kind.Telegram)[startTab - 2],
                                        actions,
                                    ) { prefix -> linkState.edit { replace(0, length, prefix) }; focusSearch() }
                                }

                            // Lede (owner, 6 Dec): suggested sites under More topics, only with the Advanced switch on.
                            if (startTab == 0 && AddFeedsPrefs.suggested) {
                                Suggested(followed = followed, onAdd = { e -> follow(e.url, e.title) }, onOptions = { optionsFor = it })
                            }
                        }
                    }
                    // Lede (owner, 9 Dec): the box tapped and still empty: the search helper in the space that folded away.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = query.isEmpty() && searchFocused,
                        enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick)),
                    ) {
                        SearchHelper(
                            onPasteFollow = {
                                pasteFromClipboard(context)?.let { text ->
                                    error = null
                                    linkState.edit { replace(0, length, text) }
                                    AddFeedsRecent.add(context, text)
                                    focusManager.clearFocus()
                                    if (!fetching && !resolving) follow(text, text) // the same as Add with this text in the box
                                }
                            },
                            onFill = { text -> error = null; linkState.edit { replace(0, length, text) }; focusSearch() },
                            onTopic = { c -> focusManager.clearFocus(); pages.add(AddPage.Topic(c.id)) }, // Lede (9 Dec): as the Explore tile does
                            onFollow = { e -> follow(e.url, e.title) }, // Lede (9 Dec): as a result row does
                            onOptions = { optionsFor = it },
                        )
                    }
                    if (query.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Results(query = query, onAdd = { url, title -> AddFeedsRecent.add(context, query); follow(url, title) }, onOptions = { optionsFor = it }) // Lede (9 Dec): a followed result keeps its search in Recent
                    }
                    } // Lede (adaptive UI): one column
                    } // Lede (adaptive UI): the first column
                    if (ledeTwo) Column(Modifier.weight(1.15f)) { // Lede (adaptive UI): the topics, three across
                        DiscoverHome(actions, columns = 3)
                        if (AddFeedsPrefs.suggested) Suggested(followed = followed, onAdd = { e -> follow(e.url, e.title) }, onOptions = { optionsFor = it })
                    }
                    } // Lede (adaptive UI): the Row
                        }
                        AddPage.AllTopics -> AllTopicsPage(actions)
                        AddPage.Trending -> TrendingPage(actions)
                        is AddPage.Topic -> TopicPage(p.id, actions)
                        is AddPage.Site -> SitePage(p, actions)
                    } // Lede (Batch D): pages
                    Spacer(Modifier.height(16.dp))
                }

                // Lede: Undo for what was just followed.
                androidx.compose.animation.AnimatedVisibility(
                    visible = undo != null,
                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically(),
                ) {
                    var last by remember { mutableStateOf<UndoBar?>(null) }
                    undo?.let { last = it }
                    last?.let { bar ->
                        Surface(
                            shape = RoundedCornerShape(Corner.Small),
                            color = MaterialTheme.colorScheme.inverseSurface,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
                                Text(
                                    bar.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                                )
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        viewModel.unfollow(bar.links)
                                        undo = null
                                    },
                                ) {
                                    Text(stringResource(R.string.add_page_undo), color = MaterialTheme.colorScheme.inversePrimary)
                                }
                            }
                        }
                    }
                }

                // Lede (6 Dec): Follow pinned at the bottom, as in Inoreader. Always one box here, so the column's
                // children never shift when the bar comes and goes (inserting it straight into the column crashed).
                Box(Modifier.fillMaxWidth()) {
                    (page as? AddPage.Site)?.let { SiteFollowBar(it, actions) }
                    // Lede (owner, 19 Dec, plan step 3): the ticked results: add them, or make a folder of them.
                    if (AddSelect.picked.isNotEmpty() && page !is AddPage.Site) SelectBar(
                        count = AddSelect.picked.size,
                        onAdd = { followPicked(AddSelect.picked.toList(), null); AddSelect.clear() },
                        onFolder = { askFolder = true },
                    )
                }
                // The group new feeds go to: one line at the bottom, in reach of the thumb.
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                GroupLine(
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
            }
            if (askFolder) {
                var folder by remember { mutableStateOf(AddSelect.folderHint ?: "") }
                // Lede (owner, 19 Dec, step 5): picks with a Google News search can also become a topic folder (✦ words on the Feeds page).
                val words = AddSelect.topicWords?.takeIf { AddSelect.picked.any { it.url.startsWith("https://news.google.com/rss/search") } }
                var asTopic by remember { mutableStateOf(words != null) }
                me.ash.reader.brief.ui.InWindowAlertDialog(
                    onDismissRequest = { askFolder = false },
                    title = { Text("Make a folder") },
                    text = {
                        Column {
                            Text("${AddSelect.picked.size} feeds go into a new folder on the Feeds page.", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.OutlinedTextField(
                                value = folder, onValueChange = { folder = it; AddSelect.folderHintByAi = false }, label = { Text("Folder name") }, singleLine = true, modifier = Modifier.padding(top = 10.dp),
                                supportingText = if (AddSelect.folderHintByAi) ({ Text("✦ Named by AI · type over it if you like") }) else null,
                            )
                            if (words != null) Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Also a topic folder (✦ ${words.joinToString(" · ")} on the Feeds page)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                androidx.compose.material3.Switch(checked = asTopic, onCheckedChange = { asTopic = it })
                            }
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(enabled = folder.isNotBlank(), shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = {
                            val name = folder.trim()
                            val topic = words?.takeIf { asTopic }
                            followPicked(AddSelect.picked.toList(), name, then = topic?.let { w -> {
                                scope.launch {
                                    val id = runCatching { me.ash.reader.brief.feeds.SavedSearches.service(context).pullGroups().first().firstOrNull { it.name.equals(name, ignoreCase = true) }?.id }.getOrNull()
                                    if (id != null) me.ash.reader.brief.foryou.TopicFolders.add(context, me.ash.reader.brief.foryou.TopicFolder(id, name, w, emptyList()))
                                }
                            } })
                            AddSelect.clear(); askFolder = false
                        }) { Text("Make folder") }
                    },
                    dismissButton = { androidx.compose.material3.TextButton(onClick = { askFolder = false }) { Text("Cancel") } },
                )
            }
            optionsFor?.let { url ->
                FollowOptionsSheet(
                    url = url,
                    groups = groups.map { it.id to it.name },
                    groupId = groupId,
                    onDismiss = { optionsFor = null },
                    onFollow = { g, full, notify -> optionsFor = null; follow(url, (page as? AddPage.Site)?.title ?: url, g, full, notify) },
                )
            }
            } // Lede: HoldMenuHost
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

/** Lede: what the Undo bar says and which feed addresses it removes. */
private data class UndoBar(val message: String, val links: List<String>, val id: Long = System.nanoTime())

/** Lede: the Add feed button beside the box; grey until something is typed. A long press opens the options. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun AddFeedButton(enabled: Boolean, busy: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val bg by androidx.compose.animation.animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerHighest,
        androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick), label = "addBg")
    val fg by androidx.compose.animation.animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick), label = "addFg")
    Surface(
        shape = AddLook.pill,
        color = bg,
        modifier = Modifier.height(52.dp).clip(AddLook.pill)
            .combinedClickable(enabled = enabled && !busy, onLongClick = onLongClick, onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            if (busy && enabled) {
                me.ash.reader.brief.ui.BriefCircularProgress(color = fg, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.add_page_add_short), style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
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


private const val POPULAR = "popular"

@Composable
private fun topicLabel(key: String): String =
    if (key == POPULAR) stringResource(R.string.add_page_popular) else stringResource(FeedCatalogue.Category.of(key).title)

private fun topicIcon(key: String): ImageVector =
    if (key == POPULAR) Icons.Outlined.Whatshot else categoryIcons[FeedCatalogue.Category.of(key)] ?: Icons.Outlined.Newspaper

private fun topicEntries(context: Context, key: String): List<FeedCatalogue.Entry> =
    if (key == POPULAR) FeedCatalogue.popular(context) else FeedCatalogue.inCategory(context, FeedCatalogue.Category.of(key))

/** Lede: one block of the topic layout: a tall tile on one side, and two rows of one wide or two small tiles beside it. */
private data class TopicBlock(val tall: String, val tallLeft: Boolean, val top: List<String>, val bottom: List<String>)

private val topicBlocks: List<TopicBlock> = run {
    listOf(
        TopicBlock(FeedCatalogue.Category.World.id, tallLeft = false, top = listOf(POPULAR), bottom = listOf(FeedCatalogue.Category.Money.id, FeedCatalogue.Category.Tech.id)),
        TopicBlock(FeedCatalogue.Category.Science.id, tallLeft = true, top = listOf(FeedCatalogue.Category.Health.id), bottom = listOf(FeedCatalogue.Category.Medicine.id, FeedCatalogue.Category.Focus.id)),
        TopicBlock(FeedCatalogue.Category.LongReads.id, tallLeft = false, top = listOf(FeedCatalogue.Category.Planet.id), bottom = listOf(FeedCatalogue.Category.Arts.id, FeedCatalogue.Category.Uplifting.id)),
        TopicBlock(FeedCatalogue.Category.Sport.id, tallLeft = true, top = listOf(FeedCatalogue.Category.Local.id), bottom = listOf(FeedCatalogue.Category.Languages.id)),
    )
}

/** Lede: which of the three soft tones each topic wears, scattered so neighbours and columns differ. */
private val topicToneOf: Map<String, Int> = run {
    mapOf(
        POPULAR to 0, FeedCatalogue.Category.World.id to 2, FeedCatalogue.Category.Money.id to 1, FeedCatalogue.Category.Tech.id to 2,
        FeedCatalogue.Category.Science.id to 0, FeedCatalogue.Category.Health.id to 1, FeedCatalogue.Category.Medicine.id to 2, FeedCatalogue.Category.Focus.id to 0,
        FeedCatalogue.Category.Planet.id to 2, FeedCatalogue.Category.LongReads.id to 1, FeedCatalogue.Category.Arts.id to 0, FeedCatalogue.Category.Uplifting.id to 2,
        FeedCatalogue.Category.Sport.id to 1, FeedCatalogue.Category.Local.id to 0, FeedCatalogue.Category.Languages.id to 2,
    )
}

private class TopicTone(val top: androidx.compose.ui.graphics.Color, val bottom: androidx.compose.ui.graphics.Color, val icon: androidx.compose.ui.graphics.Color)

/** Lede: soft versions of the theme's main colour, a neutral, and its third colour, each with a faint diagonal shade. */
@Composable
private fun topicTone(key: String): TopicTone {
    val s = MaterialTheme.colorScheme
    val base = s.surfaceContainer
    // Lede: E-ink: no tints, just paper with ink icons (the tiles get a hairline edge in TopicTile).
    if (me.ash.reader.brief.ui.style.BriefStyle.paper) return TopicTone(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Transparent, s.onSurface)
    return when (topicToneOf[key] ?: 1) {
        0 -> TopicTone(androidx.compose.ui.graphics.lerp(base, s.primaryContainer, 0.55f), androidx.compose.ui.graphics.lerp(base, s.primaryContainer, 0.38f), s.primary)
        2 -> TopicTone(androidx.compose.ui.graphics.lerp(base, s.tertiaryContainer, 0.5f), androidx.compose.ui.graphics.lerp(base, s.tertiaryContainer, 0.34f), s.tertiary)
        else -> TopicTone(s.surfaceContainerHigh, androidx.compose.ui.graphics.lerp(s.surfaceContainerHigh, base, 0.5f), s.onSurfaceVariant)
    }
}

private val TileGap = 8.dp
private val TileRow = 96.dp

/**
 * Lede: the topics as blocks of wide and tall tiles (each block two rows high, its tall tile on
 * alternate sides), in three soft tones scattered so no column is one colour. Tapping a tile turns
 * it solid and opens its sites in a card just below that tile's block; the blocks below move down.
 */
@Composable
private fun TopicGrid(
    open: String?,
    followed: Set<String>,
    onToggle: (String) -> Unit,
    onAdd: (FeedCatalogue.Entry) -> Unit,
    onAddAll: (List<FeedCatalogue.Entry>) -> Unit,
    onOptions: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(TileGap),
        modifier = Modifier.fillMaxWidth().animateContentSize(androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.9f), stiffness = 420f)), // Lede (polish 10): no bounce in Classic and E-ink
    ) {
        topicBlocks.forEach { block ->
            TopicBlockRow(block, open, followed, onToggle)
            val here = open != null && (open == block.tall || open in block.top || open in block.bottom)
            if (here) {
                key(open) {
                    val visible = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
                    androidx.compose.animation.AnimatedVisibility(
                        visibleState = visible,
                        enter = androidx.compose.animation.expandVertically(
                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.9f), stiffness = 380f), // Lede (polish 10): no bounce in Classic and E-ink
                            expandFrom = Alignment.Top,
                        ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Quick, delayMillis = 40)),
                    ) {
                        TopicCard(open!!, followed, onClose = { onToggle(open) }, onAdd = onAdd, onAddAll = onAddAll, onOptions = onOptions)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicBlockRow(block: TopicBlock, open: String?, followed: Set<String>, onToggle: (String) -> Unit) {
    val height = TileRow * 2 + TileGap
    @Composable
    fun tile(k: String, modifier: Modifier, tall: Boolean = false) =
        TopicTile(k, followed, isOpen = k == open, tall = tall, onClick = { onToggle(k) }, modifier = modifier)
    Row(horizontalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.fillMaxWidth().height(height)) {
        if (block.tallLeft) tile(block.tall, Modifier.weight(1f).fillMaxSize(), tall = true)
        Column(verticalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.weight(2f).fillMaxSize()) {
            listOf(block.top, block.bottom).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(TileGap), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    line.forEach { k -> tile(k, Modifier.weight(1f).fillMaxSize()) }
                }
            }
        }
        if (!block.tallLeft) tile(block.tall, Modifier.weight(1f).fillMaxSize(), tall = true)
    }
}

/** Lede: a topic tile: icon, name (up to two lines), and how many sites (and how many you follow). */
@Composable
private fun TopicTile(key: String, followed: Set<String>, isOpen: Boolean, tall: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val entries = remember(key) { topicEntries(context, key) }
    val count = remember(key, followed) { entries.count { FollowKey.isFollowed(it.url, followed) } }
    val tone = topicTone(key)
    val s = MaterialTheme.colorScheme
    val top by androidx.compose.animation.animateColorAsState(if (isOpen) s.primary else tone.top, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileTop")
    val bottom by androidx.compose.animation.animateColorAsState(if (isOpen) s.primary else tone.bottom, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileBottom")
    val fg by androidx.compose.animation.animateColorAsState(if (isOpen) s.onPrimary else s.onSurface, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileFg")
    val iconTint by androidx.compose.animation.animateColorAsState(if (isOpen) s.onPrimary else tone.icon, androidx.compose.animation.core.tween(me.ash.reader.brief.ui.LedeDuration.Standard), label = "tileIcon")
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 0.95f else 1f, /* Lede (polish 12) */ androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.6f), stiffness = 700f), label = "tilePress")
    val shape = RoundedCornerShape(Corner.Tile)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(top, bottom)))
            .then(if (me.ash.reader.brief.ui.style.BriefStyle.paper && !isOpen) Modifier.border(1.dp, s.onSurface.copy(alpha = 0.55f), shape) else Modifier)
            .then(if (me.ash.reader.brief.ui.style.BriefStyle.glass && !me.ash.reader.brief.ui.style.BriefStyle.paper && !isOpen)
                Modifier.border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = if (s.surface.let { it.red + it.green + it.blue } < 1.5f) 0.12f else 0.5f), shape) else Modifier)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
    ) {
        if (tall) {
            // Lede: a tall tile keeps its icon and name together at the top, with a large faint copy of
            // the icon filling the lower corner (instead of a long gap between icon and name).
            Icon(
                topicIcon(key), contentDescription = null, tint = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.size(84.dp).align(Alignment.BottomEnd).offset(x = 16.dp, y = 14.dp),
            )
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Icon(topicIcon(key), contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(10.dp))
                TileText(key, entries.size, count, fg, tall = true)
            }
        } else {
            Icon(topicIcon(key), contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp).align(Alignment.TopStart))
            Column(modifier = Modifier.align(Alignment.BottomStart)) { TileText(key, entries.size, count, fg, tall = false) }
        }
    }
}

/**
 * Lede: sites you don't follow yet from the topics you already follow (a few from each, in turn),
 * or from Popular while you follow none. Fills the space under the tiles.
 */
@Composable
private fun Suggested(followed: Set<String>, onAdd: (FeedCatalogue.Entry) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val picks = remember(followed) {
        val all = FeedCatalogue.all(context)
        val liked = all.filter { FollowKey.isFollowed(it.url, followed) }.map { it.category }.distinct()
            .filter { it != FeedCatalogue.Category.Languages && it != FeedCatalogue.Category.Local }
        val pools = if (liked.isEmpty()) listOf(FeedCatalogue.popular(context))
            else liked.map { c -> all.filter { it.category == c } }
        val open = pools.map { pool -> pool.filter { !FollowKey.isFollowed(it.url, followed) }.toMutableList() }
        val out = mutableListOf<FeedCatalogue.Entry>()
        while (out.size < 6 && open.any { it.isNotEmpty() }) open.forEach { if (it.isNotEmpty() && out.size < 6) out += it.removeAt(0) }
        out
    }
    if (picks.isEmpty()) return
    Text(
        stringResource(R.string.add_page_suggested),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp, start = 4.dp),
    )
    Column {
        picks.forEach { e -> SiteRow(e, onOptions = { onOptions(e.url) }) { onAdd(e) } }
    }
}

@Composable
private fun TileText(key: String, sites: Int, followedCount: Int, fg: androidx.compose.ui.graphics.Color, tall: Boolean) {
    Text(
        topicLabel(key),
        style = if (tall) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
        color = fg,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = if (tall) 20.sp else 17.sp,
    )
    Text(
        stringResource(R.string.add_page_sites_count, sites) + if (followedCount > 0) " · $followedCount" else "",
        style = MaterialTheme.typography.labelSmall,
        color = fg.copy(alpha = 0.7f),
        maxLines = 1,
    )
}

@Composable
private fun TopicPill(key: String, followed: Set<String>, open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val count = remember(key, followed) { topicEntries(context, key).count { FollowKey.isFollowed(it.url, followed) } }
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && !me.ash.reader.brief.ui.style.BriefStyle.paper) 0.94f else 1f, /* Lede (polish 12) */ androidx.compose.animation.core.spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.55f), stiffness = 600f), label = "pillPress")
    val fg = if (open) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = AddLook.pill,
        color = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (open) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(AddLook.pill)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(topicIcon(key), contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                topicLabel(key),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (count > 0 && !open) {
                Spacer(Modifier.width(4.dp))
                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (open) {
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Outlined.ExpandLess, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Lede: an open topic: its pill, how many you follow, Follow all, then its sites as a list that scrolls inside the card. */
@Composable
private fun TopicCard(
    key: String,
    followed: Set<String>,
    onClose: () -> Unit,
    onAdd: (FeedCatalogue.Entry) -> Unit,
    onAddAll: (List<FeedCatalogue.Entry>) -> Unit,
    onOptions: (String) -> Unit,
) {
    val context = LocalContext.current
    val entries = remember(key) { topicEntries(context, key) }
    val isLanguages = key == FeedCatalogue.Category.Languages.id
    val subGroups = remember(key) { if (key == POPULAR) emptyList() else entries.map { it.group }.filter { it.isNotEmpty() }.distinct() }
    var sub by rememberSaveable(key) { mutableStateOf(subGroups.firstOrNull() ?: "") }
    val shown = if (subGroups.size > 1) entries.filter { it.group == sub } else entries
    val done = shown.count { FollowKey.isFollowed(it.url, followed) }
    Surface(
        shape = RoundedCornerShape(Corner.Tile),
        color = topicTone(key).bottom,
        border = if (me.ash.reader.brief.ui.style.BriefStyle.paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 2.dp)) {
                TopicPill(key, followed, open = true, onClick = onClose)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (done > 0) stringResource(R.string.add_page_followed_of, done, shown.size)
                    else stringResource(R.string.add_page_sites_count, shown.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                if (done < shown.size) {
                    androidx.compose.material3.TextButton(onClick = { onAddAll(shown) }) {
                        Text(stringResource(R.string.add_page_follow_all))
                    }
                }
            }
            if (subGroups.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    subGroups.forEach { g ->
                        val label = if (isLanguages) me.ash.reader.brief.ai.LedeLanguages.englishName(g) else g
                        val on = g == sub
                        Surface(
                            shape = AddLook.pill,
                            color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            modifier = Modifier.clip(AddLook.pill).clickable { sub = g },
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
            // The sites scroll inside the card (no scroll bar); once the list ends, the page scrolls on.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 10.dp, end = 8.dp, bottom = 6.dp),
            ) {
                shown.forEach { e ->
                    SiteRow(e, onContainer = true, onOptions = { onOptions(e.url) }) { onAdd(e) }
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
    // Lede: tapping a followed site asks before unfollowing it.
    val unfollow = LocalUnfollow.current
    var confirmUnfollow by remember { mutableStateOf(false) }
    me.ash.reader.ui.component.base.RYDialog(
        visible = confirmUnfollow,
        onDismissRequest = { confirmUnfollow = false },
        title = { Text("Unfollow ${e.title}?") },
        text = { Text("Its articles are removed from Lede. You can follow it again any time.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { confirmUnfollow = false; unfollow(e.url) }) { Text("Unfollow") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { confirmUnfollow = false }) { Text(stringResource(android.R.string.cancel)) }
        },
    )
    val fg = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val sub = if (onContainer) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Corner.Small)).combinedClickable(enabled = !busy, onLongClick = onOptions, onClick = { if (isFollowed) confirmUnfollow = true else onFollow() }).padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(Corner.Inner + 4.dp),
            color = if (onContainer) MaterialTheme.colorScheme.surface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(32.dp),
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
                Text(e.desc, style = MaterialTheme.typography.bodySmall, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (isFollowed) {
            Surface(
                shape = AddLook.pill,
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
            me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.padding(end = 18.dp).size(22.dp), strokeWidth = 2.5.dp)
        } else
        Surface(
            shape = AddLook.pill,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(AddLook.pill).combinedClickable(onLongClick = onOptions, onClick = onFollow),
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
private fun Results(query: String, onAdd: (url: String, title: String) -> Unit, onOptions: (String) -> Unit) {
    val context = LocalContext.current
    val detected = remember(query) { FeedSourceResolver.detect(query) }
    // Lede (emulator test, 9 Dec): searched off the main thread, a moment after typing stops (the 65,000 NewsBlur sites took seconds per letter and froze the page).
    val searched by androidx.compose.runtime.produceState<List<FeedCatalogue.Entry>?>(null, query) {
        value = null
        kotlinx.coroutines.delay(150)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { FeedCatalogue.find(context, query) }
    }
    val found = searched.orEmpty()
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
                    FeedSourceResolver.Kind.Lemmy -> "Lemmy community"
                    FeedSourceResolver.Kind.Telegram -> "Telegram channel"
                    FeedSourceResolver.Kind.Buttondown -> "Buttondown newsletter"
                }
            val icon =
                when (detected.kind) {
                    FeedSourceResolver.Kind.Reddit, FeedSourceResolver.Kind.Mastodon, FeedSourceResolver.Kind.Bluesky, FeedSourceResolver.Kind.Lemmy, FeedSourceResolver.Kind.Telegram -> Icons.Outlined.Forum
                    FeedSourceResolver.Kind.YouTube, FeedSourceResolver.Kind.YouTubePlaylist -> Icons.Outlined.PlayCircle
                    FeedSourceResolver.Kind.Podcast -> Icons.Outlined.Podcasts
                    else -> Icons.Outlined.Newspaper
                }
            ResultRow(icon, heading, detected.title, busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query, detected.title) }
        } else if (looksLikeAddress) {
            ResultRow(Icons.Outlined.RssFeed, stringResource(R.string.add_page_hint_site), query.trim(), busy = query in LocalFollowing.current, onLong = { onOptions(query) }) { onAdd(query, query.trim()) }
        }
        found.forEach { e -> SiteRow(e, onOptions = { onOptions(e.url) }) { onAdd(e.url, e.title) } }
        if (searched?.isEmpty() == true && detected == null && !looksLikeAddress) { // Lede: not while still searching
            Text(
                stringResource(R.string.add_page_no_results),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            )
        }
        // Lede: not in the list — try it as a website, or look for its feed on the web.
        if (detected == null && !looksLikeAddress && query.isNotBlank()) {
            // Lede (owner, 23 Dec): the words as a subject of research: new papers about them, as a feed (ResearchFeed).
            val research = remember(query) { me.ash.reader.brief.discover.ResearchFeed.addressOf(me.ash.reader.brief.discover.ResearchFeed.Words(listOf(query.trim()))) }
            ResultRow(Icons.Outlined.Science, "Research papers on \"${query.trim()}\"", "New papers from Europe PMC (PubMed and preprints), as a feed", busy = research in LocalFollowing.current, onLong = { onOptions(research) }) { onAdd(research, "Research: ${query.trim()}") }
            val guess = query.trim().lowercase().filter { it.isLetterOrDigit() || it == '-' }
            if (guess.length >= 2) {
                ResultRow(Icons.Outlined.RssFeed, "Try $guess.com", "Look for a feed on that website", busy = "$guess.com" in LocalFollowing.current, onLong = { onOptions("$guess.com") }) { onAdd("$guess.com", "$guess.com") }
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
                if (busy) me.ash.reader.brief.ui.BriefCircularProgress(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                else Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}


/** Lede: "New feeds go to [group ▾]" — one compact line at the bottom of the page. */
@Composable
private fun GroupLine(
    groups: List<Group>,
    selectedId: String?,
    selectedName: String,
    onPick: (String) -> Unit,
    onCreate: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            stringResource(R.string.add_page_goes_to),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Box {
            Surface(
                shape = AddLook.pill,
                color = addFill(), border = addBorder(),
                modifier = Modifier.height(38.dp).clip(AddLook.pill).clickable { open = true },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 8.dp)) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        selectedName.ifEmpty { stringResource(R.string.create_new_group) },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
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
internal val LocalFollowing = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }

/** Lede (12 Dec): the Add feeds Dialog's own focus and keyboard, so Add and Done can put the keyboard away. */
private class DialogInput {
    var focus: androidx.compose.ui.focus.FocusManager? = null
    var keyboard: androidx.compose.ui.platform.SoftwareKeyboardController? = null

    fun letGo() {
        keyboard?.hide()
        focus?.clearFocus(force = true)
    }
}


/** Lede (owner, 19 Dec, plan step 3): above "New feeds go to" while results are ticked. */
@Composable
private fun SelectBar(count: Int, onAdd: () -> Unit, onFolder: () -> Unit) {
    androidx.compose.material3.Surface(
        shape = AddLook.r(16), color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$count selected", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            androidx.compose.material3.OutlinedButton(onClick = onFolder, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Make a folder") }
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.Button(onClick = onAdd, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Add $count") }
        }
    }
}
