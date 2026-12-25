package me.ash.reader.brief.reading

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import coil3.size.Precision
import coil3.size.Scale
import me.ash.reader.brief.motion.pictureLanding
import me.ash.reader.infrastructure.preference.LocalReadingImageRoundedCorners
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.SIZE_1000
import me.ash.reader.brief.ui.openOrSay
import me.ash.reader.brief.backup.ledePrefs
import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import java.util.Date
import me.ash.reader.ui.ext.isDayOnly
import me.ash.reader.brief.brand.LedeOrange
import me.ash.reader.brief.media.WebUrl
import me.ash.reader.brief.motion.PictureFlight
import me.ash.reader.brief.player.LocalArticleExtras
import me.ash.reader.brief.readlater.ReadLater
import me.ash.reader.brief.ui.adaptive.LedeListAlone
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.component.FeedIcon
import org.jsoup.Jsoup

/*
 * Brief You's additions to the top of Read You's article (Content.kt): a large picture above the
 * title, the actual reading time, and the title lined up with the article text.
 */

/** An article split for display: its leading picture (shown large), the rest, and its length. */
@Immutable
data class BriefArticle(val hero: String?, val body: String, val minutes: Int?)

/** [content] split into a large leading picture and the rest, with the actual reading time. */
@Composable
fun rememberBriefArticle(content: String): BriefArticle =
    // Usually ready already: prepared in the background while the article loaded.
    remember(content) { FeedContent.prepared(content) }

/**
 * Lines the title block up with the article text: the reading text padding setting, less the
 * 12 dp the title block has inside it.
 */
@Composable
fun Modifier.briefHeadlinePadding(): Modifier {
    val textPadding = LocalReadingTextHorizontalPadding.current
    return padding(horizontal = (textPadding - 12).coerceAtLeast(0).dp)
}

