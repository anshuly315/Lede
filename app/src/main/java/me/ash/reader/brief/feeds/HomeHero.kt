@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.feeds

import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.toPath
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.State
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.ui.GoogleSansWideFontFamily
import me.ash.reader.brief.ui.LocalPressFeel
import me.ash.reader.brief.ui.bannerContainer
import me.ash.reader.brief.ui.rememberPressFeel
import me.ash.reader.domain.model.general.Filter
import java.text.NumberFormat
import java.util.Calendar
import java.util.Date

/*
 * Lede (owner, 19 Dec: "get the exact one from Brief You, which animates"): Brief You's hero card
 * (Humorist2601/BriefYou, brief/feeds/HomeHero.kt at 968e1e0, GPL-3.0), ported as the Feeds page's
 * "Brief You" top card look (TopCardLook.Greeting). The drawing and every animation are Brief You's
 * own: the faint shapes turning behind, the count rolling digit by digit in the cookie, the greeting
 * and chip fading over, the wavy line under the folder's name, the press feel and the pulse after a
 * sync. Only the data behind it differs: Lede has no per-feed sync progress, failed-feed names,
 * watched-word hits or "came out today" count, so those read from [HeroSync] and the defaults below.
 */

/** Lede: what Brief You's SyncStatus told the card; Lede knows only whether the last sync failed. */
private enum class HeroProblem { None, Failed, SignIn }
private class HeroSync(val problem: HeroProblem, val done: Int = 0, val total: Int = 0, val failedFeeds: List<String> = emptyList(), val finishedAt: Long = 0L)

/**
 * The hero card at the top of the Home screen: a greeting and when the account last synced, then
 * the count in a cookie with a short sentence beside it. It has the press feel of the app's other
 * openers (squeeze, tighter corners, the cookie turns one bump). Only the faint cookies behind it
 * move (a 12-sided cookie, a pill and a rounded square turning slowly); the main cookie keeps still.
 */
