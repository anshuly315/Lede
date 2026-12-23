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
    val whole = me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes || !me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isCompact
    val still = me.ash.reader.brief.ui.style.LedeMotion.factor <= 0f || me.ash.reader.brief.ui.style.BriefStyle.paper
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
                    if (me.ash.reader.brief.motion.PictureFlight.hidesLanding) { alpha = 0f; return@graphicsLayer } else alpha = 1f
                    if (still) return@graphicsLayer
                    val y = scrolled().coerceAtLeast(0f)
                    val f = (y / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    translationY = y * 0.5f
                    alpha = 1f - 0.45f * f
                    if (f > 0.01f && android.os.Build.VERSION.SDK_INT >= 31) {
                        val r = 18f * f
                        renderEffect = androidx.compose.ui.graphics.BlurEffect(r, r, androidx.compose.ui.graphics.TileMode.Decal)
                    } else renderEffect = null
                }
                .clip(RoundedCornerShape(if (bleed) 0.dp else corners.dp.coerceAtLeast(16.dp)))
                .pictureLanding(with(androidx.compose.ui.platform.LocalDensity.current) { (if (bleed) 0.dp else corners.dp.coerceAtLeast(16.dp)).toPx() }, url) // Lede (12 Dec): the list picture lands here as the story opens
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
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun BriefMetadataChips(
    feedName: String,
    dateString: String,
    readingMinutes: Int?,
    titleAlign: androidx.compose.ui.text.style.TextAlign,
) {
    val readingLabel =
        readingMinutes?.let {
            androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it)
        }
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            androidx.compose.foundation.layout.Arrangement.spacedBy(
                6.dp,
                when (titleAlign) {
                    androidx.compose.ui.text.style.TextAlign.Center ->
                        androidx.compose.ui.Alignment.CenterHorizontally
                    androidx.compose.ui.text.style.TextAlign.End,
                    androidx.compose.ui.text.style.TextAlign.Right -> androidx.compose.ui.Alignment.End
                    else -> androidx.compose.ui.Alignment.Start
                },
            ),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
    ) {
        HeaderChip(
            text = feedName,
            container = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
            content = androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
        )
        HeaderChip(text = dateString)
        readingLabel?.let { HeaderChip(text = it) }
        // The article's comments, when its feed links to them: opened like other links.
        me.ash.reader.brief.player.LocalArticleExtras.current?.comments?.let { me.ash.reader.brief.media.WebUrl.of(it) }?.let { comments ->
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            val context = androidx.compose.ui.platform.LocalContext.current
            HeaderChip(
                text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                icon = androidx.compose.material.icons.Icons.Outlined.Forum,
                onClick = { context.openOrSay { uriHandler.openUri(comments) } },
            )
        }
    }
    androidx.compose.foundation.layout.Spacer(
        modifier = Modifier.padding(top = 10.dp)
    )
}

/** Lede: the article's feed icon, for the source line above the headline. */
val LocalArticleFeedIcon = androidx.compose.runtime.compositionLocalOf<String?> { null }

/**
 * Lede: the date and time with the reading time, one line under the headline (owner, 9 Dec; it was
 * above), as pills in Material Expressive and as a plain line in Classic and on e-ink.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LedeDateLine(dateString: String, readingMinutes: Int?, titleAlign: androidx.compose.ui.text.style.TextAlign) {
    val readingLabel = readingMinutes?.let { androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it) }
    val comments: String? = null // Lede: the comments link is left out of the header
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val align = when (titleAlign) {
        androidx.compose.ui.text.style.TextAlign.Center -> androidx.compose.ui.Alignment.CenterHorizontally
        androidx.compose.ui.text.style.TextAlign.End, androidx.compose.ui.text.style.TextAlign.Right -> androidx.compose.ui.Alignment.End
        else -> androidx.compose.ui.Alignment.Start
    }
    if (ledePills()) {
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp, align),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            HeaderChip(text = dateString)
            readingLabel?.let { HeaderChip(text = it) }
            comments?.let { c ->
                HeaderChip(text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                    icon = androidx.compose.material.icons.Icons.Outlined.Forum, onClick = { context.openOrSay { uriHandler.openUri(c) } })
            }
        }
    } else {
        val ink = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp, align),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Text(
                listOfNotNull(dateString, readingLabel).joinToString("  ·  "),
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = ink,
            )
            comments?.let { c ->
                androidx.compose.material3.Text("  ·  ", style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = ink)
                androidx.compose.material3.Text(
                    androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { context.openOrSay { uriHandler.openUri(c) } },
                )
            }
        }
    }
    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 10.dp))
}

/**
 * Lede: the source above the headline (owner, 9 Dec; it was under it), with its feed icon: a pill in
 * Material Expressive, a plain line in Classic and on e-ink.
 */
