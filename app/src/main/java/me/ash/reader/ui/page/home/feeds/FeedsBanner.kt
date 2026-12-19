package me.ash.reader.ui.page.home.feeds

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.contentColorFor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import me.ash.reader.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.ui.component.base.Banner
import me.ash.reader.brief.ui.pressNudge // Brief You

@Composable
fun FeedsBanner(
    modifier: Modifier = Modifier,
    filter: Filter,
    desc: String? = null,
    /** Lede (owner, 14 Dec): the line a hold on the count reveals ("Busiest: …"); null = nothing to reveal. */
    extra: String? = null,
    /** Lede (owner, 14 Dec): a hold on the arrow swaps it for two small round icons, the gist and Triage. */
    onGist: (() -> Unit)? = null,
    onTriage: (() -> Unit)? = null,
    /** Lede (owner, 19 Dec): the numbers the Greeting look shows; null keeps the card's usual look. */
    numbers: me.ash.reader.brief.feeds.TopCardNumbers? = null,
    /** Lede (owner, 19 Dec): true while a sync runs; the card then plays its tap animation. */
    syncing: Boolean = false,
    onClick: () -> Unit = {},
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current // Brief You
    // Lede (owner, 14 Dec): the card keeps its words and its tap; it gains artwork per style (day and night), a solid
    // icon tile that pops and plays the art once when tapped, and a second line shown by holding the count.
    var pulse by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Lede (owner, 19 Dec): while a sync runs, the card plays its tap animation: the icon pops once as the sync starts
    // and the art loops until the sync ends (the loop under way then finishes on its own).
    var iconPop by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(syncing) {
        if (syncing) {
            iconPop++
            if (me.ash.reader.brief.ui.style.LedeMotion.factor > 0f) while (true) { pulse++; kotlinx.coroutines.delay(5000) } // Lede (polish 11): no pulse with Motion off
        }
    }
    var showExtra by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var held by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val canHold = onGist != null || onTriage != null
    val tapCard = {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
        onClick()
    }
    val flip = {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        held = !held
    }
    val background = me.ash.reader.brief.ui.bannerContainer()
    // Lede (owner, 17-19 Dec): three looks to pick from (Settings → Feeds page → Top card).
    me.ash.reader.brief.feeds.TopCard.init(androidx.compose.ui.platform.LocalContext.current)
    val look = me.ash.reader.brief.feeds.TopCard.look
    if (look == me.ash.reader.brief.feeds.TopCardLook.Greeting && numbers != null) {
        GreetingCard(
            modifier = modifier,
            filter = filter,
            numbers = numbers,
            extra = extra?.takeIf { showExtra },
            onExtraHold = if (extra != null) ({ haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); showExtra = !showExtra }) else null,
            onGist = onGist,
            onTriage = onTriage,
            onClick = tapCard,
        )
        return
    }
    val plain = look == me.ash.reader.brief.feeds.TopCardLook.Plain
    Banner(
        modifier = modifier,
        title = filter.toName(),
        desc = desc,
        backgroundColor = background,
        icon = {
            // Plain: the card's cookie as it was before the artwork (it turns while the card is held).
            if (plain) me.ash.reader.brief.ui.BannerCookie(filter.iconOutline, androidx.compose.material3.MaterialTheme.colorScheme.contentColorFor(background))
            else me.ash.reader.brief.feeds.FeedsBannerIcon(filter.iconOutline, popKey = iconPop) { pulse++ }
            androidx.compose.foundation.layout.Spacer(Modifier.width(16.dp))
        },
        art = if (plain) null else ({ me.ash.reader.brief.feeds.FeedsBannerArt(pulse) }),
        extra = extra?.takeIf { showExtra },
        onDescHold = if (extra != null) ({ haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); showExtra = !showExtra }) else null,
        action = {
            // Hold only, never a tap (owner's rule): a tap on the arrow still opens the list like the rest of the card.
            androidx.compose.animation.Crossfade(targetState = held && canHold, label = "feeds-banner-arrow") { open ->
                if (!open) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier
                            .pressNudge() // Brief You: nudges toward the page while held
                            .then(
                                if (canHold) Modifier.pointerInput(Unit) {
                                    detectTapGestures(onLongPress = { flip() }, onTap = { tapCard() })
                                } else Modifier
                            ),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onGist != null) BannerRoundAction(Icons.Outlined.AutoAwesome, stringResource(R.string.shortcut_gist), onHold = flip) { held = false; onGist() }
                        if (onTriage != null) BannerRoundAction(Icons.Outlined.Style, stringResource(R.string.triage), onHold = flip) { held = false; onTriage() }
                    }
                }
            }
        },
        onClick = { // Brief You: a tap you can feel, like the app's other openers
            tapCard() // Brief You
        } // Brief You
    )
}