@Composable
fun HomeHero(
    filter: Filter,
    count: Int,
    groupCount: Int,
    feedCount: Int,
    topGroup: String?,
    topShare: Float = 1f, // how much of the count the top group holds (0 to 1)
    updatedAt: Date?,
    hasFeeds: Boolean?,
    loading: Boolean,
    cameOutToday: Int = 0, // articles published since midnight, for the All page; Lede: below 0 = not known
    oldestDays: Int?,
    /** The feed holding the oldest unread article, so the sentence can say where it is. */
    oldestFeed: String? = null,
    /** The group most of today's articles came out in (null when there is no clear place). */
    todayTopGroup: String? = null,
    topFeed: String?,
    syncing: Boolean,
    online: Boolean,
    onRetry: () -> Unit,
    /** Feeds that keep failing (see FeedFailures) and what a tap on the chip does about them. */
    problemFeeds: Int = 0,
    onProblemFeeds: () -> Unit = {},
    onSignIn: () -> Unit,
    onClick: () -> Unit,
    onAddFeed: () -> Unit,
    modifier: Modifier = Modifier,
    animateBackground: Boolean = true, // false while a sheet is opening, so nothing competes with it
    accountSignsIn: Boolean = true, // false for a phone-only account, which has no sign-in
    /** Unread articles older than 30 days (for the backlog state). */
    oldCount: Int = 0,
    onTriage: () -> Unit = {},
    onTidyOld: () -> Unit = {},
    /** Lede (owner, 23 Dec): with this set, a hold on the card brings the gist and Triage, as on the other top cards. */
    onGist: (() -> Unit)? = null,
) {
    // Lede: Brief You read its SyncStatus (progress, failed feeds) and watched-word hits here; Lede has only "the last sync failed".
    val sync = HeroSync(if (me.ash.reader.brief.app.SyncStatus.failed) HeroProblem.Failed else HeroProblem.None)
    val progressDone = sync.done
    val progressTotal = sync.total
    val failedFeeds = sync.failedFeeds
    val watchedHits = 0
    val watchedWords = emptyList<String>()
    val view = LocalView.current
    // Lede (owner, 19 Dec): the card follows the design style. Expressive is Brief You's card as it is. Classic is the
    // same card made quiet: flat colour, smaller corners, a plain circle, still shapes, no squeeze, turn or pulse.
    // E-ink is a paper card: an ink outline, no shapes and no motion at all.
    val style = me.ash.reader.brief.looks.StartStyle.current()
    val eink = style == me.ash.reader.brief.looks.StartStyle.Eink
    val expressive = style == me.ash.reader.brief.looks.StartStyle.Expressive
    // Lede (owner, 20 Dec): with Glass on the card frosts like the Lede art card: see-through fill, a pale rim, the glass light.
    val glass = !eink && me.ash.reader.brief.ui.style.BriefStyle.glass
    var glassTaps by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val classic = !eink && !expressive
    // Lede (owner, 20 Dec): Classic moves a little: the line under the name draws once when the card appears and after a sync.
    val lineDraw = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(classic) {
        if (classic && me.ash.reader.brief.ui.style.LedeMotion.factor > 0f) { lineDraw.snapTo(0f); lineDraw.animateTo(1f, tween(450, delayMillis = 150)) }
    }
    val container = if (eink) MaterialTheme.colorScheme.surface else bannerContainer()
    val ink = if (eink) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.contentColorFor(container)
    // As on Trainable's membership card: the colour runs diagonally into a deeper tone.
    val gradientEnd =
        if (me.ash.reader.infrastructure.preference.LocalDarkTheme.current.isDarkTheme()) {
            androidx.compose.ui.graphics.lerp(container, MaterialTheme.colorScheme.surface, 0.35f)
        } else {
            androidx.compose.ui.graphics.lerp(container, MaterialTheme.colorScheme.primary, 0.22f)
        }
    val cardCorner = me.ash.reader.brief.ui.Corner.Card
    val press = if (expressive) rememberPressFeel(rest = 32.dp, held = 18.dp, bumps = 9, squeezeTo = 0.98f)
        else rememberPressFeel(rest = cardCorner, held = cardCorner, bumps = 0, squeezeTo = 1f)
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val noFeeds = hasFeeds == false
    // The time, refreshed each minute while the screen is in front, so "2m ago" and the greeting don't go stale.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                kotlinx.coroutines.delay(60_000L)
            }
        }
    }
    // A phone-only account has no sign-in: one blocked feed (403) is just a failed sync.
    // Feeds that couldn't update are shown for a couple of minutes after the sync, not for good (one dead feed must not
    // hide the card's other sentences for ever); a sync that failed as a whole keeps saying so until the next one.
    val failureFresh = sync.finishedAt > 0L && now - sync.finishedAt < FEED_FAILURE_SHOWN_MS
    val problem =
        when {
            !accountSignsIn && sync.problem == HeroProblem.SignIn -> HeroProblem.Failed
            sync.problem == HeroProblem.Failed && failedFeeds.isNotEmpty() && !failureFresh -> HeroProblem.None
            else -> sync.problem
        }
    val hour = remember(now / 60_000L) { Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) }
    val (greeting, greetingIcon) =
        when (hour) {
            in 5..11 -> stringResource(R.string.hero_greeting_morning) to Icons.Outlined.WbSunny
            in 12..16 -> stringResource(R.string.hero_greeting_afternoon) to Icons.Outlined.WbCloudy
            in 17..21 -> stringResource(R.string.hero_greeting_evening) to Icons.Outlined.WbTwilight
            else -> stringResource(R.string.hero_greeting_night) to Icons.Outlined.Bedtime
        }

    val groups = pluralStringResource(R.plurals.hero_groups, groupCount, groupCount)
    // "mostly in X" only when X really holds most of it; otherwise it just has the most.
    val topLine: String? =
        topGroup?.let { if (topShare >= 0.4f) stringResource(R.string.hero_across, it) else stringResource(R.string.hero_top_group, it) }
    // Feeds added but nothing synced yet: the count is not known, not zero.
    val firstSync = hasFeeds == true && !loading && updatedAt == null && count == 0
    // The counts below come from the whole database; the card's own count is what the page shows, so none may say more than it.
    // A big pile of unread (over 500) offers Triage, or a tidy-up when most of it is over a month old.
    val backlogMode = !noFeeds && !loading && !firstSync && filter.isUnread() && count > BACKLOG_OVER
    val oldShown = minOf(oldCount, count)
    val tidyMode = backlogMode && oldShown * 2 >= count
    val watchedShown = minOf(watchedHits, count)
    val watchedMode = !noFeeds && !loading && !firstSync && filter.isUnread() && !backlogMode && count > 0 && watchedShown > 0 && watchedWords.isNotEmpty()
    val watchedText: String =
        if (watchedWords.size > 2) stringResource(R.string.hero_watched_more, watchedWords.take(2).joinToString(", "), watchedWords.size - 2)
        else watchedWords.joinToString(", ")
    val baseName: String?
    val baseSentence: String
    val big: String
    val cookieIcon: ImageVector?
    when {
        noFeeds -> {
            big = stringResource(R.string.hero_add_feed)
            baseSentence = stringResource(R.string.hero_add_feed_desc)
            cookieIcon = Icons.Outlined.Add
            baseName = null
        }
        loading -> {
            big = stringResource(R.string.hero_counting)
            baseSentence = ""
            cookieIcon = null
            baseName = null
        }
        firstSync -> {
            big = stringResource(R.string.hero_first_sync)
            baseSentence = stringResource(R.string.hero_first_sync_desc)
            cookieIcon = null
            baseName = null
        }
        filter == Filter.All -> {
            big = stringResource(R.string.hero_articles)
            baseSentence =
                if (cameOutToday < 0) stringResource(R.string.hero_in, topGroup ?: groups) // Lede: today's count isn't known
                else if (cameOutToday > 0 && todayTopGroup != null) stringResource(R.string.hero_today_in, cameOutToday, todayTopGroup)
                else if (cameOutToday > 0) stringResource(R.string.hero_today, cameOutToday)
                else stringResource(R.string.hero_today_none)
            cookieIcon = null
            baseName = if (cameOutToday > 0) todayTopGroup else null
        }
        count == 0 && filter.isStarred() -> {
            big = stringResource(R.string.hero_no_stars)
            baseSentence = stringResource(R.string.hero_no_stars_desc)
            cookieIcon = Icons.Rounded.Star
            baseName = null
        }
        count == 0 -> {
            big = stringResource(R.string.hero_caught_up)
            baseSentence = stringResource(R.string.hero_caught_up_desc)
            cookieIcon = Icons.Outlined.DoneAll
            baseName = null
        }
        filter.isStarred() -> {
            big = stringResource(R.string.hero_starred)
            baseSentence = if (groupCount >= 2 && topLine != null) topLine else stringResource(R.string.hero_in, topGroup ?: groups)
            cookieIcon = null
            baseName = topGroup
        }
        backlogMode -> {
            big = stringResource(R.string.hero_unread)
            baseSentence =
                if (tidyMode) stringResource(R.string.hero_backlog_old)
                else stringResource(R.string.hero_backlog, NumberFormat.getIntegerInstance().format((count - 1) / 100 * 100))
            cookieIcon = null
            baseName = null
        }
        watchedMode -> {
            big = stringResource(R.string.hero_unread)
            baseSentence = pluralStringResource(R.plurals.digest_watched, watchedShown, watchedShown, watchedText)
            cookieIcon = null
            baseName = watchedText
        }
        filter.isUnread() && oldestDays != null && oldestDays >= 30 -> {
            big = stringResource(R.string.hero_unread)
            baseSentence =
                if (oldestFeed != null) pluralStringResource(R.plurals.hero_oldest_in, oldestDays, oldestDays, oldestFeed)
                else pluralStringResource(R.plurals.hero_oldest_days, oldestDays, oldestDays)
            cookieIcon = null
            baseName = oldestFeed
        }
        groupCount < 2 && topFeed != null && feedCount > 1 -> {
            big = stringResource(R.string.hero_unread)
            baseSentence = stringResource(R.string.hero_mostly_from, topFeed)
            cookieIcon = null
            baseName = topFeed
        }
        groupCount >= 2 && topGroup != null -> {
            big = stringResource(R.string.hero_unread)
            baseSentence = topLine ?: stringResource(R.string.hero_across, topGroup)
            cookieIcon = null
            baseName = topGroup
        }
        else -> {
            big = stringResource(R.string.hero_unread)
            baseSentence = stringResource(R.string.hero_in, topGroup ?: groups)
            cookieIcon = null
            baseName = topGroup
        }
    }
    // A running sync or a problem with the last one says so in the sentence and the chip.
    val statusSentence: String? =
        when {
            noFeeds || loading -> null
            syncing -> stringResource(R.string.hero_syncing_desc)
            problem == HeroProblem.SignIn -> stringResource(R.string.hero_signin_desc)
            !online -> stringResource(R.string.hero_offline_desc)
            problem == HeroProblem.Failed ->
                if (failedFeeds.isNotEmpty()) pluralStringResource(R.plurals.hero_failed_feeds, failedFeeds.size, if (failedFeeds.size == 1) failedFeeds[0] else failedFeeds.size)
                else stringResource(R.string.hero_failed_desc)
            else -> null
        }
    val sentence = statusSentence ?: baseSentence
    // One feed that couldn't update is named (and highlighted) in the sentence.
    val statusName = failedFeeds.singleOrNull()?.takeIf { statusSentence != null && statusSentence.startsWith(it) }
    val name = if (statusSentence != null) statusName else baseName
    val number = remember(count) { NumberFormat.getIntegerInstance().format(count) }
    // The number in the cookie rolls to its new value, digit by digit (see HeroDigits); when a sync
    // finishes the cookie gives one small spring pulse.
    val pulse = remember { androidx.compose.animation.core.Animatable(1f) }
    var wasSyncing by remember { mutableStateOf(syncing) }
    val syncedClean = problem == HeroProblem.None && online
    val syncedCleanNow by androidx.compose.runtime.rememberUpdatedState(syncedClean)
    LaunchedEffect(syncing) {
        if (classic && wasSyncing && !syncing && me.ash.reader.brief.ui.style.LedeMotion.factor > 0f) { lineDraw.snapTo(0f); lineDraw.animateTo(1f, tween(450)) }
        if (expressive && wasSyncing && !syncing && syncedCleanNow) {
            pulse.animateTo(1.14f, androidx.compose.animation.core.tween(110, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            pulse.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.32f, stiffness = 380f))
        }
        wasSyncing = syncing
    }

    // When the account last synced: a quiet chip, greyed with a "synced" word when it is old.
    val age = updatedAt?.let { ((now - it.time) / 60_000L).coerceAtLeast(0L) }
    val agoText =
        when {
            age == null -> null
            age < 1 -> stringResource(R.string.hero_just_now)
            age < 60 -> stringResource(R.string.hero_minutes_ago, age.toInt())
            age < 24 * 60 -> stringResource(R.string.hero_hours_ago, (age / 60).toInt())
            else -> stringResource(R.string.hero_days_ago, (age / (24 * 60)).toInt())
        }
    // Old = more than two sync intervals late (at least an hour); on manual sync it is never old.
    val interval = me.ash.reader.infrastructure.preference.LocalSyncInterval.current.value
    val stale = age != null && interval > 0L && age >= maxOf(60L, 2 * interval)
    val signInProblem = problem == HeroProblem.SignIn
    // "mark old as read" asks for a second tap, and forgets the first after four seconds.
    var confirmTidy by remember { mutableStateOf(false) }
    LaunchedEffect(confirmTidy) {
        if (confirmTidy) {
            kotlinx.coroutines.delay(4_000L)
            confirmTidy = false
        }
    }
    // Lede (owner, 23 Dec): hold the card and the corner offers the gist and Triage; hold again and it goes back.
    // The card is a tap-only surface, so the hold is read from its own press: held past the long-press time,
    // it flips, and the tap that would follow on release is left out.
    var held by remember { mutableStateOf(false) }
    val holdSwallow = remember { booleanArrayOf(false) }
    val holdMs = androidx.compose.ui.platform.LocalViewConfiguration.current.longPressTimeoutMillis
    val canHold = onGist != null && !noFeeds
    androidx.compose.runtime.LaunchedEffect(press.interaction, canHold) {
        if (!canHold) { held = false; return@LaunchedEffect }
        var waiting: kotlinx.coroutines.Job? = null
        press.interaction.interactions.collect { i ->
            when (i) {
                is androidx.compose.foundation.interaction.PressInteraction.Press -> {
                    holdSwallow[0] = false
                    waiting?.cancel()
                    waiting = launch {
                        kotlinx.coroutines.delay(holdMs)
                        holdSwallow[0] = true
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        held = !held
                    }
                }
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel -> waiting?.cancel()
            }
        }
    }
    val chip: HeroChip? =
        when {
            noFeeds || loading -> null
            syncing ->
                HeroChip(
                    if (progressTotal > 0) stringResource(R.string.hero_chip_progress, progressDone, progressTotal) else stringResource(R.string.hero_chip_syncing),
                    Icons.Outlined.Sync,
                    null,
                )
            signInProblem -> HeroChip(stringResource(R.string.hero_chip_signin), Icons.Outlined.Key, onSignIn, error = true)
            !online -> HeroChip(stringResource(R.string.hero_chip_offline), Icons.Outlined.CloudOff, null)
            problem == HeroProblem.Failed ->
                HeroChip(stringResource(if (failedFeeds.isNotEmpty()) R.string.hero_chip_retry else R.string.hero_chip_failed), Icons.Outlined.ErrorOutline, onRetry, error = true)
            agoText != null && stale -> HeroChip(stringResource(R.string.hero_synced_ago, agoText), Icons.Outlined.CloudOff, null) // an old sync says so before any offer
            tidyMode ->
                HeroChip(
                    if (confirmTidy) stringResource(R.string.hero_chip_tidy_confirm, NumberFormat.getIntegerInstance().format(oldShown)) else stringResource(R.string.hero_chip_tidy),
                    Icons.Outlined.DoneAll,
                    { if (confirmTidy) { confirmTidy = false; onTidyOld() } else confirmTidy = true }, // asks once more: it marks many articles
                )
            backlogMode -> HeroChip(stringResource(R.string.hero_chip_triage), Icons.Rounded.Style, onTriage)
            // Feeds that keep failing stay on the card (in place of "just now") until they are fixed; it opens the list of them.
            problemFeeds > 0 -> HeroChip(pluralStringResource(R.plurals.hero_chip_problems, problemFeeds, problemFeeds), Icons.Outlined.ErrorOutline, onProblemFeeds, error = true)
            agoText == null -> null
            else -> HeroChip(agoText, Icons.Outlined.Sync, null)
        }

    val fill by androidx.compose.animation.core.animateFloatAsState(
        if (progressTotal > 0) (progressDone.toFloat() / progressTotal).coerceIn(0f, 1f) else 0f,
        label = "sync fill",
    )
    val spin by rememberTurn(syncing, 1_400, 1f)

    Surface(
        modifier = with(press) { modifier.padding(horizontal = 16.dp).squeeze().fillMaxWidth() },
        color = Color.Transparent,
        shape = RoundedCornerShape(press.corner),
        border = if (eink) androidx.compose.foundation.BorderStroke(1.5.dp, ink) else if (glass) me.ash.reader.brief.ui.lookCardFill(container).second else null,
        contentColor = ink,
        interactionSource = press.interaction,
        onClick = click@{
            if (holdSwallow[0]) { holdSwallow[0] = false; return@click } // Lede (23 Dec): that press was a hold
            view.playSoundEffect(SoundEffectConstants.CLICK)
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
            glassTaps++
            if (noFeeds) onAddFeed() else onClick()
        },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPressFeel provides press) {
            val frost = if (glass) 0.55f else 1f
            Box(if (expressive) Modifier.background(Brush.linearGradient(listOf(container.copy(alpha = frost), gradientEnd.copy(alpha = frost)))) else Modifier.background(container.copy(alpha = frost))) {
                if (!eink) FaintCookies(animateBackground && expressive, Modifier.matchParentSize())
                if (glass) CardGlassLight(glassTaps, Modifier.matchParentSize())
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().height(28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // The greeting (and its icon) fades into the next one as the day moves on.
                        androidx.compose.animation.AnimatedContent(
                            targetState = greeting to greetingIcon,
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260)) togetherWith
                                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                            },
                            label = "heroGreeting",
                        ) { (greetingText, greetingGlyph) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(greetingGlyph, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                                Text(
                                    text = greetingText.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        // Lede (owner, 23 Dec): while the card is held, the corner holds Triage and the gist.
                        val topChip = if (held && canHold) HeroChip("AI gist", Icons.Outlined.AutoAwesome, { held = false; onGist?.invoke() }) else chip
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (held && canHold) Row(
                            Modifier.clip(CircleShape).background(ink.copy(alpha = 0.12f)).clickable { held = false; onTriage() }.height(28.dp).padding(start = 8.dp, end = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
                            Text(stringResource(R.string.triage), color = ink, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                        }
                        // The chip fades in and out, and its width follows its text.
                        val lastChip = remember { arrayOfNulls<HeroChip>(1) }
                        if (topChip != null) lastChip[0] = topChip
                        val shownChip = topChip ?: lastChip[0]
                        // Normal and error colours fade into each other (a failed sync, then a good one).
                        val chipBg by androidx.compose.animation.animateColorAsState(
                            if (shownChip?.error == true) MaterialTheme.colorScheme.errorContainer else ink.copy(alpha = 0.12f),
                            androidx.compose.animation.core.tween(260),
                            label = "heroChipBg",
                        )
                        val chipFg by androidx.compose.animation.animateColorAsState(
                            if (shownChip?.error == true) MaterialTheme.colorScheme.onErrorContainer else ink,
                            androidx.compose.animation.core.tween(260),
                            label = "heroChipFg",
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = topChip != null,
                            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
                            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)),
                        ) {
                            if (shownChip != null) {
                            Row(
                                Modifier.clip(CircleShape)
                                    .background(chipBg)
                                    .drawBehind {
                                        // How far the sync is: the chip fills from the left, like a progress pill.
                                        if (syncing && progressTotal > 0) {
                                            drawRect(ink.copy(alpha = 0.32f), size = androidx.compose.ui.geometry.Size(size.width * fill, size.height))
                                        }
                                    }
                                    .then(if (shownChip.action != null) Modifier.clickable { shownChip.action.invoke() } else Modifier)
                                    .height(28.dp)
                                    .padding(start = 8.dp, end = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                // Icon and text change together: one fades into the next while the pill's width glides.
                                androidx.compose.animation.AnimatedContent(
                                    targetState = shownChip.icon to (if (syncing && progressTotal > 0) "" else shownChip.text),
                                    transitionSpec = {
                                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 60)) togetherWith
                                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) using
                                            androidx.compose.animation.SizeTransform(clip = false) { _, _ ->
                                                androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 500f)
                                            }
                                    },
                                    label = "heroChipContent",
                                ) { (chipIcon, chipWord) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                Icon(chipIcon, contentDescription = null, tint = chipFg, modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = if (syncing) spin else 0f })
                                val chipStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum") // digits all the same width
                                Box(contentAlignment = Alignment.Center) {
                                    if (syncing && progressTotal > 0) {
                                        // The chip keeps the width of its longest text ("40 of 40"), so it doesn't resize as the count goes up.
                                        Text(stringResource(R.string.hero_chip_progress, progressTotal, progressTotal), color = Color.Transparent, style = chipStyle, maxLines = 1)
                                    }
                                    Text(if (syncing && progressTotal > 0) shownChip.text else chipWord, color = chipFg, style = chipStyle, maxLines = 1)
                                }
                                }
                                }
                            }
                            }
                        }
                        }
                    }
                    Row(
                        Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val cookieSize by androidx.compose.animation.core.animateDpAsState(
                            if (number.length >= 5 && cookieIcon == null && !loading) 104.dp else 92.dp,
                            androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 400f),
                            label = "heroCookieSize",
                        )
                        Box(Modifier.size(cookieSize).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.matchParentSize()
                                    .graphicsLayer { rotationZ = if (expressive) press.turn else 0f }
                                    .clip(if (expressive) MaterialShapes.Cookie9Sided.toShape() else if (eink) RoundedCornerShape(me.ash.reader.brief.ui.Corner.Inner) else CircleShape)
                                    .background(ink)
                            )
                            // An icon (caught up, no stars) and the number fade into each other.
                            androidx.compose.animation.AnimatedContent(
                                targetState = cookieIcon,
                                contentAlignment = Alignment.Center,
                                transitionSpec = {
                                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) togetherWith
                                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))
                                },
                                label = "heroCookieContent",
                            ) { icon ->
                                if (icon != null) {
                                    Icon(icon, contentDescription = null, tint = container, modifier = Modifier.size(44.dp))
                                } else {
                                if (loading || firstSync) {
                                    androidx.compose.foundation.text.BasicText(
                                        text = "…",
                                        color = { container },
                                        maxLines = 1,
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 40.sp),
                                    )
                                } else {
                                    HeroDigits(count, number, container, cookieSize * 0.62f, roll = !eink)
                                }
                                }
                            }
                        }
                        // "new" turning into "unread" (or the sentence changing) fades over, it doesn't jump.
                        androidx.compose.animation.AnimatedContent(
                            targetState = Triple(big, sentence, name),
                            modifier = Modifier.weight(1f),
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260)) togetherWith
                                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))
                            },
                            label = "heroText",
                        ) { (bigText, sentenceText, nameText) ->
                            Column(Modifier.fillMaxWidth()) {
                                Text(
                                    text = bigText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = GoogleSansWideFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                    ),
                                )
                                if (sentenceText.isNotEmpty()) HeroSentence(sentenceText, nameText, ink, animateBackground && expressive, straight = classic, reveal = { lineDraw.value })
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The count in the cookie, rolling digit by digit: a digit that changes slides up (the count went
 * up) or down and fades into the next, so a sync's small ticks only move the last digit. Columns are
 * counted from the right, so the thousands separators stay put. The size follows the final
 * [number], so nothing resizes while it rolls.
 */
@Composable
private fun HeroDigits(value: Int, number: String, color: Color, available: androidx.compose.ui.unit.Dp, roll: Boolean = true) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val last = remember { androidx.compose.runtime.mutableIntStateOf(value) }
    val up = value >= last.intValue
    androidx.compose.runtime.SideEffect { last.intValue = value }
    val top = when { number.length <= 1 -> 46f; number.length == 2 -> 40f; else -> 34f }
    val em = number.sumOf { (if (it.isDigit()) 0.6 else 0.32) }.toFloat().coerceAtLeast(0.6f)
    val size = minOf(top, available.value / em / fontScaleOf(density)).coerceAtLeast(12f)
    val style =
        MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            fontSize = size.sp,
            lineHeight = size.sp,
            fontFeatureSettings = "tnum",
        )
    if (!roll) { // Lede: E-ink sets the new count at once, no rolling
        androidx.compose.foundation.text.BasicText(text = number, color = { color }, maxLines = 1, softWrap = false, style = style)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        number.forEachIndexed { i, ch ->
            androidx.compose.runtime.key(number.length - i) {
            androidx.compose.animation.AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val d = with(density) { (size * 0.55f).sp.roundToPx() }
                    (androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { if (up) d else -d } +
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200, delayMillis = 60)) togetherWith
                        androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { if (up) -d else d } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) using
                        androidx.compose.animation.SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.snap() }
                },
                label = "heroDigit",
            ) { c ->
                androidx.compose.foundation.text.BasicText(text = c.toString(), color = { color }, maxLines = 1, softWrap = false, style = style)
            }
            }
        }
    }
}