/** The article's leading picture, large above the title; tap to open it. */
@Composable
fun BriefArticleHero(
    url: String,
    title: String,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
    /** Lede (#27): how far the article has scrolled, in pixels (the picture drifts and softens). */
    scrolled: () -> Float = { 0f },
    /** Lede (owner, 21 Dec, design round 3): edge to edge, square, from the very top of the page. */
    bleed: Boolean = false,
) {
    val corners = if (bleed) 0 else LocalReadingImageRoundedCorners.current
    // Beside the list, or on any wide screen (where the 280 dp cap cropped it and it ran over the feed's name): whole.
    val whole = LedeListAlone.twoPanes || !LocalLedeWindow.current.isCompact
    val still = LedeMotion.factor <= 0f || BriefStyle.paper
    RYAsyncImage(
        modifier =
            Modifier.fillMaxWidth()
                .then(if (bleed) Modifier.padding(bottom = 4.dp) else Modifier.padding(horizontal = 12.dp).padding(top = 8.dp, bottom = 8.dp))
                // Lede (phone test, 9 Dec): beside the list the pane is narrow, so the picture shows whole, in its own shape.
                .then(if (whole) Modifier.heightIn(max = 420.dp) else if (bleed) Modifier.heightIn(min = 160.dp, max = 460.dp) /* owner, 21 Dec: in its own shape, so the sides are not cut off */ else Modifier.heightIn(max = 280.dp).aspectRatio(16f / 10f))
                // Lede (9 Dec, #27, idea from YouXianMing's ScrollBlurImageView demo; Lede's own code):
                // as you read down, the picture moves up at half the speed of the text and gently
                // blurs (Android 12+) and fades, so the words scroll over it. Still with motion off.
                .graphicsLayer {
                    // Lede (round 8): hidden while the list's picture is still flying here, so there are never two copies.
                    if (PictureFlight.hidesLanding) { alpha = 0f; return@graphicsLayer } else alpha = 1f
                    if (still) return@graphicsLayer
                    val y = scrolled().coerceAtLeast(0f)
                    val f = (y / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    translationY = y * 0.5f
                    alpha = 1f - 0.45f * f
                    if (f > 0.01f && Build.VERSION.SDK_INT >= 31) {
                        val r = 18f * f
                        renderEffect = BlurEffect(r, r, TileMode.Decal)
                    } else renderEffect = null
                }
                .clip(RoundedCornerShape(if (bleed) 0.dp else corners.dp.coerceAtLeast(16.dp)))
                .pictureLanding(with(LocalDensity.current) { (if (bleed) 0.dp else corners.dp.coerceAtLeast(16.dp)).toPx() }, url) // Lede (12 Dec): the list picture lands here as the story opens
                .clickable { onImageClick?.invoke(url, title) },
        data = url,
        scale = Scale.FILL,
        precision = Precision.INEXACT,
        size = SIZE_1000,
        contentScale = if (whole || bleed) ContentScale.FillWidth else ContentScale.Crop,
        contentDescription = title,
    )
}

/**
 * The article's feed, date and reading time as small rounded chips above the title (in place of
 * Read You's plain date and feed lines), lined up like the title.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BriefMetadataChips(
    feedName: String,
    dateString: String,
    readingMinutes: Int?,
    titleAlign: TextAlign,
) {
    val readingLabel =
        readingMinutes?.let {
            androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it)
        }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.spacedBy(
                6.dp,
                when (titleAlign) {
                    TextAlign.Center ->
                        Alignment.CenterHorizontally
                    TextAlign.End,
                    TextAlign.Right -> Alignment.End
                    else -> Alignment.Start
                },
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HeaderChip(
            text = feedName,
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        HeaderChip(text = dateString)
        readingLabel?.let { HeaderChip(text = it) }
        // The article's comments, when its feed links to them: opened like other links.
        LocalArticleExtras.current?.comments?.let { WebUrl.of(it) }?.let { comments ->
            val uriHandler = LocalUriHandler.current
            val context = LocalContext.current
            HeaderChip(
                text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                icon = Icons.Outlined.Forum,
                onClick = { context.openOrSay { uriHandler.openUri(comments) } },
            )
        }
    }
    Spacer(
        modifier = Modifier.padding(top = 10.dp)
    )
}

/** Lede: the article's feed icon, for the source line above the headline. */
val LocalArticleFeedIcon = androidx.compose.runtime.compositionLocalOf<String?> { null }

/**
 * Lede: the date and time with the reading time, one line under the headline (owner, 9 Dec; it was
 * above), as pills in Material Expressive and as a plain line in Classic and on e-ink.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedeDateLine(dateString: String, readingMinutes: Int?, titleAlign: TextAlign) {
    val readingLabel = readingMinutes?.let { androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it) }
    val comments: String? = null // Lede: the comments link is left out of the header
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val align = when (titleAlign) {
        TextAlign.Center -> Alignment.CenterHorizontally
        TextAlign.End, TextAlign.Right -> Alignment.End
        else -> Alignment.Start
    }
    if (ledePills()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, align),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeaderChip(text = dateString)
            readingLabel?.let { HeaderChip(text = it) }
            comments?.let { c ->
                HeaderChip(text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                    icon = Icons.Outlined.Forum, onClick = { context.openOrSay { uriHandler.openUri(c) } })
            }
        }
    } else {
        val ink = MaterialTheme.colorScheme.onSurfaceVariant
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, align),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                listOfNotNull(dateString, readingLabel).joinToString("  ·  "),
                style = MaterialTheme.typography.labelMedium, color = ink,
            )
            comments?.let { c ->
                Text("  ·  ", style = MaterialTheme.typography.labelMedium, color = ink)
                Text(
                    androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { context.openOrSay { uriHandler.openUri(c) } },
                )
            }
        }
    }
    Spacer(Modifier.padding(top = 10.dp))
}

/**
 * Lede: the source above the headline (owner, 9 Dec; it was under it), with its feed icon: a pill in
 * Material Expressive, a plain line in Classic and on e-ink.
 */
@Composable
fun LedeSourceLine(feedName: String, author: String?, titleAlign: TextAlign) {
    val icon = LocalArticleFeedIcon.current
    // Lede (19 Dec): some feeds put HTML in the author (a portrait's <img>, a profile link); show only its words.
    val by = remember(author) { ReadLater.readableAuthor(author?.let { if ('<' in it) Jsoup.parse(it).text() else it }?.trim()) }?.takeIf { it.isNotBlank() && it != feedName }
    val align = when (titleAlign) {
        TextAlign.Center -> Alignment.CenterHorizontally
        TextAlign.End, TextAlign.Right -> Alignment.End
        else -> Alignment.Start
    }
    val row: @Composable (Color) -> Unit = { ink ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FeedIcon(feedName = feedName, iconUrl = icon, size = 18.dp)
            Text(
                if (by != null) "$feedName  ·  $by" else feedName,
                style = MaterialTheme.typography.labelLarge, color = ink,
                maxLines = 2, overflow = TextOverflow.Ellipsis, // Owner, 21 Dec: a long source name was cut; it wraps
            )
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = align) {
        if (ledePills()) {
            Surface(
                shape = RoundedCornerShape(16.dp), // a pill on one line, a soft card when the name wraps
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Box(Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                    row(MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        } else {
            row(MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Lede: pills in Material Expressive (not on e-ink); a plain line in Classic. */
@Composable
/**
 * Lede (owner, 21 Dec, design round 3, board 7): the "edition" header of Classic and E-ink (Expressive keeps its
 * chips): a small kicker (the source and the reading time), the headline, the ink rule with its short orange bar,
 * then the byline and the date. With a picture, the picture runs edge to edge above it from the top of the page.
 */
fun editionLook(): Boolean = !ledePills()

/** Whether the open article's picture sits under the top bar (the bar turns into a soft fade over it). */
/** True inside the article's top bar while it sits over the picture: its buttons then get a small solid backing. */
val LocalOverPicture = androidx.compose.runtime.compositionLocalOf { false }

object ReaderHero {
    // Counted, not keyed: while one article slides out and the next slides in both are on screen, and the one leaving
    // must not switch the fade off for the one arriving. (Keyed by link it missed the fetched full article, whose page
    // came with other details, and the bar went solid over the picture: phone test, 21 Dec.)
    private var pages by androidx.compose.runtime.mutableIntStateOf(0)
    fun enter() { pages++ }
    fun leave() { pages = (pages - 1).coerceAtLeast(0) }
    val over: Boolean get() = pages > 0

    /**
     * Owner, 21 Dec: in Classic the picture can start below the top bar (as in E-ink and Expressive) instead of
     * behind its buttons. Pictures & videos > "Picture behind the top bar". Saved in "lede_reader_hero".
     */
    var behindBar by androidx.compose.runtime.mutableStateOf(false) // Lede (owner, 21 Dec): below the top bar by default
        private set

    /**
     * Owner, 21 Dec: in Classic the top picture can sit inside the page's margins with rounded corners (as in
     * Expressive) instead of running edge to edge. Pictures & videos > "Top picture edge to edge".
     */
    var edgeToEdge by androidx.compose.runtime.mutableStateOf(true)
        private set
    private var loaded = false
    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { loaded = false; init(context) }

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.ledePrefs("lede_reader_hero")
        behindBar = prefs.getBoolean("behindBar", false)
        edgeToEdge = prefs.getBoolean("edgeToEdge", true)
    }
    fun setEdgeToEdge(context: Context, on: Boolean) {
        edgeToEdge = on
        context.ledePrefs("lede_reader_hero").edit().putBoolean("edgeToEdge", on).apply()
    }
    fun setBehindBar(context: Context, on: Boolean) {
        behindBar = on
        context.ledePrefs("lede_reader_hero").edit().putBoolean("behindBar", on).apply()
    }
}

@Composable
fun EditionKicker(feedName: String, readingMinutes: Int?, titleAlign: TextAlign) {
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val minutes = readingMinutes?.let { androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it) }
    val style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold)
    val ink = if (paper) scheme.onSurface else me.ash.reader.brief.ui.readableOn(LedeOrange, scheme.surface, 4.5f)
    // Owner, 21 Dec: a long source name was cut just above the title; it wraps onto a second line instead.
    Text(
        (if (minutes != null) "$feedName  ·  $minutes" else feedName).uppercase(),
        style = style, color = ink, textAlign = titleAlign, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

@Composable
fun EditionRuleAndByline(feedName: String, author: String?, date: Date, titleAlign: TextAlign) {
    val context = LocalContext.current
    val paper = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val by = remember(author) { ReadLater.readableAuthor(author?.let { if ('<' in it) Jsoup.parse(it).text() else it }?.trim()) }?.takeIf { it.isNotBlank() && it != feedName }
    val day = remember(date) { DateFormat.getMediumDateFormat(context).format(date) + (if (date.isDayOnly()) "" else ", " + DateFormat.getTimeFormat(context).format(date)) }
    val orange = if (paper) scheme.onSurface else LedeOrange
    val ink = scheme.onSurface
    // The ink rule: a hairline with a short accent bar under its start.
    // Lede (owner, 24 Dec, loading marks P1): while the full article is fetched the bar travels along the hairline and
    // back (in hops in E-ink); it is home again the moment the text is there.
    val travel = rememberRuleTravel(LocalArticleFetching.current)
    Spacer(
        Modifier.fillMaxWidth().padding(top = 12.dp).height(4.dp).drawBehind {
            val bar = 40.dp.toPx()
            drawRect(ink, size = Size(size.width, 1.dp.toPx()))
            drawRect(orange, topLeft = Offset(travel.value * (size.width - bar).coerceAtLeast(0f), 1.dp.toPx()), size = Size(bar, 3.dp.toPx()))
        }
    )
    Text(
        if (by != null) "By $by  ·  $day" else day,
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant, textAlign = titleAlign,
        maxLines = 3, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

private fun ledePills(): Boolean =
    BriefStyle.design != DesignStyle.Classic && !BriefStyle.paper

/** A small rounded label in the header (feed, date, reading time, comments). */
@Composable
private fun HeaderChip(
    text: String,
    container: Color =
        MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color =
        MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val label: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            icon?.let {
                Icon(it, null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            content = label,
        )
    } else {
        Surface(
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            content = label,
        )
    }
}
