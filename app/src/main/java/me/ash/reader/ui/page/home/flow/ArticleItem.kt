package me.ash.reader.ui.page.home.flow

// Brief You
import me.ash.reader.brief.reading.shownSummary
import me.ash.reader.brief.list.feedLineAtStart
import me.ash.reader.brief.list.feedLineInGutter
import me.ash.reader.brief.motion.pictureSource // Brief You (Lede)
import me.ash.reader.brief.motion.listParallax // Brief You (Lede): pictures shift as the list scrolls
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Color
import me.ash.reader.brief.feeds.rememberFeedAccent
import me.ash.reader.brief.reading.FeedContent
import me.ash.reader.brief.reading.estimateReadingMinutes
import me.ash.reader.ui.component.swipe.SwipeableActionsState
import me.ash.reader.ui.component.swipe.rememberSwipeableActionsState

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height // Brief You: the card picture
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.CheckCircleOutline // Brief You (Lede): Outlined, Filled only when on
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics // Brief You
import androidx.compose.ui.semantics.contentDescription // Brief You
import androidx.compose.ui.semantics.onClick // Brief You
import androidx.compose.ui.semantics.onLongClick // Brief You
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import coil3.size.Precision // Brief You: Coil 3
import coil3.size.Scale // Brief You: Coil 3
import me.ash.reader.R
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.FlowArticleReadIndicatorPreference
import me.ash.reader.infrastructure.preference.LocalArticleListSwipeEndAction
import me.ash.reader.infrastructure.preference.LocalArticleListSwipeStartAction
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.brief.list.forList // Brief You (Lede)
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListReadIndicator
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import me.ash.reader.infrastructure.preference.SwipeEndActionPreference
import me.ash.reader.infrastructure.preference.SwipeStartActionPreference
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.SIZE_1000
import me.ash.reader.ui.component.menu.AnimatedDropdownMenu
import me.ash.reader.brief.motion.holdCapture // Brief You (Lede)
import me.ash.reader.ui.component.swipe.SwipeAction
import me.ash.reader.ui.component.swipe.SwipeableActionsBox
import me.ash.reader.ui.ext.requiresBidi
import me.ash.reader.ui.ext.surfaceColorAtElevation
import me.ash.reader.ui.page.settings.color.flow.generateArticleWithFeedPreview
import me.ash.reader.brief.ui.applyTextDirection // Brief You
import me.ash.reader.ui.theme.palette.onDark
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import coil3.size.Size
import me.ash.reader.brief.ai.AiTitleMark
import me.ash.reader.brief.ai.AiTitles
import me.ash.reader.brief.ai.LedeAiMenuItems
import me.ash.reader.brief.eink.PaperList
import me.ash.reader.brief.feeds.MediaFolders
import me.ash.reader.brief.filters.WatchedChip
import me.ash.reader.brief.list.AudioRow
import me.ash.reader.brief.list.GentleBackdrop
import me.ash.reader.brief.list.GentleCrop
import me.ash.reader.brief.list.HeadlineRow
import me.ash.reader.brief.list.InlineMore
import me.ash.reader.brief.list.ListFont
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.list.ListVideo
import me.ash.reader.brief.list.ListVideoFrame
import me.ash.reader.brief.list.LocalFlipPicture
import me.ash.reader.brief.list.LocalListKey
import me.ash.reader.brief.list.LongerText
import me.ash.reader.brief.list.PictureTile
import me.ash.reader.brief.list.SocialRow
import me.ash.reader.brief.list.TallVideoRow
import me.ash.reader.brief.list.TextWithMore
import me.ash.reader.brief.motion.HoldMenu
import me.ash.reader.brief.motion.ListMotion
import me.ash.reader.brief.motion.PictureFlight
import me.ash.reader.brief.motion.TapOrigin
import me.ash.reader.brief.perf.PerfLog
import me.ash.reader.brief.reading.ArticlePress
import me.ash.reader.brief.reading.ListReadingTime
import me.ash.reader.brief.reading.StarGold
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.share.NewspaperMenuItem
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeAlpha
import me.ash.reader.brief.ui.LedeBrand
import me.ash.reader.brief.ui.LedeDuration
import me.ash.reader.brief.ui.LedeText
import me.ash.reader.brief.ui.WordCutText
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.brief.webview.LedeYouTube
import me.ash.reader.brief.webview.VideoPlayMark

private const val TAG = "ArticleItem"