private fun fontScaleOf(density: androidx.compose.ui.unit.Density): Float = density.fontScale.coerceAtLeast(1f)

/** The card's sentence: numbers in bold, and a group's name under a wavy line. */
@Composable
private fun HeroSentence(text: String, name: String?, ink: Color, animate: Boolean = true, straight: Boolean = false, reveal: () -> Float = { 1f }) {
    // The wavy line drifts sideways, one wave per 1.6 s, only while the screen is in front and motion is allowed.
    // It is drawn in a small layer of its own over the text, from a path built once, so the text is not
    // redrawn with it and nothing is allocated per frame.
    val resumed = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        .currentStateFlow.collectAsState().value.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
    val wave = rememberWavePhase(animate && resumed && rememberMotionAllowed(resumed))
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val start = if (name.isNullOrEmpty()) -1 else text.indexOf(name)
    val annotated: AnnotatedString =
        remember(text) {
            buildAnnotatedString {
                var i = 0
                while (i < text.length) {
                    if (text[i].isDigit()) {
                        var j = i
                        while (j < text.length && (text[j].isDigit() || text[j] == ',' || text[j] == '.')) j++
                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(text.substring(i, j)) }
                        i = j
                    } else {
                        append(text[i])
                        i++
                    }
                }
            }
        }
    Box(Modifier.padding(top = 3.dp)) {
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = ink.copy(alpha = 0.8f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout = it },
        )
        if (start >= 0) {
            Spacer(
                Modifier.matchParentSize()
                    .graphicsLayer()
                    .drawWithCache {
                        val l = layout
                        val end = (start + name!!.length).coerceAtMost(text.length)
                        val half = 3.dp.toPx()
                        val amp = 1.6.dp.toPx()
                        val bend = if (me.ash.reader.brief.ui.style.BriefStyle.paper || straight) 0f else amp // Lede: a straight rule in E-ink and Classic
                        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                        // One wavy line under each line of the name: its span, and the wave drawn once from just left of it.
                        class Underline(val from: Float, val to: Float, val y: Float, val path: Path)
                        val lines =
                            if (l == null || end <= start || l.layoutInput.text.length < end) emptyList()
                            else
                                (l.getLineForOffset(start)..l.getLineForOffset(end - 1)).map { line ->
                                    val from = if (line == l.getLineForOffset(start)) l.getHorizontalPosition(start, true) else l.getLineLeft(line)
                                    val to = if (line == l.getLineForOffset(end - 1)) l.getHorizontalPosition(end, true) else l.getLineRight(line)
                                    val y = l.getLineBottom(line) + 1.dp.toPx()
                                    val path =
                                        Path().apply {
                                            var x = from - half * 2
                                            moveTo(x, y)
                                            var up = true
                                            while (x < to + half) {
                                                quadraticTo(x + half / 2, y + if (up) -bend * 2 else bend * 2, x + half, y)
                                                x += half
                                                up = !up
                                            }
                                        }
                                    Underline(from, to, y, path)
                                }
                        onDrawBehind {
                            val shift = wave.value * half * 2
                            for (u in lines) {
                                clipRect(u.from, u.y - amp * 3, u.from + (u.to - u.from) * reveal().coerceIn(0f, 1f), u.y + amp * 3) {
                                    translate(left = shift) { drawPath(u.path, ink.copy(alpha = 0.7f), style = stroke) }
                                }
                            }
                        }
                    }
            )
        }
    }
}

