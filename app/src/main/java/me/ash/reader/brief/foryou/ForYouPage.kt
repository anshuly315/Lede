package me.ash.reader.brief.foryou

import kotlinx.coroutines.flow.lastOrNull
import me.ash.reader.brief.motion.slowDrift
import me.ash.reader.brief.motion.tiltWithPhone
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.ExpandMore
import me.ash.reader.brief.motion.holdCapture // Lede (Batch E)
import androidx.compose.ui.draw.clipToBounds // Lede (Batch E)
import androidx.compose.foundation.gestures.detectHorizontalDragGestures // Lede (Batch E)

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.combinedClickable
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import me.ash.reader.brief.app.goesOn
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.brief.ui.Corner
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.theme.palette.onLight
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.backup.ledePrefs
import android.text.format.DateUtils
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Semaphore
import me.ash.reader.brief.ai.FewerTopics
import me.ash.reader.brief.ai.GistItem
import me.ash.reader.brief.ai.SummaryRequest
import me.ash.reader.brief.ai.SummarySheet
import me.ash.reader.brief.list.HeadlineRow
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.motion.SheetDepth
import me.ash.reader.brief.motion.SkeletonRows
import me.ash.reader.brief.ui.BriefingHeader
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.adaptive.LedeWidth
import me.ash.reader.brief.ui.adaptive.PairedCardsRow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.infrastructure.android.MainActivity
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.common.ExtraName

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from ForYou.kt, which had grown to 1458 lines.

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
@Composable
fun ForYouPage(onBack: () -> Unit, onOpenArticle: ((String) -> Unit)? = null, viewModel: ForYouViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var topics by remember { mutableStateOf(ForYouStore.topics(context)) }
    var reload by remember { mutableIntStateOf(0) }
    var hiddenLinks by remember { mutableStateOf(ForYouStore.hiddenLinks(context)) }
    var hiddenSources by remember { mutableStateOf(ForYouStore.hiddenSources(context)) }
    var addVisible by remember { mutableStateOf(false) }
    var folderSheetFor by remember { mutableStateOf<List<String>?>(null) } // Lede (owner, 19 Dec): the New topic folder sheet, with these topics picked
    var askFolderFor by remember { mutableStateOf<String?>(null) } // Lede (owner, 19 Dec): "Make a folder for …?" after adding a topic
    var infoVisible by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf<String?>(null) }
    var picture by remember { mutableStateOf(ForYouFetcher.cachedPicture) } // Lede: ready from the warm-up
    var shownPicture by remember { mutableStateOf<ForYouFetcher.Picture?>(null) } // Lede (Batch E): the picture swiped to
    // Lede (owner, 6 Dec): For you / Trending (Trending moved here from Add feeds).
    val trendingMode = false // Lede (owner, 8 Dec): Trending is on the Front page now (FrontTrending)
    val followMode = false // Lede (owner, 8 Dec, later): the Follow tab was tried and taken out the same day
    var optionsVisible by remember { mutableStateOf(false) }
    var trendingWindow by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(1) }
    // Lede (owner, 8 Dec, after NewsBlur's and Inoreader's Google News): edition, Top or Newest, and Google's sections.
    var edition by remember { mutableStateOf(GoogleNews.edition(context)) }
    var topOrder by remember { mutableStateOf(context.ledePrefs("brief_foryou").getBoolean("top", true)) }
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) } // null: your topics
    // Lede (owner, 23 Dec): the page opens with the list it showed last (DiscoverKept) and fetches behind it. A page
    // that comes back from a story finds the very list it was showing (shownStamp is kept with the page), so the
    // reader is where they were, with no fetching and no placeholders.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var shownStamp by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableLongStateOf(0L) }
    val startKey = remember { DiscoverKept.key(section, topics, edition.name, topOrder) }
    val startList = remember { DiscoverKept.atOnce(startKey, shownStamp) }
    var shownKey by remember { mutableStateOf(if (startList != null) startKey else null) }
    var items by remember { mutableStateOf(startList?.items ?: emptyList()) }
    var loading by remember { mutableStateOf(startList == null) }
    var reloadDone by remember { mutableIntStateOf(0) }
    // story link -> its page's picture and summary ("" = none); what is already known is there from the first frame
    val images = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { items.forEach { st -> DiscoverKept.metaOf(st.link)?.let { put(st.link, it.image) } } } }
    val summaries = remember { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { items.forEach { st -> DiscoverKept.metaOf(st.link)?.let { put(st.link, it.summary) } } } }
    val sharedSummaries by remember { androidx.compose.runtime.derivedStateOf { DiscoverKept.shared(summaries.values) } } // a site's blurb on several stories
    // Lede (owner, 8 Dec): with no topics the page was empty; it shows Google News' Top stories until you add one.
    LaunchedEffect(topics.isEmpty()) { if (topics.isEmpty() && section == null) section = GoogleNews.Section.Top.name }
    val trends = if (trendingMode) me.ash.reader.brief.feeds.add.rememberTrending(listOf(12, 24, 24 * 7)[trendingWindow]) else null
    LaunchedEffect(trends) { trends?.forEach { t -> if (images[t.item.link].isNullOrEmpty()) images[t.item.link] = t.item.image.orEmpty() } }
    val trendItems = remember(trends) {
        trends?.distinctBy { it.item.link }?.map { t -> ForYouItem(t.item.title, t.item.link, t.source + if (t.sources > 1) " · ${t.sources} sites" else "", t.item.date, "Trending") } // distinct: the list keys by link
    }
    val toast: (String) -> Unit = { me.ash.reader.brief.motion.ledeToast(context, it) }

    var inBrowser by remember { mutableStateOf(ForYouStore.openInBrowser(context)) }
    // Lede: pinch the stories smaller (a compact list with small pictures) or bigger (large pictures).
    var cardLevel by remember { mutableFloatStateOf(ForYouStore.cardLevel(context)) }
    // Lede: Headlines … Pictures. The size changes only when the pinch has gone well past a step, so a
    // pinch redraws the stories only when the size really changes (not on every frame), and a finger
    // resting near a boundary doesn't flick between two sizes.
    var shownSize by remember { androidx.compose.runtime.mutableIntStateOf(kotlin.math.round(cardLevel).toInt().coerceIn(0, 4)) }
    val cardSize = shownSize
    val openStory: (ForYouItem) -> Unit = { item ->
        if (inBrowser) {
            // Lede: straight to the web page in the browser; nothing is saved.
            uriHandlerOpen(context, item.link)
        } else if (opening == null) {
            opening = item.link
            scope.launch {
                val saved = viewModel.bringIn(item)
                opening = null
                if (saved != null && onOpenArticle != null) {
                    onOpenArticle(saved.articleId) // Lede: Back returns here, not to the Saved list
                } else if (saved != null) {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .putExtra(ExtraName.ARTICLE_ID, saved.articleId)
                            .putExtra(ExtraName.FEED_ID, saved.feedId)
                    )
                } else {
                    // Couldn't bring it in: the browser still has it.
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { picture = ForYouFetcher.pictureOfTheDay() }
    LaunchedEffect(topics, reload, edition, topOrder, section) {
        val key = DiscoverKept.key(section, topics, edition.name, topOrder)
        val manual = reload != reloadDone
        reloadDone = reload
        fun show(kept: DiscoverKept.Kept) { items = kept.items; shownKey = key; shownStamp = kept.savedMs; DiscoverKept.setShown(key, kept) }
        // A new list is not put under a reader who has scrolled on; it is there at the next opening.
        fun nearTop() = listState.firstVisibleItemIndex <= 2
        var have = shownKey == key && items.isNotEmpty()
        val kept = DiscoverKept.read(context, key)
        if (kept != null && (!have || (kept.savedMs != shownStamp && nearTop()))) { show(kept); have = true }
        loading = !have
        val now = System.currentTimeMillis()
        if (have && !manual && kept != null && now - kept.savedMs < DiscoverKept.FRESH_MS) return@LaunchedEffect
        val sec = GoogleNews.Section.entries.firstOrNull { it.name == section }
        val fresh = if (sec != null) ForYouFetcher.forSection(sec, edition, topOrder) else ForYouFetcher.forYou(topics, edition, topOrder)
        if (fresh.isNotEmpty()) {
            val newest = DiscoverKept.write(context, key, fresh)
            if (!have || manual || nearTop()) show(newest)
        } else if (!have) {
            items = emptyList(); shownKey = key
        } else if (kept != null && (manual || now - kept.savedMs > 3_600_000L)) {
            toast("Couldn't refresh Discover. These are the stories from " + DateUtils.getRelativeTimeSpanString(kept.savedMs, now, DateUtils.MINUTE_IN_MILLIS) + ".")
        }
        loading = false
    }
    FewerTopics.init(context)
    val shown = FewerTopics.sink(items.filter { it.link !in hiddenLinks && it.source !in hiddenSources }) { it.title } // Lede: "See fewer" topics last
    // Pictures: the hero first, then the next few, a few at a time (each needs the story's page).
    val pictureCount = if (cardSize == 4) 30 else 10 // Lede: Pictures needs more of them
    LaunchedEffect(shown.take(pictureCount).map { it.link }) {
        DiscoverKept.loadMeta(context) // Lede (23 Dec): what earlier openings found, so those stories are not asked again
        val gate = Semaphore(3)
        var found = false
        try {
            coroutineScope {
                shown.take(pictureCount).forEach { s ->
                    val known = DiscoverKept.metaOf(s.link)
                    if (known != null) { images[s.link] = known.image; summaries[s.link] = known.summary }
                    else if (images[s.link] == null) launch {
                        gate.acquire()
                        try {
                            val m = ForYouFetcher.metaFor(s.link, s.title) // the picture and, from the same page, the summary
                            images[s.link] = m.image; summaries[s.link] = m.summary
                            if (!m.empty) found = true
                        } finally { gate.release() }
                    }
                }
            }
        } finally {
            if (found) kotlinx.coroutines.withContext(NonCancellable) { DiscoverKept.saveMeta(context) }
        }
    }

    val classicStyle = BriefStyle.design == DesignStyle.Classic
    val glassStyle = me.ash.reader.brief.ui.glass.glassActive()

    // Lede: the story's actions, for its ⋮ and for the hold menu (Batch E).
    @Composable
    fun androidx.compose.foundation.layout.ColumnScope.storyMenu(item: ForYouItem, close: () -> Unit) {
                            DropdownMenuItem(
                                text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_save_for_later)) },
                                onClick = {
                                    close()
                                    context.goesOn { viewModel.saveForLater(item) } // Lede (audit, 26 Dec, F93): also when the page is left at once
                                },
                            )
                            if (item.source.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Follow ${item.source}") },
                                    onClick = {
                                        close()
                                        context.goesOn { viewModel.follow(item) }
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.for_you_not_interested)) },
                                onClick = {
                                    close()
                                    ForYouStore.hideLink(context, item.link)
                                    hiddenLinks = ForYouStore.hiddenLinks(context)
                                },
                            )
                            if (item.source.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.for_you_hide_source, item.source)) },
                                    onClick = {
                                        close()
                                        ForYouStore.hideSource(context, item.source)
                                        hiddenSources = ForYouStore.hiddenSources(context)
                                    },
                                )
                            }
                            }

    @Composable
    fun StoryCard(item: ForYouItem, hero: Boolean) {
        var menu by remember { mutableStateOf(false) }
        val cap = me.ash.reader.brief.motion.rememberHoldCapture() // Lede (Batch E)
        val image = images[item.link]?.takeIf { it.isNotEmpty() }
        val compact = cardSize == 1 && !hero
        val large = cardSize >= 3
        if (cardSize == 0 && !hero) { // Lede: Headlines: one line per story, the same row (size, margins) as the lists' Headlines
            val look = ListLook.current().copy(showIcon = false, showTime = true)
            HeadlineRow(
                look = look, feedName = item.source, feedIconUrl = null, title = item.title, timeLabel = ago(item.publishedMs),
                isStarred = false, onClick = { openStory(item) },
                onLongClick = { if (HoldMenu.enabled) me.ash.reader.brief.motion.openHoldMenu(cap, item.title, onTap = { openStory(item) }) { close -> storyMenu(item, close) } else menu = true },
                modifier = Modifier.fillMaxWidth().holdCapture(cap),
            )
            if (menu) BriefDropdownMenu(expanded = true, onDismissRequest = { menu = false }) { storyMenu(item) { menu = false } }
            return
        }
        Surface(
            shape = RoundedCornerShape(if (classicStyle) 0.dp else if (glassStyle) 28.dp else Corner.Small),
            color = when {
                classicStyle -> Color.Transparent
                glassStyle -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (classicStyle) 0.dp else 16.dp, vertical = if (classicStyle) 0.dp else 4.dp)
                .holdCapture(cap) // Lede (Batch E): held, the card lifts and its menu grows from it
                .combinedClickable(
                    onClick = { openStory(item) },
                    onLongClick = {
                        if (HoldMenu.enabled) me.ash.reader.brief.motion.openHoldMenu(cap, item.title, onTap = { openStory(item) }) { close -> storyMenu(item, close) }
                        else menu = true
                    },
                ),
        ) {
            Column {
                if (image != null && (hero || !classicStyle) && !compact) {
                    RYAsyncImage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (hero) (if (large) 260.dp else 200.dp) else if (large) 220.dp else 150.dp)
                            .then(if (classicStyle) Modifier.clipToBounds() else Modifier.clip(RoundedCornerShape(topStart = if (glassStyle) 28.dp else Corner.Small, topEnd = if (glassStyle) 28.dp else Corner.Small)))
                            .then(if (hero) Modifier.tiltWithPhone() else Modifier), // Lede (9 Dec, #29): the lead picture tilts with the phone
                        data = image,
                        contentScale = ContentScale.Crop,
                    )
                }
                Row(modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            listOf(item.source, ago(item.publishedMs)).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            item.title,
                            style = if (hero || large) MaterialTheme.typography.titleLarge else if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            maxLines = if (hero) 5 else if (compact) 3 else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        // Lede (owner, 23 Dec): what the story's own page says it is about, at the sizes with room for it.
                        val summary = summaries[item.link]?.takeIf { it.isNotEmpty() && it !in sharedSummaries && (hero || cardSize >= 2) }
                        if (summary != null) {
                            Text(
                                summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (hero || large) 3 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (opening == item.link) {
                            Text(
                                stringResource(R.string.for_you_opening),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        if (topics.size >= 2) { // the topic only says something when you follow more than one
                            Text(
                                item.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    if (compact && image != null) { // Lede: the compact size keeps a small picture beside the title
                        RYAsyncImage(
                            modifier = Modifier.padding(start = 12.dp, top = 2.dp).size(64.dp).clip(RoundedCornerShape(Corner.Inner)),
                            data = image,
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                        }
                        BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { storyMenu(item) { menu = false } }
                    }
                }
            }
        }
    }

    // Lede: full-bleed header (picture or scene) under the status bar, so no top bar.
    DiscoverPictureTheme(shownPicture ?: picture) { // Lede (Batch E): Discover in the colours of the picture shown
    Surface(color = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface) {
        BoxWithConstraints(Modifier.fillMaxSize()) { // Lede (adaptive UI): was Box; the list's own width decides the columns
            // Lede (adaptive UI, two-column pages): from 960 dp of list width (beside the rail) the stories go two to a
            // row, capped at 1040 dp; below that one column centred at 640 dp; on a phone no change.
            val pageCols = me.ash.reader.brief.ui.adaptive.ledePageColumns(maxWidth)
            val wideSide = pageCols.side // Lede (adaptive UI, phase 3): centred on wider windows, scrolls full width
            val picCols = me.ash.reader.brief.ui.adaptive.ledeColumns(minOf(maxWidth, if (pageCols.two) LedeWidth.TwoColumn else LedeWidth.List) - 32.dp, phone = 2, minTile = 200.dp, max = 4) // Lede (adaptive UI, phase 3): photos two to a row on a phone
            LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = wideSide), modifier = Modifier.pointerInput(Unit) {
                // Lede: two fingers pinch the stories bigger or smaller; one finger scrolls as before.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var pinched = false // Lede
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            pinched = true
                            val zoom = event.calculateZoom()
                            if (zoom > 0f && zoom != 1f) {
                                cardLevel = (cardLevel + kotlin.math.ln(zoom) * 2.2f).coerceIn(0f, 4f)
                                if (kotlin.math.abs(cardLevel - shownSize) > 0.65f) shownSize = kotlin.math.round(cardLevel).toInt().coerceIn(0, 4)
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (pinched) {
                        ForYouStore.setCardLevel(context, shownSize.toFloat()) // Lede: saved once, when the fingers lift
                        cardLevel = shownSize.toFloat()
                    }
                }
            }) {
                item {
                    // The picture of the day when there is one; otherwise the same header Briefing has.
                    val pic = picture
                    if (pic != null) PictureHeader(pic, shown.firstOrNull(), onBack, openStory, onPictureShown = { shownPicture = it })
                    else BriefingHeader(stringResource(R.string.for_you), countLine = null, onBack = onBack)
                }
                item { // Lede (owner, 8 Dec, later): one thin line: the two tabs, and on the right a small menu (For you) or Today | This week (Trending)
                    var sectionOpen by remember { mutableStateOf(false) }
                    val nation = if (edition.region == "IN") "India" else "Your country"
                    fun nameOf(sec: GoogleNews.Section) = if (sec == GoogleNews.Section.Nation) nation else sec.label
                    @Composable fun word(text: String, on: Boolean, small: Boolean = false, onClick: () -> Unit) {
                        Column(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).semantics { this.selected = on }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text, style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!small) Box(Modifier.padding(top = 4.dp).size(width = 28.dp, height = 2.dp).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Lede (owner, 8 Dec): Trending moved to the Front page, so there are no tabs here.
                        // Lede (owner, 8 Dec): no second "Discover" under the header; the section menu is the line's own label.
                        Box {
                            Row(Modifier.clickable { sectionOpen = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(GoogleNews.Section.entries.firstOrNull { it.name == section }?.let { nameOf(it) } ?: "Your topics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            BriefDropdownMenu(expanded = sectionOpen, onDismissRequest = { sectionOpen = false }) {
                                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_topics)) }, onClick = { section = null; sectionOpen = false })
                                GoogleNews.Section.entries.forEach { sec -> DropdownMenuItem(text = { Text(nameOf(sec)) }, onClick = { section = sec.name; sectionOpen = false }) }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { optionsVisible = true }) { Icon(Icons.Outlined.Tune, contentDescription = "Discover options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
                if (followMode) item { Spacer(Modifier.height(24.dp)) } else run {
                val listed = if (trendingMode) trendItems.orEmpty() else shown // Lede
                if (if (trendingMode) trendItems == null else loading) {
                    item {
                        SkeletonRows(6) // Lede (9 Dec, #25): story-shaped placeholders that shine
                    }
                } else if (trendingMode && listed.isEmpty()) {
                    item { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_nothing_trending_in_this_window_yet), modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else if (shown.isEmpty() && !trendingMode) {
                    item {
                        Text(
                            stringResource(if (topics.isEmpty()) R.string.for_you_no_topics else R.string.for_you_empty),
                            modifier = Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // The newest story is the hero; the rest follow under Today / Yesterday / Earlier.
                    // With glass and a picture, the top story is already on the header's card (G).
                    val topInHeader = glassStyle && picture != null && !trendingMode
                    val rest = if (topInHeader) listed.drop(1) else listed
                    val hero = rest.firstOrNull()
                    if (hero != null) item(key = "hero-" + hero.link) { StoryCard(hero, hero = true) }
                    val grouped = rest.drop(1).groupBy { dayOf(it.publishedMs) }
                    Day.entries.forEach { day ->
                        val list = grouped[day].orEmpty()
                        if (list.isNotEmpty()) {
                            item(key = "day-" + day.name) {
                                Subtitle(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                    text = day.name,
                                )
                            }
                            if (cardSize == 4) { // Lede: Pictures, two to a row
                                items(list.chunked(picCols), key = { "pics-" + it.first().link }) { pair ->
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        pair.forEach { st ->
                                            DiscoverPictureTile(st, images[st.link]?.takeIf { it.isNotEmpty() }, Modifier.weight(1f)) { openStory(st) }
                                        }
                                        repeat(picCols - pair.size) { Spacer(Modifier.weight(1f)) } // Lede (adaptive UI): was one Spacer for an odd story out
                                    }
                                }
                            } else if (pageCols.two) { // Lede (adaptive UI, two-column pages): two stories to a row, top-aligned
                                items(list.chunked(2), key = { "pair-" + it.first().link }) { pair ->
                                    PairedCardsRow(
                                        inner = if (classicStyle) 0.dp else 16.dp,
                                        left = { StoryCard(pair[0], hero = false) },
                                        right = pair.getOrNull(1)?.let { st -> { StoryCard(st, hero = false) } },
                                    )
                                }
                            } else items(list, key = { it.link }) { StoryCard(it, hero = false) }
                        }
                    }
                }
                } // Lede: end of the story list (not on Follow)
                item { Spacer(Modifier.height(96.dp)) } // Lede (24 Dec): was 48, less than the AI Gist button, which then hid the last story's menu
            }

            // Lede (24 Dec, seen on the phone): once the picture has scrolled away, the stories ran under the clock and
            // the status icons with nothing behind them. From then on a strip in the page's colour sits behind them.
            val pastHeader by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 } }
            val stripColour = MaterialTheme.colorScheme.surface onLight MaterialTheme.colorScheme.inverseOnSurface
            androidx.compose.animation.AnimatedVisibility(
                visible = pastHeader, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(stripColour))
            }

            // Lede: the AI on Discover's stories: their gist, and questions about them.
            var showGist by remember { mutableStateOf(false) }
            if (shown.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showGist = true },
                    // Lede (owner, 24 Dec, pick 5): the wide button covered story text and menus. Full at the top of the
                    // page; once the stories are scrolling under it, a round icon (it then carries the name for TalkBack).
                    icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = if (pastHeader) stringResource(R.string.flow_fab_gist) else null) },
                    text = { Text(stringResource(R.string.flow_fab_gist)) },
                    expanded = !pastHeader,
                    modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp),
                )
            }
            if (showGist) {
                val discoverName = stringResource(R.string.for_you)
                val stories = remember(shown) {
                    shown.take(40).map { GistItem(articleId = it.link, feedName = it.source, title = it.title, description = it.topic) }
                }
                SummarySheet(
                    requestKey = stories,
                    request = SummaryRequest.Stories(discoverName, stories),
                    heading = stringResource(R.string.ai_gist_of, discoverName),
                    onDismissRequest = { showGist = false },
                )
            }
        }
    }
    } // Lede (Batch E): picture colours

    if (optionsVisible) {
        // Lede (owner, 8 Dec, later): what used to sit above the stories (edition, Top / Newest, topics) lives here.
        var editionOpen by remember { mutableStateOf(false) }
        SheetDepth.Track() // Lede (8 Dec motion batch): the page steps back
        ModalBottomSheet(onDismissRequest = { optionsVisible = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_discover_options), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                Box {
                    Row(Modifier.fillMaxWidth().clickable { editionOpen = true }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_edition), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(edition.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BriefDropdownMenu(expanded = editionOpen, onDismissRequest = { editionOpen = false }) {
                        GoogleNews.Edition.entries.forEach { e -> DropdownMenuItem(text = { Text(e.label) }, onClick = { edition = e; GoogleNews.setEdition(context, e); editionOpen = false }) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_order), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    JoinedChoices(
                        count = 2, selected = if (topOrder) 0 else 1,
                        onPick = { i -> topOrder = i == 0; context.ledePrefs("brief_foryou").edit().putBoolean("top", topOrder).apply() },
                        modifier = Modifier.size(width = 150.dp, height = 40.dp),
                    ) { i, on -> JoinedLabel(if (i == 0) "Top" else "Newest", on) }
                }
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_your_topics), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    topics.forEach { t ->
                        InputChip(
                            selected = false, onClick = { topics = topics - t; ForYouStore.setTopics(context, topics) }, label = { Text(t) }, // Lede (design round 1): the whole chip removes, not only the 18 dp cross
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.for_you_remove_topic),
                                    modifier = Modifier.size(18.dp))
                            },
                        )
                    }
                    AssistChip(onClick = { addVisible = true }, label = { Text("+ " + stringResource(R.string.for_you_add_topic)) })
                }
                // Lede (owner, 19 Dec, board 1): topics made into folders on the Feeds page, and the ones made so far.
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clickable { folderSheetFor = emptyList(); optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_topic_folder), style = MaterialTheme.typography.bodyLarge)
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_pick_topics_and_words_lede_keeps), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                @Suppress("UNUSED_VARIABLE") val tv = TopicFolders.version
                val made = TopicFolders.all(context).values.toList()
                if (made.isNotEmpty()) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_topic_folders), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                    made.forEach { f ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text(f.name, style = MaterialTheme.typography.bodyLarge)
                            Text(TopicFolders.line(f) + (if (f.leaveOut.isNotEmpty()) " · without " + f.leaveOut.joinToString(", ") else ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                // Google News as a feed: the section on screen, or each of your topics as a search.
                val sec = GoogleNews.Section.entries.firstOrNull { it.name == section }
                Row(Modifier.fillMaxWidth().clickable {
                    // Lede (audit, 26 Dec, F93): also when Discover is left at once. With several topics, what each came to is said together.
                    context.goesOn {
                        if (sec != null) viewModel.followFeed(GoogleNews.sectionFeed(sec, edition), "Google News: " + sec.label)
                        else topics.map { t -> viewModel.followFeed(GoogleNews.searchFeed(t, edition), "Google News: $t") }.distinct().joinToString("\n").ifBlank { null }
                    }
                    optionsVisible = false
                }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (sec != null) "Follow ${sec.label} as a feed" else "Follow your topics as feeds", style = MaterialTheme.typography.bodyLarge)
                        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_adds_google_news_for_it_to), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().clickable { reload++; optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.for_you_refresh), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Refresh, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().clickable { infoVisible = true; optionsVisible = false }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_how_this_page_is_made), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (infoVisible) {
        InWindowAlertDialog(
            onDismissRequest = { infoVisible = false },
            title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_how_this_page_is_made)) },
            text = {
                Column {
                    Text(stringResource(R.string.for_you_source_note) + "\n\nThe picture at the top is Wikimedia Commons' picture of the day. Not interested and Hide source are remembered on this phone only.\n\nTrending shows the stories covered by the most sites today or this week, worked out on your phone; where it looks (Lede's catalogue, your feeds or both) is in Advanced settings.")
                    // Lede: Discover's own way of opening stories, apart from the other articles.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                            .clickable { inBrowser = !inBrowser; ForYouStore.setOpenInBrowser(context, inBrowser) },
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_stories_in_the_browser), style = MaterialTheme.typography.bodyLarge)
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_only_on_this_page_other_articles), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RYSwitch(activated = inBrowser, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_open_stories_in_the_browser), onClick = { inBrowser = !inBrowser; ForYouStore.setOpenInBrowser(context, inBrowser) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { infoVisible = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ok)) } },
        )
    }
    if (addVisible) {
        var text by remember { mutableStateOf("") }
        InWindowAlertDialog(
            onDismissRequest = { addVisible = false },
            title = { Text(stringResource(R.string.for_you_add_topic)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.for_you_topic_hint)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = text.trim()
                        if (t.isNotEmpty() && t !in topics) {
                            topics = topics + t
                            ForYouStore.setTopics(context, topics)
                            askFolderFor = t // Lede (owner, 19 Dec): offer a folder for the new topic
                        }
                        addVisible = false
                    },
                ) { Text(stringResource(R.string.for_you_add)) }
            },
            dismissButton = { TextButton(onClick = { addVisible = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    askFolderFor?.let { t ->
        MakeFolderPrompt(t, onMake = { askFolderFor = null; folderSheetFor = listOf(t) }, onDismiss = { askFolderFor = null })
    }
    folderSheetFor?.let { picked ->
        TopicFolderSheet(
            topics = topics,
            picked = picked,
            edition = edition.label,
            suggestName = { w -> viewModel.suggestFolderName(w) },
            onMake = { name, words, out ->
                folderSheetFor = null
                context.goesOn { viewModel.makeTopicFolder(context.applicationContext, name, words, out, edition) }
            },
            onDismiss = { folderSheetFor = null },
        )
    }
}
