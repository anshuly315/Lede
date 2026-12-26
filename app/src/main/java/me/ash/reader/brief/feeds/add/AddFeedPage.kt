package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.accounts.HomeNetwork
import me.ash.reader.brief.accounts.rememberHomeNetwork
import me.ash.reader.brief.feeds.WebPages
import me.ash.reader.brief.ui.NO_CONNECTION
import me.ash.reader.brief.ui.plainMessage
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeState
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlin.coroutines.cancellation.CancellationException
import me.ash.reader.brief.discover.RedditRoutes
import me.ash.reader.brief.feeds.SavedSearches
import me.ash.reader.brief.feeds.SavedSearchesLine
import me.ash.reader.brief.foryou.TopicFolder
import me.ash.reader.brief.foryou.TopicFolders
import me.ash.reader.brief.motion.HoldMenuHost
import me.ash.reader.brief.ui.BriefCircularProgress
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.PageWindowBars
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.infrastructure.rss.RssHelper
import me.ash.reader.ui.ext.MimeType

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
    val home = rememberHomeNetwork() // Lede (audit, 25 Dec): a feed on a machine at home needs Android's yes first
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
    // Lede (12 Dec): handed to "Follow any website"; What's new's "Try it" opens with an example there (25 Dec).
    var webSeed by remember { mutableStateOf((state as? SubscribeState.Idle)?.page) }
    // Lede (26 Dec): typed into Communities as the page opens; gone once another tab is chosen.
    var communitySeed by remember { mutableStateOf((state as? SubscribeState.Idle)?.community) }
    var askFolder by remember { mutableStateOf(false) } // Lede (19 Dec, step 3): "Make a folder" for the ticked results
    var followedNow by remember { mutableStateOf(emptySet<String>()) }
    DisposableEffect(Unit) { onDispose { AddSelect.clear() } }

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
    val followingLater = stringResource(R.string.lede_t_following_posts_later)

    /** Follows [text]; with [onResult] the caller handles the outcome (the feed address, or null), else a single Undo bar shows. */
    fun follow(text: String, title: String, intoGroup: String? = null, fullContent: Boolean = false, notify: Boolean = false, onProblem: ((String) -> Unit)? = null, folderName: String? = null, onResult: ((String?) -> Unit)? = null) {
        if (text.isBlank() || text in followingNow) return
        followingNow = followingNow + text
        val targetGroup = intoGroup ?: groupId // Lede (Batch D): "Follow into folder"
        val name = groups.firstOrNull { it.id == targetGroup }?.name ?: groupName
        scope.launch {
            val link = runCatching { FeedSourceResolver.resolve(text) }.getOrElse {
                followingNow = followingNow - text
                if (onResult != null) onResult(null) else toast(it.plainMessage("Couldn't find a feed there"))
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
                    // Lede (26 Dec): a subreddit Open RSS is still fetching is followed before its first posts are there.
                    else -> undo = UndoBar(RedditRoutes.postsCome(context, feedLink)?.let { followingLater.format(title, name, it) } ?: followingOne.format(title, name), listOf(feedLink))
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

    val already = stringResource(R.string.already_subscribed)
    fun addTyped() {
        val text = query.trim()
        if (text.isBlank() || fetching || resolving) return
        AddFeedsRecent.add(context, text) // Lede (9 Dec): kept in Recent
        // Lede (12 Dec, phone check): the keyboard stayed up over the result ("No feed found"); hide it and let go of the box.
        inDialog.letGo()
        noFeedFor = null
        home.before(HomeNetwork.typed(text), refused = { error = context.getString(R.string.lede_t_home_network_blocked) }) {
            follow(text, text, onProblem = { problem ->
                inDialog.letGo()
                error = problem
                // Lede (owner, 12 Dec): a site with no feed at all can still be followed as a web page.
                // Lede (25 Dec): and so can one that turned the plain request away or stumbled over it: the page reader has the
                // phone's own browser view to try. Not without a connection, and not for what is followed or isn't there.
                val address = '.' in text && text.none(Char::isWhitespace)
                val inVain = problem == NO_CONNECTION || problem == already || problem == WebPages.Answered(404).message
                if (problem == RssHelper.NO_FEED || address && !inVain) noFeedFor = text
            })
        }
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
    var startTab by rememberSaveable { mutableStateOf(if (webSeed != null) 7 else if (communitySeed != null) COMMUNITIES_TAB else 0) }
    // Lede (26 Dec): a look at one find (its page takes the start page's place) used to throw away what was typed and all the
    // other finds: Back came to an empty tab. The start page's words, its place and its ticks are kept meanwhile.
    val startKept = rememberSaveableStateHolder()
    val startScroll = rememberScrollState()
    val describeKept = remember { DescribeKept(scope) }
    var tickedTab by remember { mutableStateOf(startTab) }
    DisposableEffect(Unit) { onDispose { LastLiveSearch.forget() } }
    val searchFocus = remember { FocusRequester() }
    var searchFocused by remember { mutableStateOf(false) } // Lede (owner, 6 Dec evening): the topics fold as soon as the box is tapped
    // Lede (adaptive UI, 9 Dec): on a window 960 dp wide or more, the start page shows two columns (the box and the
    // source buttons on the left, the topics on the right), capped at 1140 dp; everything else stays one column.
    val ledeWindowWidth = LocalLedeWindow.current.widthDp
    val ledeTwo = ledeWindowWidth >= LedeWidth.TwoColumnMin && page == AddPage.Start && startTab == 0 && query.isBlank() && !searchFocused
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
        followPage = { url, title, notify -> follow(url, title, notify = notify) },
        isFollowed = { url -> followedFeeds.any { it.first == url } },
        unfollow = { url -> viewModel.unfollow(listOf(url)) },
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
    CompositionLocalProvider(LocalFollowed provides followed, LocalFollowing provides followingNow, LocalUnfollow provides { url -> viewModel.unfollowEntry(aliases[FollowKey.of(url)] ?: url) }) {
    Dialog(
        onDismissRequest = { closeAnimated() }, // Lede (owner, 9 Dec): was close
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        inDialog.focus = LocalFocusManager.current // Lede (12 Dec): this window's own
        PageWindowBars() // Lede (21 Dec, phone check): its icons were white on the light page
        inDialog.keyboard = LocalSoftwareKeyboardController.current
        // Lede (owner, 9 Dec): Back on the start page closes it, the circle following the swipe; registered first,
        // so the page's own Back steps (a sub-page, the box, a source tab) still come before it.
        PredictiveBackHandler(enabled = !closing) { progress ->
            try {
                progress.collect { e -> bubble.seek(e.progress) }
                closeAnimated()
            } catch (e: CancellationException) {
                scope.launch { bubble.reopen() }
                throw e
            }
        }
        Surface(modifier = Modifier.fillMaxSize().bubbleReveal(bubble), color = MaterialTheme.colorScheme.background) { // Lede (8 Dec motion batch): grows out of the + button
            HoldMenuHost { // Lede: the hold menu inside this window too (a dialog is a window of its own)
            Column(modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                // Top bar, with Import OPML in the corner.
                Row(
                    modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackHandler(enabled = pages.isNotEmpty()) { pages.removeAt(pages.lastIndex) } // Lede (Batch D)
                    IconButton(onClick = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) else closeAnimated() }) { // Lede (9 Dec): shrinks back
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                    Text(
                        stringResource(R.string.add_page_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                    if (state is SubscribeState.Idle && state.importFromOpmlEnabled) {
                        TextButton(
                            onClick = {
                                openFile(arrayOf(MimeType.ANY))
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
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(if (page == AddPage.Start || page == AddPage.Search) startScroll else androidx.compose.runtime.key(page) { rememberScrollState() }).padding(horizontal = 16.dp + if (ledeTwo) ((ledeWindowWidth - 1140.dp) / 2).coerceAtLeast(0.dp) else me.ash.reader.brief.ui.adaptive.ledeSidePadding(LedeWidth.Form)) // Lede (adaptive UI, phase 3): centred on wider windows, scrolls full width (1140 dp in two columns)
                ) {
                    // Lede (Batch D): the start page and the other pages; the search page is the box below.
                    when (val p = page) {
                        AddPage.Start, AddPage.Search -> startKept.SaveableStateProvider("start") { // Lede (owner, 6 Dec): one page; the search happens in place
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
                                    val searchName = stringResource(R.string.add_page_search_hint)
                                    BasicTextField(
                                        state = linkState,
                                        readOnly = fetching || resolving,
                                        lineLimits = TextFieldLineLimits.SingleLine,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        onKeyboardAction = KeyboardActionHandler { AddFeedsRecent.add(context, query); inDialog.letGo() }, // Lede (9 Dec): kept in Recent
                                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).onFocusChanged { searchFocused = it.isFocused } // Lede: typing here searches in place
                                            .semantics { contentDescription = searchName }, // Lede (audit, 24 Dec, A11Y-01): the box had no name for a screen reader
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
                        BriefLinearProgress(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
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
                        ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_feed_from_this_page)) }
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
                    BackHandler(enabled = query.isNotEmpty()) { error = null; platformHint = null; linkState.edit { replace(0, length, "") } }
                    Spacer(Modifier.height(10.dp))
                    // Typing gently folds the source buttons and topics away; clearing the box brings them back.
                    val focusManager = LocalFocusManager.current
                    val nbContext = LocalContext.current
                    LaunchedEffect(Unit) { NewsBlurCatalogue.all(nbContext) } // Lede (8 Dec): so the search covers it
                    BackHandler(enabled = searchFocused && query.isEmpty()) { focusManager.clearFocus() }
                    if (ledeTwo) { SourceButtons(startTab) { pick -> startTab = pick }; PopularBelow(onTopic = { c -> pages.add(AddPage.Topic(c.id)) }, onFollow = { e -> follow(e.url, e.title) }, onOptions = { optionsFor = it }) } else { // Lede (emulator test, 9 Dec): popular topics and sites fill the left column // Lede (adaptive UI): the topics go in the right column
                    androidx.compose.animation.AnimatedVisibility(
                        visible = query.isBlank() && !searchFocused,
                        enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(LedeDuration.Standard, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(LedeDuration.Quick)),
                    ) {
                        Column {
                                SourceButtons(startTab) { pick ->
                                    startTab = pick
                                }
                                BackHandler(enabled = startTab != 0) { startTab = 0 }
                                LaunchedEffect(startTab) { // Lede (19 Dec, step 3): ticks belong to one tab
                                    if (tickedTab != startTab) { AddSelect.clear(); tickedTab = startTab }
                                    if (startTab != COMMUNITIES_TAB) communitySeed = null
                                }
                                if (startTab == 0) SavedSearchesLine() // Lede (owner, 19 Dec, step 4)
                                when (startTab) {
                                    0 -> DiscoverHome(actions)
                                    1 -> DescribePane(actions, describeKept)
                                    7 -> WebFeedPane(actions, webSeed) // Lede (6 Dec): follow a page without RSS
                                    8 -> PlacesPane(actions) { startTab = it } // Lede (8 Dec); owner, 19 Dec: Places & languages in place of Countries
                                    else -> SourceTab(
                                        listOf(FeedCatalogue.Kind.YouTube, FeedCatalogue.Kind.Reddit, FeedCatalogue.Kind.Podcast, FeedCatalogue.Kind.Newsletter, FeedCatalogue.Kind.Telegram)[startTab - 2],
                                        actions,
                                        typed = communitySeed.takeIf { startTab == COMMUNITIES_TAB }.orEmpty(),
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
                        enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(LedeDuration.Standard, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(LedeDuration.Quick)),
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
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                                )
                                TextButton(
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
                InWindowAlertDialog(
                    onDismissRequest = { askFolder = false },
                    title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_folder)) },
                    text = {
                        Column {
                            Text("${AddSelect.picked.size} feeds go into a new folder on the Feeds page.", style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(
                                value = folder, onValueChange = { folder = it; AddSelect.folderHintByAi = false }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_folder_name)) }, singleLine = true, modifier = Modifier.padding(top = 10.dp),
                                supportingText = if (AddSelect.folderHintByAi) ({ Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_named_by_ai_type_over_it)) }) else null,
                            )
                            if (words != null) Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Also a topic folder (✦ ${words.joinToString(" · ")} on the Feeds page)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = asTopic, onCheckedChange = { asTopic = it })
                            }
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(enabled = folder.isNotBlank(), shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = {
                            val name = folder.trim()
                            val topic = words?.takeIf { asTopic }
                            followPicked(AddSelect.picked.toList(), name, then = topic?.let { w -> {
                                scope.launch {
                                    val id = runCatching { SavedSearches.service(context).pullGroups().first().firstOrNull { it.name.equals(name, ignoreCase = true) }?.id }.getOrNull()
                                    if (id != null) TopicFolders.add(context, TopicFolder(id, name, w, emptyList()))
                                }
                            } })
                            AddSelect.clear(); askFolder = false
                        }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_folder)) }
                    },
                    dismissButton = { TextButton(onClick = { askFolder = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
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
            me.ash.reader.brief.motion.LedeToastCard() // Lede (audit, 25 Dec): messages in this window too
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
@OptIn(ExperimentalFoundationApi::class)
private fun AddFeedButton(enabled: Boolean, busy: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val bg by androidx.compose.animation.animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerHighest,
        androidx.compose.animation.core.tween(LedeDuration.Quick), label = "addBg")
    val fg by androidx.compose.animation.animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        androidx.compose.animation.core.tween(LedeDuration.Quick), label = "addFg")
    Surface(
        shape = AddLook.pill,
        color = bg,
        modifier = Modifier.height(52.dp).clip(AddLook.pill)
            .combinedClickable(enabled = enabled && !busy, onLongClick = onLongClick, onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            if (busy && enabled) {
                BriefCircularProgress(color = fg, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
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


internal const val POPULAR = "popular"

@Composable
internal fun topicLabel(key: String): String =
    if (key == POPULAR) stringResource(R.string.add_page_popular) else stringResource(FeedCatalogue.Category.of(key).title)

internal fun topicIcon(key: String): ImageVector =
    if (key == POPULAR) Icons.Outlined.Whatshot else categoryIcons[FeedCatalogue.Category.of(key)] ?: Icons.Outlined.Newspaper

internal fun topicEntries(context: Context, key: String): List<FeedCatalogue.Entry> =
    if (key == POPULAR) FeedCatalogue.popular(context) else FeedCatalogue.inCategory(context, FeedCatalogue.Category.of(key))

/** Lede: one block of the topic layout: a tall tile on one side, and two rows of one wide or two small tiles beside it. */
internal data class TopicBlock(val tall: String, val tallLeft: Boolean, val top: List<String>, val bottom: List<String>)