/** The wavy line's phase, 0 to 1 once per 1.6 s while [running]; it stays where it is when not. */
@Composable
private fun rememberWavePhase(running: Boolean): State<Float> {
    val phase = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (true) {
            phase.snapTo(0f)
            phase.animateTo(1f, tween(1600, easing = LinearEasing))
        }
    }
    return phase.asState()
}

/**
 * Whether the card may keep moving: not when the system's animations are switched off or battery saver is on.
 * Looked at again each time the screen comes to the front.
 */
@Composable
private fun rememberMotionAllowed(resumed: Boolean): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(resumed) {
        val scale = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val saving = (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true
        scale > 0f && !saving
    }
}

/**
 * The card's background: three faint Material shapes (a 12-sided cookie top right, a pill bottom left and a
 * rounded square between) turning slowly at their own speeds. Each shape is drawn once and only its
 * layer turns, so the animation costs the main thread nothing (rebuilding paths on every frame
 * kept sheets from opening smoothly).
 */
@Composable
internal fun FaintCookies(animate: Boolean, modifier: Modifier = Modifier) {
    // (toPath is itself @Composable and keeps the path for as long as the shape stays the same)
    val cookie = MaterialShapes.Cookie12Sided.toPath()
    val pill = MaterialShapes.Pill.toPath()
    val square = MaterialShapes.Square.toPath()
    // Turning only while the screen is in front and nothing is opening over it.
    val resumed = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        .currentStateFlow.collectAsState().value.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
    val running = animate && resumed && rememberMotionAllowed(resumed)
    val cookieTurn = rememberSlowTurn(running, 36_000, 1f)
    val pillTurn = rememberSlowTurn(running, 28_000, -1f)
    val squareTurn = rememberSlowTurn(running, 44_000, 1f)
    val dark = me.ash.reader.infrastructure.preference.LocalDarkTheme.current.isDarkTheme()
    val light = Color.White.copy(alpha = if (dark) 0.11f else 0.34f) // lighter than the card, so it needs more on a light card
    val shade = Color.Black.copy(alpha = if (dark) 0.12f else 0.08f)
    Box(modifier) {
        TurningShape(cookie, 0.5f, 0.92f, 0.19f, cookieTurn, light)
        TurningShape(pill, 0.34f, 0.22f, 1f, pillTurn, shade)
        TurningShape(square, 0.19f, 0.65f, 0.97f, squareTurn, light)
    }
}