/** Lede (14 Dec): the icon colour on the frosted disc. */
private val FrostInk = androidx.compose.ui.graphics.Color(0xFF1B2440)

/** Lede (owner, 14 Dec): one of the two small round icons the arrow turns into; a hold on it brings the arrow back. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BannerRoundAction(icon: ImageVector, label: String, onHold: () -> Unit, onTap: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(34.dp)
            // Lede (owner, 14 Dec: "frosted look would be better"): a small frosted disc, so the icon reads
            // over the sun or moon art: pale glass fill, a thin white rim, the icon in dark ink.
            .shadow(3.dp, CircleShape, ambientColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.25f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.80f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.64f))))
            .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f), CircleShape)
            .combinedClickable(
                onLongClick = onHold,
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
                    onTap()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(18.dp), tint = FrostInk)
    }
}


/**
 * Lede (owner, 17-19 Dec): the Greeting look of the top card, after Brief You's Feeds page: a
 * greeting for the time of day, the count in large figures, "triage them" (Unread only) and the
 * feeds-in-folders line; a ✦ tile opens the gist card. A tap anywhere else opens the list, and a
 * hold on the last line shows the "Busiest" line, as on the other looks.
 */
@Composable
private fun GreetingCard(
    modifier: Modifier,
    filter: Filter,
    numbers: me.ash.reader.brief.feeds.TopCardNumbers,
    extra: String?,
    onExtraHold: (() -> Unit)?,
    onGist: (() -> Unit)?,
    onTriage: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val type = androidx.compose.material3.MaterialTheme.typography
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val fill = me.ash.reader.brief.ui.lookCardFill(scheme.surfaceContainerHigh)
    val accent = if (paper) scheme.onSurface else scheme.primary
    val hour = androidx.compose.runtime.remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..21 -> "Good evening"; else -> "Good night" }
    val what = when {
        filter.isUnread() -> if (numbers.count == 1) "unread story" else "unread stories"
        filter.isStarred() -> if (numbers.count == 1) "starred story" else "starred stories"
        else -> if (numbers.count == 1) "story" else "stories"
    }
    androidx.compose.material3.Surface(
        modifier = modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        color = fill.first,
        border = fill.second,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Banner),
        onClick = onClick,
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.Top) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                androidx.compose.material3.Text(greeting, style = type.bodyMedium, color = scheme.onSurfaceVariant)
                androidx.compose.material3.Text(
                    java.text.NumberFormat.getIntegerInstance().format(numbers.count),
                    style = type.displaySmall.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        fontFamily = if (classic && !paper) androidx.compose.ui.text.font.FontFamily.Serif else type.displaySmall.fontFamily,
                    ),
                    color = accent,
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text(what, style = type.bodyMedium, color = scheme.onSurface)
                    if (filter.isUnread() && onTriage != null && numbers.count > 0) {
                        androidx.compose.material3.Text(" · ", style = type.bodyMedium, color = scheme.onSurfaceVariant)
                        androidx.compose.material3.Text(
                            "triage them",
                            style = type.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                            color = accent,
                            modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).clickable(onClick = onTriage),
                        )
                    }
                }
                androidx.compose.material3.Text(
                    extra ?: "${numbers.feeds} ${if (numbers.feeds == 1) "feed" else "feeds"} in ${numbers.groups} ${if (numbers.groups == 1) "folder" else "folders"}",
                    style = type.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp).then(
                        if (onExtraHold != null) Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onExtraHold() }, onTap = { onClick() }) } else Modifier
                    ),
                )
            }
            if (onGist != null && filter.isUnread()) {
                val tile = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small)
                Box(
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(52.dp)
                        .clip(tile)
                        .background(if (paper) androidx.compose.ui.graphics.Color.Transparent else scheme.secondaryContainer)
                        .then(if (paper) Modifier.border(1.5.dp, scheme.onSurface, tile) else Modifier)
                        .clickable(onClickLabel = stringResource(R.string.shortcut_gist), onClick = onGist),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(R.string.shortcut_gist), tint = if (paper) scheme.onSurface else scheme.onSecondaryContainer, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}