@Composable
fun LedeSourceLine(feedName: String, author: String?, titleAlign: androidx.compose.ui.text.style.TextAlign) {
    val icon = LocalArticleFeedIcon.current
    // Lede (19 Dec): some feeds put HTML in the author (a portrait's <img>, a profile link); show only its words.
    val by = remember(author) { me.ash.reader.brief.readlater.ReadLater.readableAuthor(author?.let { if ('<' in it) org.jsoup.Jsoup.parse(it).text() else it }?.trim()) }?.takeIf { it.isNotBlank() && it != feedName }
    val align = when (titleAlign) {
        androidx.compose.ui.text.style.TextAlign.Center -> androidx.compose.ui.Alignment.CenterHorizontally
        androidx.compose.ui.text.style.TextAlign.End, androidx.compose.ui.text.style.TextAlign.Right -> androidx.compose.ui.Alignment.End
        else -> androidx.compose.ui.Alignment.Start
    }
    val row: @Composable (androidx.compose.ui.graphics.Color) -> Unit = { ink ->
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            me.ash.reader.ui.component.FeedIcon(feedName = feedName, iconUrl = icon, size = 18.dp)
            androidx.compose.material3.Text(
                if (by != null) "$feedName  ·  $by" else feedName,
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge, color = ink,
                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, // Owner, 21 Dec: a long source name was cut; it wraps
            )
        }
    }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = align) {
        if (ledePills()) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(16.dp), // a pill on one line, a soft card when the name wraps
                color = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
            ) {
                androidx.compose.foundation.layout.Box(Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                    row(androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        } else {
            row(androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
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
    fun init(context: android.content.Context) {
        if (loaded) return
        loaded = true
        val prefs = context.getSharedPreferences("lede_reader_hero", android.content.Context.MODE_PRIVATE)
        behindBar = prefs.getBoolean("behindBar", false)
        edgeToEdge = prefs.getBoolean("edgeToEdge", true)
    }
    fun setEdgeToEdge(context: android.content.Context, on: Boolean) {
        edgeToEdge = on
        context.getSharedPreferences("lede_reader_hero", android.content.Context.MODE_PRIVATE).edit().putBoolean("edgeToEdge", on).apply()
    }
    fun setBehindBar(context: android.content.Context, on: Boolean) {
        behindBar = on
        context.getSharedPreferences("lede_reader_hero", android.content.Context.MODE_PRIVATE).edit().putBoolean("behindBar", on).apply()
    }
}

@Composable
fun EditionKicker(feedName: String, readingMinutes: Int?, titleAlign: androidx.compose.ui.text.style.TextAlign) {
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val minutes = readingMinutes?.let { androidx.compose.ui.res.stringResource(me.ash.reader.R.string.reading_time_short, it) }
    val style = androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
    val ink = if (paper) scheme.onSurface else me.ash.reader.brief.ui.readableOn(me.ash.reader.brief.brand.LedeOrange, scheme.surface, 4.5f)
    // Owner, 21 Dec: a long source name was cut just above the title; it wraps onto a second line instead.
    androidx.compose.material3.Text(
        (if (minutes != null) "$feedName  ·  $minutes" else feedName).uppercase(),
        style = style, color = ink, textAlign = titleAlign, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

@Composable
fun EditionRuleAndByline(feedName: String, author: String?, date: java.util.Date, titleAlign: androidx.compose.ui.text.style.TextAlign) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val by = remember(author) { me.ash.reader.brief.readlater.ReadLater.readableAuthor(author?.let { if ('<' in it) org.jsoup.Jsoup.parse(it).text() else it }?.trim()) }?.takeIf { it.isNotBlank() && it != feedName }
    val day = remember(date) { android.text.format.DateFormat.getMediumDateFormat(context).format(date) + ", " + android.text.format.DateFormat.getTimeFormat(context).format(date) }
    val orange = if (paper) scheme.onSurface else me.ash.reader.brief.brand.LedeOrange
    val ink = scheme.onSurface
    // The ink rule: a hairline with a short accent bar under its start.
    androidx.compose.foundation.layout.Spacer(
        Modifier.fillMaxWidth().padding(top = 12.dp).height(4.dp).drawBehind {
            drawRect(ink, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            drawRect(orange, topLeft = androidx.compose.ui.geometry.Offset(0f, 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(40.dp.toPx(), 3.dp.toPx()))
        }
    )
    androidx.compose.material3.Text(
        if (by != null) "By $by  ·  $day" else day,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant, textAlign = titleAlign,
        maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

private fun ledePills(): Boolean =
    me.ash.reader.brief.ui.style.BriefStyle.design != me.ash.reader.brief.ui.style.DesignStyle.Classic && !me.ash.reader.brief.ui.style.BriefStyle.paper

/** A small rounded label in the header (feed, date, reading time, comments). */
@Composable
private fun HeaderChip(
    text: String,
    container: androidx.compose.ui.graphics.Color =
        androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
    content: androidx.compose.ui.graphics.Color =
        androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val label: @Composable () -> Unit = {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
        ) {
            icon?.let {
                androidx.compose.material3.Icon(it, null, modifier = Modifier.size(14.dp))
            }
            androidx.compose.material3.Text(
                text = text,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        androidx.compose.material3.Surface(
            onClick = onClick,
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            content = label,
        )
    } else {
        androidx.compose.material3.Surface(
            color = container,
            contentColor = content,
            shape = RoundedCornerShape(50),
            content = label,
        )
    }
}