/** An angle that keeps turning ([direction] 1 or -1, one turn in [millis]) while [running], and stays where it is when not. */
@Composable
private fun rememberTurn(running: Boolean, millis: Int, direction: Float): State<Float> {
    val angle = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(running) {
        while (running) {
            angle.animateTo(angle.value + 360f * direction, tween(millis, easing = LinearEasing))
        }
    }
    return angle.asState()
}

/**
 * Like [rememberTurn] for the card's slow background shapes: it moves in steps of 50 ms (20 a second) instead of on
 * every frame. A turn takes half a minute, so a step is under a degree and the eye can't tell, but the app is
 * woken a third as often (a sixth on a 120 Hz screen).
 */
@Composable
private fun rememberSlowTurn(running: Boolean, millis: Int, direction: Float): State<Float> {
    val angle = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val step = 360f * direction * SLOW_STEP_MS / millis
        while (true) {
            kotlinx.coroutines.delay(SLOW_STEP_MS.toLong())
            angle.floatValue = (angle.floatValue + step) % 360f
        }
    }
    return angle
}

private const val SLOW_STEP_MS = 50

/** [base] at [widthFraction] of the card's width, centred on ([cx], [cy]) (fractions of the card), turning about that centre. */
@Composable
private fun TurningShape(base: Path, widthFraction: Float, cx: Float, cy: Float, turn: State<Float>, color: Color) {
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(cx, cy)
                rotationZ = turn.value
            }
            .drawWithCache {
                val side = size.width * widthFraction
                val path =
                    Path().apply {
                        addPath(base)
                        transform(Matrix().apply { scale(side, side) })
                        val c = getBounds().center
                        translate(Offset(cx * size.width - c.x, cy * size.height - c.y))
                    }
                onDrawBehind { drawPath(path, color) }
            }
    )
}

private class HeroChip(val text: String, val icon: ImageVector, val action: (() -> Unit)?, val error: Boolean = false)

/** Over this many unread the hero card talks about the pile and offers Triage or a tidy-up. */
private const val BACKLOG_OVER = 500

/** Feeds that couldn't update stay on the card this long after the sync (the card's clock moves once a minute). */
private const val FEED_FAILURE_SHOWN_MS = 2 * 60_000L
