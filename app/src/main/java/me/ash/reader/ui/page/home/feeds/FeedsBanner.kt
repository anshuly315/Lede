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
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import me.ash.reader.brief.feeds.CardGlassLight
import me.ash.reader.brief.feeds.FeedsBannerArt
import me.ash.reader.brief.feeds.FeedsBannerIcon
import me.ash.reader.brief.feeds.TopCard
import me.ash.reader.brief.feeds.TopCardLook
import me.ash.reader.brief.ui.BannerCookie
import me.ash.reader.brief.ui.style.LedeMotion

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
    /** Lede (owner, 19 Dec): true while a sync runs; the card then plays its tap animation. */
    syncing: Boolean = false,
    onClick: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current // Brief You
    // Lede (owner, 14 Dec): the card keeps its words and its tap; it gains artwork per style (day and night), a solid
    // icon tile that pops and plays the art once when tapped, and a second line shown by holding the count.
    var pulse by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // Lede (owner, 19 Dec): while a sync runs, the card plays its tap animation: the icon pops once as the sync starts
    // and the art loops until the sync ends (the loop under way then finishes on its own).
    var iconPop by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(syncing) {
        if (syncing) {
            iconPop++
            if (LedeMotion.factor > 0f) while (true) { pulse++; kotlinx.coroutines.delay(5000) } // Lede (polish 11): no pulse with Motion off
        }
    }
    var showExtra by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var held by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val canHold = onGist != null || onTriage != null
    var taps by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) } // Lede (20 Dec): the Plain look's glass sheen, once per tap
    val tapCard = {
        taps++
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        onClick()
    }
    val flip = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        held = !held
    }
    val background = me.ash.reader.brief.ui.bannerContainer()
    // Lede (owner, 17-19 Dec): three looks to pick from (Settings → Feeds page → Top card). The Brief You look is
    // Brief You's own card (HomeHero.kt), put in by FeedsPage instead of this one.
    TopCard.init(LocalContext.current)
    val look = TopCard.look
    val plain = look == TopCardLook.Plain
    Banner(
        modifier = modifier,
        title = filter.toName(),
        desc = desc,
        backgroundColor = background,
        icon = {
            // Plain: the card's cookie as it was before the artwork (it turns while the card is held).
            if (plain) BannerCookie(filter.iconOutline, MaterialTheme.colorScheme.contentColorFor(background))
            else FeedsBannerIcon(filter.iconOutline, popKey = iconPop) { pulse++ }
            Spacer(Modifier.width(16.dp))
        },
        art = if (plain) ({ CardGlassLight(taps) }) else ({ FeedsBannerArt(pulse) }), // Lede (owner, 20 Dec): Plain gets the glass light too (nothing with Glass off)
        extra = extra?.takeIf { showExtra },
        onDescHold = if (extra != null) ({ haptic.performHapticFeedback(HapticFeedbackType.LongPress); showExtra = !showExtra }) else null,
        action = {
            // Hold only, never a tap (owner's rule): a tap on the arrow still opens the list like the rest of the card.
            Crossfade(targetState = held && canHold, label = "feeds-banner-arrow") { open ->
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
private val FrostInk = Color(0xFF1B2440)

/** Lede (owner, 14 Dec): one of the two small round icons the arrow turns into; a hold on it brings the arrow back. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BannerRoundAction(icon: ImageVector, label: String, onHold: () -> Unit, onTap: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(34.dp)
            // Lede (owner, 14 Dec: "frosted look would be better"): a small frosted disc, so the icon reads
            // over the sun or moon art: pale glass fill, a thin white rim, the icon in dark ink.
            .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.64f))))
            .border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            .combinedClickable(
                onLongClick = onHold,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onTap()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(18.dp), tint = FrostInk)
    }
}