/** Lede: the lead story of a group of similar stories is a picture card in every list style and design. */
val LocalLeadStoryCard = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun ArticleItem(
    modifier: Modifier = Modifier,
    articleWithFeed: ArticleWithFeed,
    isUnread: Boolean = articleWithFeed.article.isUnread,
    onClick: (ArticleWithFeed) -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val feed = articleWithFeed.feed
    val article = articleWithFeed.article
    val plainContext = LocalContext.current
    LaunchedEffect(article.id, AiTitles.stamp) { AiTitles.auto(plainContext, articleWithFeed) } // Lede (8 Dec): Plain headlines

    ArticleItem(
        modifier = modifier,
        feedName = feed.name,
        feedIconUrl = feed.icon,
        groupId = feed.groupId, // Lede (13 Dec): for a folder's colour on its stories' line
        title = AiTitles.run { init(LocalContext.current); get(article.id) } ?: article.title, // Brief You (Lede): a rewritten clickbait title
        shortDescription = if (ReadLater.isLinkOnly(feed, article)) (ReadLater.linkSite(article.link)?.let { "$it · saved link, opens the page" } ?: "Saved link · opens the page") else article.shortDescription.shownSummary(), // Lede (21 Dec)
        timeString = article.dateString,
        imgData = FeedContent.listImage(article.img, article.link) ?: LedeYouTube.thumbnail(article.link), // Brief You: better pictures (Lede: YouTube thumbnails)
        videoCard = LedeYouTube.videoId(article.link) != null &&
            LedeYouTube.cards(LocalContext.current), // Lede
        isStarred = article.isStarred,
        isUnread = isUnread,
        readingMinutes = remember(article.id) { ListReadingTime.of(article.id) }, // Brief You: worked out in the background
        author = article.author, // Brief You (Lede): View menu → Show author
        articleId = article.id, // Brief You (Lede): Audio / Video layouts
        rawImg = article.img, // Brief You (Lede)
        rawHtml = article.rawDescription, // Lede (9 Dec): the inline "more"
        tallVideo = me.ash.reader.brief.webview.rememberIsShort(article.link), // Lede (owner, 9 Dec): Shorts get an upright frame (21 Dec: also when the feed links a Short as watch?v=)
        link = article.link, // Lede (12 Dec): videos play in the list
        onClick = { onClick(articleWithFeed) },
        onLongClick = onLongClick,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArticleItem(
    modifier: Modifier = Modifier,
    feedName: String = "",
    feedIconUrl: String? = null,
    groupId: String? = null,
    title: String = "",
    shortDescription: String = "",
    timeString: String? = null,
    imgData: Any? = null,
    isStarred: Boolean = false,
    isUnread: Boolean = false,
    readingMinutes: Int? = null, // Brief You
    videoCard: Boolean = false, // Lede: a YouTube video, shown as a big picture card
    author: String? = null, // Brief You (Lede)
    articleId: String? = null, // Brief You (Lede)
    rawImg: String? = null, // Brief You (Lede)
    rawHtml: String? = null, // Lede (9 Dec): the article's own text, for the inline "more"
    tallVideo: Boolean = false, // Lede (owner, 9 Dec): an upright video (a YouTube Short)
    link: String? = null, // Lede (12 Dec): the story's address, for playing its video in the list
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    if (PerfLog.enabled) SideEffect { PerfLog.note("row built") } // Brief You: Nightly stutter log
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListFeedName = LocalFlowArticleListFeedName.current
    val articleListImage = LocalFlowArticleListImage.current
    val articleListDesc = LocalFlowArticleListDesc.current
    val articleListDate = LocalFlowArticleListTime.current
    val articleListReadIndicator = LocalFlowArticleListReadIndicator.current
    // Brief You: view mode, density, picture size and corners (Flow page settings).
    BriefLook.init(LocalContext.current) // Brief You
    val leadCard = LocalLeadStoryCard.current // Lede
    val pictureLeft = BriefLook.imageLeft != LocalFlipPicture.current // Lede (9 Dec, 2B): the rhythm flips every sixth row
    val look = ListLook.current() // Brief You (Lede): the View menu's choices for this list
    // Lede (9 Dec): the story's text ends with "more", which opens it out with more of the article's own text.
    InlineMore.init(LocalContext.current)
    val inlineMore = InlineMore.on && articleId != null && look.showDesc
    val openedOut = inlineMore && InlineMore.isOpen(articleId)
    val longer = if (openedOut) remember(articleId) { InlineMore.excerpt(articleId!!, rawHtml, shortDescription) } else ""
    // Lede (owner, 23 Dec): a story from the Podcasts folder is an audio row (cover, play, length) wherever it shows,
    // as a video is always a card, until its own list picks a layout in the View menu.
    val lookMode = if (groupId != null && articleId != null && MediaFolders.isAudioFolder(groupId) &&
        ListLook.modeUnpicked(LocalListKey.current)) ListMode.Audio else look.mode // Brief You (Lede)
    val wideVideo = videoCard || (lookMode == ListMode.Video && imgData != null) // Brief You (Lede): the Video layout shows every picture wide
    val lookCards = wideVideo || leadCard || lookMode == ListMode.Cards && BriefStyle.design != DesignStyle.Classic // Brief You: no cards in Classic (Lede: videos are always cards)
    val lookMagazine = !wideVideo && !leadCard && (lookMode == ListMode.Magazine || (lookMode == ListMode.Cards && BriefStyle.design == DesignStyle.Classic)) // Brief You
    val lookCorner = BriefLook.corner.dp // Brief You
    val lookImage = BriefLook.imageSize.dp // Brief You
    // Lede (25 Dec): the story open beside the list is shaded behind its row; a card covered the shading.
    val openBeside = articleId != null && me.ash.reader.brief.ui.adaptive.LocalDeskOpenId.current == articleId
    // Brief You: reading time next to the time ("4 min · 2h").
    val readingLabel = readingMinutes?.let { stringResource(R.string.reading_time_min, it) }
    val timeLabel = listOfNotNull(readingLabel, timeString?.takeIf { it.isNotBlank() })
        .joinToString(" · ")
    // Brief You: the row is one element for accessibility (read as one item, like Android's own
    // lists), so accessibility services don't walk its every text and icon after each change.
    val unreadLabel = stringResource(R.string.unread) // Brief You
    val starredLabel = stringResource(R.string.starred) // Brief You
    val rowDescription = // Brief You
        listOfNotNull( // Brief You
            feedName.takeIf { it.isNotBlank() }, title, shortDescription.takeIf { it.isNotBlank() }, // Brief You
            timeLabel.takeIf { it.isNotBlank() }, unreadLabel.takeIf { isUnread }, starredLabel.takeIf { isStarred }, // Brief You
        ).joinToString(", ") // Brief You
    val rowClick = onClick // Brief You
    val rowLongClick = onLongClick // Brief You
    // Lede: when pinching changes the view (text, magazine, cards), the rows fade in. A row that is
    // just scrolling into view starts already in the current view, so it does not fade.
    val fade = remember { Animatable(1f) }
    var shownMode by remember { mutableStateOf(lookMode) } // Brief You (Lede): View menu
    LaunchedEffect(lookMode) {
        if (shownMode != lookMode) {
            shownMode = lookMode
            fade.snapTo(0.3f)
            fade.animateTo(1f, androidx.compose.animation.core.tween(LedeDuration.Standard))
        }
    }

    // Lede (owner, 9 Dec): the feed's colour as a thin line at the start of the story (View menu → Feed colour line).
    val lineColour = if (look.colourLine) me.ash.reader.brief.list.rememberFeedLineColour(feedName, feedIconUrl, isUnread, groupId) else null
    // Brief You (Lede): the layouts with a shape of their own (View menu → Layout).
    if (!leadCard) when (lookMode) {
        ListMode.Headlines -> {
            HeadlineRow(look, feedName, feedIconUrl, title, timeLabel, isStarred, onClick, onLongClick, modifier.graphicsLayer { alpha = fade.value }.feedLineInGutter(lineColour, look.sideMargin.dp, look.gap.dp, inset = 4.dp))
            return
        }
        ListMode.Social -> {
            SocialRow(look, feedName, author, feedIconUrl, title, shortDescription, timeLabel, imgData, isStarred, onClick, onLongClick, modifier.graphicsLayer { alpha = fade.value }.feedLineInGutter(lineColour, look.sideMargin.dp, look.gap.dp))
            return
        }
        ListMode.Audio -> if (articleId != null) {
            AudioRow(look, articleId, rawImg, feedName, feedIconUrl, title, timeLabel, imgData, isStarred, onClick, onLongClick, modifier.graphicsLayer { alpha = fade.value }.feedLineInGutter(lineColour, look.sideMargin.dp, look.gap.dp))
            return
        }
        ListMode.Pictures -> {
            PictureTile(look, title, feedName, imgData, isUnread, onClick, modifier.padding(horizontal = look.sideMargin.dp))
            return
        }
        else -> {}
    }
    val videoLength = if (wideVideo && !videoCard) me.ash.reader.brief.list.rememberVideoLength(articleId, rawImg) else null // Brief You (Lede)
    if (wideVideo && imgData != null && tallVideo) { // Lede (owner, 9 Dec): an upright video on its own: the upright picture with the title beside it (21 Dec, note 24: also as the lead story, which drew a Short landscape)
        val readAlpha = when (articleListReadIndicator) { // Lede
            FlowArticleReadIndicatorPreference.None -> 1f // Lede
            FlowArticleReadIndicatorPreference.AllRead -> if (isUnread) 1f else LedeAlpha.Read // Lede
            FlowArticleReadIndicatorPreference.ExcludingStarred -> if (isUnread || isStarred) 1f else LedeAlpha.Read // Lede
        } // Lede
        TallVideoRow( // Lede
            look, feedName, feedIconUrl, title, timeLabel, imgData, me.ash.reader.brief.list.rememberVideoLength(articleId, rawImg), // Lede
            lookCorner, lookImage, onClick, onLongClick, // Lede
            articleId = articleId, link = link, // Lede (12 Dec): plays in the list
            modifier = modifier.feedLineInGutter(lineColour, look.sideMargin.dp, look.gap.dp).graphicsLayer { alpha = fade.value * readAlpha } // Lede
                .clearAndSetSemantics { contentDescription = rowDescription; this.onClick(label = null) { rowClick(); true }; if (rowLongClick != null) this.onLongClick(label = null) { rowLongClick(); true } }, // Lede
        ) // Lede
        return // Lede
    } // Lede

    // Lede (design round 2, 20 Dec): a read story steps back by weight and a gentle fade, as the Read indicator setting says.
    val readLook = when (articleListReadIndicator) {
        FlowArticleReadIndicatorPreference.None -> false
        FlowArticleReadIndicatorPreference.AllRead -> !isUnread
        FlowArticleReadIndicatorPreference.ExcludingStarred -> !isUnread && !isStarred
    }
    Column(
        modifier =
            modifier
                .feedLineInGutter(if (lookCards) null else lineColour, look.sideMargin.dp, look.gap.dp) // Lede: the feed colour line, in the side margin
                .padding(horizontal = look.sideMargin.dp) // Brief You (Lede): View menu → side margin
                .padding(bottom = look.gap.dp) // Brief You (Lede): gap between stories
                .graphicsLayer { alpha = fade.value } // Lede
                .clip(RoundedCornerShape(if (lookCards) lookCorner else Corner.row(20.dp))) // Brief You: cards use the corner setting; Lede: rows follow Classic and E-ink
                .then(if (lookCards && !openBeside) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier) // Brief You
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = look.padH.dp, vertical = look.padV.dp) // Brief You: density (Lede: View menu → inside)
                .alpha(if (readLook && !openBeside) LedeAlpha.Read else 1f) // Lede (25 Dec: the open one is not faded) // Lede (design round 2): was 0.5, which put a read story's small text under 4.5:1
                .clearAndSetSemantics { // Brief You
                    contentDescription = rowDescription // Brief You
                    this.onClick(label = null) { rowClick(); true } // Brief You
                    if (rowLongClick != null) this.onLongClick(label = null) { rowLongClick(); true } // Brief You
                } // Brief You
    ) {
        // Top
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Feed name, with the feed icon inline at its start (Brief You)
            if (look.showName) { // Brief You (Lede): View menu
                if (look.showIcon) {
                    FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 16.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                // Brief You: the feed name, then a watched word's chip right after it.
                Row(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                WordCutText( // Lede (21 Dec, note 29): cut after a whole word
                    modifier = Modifier.weight(1f, fill = false),
                    text = if (look.showAuthor && !author.isNullOrBlank()) "$feedName · $author" else feedName, // Brief You (Lede): Show author
                    // Brief You: a muted accent taken from the feed's icon.
                    // Lede (design round 2, 20 Dec, approved mock-up): the source is grey like the time and the two
                    // read as one line (source · reading time · time). The feed's colour stays in the side line only.
                    // Lede (owner, 21 Dec): the source's name is back in its feed's colour (in grey it blended in); the
                    // time after it stays grey.
                    color = rememberFeedAccent(feedIconUrl) ?: MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (look.showTime && timeLabel.isNotBlank()) Text( // Brief You (Lede): View menu
                    text = " · $timeLabel", // Brief You
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium.merge(fontWeight = FontWeight.Normal),
                    maxLines = 1,
                )
                WatchedChip(title, isUnread) // Brief You: watched words
                } // Brief You

                if (isStarred) StarredIcon()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (look.showIcon) { // Brief You: the icon inline
                        FeedIcon(feedName = feedName, iconUrl = feedIconUrl, size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    if (look.showTime) { // Brief You (Lede): View menu
                        // Time
                        Text(
                            modifier = Modifier.weight(1f),
                            text = timeLabel, // Brief You
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        // Starred
                        if (isStarred) {
                            StarredIcon()
                        }
                    }
                    WatchedChip(title, isUnread) // Brief You: watched words
                }
            }

            // Right

        }

        // Brief You: a card's picture, above the title (its height follows the picture size setting)
        if (wideVideo && imgData != null) { // Brief You (Lede): View menu
            // Lede: a YouTube video: the whole 16:9 picture with a play mark.
            ListVideoFrame( // Lede (12 Dec): a tap on the picture plays a YouTube video right here
                articleId = articleId.takeIf { videoCard }, link = link, onLongClick = onLongClick,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(lookCorner)).pictureSource(articleId, imgData), // Lede (round 10): a video's picture flies too
            ) {
                RYAsyncImage(
                    modifier = Modifier.matchParentSize(),
                    data = imgData,
                    scale = Scale.FILL,
                    precision = Precision.INEXACT,
                    contentScale = ContentScale.Crop,
                )
                // Lede (round 11): in the Video layout, a play mark only on stories that are videos (a blog's pictures aren't).
                val isVideo = videoCard || me.ash.reader.brief.list.rememberIsVideo(articleId, rawImg)
                if (isVideo) VideoPlayMark()
                if (videoLength != null) { // Brief You (Lede): the Video layout's length
                    Text(
                        me.ash.reader.brief.list.clockLabel(videoLength),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.72f), Corner.Full) // Lede (design system): a pill
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        } else if (lookCards && imgData != null && look.showImage) { // Brief You (Lede): View menu
            // Lede (round 8 review, 21 Dec): the frame keeps its shape; a picture that stops short of it has its own
            // blurred copy behind it instead of a grey band.
            Box(Modifier.padding(top = 8.dp).fillMaxWidth().then(if (LocalLedeWindow.current.isCompact && !LedeListAlone.twoPanes) Modifier.height(lookImage * 2) else Modifier.aspectRatio(361f / (lookImage * 2).value)).clip(RoundedCornerShape(lookCorner))) {
                GentleBackdrop(imgData)
                RYAsyncImage(
                    modifier = Modifier.matchParentSize().pictureSource(articleId, imgData).listParallax(), // Brief You (Lede): flies into the article
                    data = imgData,
                    scale = Scale.FILL,
                    precision = Precision.INEXACT,
                    size = with(LocalDensity.current) { Size(720.dp.roundToPx(), (lookImage * 2).roundToPx()) }, // Brief You: Coil 3
                    contentScale = GentleCrop, // Lede (owner, 21 Dec): no heavy crops
                    backdrop = false,
                )
            }
        }

        // Bottom
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp).feedLineAtStart(if (lookCards) lineColour else null)) { // Lede: on a card the line sits beside the text, under the photo
            // (Brief You: the feed icon moved up, next to the feed name.)
            // Lede: Magazine picture on the left (Lists → Picture on the left).
            if (imgData != null && look.showImage && lookMagazine && pictureLeft) { // Lede (9 Dec): was BriefLook.imageLeft // Brief You (Lede): View menu
                RYAsyncImage(
                    modifier = Modifier.padding(end = 12.dp).size(lookImage).clip(RoundedCornerShape(lookCorner)).pictureSource(articleId, imgData).listParallax(), // Brief You (Lede): flies into the article
                    data = imgData,
                    scale = Scale.FILL,
                    precision = Precision.INEXACT,
                    size = with(LocalDensity.current) { lookImage.roundToPx() }.let { Size(it, it) }, // Brief You: Coil 3
                    contentScale = ContentScale.Crop,
                )
            }
            // Article
            Column(modifier = Modifier.weight(1f)) {

                // Title
                Row {
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onSurface,
                        style =
                            MaterialTheme.typography.titleMedium
                                .applyTextDirection(title.requiresBidi())
                                // Lede (design round 2, 20 Dec, approved mock-up): with the app font, Classic sets headlines in
                                // the serif its folder names use, a step larger; a read story's headline drops to regular weight.
                                .let { s -> if (look.font == ListFont.App) me.ash.reader.brief.feeds.folderNameFont()?.let { s.merge(fontFamily = it, fontSize = LedeText.Headline, fontWeight = FontWeight.Medium) } ?: s else s }
                                .merge(lineHeight = if (look.font == ListFont.App && me.ash.reader.brief.feeds.folderNameFont() != null) 24.sp else 22.sp)
                                .let { s -> if (readLook) s.merge(fontWeight = FontWeight.Normal) else s }
                                .forList(look), // Brief You: list text size (Lede: size, line height and font from the View menu)
                        maxLines =
                            if (BriefLook.shortenTitles) 2
                            // Lede (owner, 23 Dec): a headline in full on a video card, in Classic's newspaper list and in E-ink's columns
                            else if (wideVideo || PaperList.calm(lookMode) || (PaperList.on && !LocalLedeWindow.current.isCompact)) Int.MAX_VALUE
                            else 3, // Brief You: shorten titles (Lede, design round 2: three lines beside a description; owner, 24 Dec, pick 9: three without one too, four made the rows uneven)
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    // Brief You (Lede): "AI title" on a rewritten title (tap: the original), "Rewriting…" meanwhile.
                    if (articleId != null && (AiTitles.has(articleId) || AiTitles.working[articleId] == true)) {
                        AiTitleMark(articleId)
                    }
                    if (!look.showName && !look.showTime) {
                        if (isStarred) {
                            StarredIcon()
                        } else {
                            Spacer(modifier = Modifier.width(16.dp))
                        }
                    }
                }

                // Description
                if (inlineMore && !openedOut && shortDescription.isNotBlank()) { // Lede (9 Dec): ends with "more"
                    TextWithMore(
                        text = shortDescription,
                        style = MaterialTheme.typography.bodySmall.applyTextDirection(shortDescription.requiresBidi()).forList(look),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (articleListDesc == FlowArticleListDescPreference.LONG) 4 else 2,
                        onMore = {
                            // Nothing more in the feed than the list shows: "more" opens the article.
                            if (InlineMore.excerpt(articleId!!, rawHtml, shortDescription).isBlank()) onClick()
                            else InlineMore.open(articleId)
                        },
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else if (
                    !inlineMore && // Lede (9 Dec)
                    look.showDesc && // Brief You (Lede): View menu → Show summary
                        shortDescription.isNotBlank()
                ) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = shortDescription,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style =
                            MaterialTheme.typography.bodySmall.applyTextDirection(
                                shortDescription.requiresBidi()
                            ).forList(look), // Brief You: list text size (Lede: size, line height and font from the View menu)
                        maxLines =
                            when (articleListDesc) {
                                FlowArticleListDescPreference.LONG -> 4
                                else -> 2 // Brief You (Lede): on from the View menu while the setting is off
                            },
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Image
            if (imgData != null && look.showImage && lookMagazine && !pictureLeft) { // Lede (9 Dec): was !BriefLook.imageLeft // Brief You: only in the Magazine view (Lede: on the right unless set to the left)
                RYAsyncImage(
                    modifier = Modifier.padding(start = 10.dp).size(lookImage).clip(RoundedCornerShape(lookCorner)).pictureSource(articleId, imgData).listParallax(), // Brief You: size and corners from the settings (80 dp, 16 dp by default); Lede: flies into the article
                    data = imgData,
                    scale = Scale.FILL,
                    precision = Precision.INEXACT,
                    // Brief You: decoded at the size shown (80 dp), not 1000 px, so scrolling keeps
                    // more thumbnails in memory and decodes less
                    size = with(LocalDensity.current) { lookImage.roundToPx() }.let { Size(it, it) }, // Brief You: Coil 3
                    contentScale = ContentScale.Crop,
                )
            }
        }
        // Lede (9 Dec): opened out with "more": a longer part of the article's own text, then "Read full story".
        if (openedOut && longer.isNotBlank()) {
            LongerText(
                text = longer,
                style = MaterialTheme.typography.bodyMedium.applyTextDirection(longer.requiresBidi()).forList(look),
                color = MaterialTheme.colorScheme.onSurface,
                onFull = onClick,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
fun StarredIcon(modifier: Modifier = Modifier) {
    val fontSize = LocalTextStyle.current.fontSize
    val iconSize = with(LocalDensity.current) { fontSize.toDp() }

    Icon(
        modifier = modifier
            .size(iconSize)
            .padding(end = 2.dp),
        imageVector = Icons.Filled.Star,
        contentDescription = stringResource(R.string.starred),
        tint = StarGold, // Lede: gold, as on the reading bar
    )
}

private const val PositionalThresholdFraction = 0.4f
private const val SwipeActionDelay = 300L

@Composable
fun SwipeableArticleItem(
    articleWithFeed: ArticleWithFeed,
    isUnread: Boolean = articleWithFeed.article.isUnread,
    articleListTonalElevation: Int = 0,
    onClick: (ArticleWithFeed) -> Unit = {},
    isSwipeEnabled: () -> Boolean = { false },
    isMenuEnabled: Boolean = true,
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    val pressContext = LocalContext.current // Brief You
    val pressedArticle by androidx.compose.runtime.rememberUpdatedState(articleWithFeed) // Brief You
    // Brief You: the menu is only built once it is first opened (every row built it, closed, as the
    // list appeared), and kept after that so it can animate closed.
    var menuUsed by remember { mutableStateOf(false) } // Brief You

    val rowCapture = me.ash.reader.brief.motion.rememberHoldCapture() // Brief You (Lede): Batch E hold menu
    val onLongClick =
        if (isMenuEnabled) {
            {
                if (HoldMenu.enabled) { // Brief You (Lede): the row lifts, the page blurs, the menu grows from it
                    val a = articleWithFeed
                    me.ash.reader.brief.motion.openHoldMenu(rowCapture, a.article.title, onTap = { onClick(a) }) { close ->
                        ArticleItemMenuContent(
                            articleWithFeed = a,
                            isStarred = a.article.isStarred,
                            isRead = !isUnread,
                            onToggleStarred = onToggleStarred,
                            onToggleRead = onToggleRead,
                            onMarkAboveAsRead = onMarkAboveAsRead,
                            onMarkBelowAsRead = onMarkBelowAsRead,
                            onShare = onShare,
                        ) { close() }
                    }
                } else {
                menuUsed = true // Brief You
                isMenuExpanded = true
                } // Brief You (Lede)
            }
        } else {
            null
        }
    var menuOffset by remember { mutableStateOf(IntOffset.Zero) }

    SwipeActionBox(
        articleWithFeed = articleWithFeed,
        isRead = !isUnread,
        isStarred = articleWithFeed.article.isStarred,
        onToggleStarred = onToggleStarred,
        onToggleRead = onToggleRead,
    ) {
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .pointerInput(isMenuExpanded) {
                        awaitEachGesture {
                            while (true) {
                                awaitFirstDown(requireUnconsumed = false).let {
                                    menuOffset = it.position.round()
                                    ArticlePress.pressed(pressContext, pressedArticle) // Brief You: the article is prepared on the press
                                }
                            }
                        }
                    }
                    .holdCapture(rowCapture) // Brief You (Lede)
                    .background(
                        MaterialTheme.colorScheme.surfaceColorAtElevation(
                            articleListTonalElevation.dp
                        ) onDark MaterialTheme.colorScheme.surface
                    )
                    // Lede (25 Dec): the story open beside the list is marked here, over the row's own colour (behind the
                    // row the mark was covered by it, so it never showed).
                    .then(if (me.ash.reader.brief.ui.adaptive.LocalDeskOpenId.current == articleWithFeed.article.id) Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) else Modifier)
                    .wrapContentSize()
        ) {
            ArticleItem(
                articleWithFeed = articleWithFeed,
                isUnread = isUnread,
                onClick = { a -> ListVideo.stop(); rowCapture.noteOrigin(); PictureFlight.launch(a.article.id); TapOrigin.position?.let { ListMotion.partAround(it.y) }; onClick(a) }, // Brief You (Lede): the article grows from this row, its picture flies in, the others part
                onLongClick = onLongClick,
            )
            with(articleWithFeed.article) {
                if (isMenuEnabled && menuUsed) { // Brief You
                    AnimatedDropdownMenu(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        offset = menuOffset,
                    ) {
                        ArticleItemMenuContent(
                            articleWithFeed = articleWithFeed,
                            isStarred = isStarred,
                            isRead = !isUnread,
                            onToggleStarred = onToggleStarred,
                            onToggleRead = onToggleRead,
                            onMarkAboveAsRead = onMarkAboveAsRead,
                            onMarkBelowAsRead = onMarkBelowAsRead,
                            onShare = onShare,
                        ) {
                            isMenuExpanded = false
                        }
                    }
                }
            }
        }
    }
}

private enum class SwipeDirection {
    StartToEnd,
    EndToStart,
}

@Composable
private fun SwipeActionBox(
    modifier: Modifier = Modifier,
    articleWithFeed: ArticleWithFeed,
    isStarred: Boolean,
    isRead: Boolean,
    onToggleStarred: (ArticleWithFeed) -> Unit,
    onToggleRead: (ArticleWithFeed) -> Unit,
    content: @Composable () -> Unit,
) {
    // Lede: each action has its own colour, so the two swipes look different: Read in the theme's
    // accent, Star in a warm gold (the colour people expect for stars), whatever the theme.
    val swipeColors = swipeActionColors()
    // Brief You: the icon sits on the page color until the swipe passes the threshold, then on the accent
    // container: it uses the accent there, and the container's own "on" color (which Material You
    // keeps readable on it, whatever the theme) after.
    // The color is worked out inside each icon, so only the icon redraws while it changes: if the
    // whole box redrew, the swipe would see "new" actions every frame and buzz again and again.
    val swipeState = rememberSwipeableActionsState()

    val swipeToStartAction = LocalArticleListSwipeStartAction.current
    val swipeToEndAction = LocalArticleListSwipeEndAction.current

    val onSwipeEndToStart =
        when (swipeToStartAction) {
            SwipeStartActionPreference.None -> null
            SwipeStartActionPreference.ToggleRead -> onToggleRead
            SwipeStartActionPreference.ToggleStarred -> onToggleStarred
        }

    val onSwipeStartToEnd =
        when (swipeToEndAction) {
            SwipeEndActionPreference.None -> null
            SwipeEndActionPreference.ToggleRead -> onToggleRead
            SwipeEndActionPreference.ToggleStarred -> onToggleStarred
        }

    if (onSwipeStartToEnd == null && onSwipeEndToStart == null) {
        content()
        return
    }

    val startAction =
        onSwipeStartToEnd?.let {
            SwipeAction(
                icon = {
                    swipeActionIcon(
                            direction = SwipeDirection.StartToEnd,
                            isStarred = isStarred,
                            isRead = isRead,
                        )
                        ?.let {
                            Icon(
                                imageVector = it,
                                contentDescription = null,
                                tint = swipeIconTint(swipeState, swipeColors.of(swipeToEndAction == SwipeEndActionPreference.ToggleStarred)), // Brief You
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                },
                background = swipeColors.of(swipeToEndAction == SwipeEndActionPreference.ToggleStarred).container,
                isUndo = false,
                onSwipe = { onSwipeStartToEnd.invoke(articleWithFeed) },
            )
        }

    val endAction =
        onSwipeEndToStart?.let {
            SwipeAction(
                icon = {
                    swipeActionIcon(
                            direction = SwipeDirection.EndToStart,
                            isStarred = isStarred,
                            isRead = isRead,
                        )
                        ?.let {
                            Icon(
                                imageVector = it,
                                contentDescription = null,
                                tint = swipeIconTint(swipeState, swipeColors.of(swipeToStartAction == SwipeStartActionPreference.ToggleStarred)), // Brief You
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        }
                },
                background = swipeColors.of(swipeToStartAction == SwipeStartActionPreference.ToggleStarred).container,
                isUndo = false,
                onSwipe = { onSwipeEndToStart.invoke(articleWithFeed) },
            )
        }

    SwipeableActionsBox(
        modifier = modifier,
        state = swipeState, // Brief You
        startActions = listOfNotNull(startAction),
        endActions = listOfNotNull(endAction),
        backgroundUntilSwipeThreshold = MaterialTheme.colorScheme.surface,
    ) {
        content.invoke()
    }
}

@Composable
private fun swipeActionIcon(
    direction: SwipeDirection,
    isStarred: Boolean,
    isRead: Boolean,
): ImageVector? {
    val swipeToStartAction = LocalArticleListSwipeStartAction.current
    val swipeToEndAction = LocalArticleListSwipeEndAction.current

    val starImageVector =
        remember(isStarred) { if (isStarred) Icons.Outlined.StarOutline else Icons.Filled.Star }

    val readImageVector =
        remember(isRead) { if (isRead) Icons.Outlined.Circle else Icons.Outlined.CheckCircleOutline }

    return remember(direction) {
        when (direction) {
            SwipeDirection.StartToEnd -> {

                when (swipeToEndAction) {
                    SwipeEndActionPreference.None -> null
                    SwipeEndActionPreference.ToggleRead -> readImageVector
                    SwipeEndActionPreference.ToggleStarred -> starImageVector
                }
            }

            SwipeDirection.EndToStart -> {
                when (swipeToStartAction) {
                    SwipeStartActionPreference.None -> null
                    SwipeStartActionPreference.ToggleRead -> readImageVector
                    SwipeStartActionPreference.ToggleStarred -> starImageVector
                }
            }
        }
    }
}

@Composable
private fun swipeActionText(
    direction: SwipeDirection,
    isStarred: Boolean,
    isRead: Boolean,
): String {
    val swipeToStartAction = LocalArticleListSwipeStartAction.current
    val swipeToEndAction = LocalArticleListSwipeEndAction.current

    val starText =
        stringResource(if (isStarred) R.string.mark_as_unstar else R.string.mark_as_starred)

    val readText = stringResource(if (isRead) R.string.mark_as_unread else R.string.mark_as_read)

    return remember(direction) {
        when (direction) {
            SwipeDirection.StartToEnd -> {
                when (swipeToEndAction) {
                    SwipeEndActionPreference.None -> "null"
                    SwipeEndActionPreference.ToggleRead -> readText
                    SwipeEndActionPreference.ToggleStarred -> starText
                }
            }

            SwipeDirection.EndToStart -> {
                when (swipeToStartAction) {
                    SwipeStartActionPreference.None -> "null"
                    SwipeStartActionPreference.ToggleRead -> readText
                    SwipeStartActionPreference.ToggleStarred -> starText
                }
            }
        }
    }
}

@Composable
fun ArticleItemMenuContent(
    articleWithFeed: ArticleWithFeed,
    iconSize: DpSize = DpSize(width = 20.dp, height = 20.dp),
    isStarred: Boolean = false,
    isRead: Boolean = false,
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    onItemClick: (() -> Unit)? = null,
) {
    val starImageVector =
        remember(isStarred) { if (isStarred) Icons.Outlined.StarOutline else Icons.Filled.Star }

    val readImageVector =
        remember(isRead) {
            if (isRead) Icons.Outlined.FiberManualRecord else Icons.Filled.FiberManualRecord
        }

    val starText =
        stringResource(if (isStarred) R.string.mark_as_unstar else R.string.mark_as_starred)

    val readText = stringResource(if (isRead) R.string.mark_as_unread else R.string.mark_as_read)

    DropdownMenuItem(
        text = { Text(text = readText) },
        onClick = {
            onToggleRead(articleWithFeed)
            onItemClick?.invoke()
        },
        leadingIcon = {
            Icon(
                imageVector = readImageVector,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        },
    )
    DropdownMenuItem(
        text = { Text(text = starText) },
        onClick = {
            onToggleStarred(articleWithFeed)
            onItemClick?.invoke()
        },
        leadingIcon = {
            Icon(
                imageVector = starImageVector,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        },
    )

    if (onMarkAboveAsRead != null || onMarkBelowAsRead != null) {
        HorizontalDivider()
    }
    onMarkAboveAsRead?.let {
        DropdownMenuItem(
            text = { Text(text = stringResource(id = R.string.mark_above_as_read)) },
            onClick = {
                onMarkAboveAsRead(articleWithFeed)
                onItemClick?.invoke()
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                )
            },
        )
    }
    onMarkBelowAsRead?.let {
        DropdownMenuItem(
            text = { Text(text = stringResource(id = R.string.mark_below_as_read)) },
            onClick = {
                onMarkBelowAsRead(articleWithFeed)
                onItemClick?.invoke()
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                )
            },
        )
    }
    onShare?.let {
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(text = stringResource(id = R.string.share)) },
            onClick = {
                onShare(articleWithFeed)
                onItemClick?.invoke()
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.IosShare,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                )
            },
        )
        NewspaperMenuItem(articleWithFeed, iconSize, onItemClick) // Brief You
    }
    LedeAiMenuItems(articleWithFeed, iconSize, onItemClick) // Brief You (Lede): clickbait title, see fewer
    me.ash.reader.brief.readlater.SavedDeleteMenuItem(articleWithFeed, iconSize, onItemClick) // Lede (owner, 24 Dec): one saved page can be deleted
}

@Preview
@Composable
fun MenuContentPreview() {
    MaterialTheme {
        Surface() {
            Column(modifier = Modifier.padding()) {
                ArticleItemMenuContent(
                    articleWithFeed = generateArticleWithFeedPreview(),
                    onMarkBelowAsRead = {},
                    onMarkAboveAsRead = {},
                    onShare = {},
                )
            }
        }
    }
}

/** Brief You: the swipe icon's color: the accent on the page color, then the container's "on" color. */
@Composable
private fun swipeIconTint(state: SwipeableActionsState, c: SwipeColor): Color {
    val tint by
        animateColorAsState(
            if (state.hasCrossedSwipeThreshold() || state.isResettingOnRelease) {
                c.onContainer
            } else {
                c.accent
            },
            label = "swipeIconTint",
        )
    return tint
}

/** Lede: the colours of one swipe action: the background once past the threshold, the icon on it, and the icon before it. */
data class SwipeColor(val container: Color, val onContainer: Color, val accent: Color)

data class SwipeColors(val read: SwipeColor, val star: SwipeColor) {
    fun of(isStar: Boolean) = if (isStar) star else read
}

@Composable
private fun swipeActionColors(): SwipeColors {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.red * 0.2126f + scheme.surface.green * 0.7152f + scheme.surface.blue * 0.0722f < 0.5f
    val read = SwipeColor(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
    val star =
        if (BriefStyle.paper) SwipeColor(scheme.surfaceContainerHigh, scheme.onSurface, scheme.onSurface) // Lede (design system): ink, no yellow on E-ink
        else if (dark) SwipeColor(Color(0xFF5C4300), Color(0xFFFFE08A), LedeBrand.StarGold) // Lede: the star's own gold
        else SwipeColor(Color(0xFFFFE08A), Color(0xFF3D2E00), Color(0xFFB8860B)) // darker gold, readable on the pale container
    return SwipeColors(read, star)
}
