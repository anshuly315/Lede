package me.ash.reader.brief.reading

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
) {
    val corners = LocalReadingImageRoundedCorners.current
    // Beside the list, or on any wide screen (where the 280 dp cap cropped it and it ran over the feed's name): whole.
    val whole = me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes || !me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isCompact
    val still = me.ash.reader.brief.ui.style.LedeMotion.factor <= 0f || me.ash.reader.brief.ui.style.BriefStyle.paper
    RYAsyncImage(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp, bottom = 8.dp)
                // Lede (phone test, 9 Dec): beside the list the pane is narrow, so the picture shows whole, in its own shape.
                .then(if (whole) Modifier.heightIn(max = 420.dp) else Modifier.heightIn(max = 280.dp).aspectRatio(16f / 10f))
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
                .clip(RoundedCornerShape(corners.dp.coerceAtLeast(16.dp)))
                .pictureLanding(with(androidx.compose.ui.platform.LocalDensity.current) { corners.dp.coerceAtLeast(16.dp).toPx() }, url) // Lede (12 Dec): the list picture lands here as the story opens
                .clickable { onImageClick?.invoke(url, title) },
        data = url,
        scale = Scale.FILL,
        precision = Precision.INEXACT,
        size = SIZE_1000,
        contentScale = if (whole) ContentScale.FillWidth else ContentScale.Crop,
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
            HeaderChip(
                text = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.article_comments),
                icon = androidx.compose.material.icons.Icons.Outlined.Forum,
                onClick = { runCatching { uriHandler.openUri(comments) } },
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
                    icon = androidx.compose.material.icons.Icons.Outlined.Forum, onClick = { runCatching { uriHandler.openUri(c) } })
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
                    modifier = Modifier.clickable { runCatching { uriHandler.openUri(c) } },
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
    val by = remember(author) { author?.let { if ('<' in it) org.jsoup.Jsoup.parse(it).text() else it }?.trim() }?.takeIf { it.isNotBlank() && it != feedName }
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
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = align) {
        if (ledePills()) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(50),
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
