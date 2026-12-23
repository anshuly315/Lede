@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.reading

import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import me.ash.reader.brief.ui.adaptive.ledeEdgeRules // Lede

import me.ash.reader.brief.motion.starBurst
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.StarOutline
import me.ash.reader.brief.tour.rememberHasModel
import me.ash.reader.brief.tour.hintText
import me.ash.reader.brief.tour.BriefHints
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import com.kyant.backdrop.backdrops.layerBackdrop
import me.ash.reader.brief.ui.glass.glass
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ExpandCircleDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import me.ash.reader.R
import me.ash.reader.brief.ui.FloatingBarGap

private val PillOrigin = TransformOrigin(.5f, 1f)

/**
 * The reading page's actions: a floating pill like the one on the Unread list (accent colors, fully
 * rounded, a soft shadow), with icons only. From left to right: star, AI summary, next article,
 * read aloud, and full content. Long presses: star marks as read or unread, AI opens the AI
 * settings, next article goes to the previous one, full content opens the browser. It shrinks
 * away while you scroll down and comes back when you scroll up.
 *
 * [isUnread], [isBoldCharacters], [onUnread], [onBoldCharacters] and [onReadAloud] are kept for the
 * callers but no longer have a button here.
 */
@Composable
fun BottomBar(
    isShow: Boolean,
    isUnread: Boolean,
    isStarred: Boolean,
    isNextArticleAvailable: Boolean,
    isPreviousArticleAvailable: Boolean = false,
    isFullContent: Boolean,
    isBoldCharacters: Boolean,
    onUnread: (isUnread: Boolean) -> Unit = {},
    onStarred: (isStarred: Boolean) -> Unit = {},
    onNextArticle: () -> Unit = {},
    /** Long press on next article: the previous one. */
    onPreviousArticle: () -> Unit = {},
    /** Long press on the AI summary button: the AI settings. */
    onOpenAiSettings: () -> Unit = {},
    onFullContent: (isFullContent: Boolean) -> Unit = {},
    /** Long press on the full content button: open the article in the browser. */
    onOpenInBrowser: () -> Unit = {},
    onBoldCharacters: () -> Unit = {},
    onReadAloud: () -> Unit = {},
    onSummarize: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    // Brief You: glass flickers if its bar fades in and out, so with glass on the bar only scales.
    val glass = me.ash.reader.brief.ui.glass.glassActive()
    Box(
        modifier = Modifier.fillMaxSize().zIndex(1f),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Lede: Classic Material 3 has a plain full-width bar at the bottom; Expressive keeps the pill.
        // Beside the list (two panes) every look floats its bar inside the story's pane, like the list's own bar,
        // so no full-width box with an edge on the seam (owner, phone test 9 Dec).
        val edgeBar = me.ash.reader.brief.ui.adaptive.ledeClassicEdgeBar() // Lede
        val classicBar = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic &&
            !me.ash.reader.brief.ui.adaptive.LedeListAlone.twoPanes || edgeBar // Lede (owner, 10 Dec): edge to edge on a phone on its side, and in Classic beside the list too
        me.ash.reader.brief.reading.ArticleButtons.init(androidx.compose.ui.platform.LocalContext.current)
        // Lede (owner, 21 Dec, design round 3, board 7): with only one or two buttons left on, the bar is a small pair in
        // the corner: squared with an ink line in Classic and E-ink, a round pill in Expressive.
        val pair = me.ash.reader.brief.reading.ArticleButtons.barCount in 1..2
        val pairSquare = pair && (classicBar || me.ash.reader.brief.ui.style.BriefStyle.paper)
        val classic = classicBar && !pair
        val ledeEdge = edgeBar && !pair
        AnimatedVisibility(
            visible = isShow && !me.ash.reader.brief.reading.ArticleButtons.barEmpty, // Lede (note 9): no empty bar when every button is switched off
            modifier = if (classic) Modifier else if (pair) Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(bottom = FloatingBarGap, end = 16.dp) else Modifier.navigationBarsPadding().padding(bottom = FloatingBarGap),
            enter =
                scaleIn(
                    transformOrigin = PillOrigin,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + (if (glass) androidx.compose.animation.EnterTransition.None else fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())),
            exit =
                scaleOut(
                    transformOrigin = PillOrigin,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + (if (glass) androidx.compose.animation.ExitTransition.None else fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())),
        ) {
            // Brief You: glass pill when the glass switch is on, the normal accent pill otherwise.
            val content = me.ash.reader.brief.ui.glass.barContentColor()
            // Lede: the bar's height (Bottom bar settings → Article page bar); the buttons grow with it.
            me.ash.reader.brief.ui.style.BriefLook.init(androidx.compose.ui.platform.LocalContext.current)
            val pill = (me.ash.reader.brief.ui.style.BriefLook.readingBar - 8f).coerceAtLeast(36f).dp
            CompositionLocalProvider(LocalPillSize provides pill) {
            me.ash.reader.brief.ui.glass.GlassOrSurface(
                shape = if (classic) androidx.compose.foundation.shape.RoundedCornerShape(0.dp) else if (pairSquare) androidx.compose.foundation.shape.RoundedCornerShape(4.dp) else CircleShape, // Lede: glass needs a corner shape (a rectangle crashed it)
                color = if (classic || pairSquare) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if ((classic || pairSquare) && !glass) MaterialTheme.colorScheme.onSurface else content, // Lede: full-strength icons
                tonalElevation = 3.dp,
                shadowElevation = if (classic || pairSquare) 0.dp else 6.dp,
                overText = true, // Lede: "Stay readable" over the article
                edgeInDark = !classic && !pairSquare, // Lede (owner, 24 Dec): the floating bar keeps an edge at night
            ) {
                Row(
                    modifier = if (ledeEdge) Modifier.fillMaxWidth().ledeEdgeRules(MaterialTheme.colorScheme.outlineVariant, top = me.ash.reader.brief.ui.style.BriefStyle.paper || me.ash.reader.brief.ui.style.BriefStyle.barRules).navigationBarsPadding().height(me.ash.reader.brief.ui.adaptive.LedeEdgeBarHeight) // Lede: one height with the list's bar, the double rule on top
                    else if (classic) Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 4.dp)
                    else (if (pairSquare) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) else Modifier).padding(horizontal = me.ash.reader.brief.ui.style.BriefLook.readingBarPadding.dp, vertical = 4.dp),
                    horizontalArrangement = if (ledeEdge) Arrangement.SpaceEvenly else if (classic) Arrangement.SpaceAround else Arrangement.spacedBy((me.ash.reader.brief.ui.style.BriefLook.readingBarPadding * 0.6f).dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Lede (polish 1, 19 Dec): one icon family: Outlined when off, Filled when on.
                    // Lede (owner, 6 Dec): ‹ Previous · AI · Full article (centre) · Star · Next ›. Read aloud moved to
                    // the top bar, left of Translate.
                    val ab = me.ash.reader.brief.reading.ArticleButtons // Lede (owner, 21 Dec, note 9): each button can be switched off
                    val bPrevious: @Composable () -> Unit = { PillButton(
                        icon = Icons.Outlined.ChevronLeft,
                        description = "Previous article",
                        enabled = isPreviousArticleAvailable,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onPreviousArticle()
                    } }
                    // Lede: like the star, coloured only while it is on: filled blue while this article's
                    // summary is showing.
                    val here = me.ash.reader.brief.ui.LedeGestures.currentArticle
                    val aiOn = here != null && me.ash.reader.brief.ai.SummaryBox.shownFor == here
                    val aiTipContext = androidx.compose.ui.platform.LocalContext.current
                    val bAi: @Composable () -> Unit = { Box {
                    PillButton(
                        enabled = !me.ash.reader.brief.reading.OpenMode.pageNow, // Lede (21 Dec): the site's page has no text for the AI
                        icon = if (aiOn) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                        tint = if (aiOn) barAccent(0xFF1565C0, 0xFF64B5F6) else null,
                        burst = aiOn, // Lede (owner, 9 Dec): a blue sparkle burst as the summary opens, like the star's
                        burstCircle = androidx.compose.ui.graphics.Color(0xFF1565C0),
                        burstSparks = androidx.compose.ui.graphics.Color(0xFF64B5F6),
                        description = stringResource(R.string.ai_summarize),
                        hint = "AI settings",
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenAiSettings()
                        },
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        BriefHints.firstUse(aiTipContext, BriefHints.READING_HOLDS, "hold a bar button for more. The star: read or unread. The page: open in the browser. This one: AI settings.") // Lede (owner, 23 Dec): said on first use
                        onSummarize()
                    }
                    } }
                    val bFullText: @Composable () -> Unit = { PillButton(
                        enabled = !me.ash.reader.brief.reading.OpenMode.pageNow, // Lede (21 Dec): the site's page is already the whole page
                        icon =
                            if (isFullContent) Icons.AutoMirrored.Filled.Article
                            else Icons.AutoMirrored.Outlined.Article,
                        description = stringResource(R.string.parse_full_content),
                        hint = "Opening in browser",
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenInBrowser()
                        },
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onFullContent(!isFullContent)
                    } }
                    val bStar: @Composable () -> Unit = { PillButton(
                        icon = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        // Lede (owner, 21 Dec, B3): gold when starred; otherwise grey once read (the blue edge shows unread).
                        tint = if (isStarred) StarGold else LocalContentColor.current.copy(alpha = 0.6f),
                        burst = isStarred, // Lede (8 Dec motion batch): a star burst when starred
                        unreadEdge = if (me.ash.reader.brief.reading.ArticleButtons.Item.Read in ab.bar) null else isUnread,
                        unreadInk = barAccent(0xFF1565C0, 0xFF64B5F6) ?: LocalContentColor.current,
                        hint = if (isUnread) "Marked as read" else "Marked as unread",
                        description =
                            stringResource(
                                if (isStarred) R.string.mark_as_unstar else R.string.mark_as_starred
                            ),
                        // Long press: mark as read or unread.
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUnread(!isUnread)
                        },
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onStarred(!isStarred)
                    } }
                    val bNext: @Composable () -> Unit = { PillButton(
                        icon = Icons.Outlined.ChevronRight,
                        description = stringResource(R.string.next_article),
                        enabled = isNextArticleAvailable,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onNextArticle()
                    } }
                    // Lede (owner, 21 Dec, article-buttons mock-up): the Arrows and Smart RSS bars. Each button sits in a soft
                    // circle, as Smart RSS draws them; ↑ ↓ tell the reader to change the story up or down.
                    val barContext = androidx.compose.ui.platform.LocalContext.current
                    val bUnread: @Composable () -> Unit = { PillButton(
                        icon = if (isUnread) Icons.Filled.Circle else Icons.Outlined.Circle,
                        tint = if (isUnread) barAccent(0xFF1565C0, 0xFF64B5F6) else null,
                        description = if (isUnread) "Mark as read" else "Mark as unread",
                        hint = if (isUnread) "Marked as read" else "Marked as unread",
                        iconSize = if (isUnread) 16.dp else 22.dp,
                        tellOnTap = if (!ab.words) { { ab.tellUnread(barContext) } } else null,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onUnread(!isUnread)
                    } }
                    val style = ab.barStyle
                    val wide = ledeEdge || classic
                    // Lede (owner, 21 Dec, bar-button-picker mock-ups): the bar shows the buttons chosen for its style, in
                    // their order. ‹ › change the story sideways, ↑ ↓ up or down (ArticleButtons.verticalChange).
                    val actions = me.ash.reader.brief.reading.ArticleActions
                    androidx.compose.runtime.SideEffect {
                        actions.summarize = onSummarize; actions.star = { onStarred(!isStarred) }; actions.unread = { onUnread(!isUnread) }
                        actions.fullText = { onFullContent(!isFullContent) }
                        actions.isStarred = isStarred; actions.isUnread = isUnread; actions.isFull = isFullContent
                    }
                    @Composable fun simple(item: me.ash.reader.brief.reading.ArticleButtons.Item, enabled: Boolean = true, hint: String? = null, run: () -> Unit) = PillButton(
                        icon = item.icon(),
                        nudge = when (item.name) {
                            "Up" -> androidx.compose.ui.geometry.Offset(0f, -1f)
                            "Down" -> androidx.compose.ui.geometry.Offset(0f, 1f)
                            "Back" -> androidx.compose.ui.geometry.Offset(-1f, 0f)
                            "Forward" -> androidx.compose.ui.geometry.Offset(1f, 0f)
                            else -> null
                        },
                        description = item.label.trimStart('‹', '›', '↑', '↓', ' '),
                        enabled = enabled,
                        hint = hint,
                        tellOnTap = if (hint != null) { { true } } else null,
                    ) { haptic.performHapticFeedback(HapticFeedbackType.ContextClick); run() }
                    @Composable fun go(item: me.ash.reader.brief.reading.ArticleButtons.Item) {
                        val next = item.name == "Forward" || item.name == "Down"
                        val vertical = item.name == "Up" || item.name == "Down"
                        simple(item, enabled = if (next) isNextArticleAvailable else isPreviousArticleAvailable) {
                            me.ash.reader.brief.reading.ArticleButtons.verticalChange = vertical
                            if (next) onNextArticle() else onPreviousArticle()
                        }
                    }
                    @Composable fun one(item: me.ash.reader.brief.reading.ArticleButtons.Item) {
                        when (item.name) {
                            "Read" -> bUnread()
                            "Star" -> bStar()
                            "Ai" -> bAi()
                            "FullText" -> bFullText()
                            "Share" -> simple(item, enabled = actions.share != null) { actions.share?.invoke() }
                            "ReadAloud" -> simple(item) { onReadAloud() }
                            "Translate" -> simple(item, enabled = actions.translate != null) { actions.translate?.invoke() }
                            "Browser" -> simple(item) { onOpenInBrowser() }
                            "CopyLink" -> simple(item, enabled = actions.copyLink != null, hint = "Link copied") { actions.copyLink?.invoke() }
                            "Picture" -> simple(item, enabled = actions.picture != null) { actions.picture?.invoke() }
                            "ReadingSettings" -> simple(item) { actions.readingSettings?.invoke() }
                            else -> go(item)
                        }
                    }
                    // Lede (owner, 21 Dec): only the arrows get a circle (not in Sideways); words only when switched on.
                    val ring = style != me.ash.reader.brief.reading.ArticleButtons.BarStyle.Sideways
                    val words = ab.words
                    @Composable fun word(text: String) = Text(text, style = MaterialTheme.typography.labelSmall, color = LocalContentColor.current.copy(alpha = 0.8f), maxLines = 1)
                    @Composable fun joined(item: me.ash.reader.brief.reading.ArticleButtons.Item, edgeGap: Boolean) {
                        val side = item.name == "SidePair"
                        val first = if (side) me.ash.reader.brief.reading.ArticleButtons.Item.Back else me.ash.reader.brief.reading.ArticleButtons.Item.Up
                        val second = if (side) me.ash.reader.brief.reading.ArticleButtons.Item.Forward else me.ash.reader.brief.reading.ArticleButtons.Item.Down
                        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(end = if (edgeGap) 12.dp else 0.dp)) {
                            Row(
                                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(50))
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                // Lede (owner, 21 Dec): each half narrower than a lone button, so the pair takes less of the bar.
                                // 23 Dec ("the one with combined arrows can be a bit wider"): room at its ends and between the two
                                // arrows, so the pair is about 12 dp wider and no taller.
                                val half = LocalPillSize.current * 0.8f
                                androidx.compose.runtime.CompositionLocalProvider(LocalRing provides false, LocalPillSize provides half) { go(first); go(second) }
                            }
                            if (words) Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.width(LocalPillSize.current * 1.85f)) { word("Prev"); word("Next") }
                        }
                    }
                    run {
                        val list = ab.bar
                        // Lede (owner, 21 Dec): the buttons spread evenly along the bar; a pair no longer pushes the rest aside.
                        list.forEachIndexed { _, item ->
                            androidx.compose.runtime.key(item) {
                              androidx.compose.runtime.CompositionLocalProvider(LocalRing provides (ring && item.nav && !item.pair)) {
                                if (item.pair) joined(item, edgeGap = false)
                                else if (words) androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    one(item)
                                    word(when (item.name) { "Read" -> if (isUnread) "Unread" else "Read"; "Star" -> if (isStarred) "Starred" else "Star"; else -> item.word })
                                } else one(item)
                              }
                            }
                        }
                    }
                }
            }
            } // Lede: LocalPillSize
        }
    }
}

/** Lede: the size of each button in the article bar (from the bar's height setting). */
private val LocalPillSize = androidx.compose.runtime.compositionLocalOf { 48.dp }

/** Lede (owner, 23 Dec): how much of a button the ring around an arrow takes. */
private const val RING_PART = 0.75f

/** Lede (owner, 21 Dec): a soft circle behind each button (the Arrows and Smart RSS bars, as Smart RSS draws them). */
private val LocalRing = androidx.compose.runtime.compositionLocalOf { false }

/**
 * Lede: a button's own colour in the article bar (a darker shade on a light bar, a lighter one on a
 * dark bar); null on e-ink, where everything stays ink.
 */
@Composable
private fun barAccent(light: Long, dark: Long): androidx.compose.ui.graphics.Color? {
    if (me.ash.reader.brief.ui.style.BriefStyle.paper) return null
    val darkBar = LocalContentColor.current.luminance() > 0.5f
    return androidx.compose.ui.graphics.Color(if (darkBar) dark else light)
}

/** Lede: whether [ink] can be told from [ground] (3:1, the least for an icon). */
private fun standsOut(ink: androidx.compose.ui.graphics.Color, ground: androidx.compose.ui.graphics.Color): Boolean {
    val a = ink.luminance() + 0.05f
    val b = ground.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b) >= 3f
}

/** Lede: the colour of a starred article's star. */
val StarGold = me.ash.reader.brief.ui.LedeBrand.StarGold

/**
 * One icon in the bar: no label, the bar's content colour, dimmed when it can't be used. Lede: a
 * long press does the button's second job and shows a small label saying what happened ([hint]);
 * a button without a second job shows its own name.
 */
@Composable
private fun PillButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    tint: androidx.compose.ui.graphics.Color? = null,
    hint: String? = null,
    burstCircle: androidx.compose.ui.graphics.Color = StarGold,
    burstSparks: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFFF25200),
    /** Lede: the icon turns and breathes while its job runs (the AI writing). */
    working: Boolean = false,
    /** Lede (8 Dec motion batch): bursts like DOFavoriteButton when this turns true (the star). */
    burst: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    /** Lede (owner, 23 Dec): left unset, the icon is drawn so that its ink is the same size as every other button's ([barIconSize]). */
    iconSize: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    /** Lede (round 8 review): asked on each tap; true shows [hint] after the tap too (a button with no word). */
    tellOnTap: (() -> Boolean)? = null,
    /** Lede (owner, 21 Dec): an arrow's direction (x, y in -1..1); a tap nudges the icon that way and back. */
    nudge: androidx.compose.ui.geometry.Offset? = null,
    /** Lede (owner, 21 Dec, star mock-up B3): the story is unread: a blue outline drawn over the icon, filling up from the bottom. */
    unreadEdge: Boolean? = null,
    unreadInk: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color(0xFF2D6BE0),
    onClick: () -> Unit,
) {
    val edgeFill by androidx.compose.animation.core.animateFloatAsState(
        if (unreadEdge == true) 1f else 0f,
        if (me.ash.reader.brief.motion.TabMarks.still) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "unreadEdge",
    )
    val ring = LocalRing.current
    val iconBox = if (iconSize == androidx.compose.ui.unit.Dp.Unspecified) barIconSize(icon) else iconSize
    val push = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val expressiveMotion = !me.ash.reader.brief.ui.plainTitles // Expressive; Classic and E-ink are the plain looks
    val ringInk = LocalContentColor.current
    val pushScope = androidx.compose.runtime.rememberCoroutineScope()
    val paperRing = me.ash.reader.brief.ui.style.BriefStyle.paper
    val ringColor = if (paperRing) MaterialTheme.colorScheme.onSurface else ringInk.copy(alpha = 0.6f)
    var label by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(label) {
        if (label != null) { kotlinx.coroutines.delay(1400); label = null }
    }
    Box(
        modifier =
            Modifier.size(LocalPillSize.current)
                .clip(CircleShape)
                // Lede (owner, 21 Dec): a solid ring, not a tinted disc. 23 Dec ("also the circle around the arrow"): the ring
                // is three quarters of the button (36 dp in the usual bar, it was 40), so it sits nearer the size of the icons
                // beside it; it is only drawn, so the whole button still answers a tap.
                .then(if (ring) Modifier.drawBehind {
                    val w = (if (paperRing) 1.dp else 1.5.dp).toPx()
                    drawCircle(ringColor, radius = size.minDimension * RING_PART / 2f - w / 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                } else Modifier)
                // Lede (owner, 21 Dec: "apply default animations appropriately"): in Expressive the ring also fills
                // for a moment as the arrow is tapped; Classic only nudges, quietly; E-ink stays still.
                .then(if (ring && nudge != null && expressiveMotion) Modifier.drawBehind { drawCircle(ringInk.copy(alpha = 0.22f * push.value.coerceIn(0f, 1f)), radius = size.minDimension * RING_PART / 2f) } else Modifier)
                .combinedClickable(
                    enabled = true,
                    role = Role.Button,
                    onClickLabel = description,
                    onLongClick = {
                        if (onLongClick != null) { onLongClick(); label = hint ?: description }
                        else label = description
                    },
                    onClick = {
                        if (enabled) {
                            if (nudge != null && !me.ash.reader.brief.motion.TabMarks.still && !me.ash.reader.brief.ui.style.BriefStyle.paper) pushScope.launch {
                                push.animateTo(1f, androidx.compose.animation.core.tween(90))
                                if (expressiveMotion) push.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 600f))
                                else push.animateTo(0f, androidx.compose.animation.core.tween(140))
                            }
                            onClick(); if (tellOnTap?.invoke() == true) label = hint ?: description
                        }
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            modifier = Modifier.size(iconBox)
                .then(if (nudge != null) Modifier.graphicsLayer { val far = (if (expressiveMotion) 5.dp else 3.dp).toPx(); translationX = nudge.x * push.value * far; translationY = nudge.y * push.value * far } else Modifier)
                .then(if (working) workingMotion() else Modifier)
                .then(if (burst != null) Modifier.starBurst(burst, circle = burstCircle, sparks = burstSparks) else Modifier),
            tint = tint ?: if (enabled) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f),
        )
        if (unreadEdge != null && edgeFill > 0f) Icon(
            Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = unreadInk,
            modifier = Modifier.size(iconBox).drawWithContent {
                val top = size.height * (1f - edgeFill)
                clipRect(top = top) { this@drawWithContent.drawContent() }
            },
        )
        label?.let { HintLabel(it) }
    }
}

/** Lede: a slow turn and a breath, for an icon whose job is running. */
@Composable
private fun workingMotion(): Modifier {
    val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "working")
    val turn by spin.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1800, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    val breathe by spin.animateFloat(0.82f, 1.12f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "breathe")
    return Modifier.graphicsLayer { rotationZ = turn; scaleX = breathe; scaleY = breathe }
}

/** A small dark label just above a button, for a moment (like a tooltip). */
@Composable
private fun HintLabel(text: String) {
    androidx.compose.ui.window.Popup(
        alignment = Alignment.TopCenter,
        offset = androidx.compose.ui.unit.IntOffset(0, -150),
    ) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Badge), // Lede (polish 2): the style's corner (square in E-ink)
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            androidx.compose.material3.Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}

/**
 * Lede: a sample of the article page's bar for Bottom bar settings, drawn at the height the slider
 * picks, over a few lines of sample text, with the same glass or plain look as the real one.
 */
@Composable
fun ArticleBarPreview(modifier: Modifier = Modifier, short: Boolean = false) {
    me.ash.reader.brief.ui.style.BriefLook.init(androidx.compose.ui.platform.LocalContext.current)
    me.ash.reader.brief.ui.glass.BriefGlass.init(androidx.compose.ui.platform.LocalContext.current)
    val classic = me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val useGlass = me.ash.reader.brief.ui.glass.glassActive() && me.ash.reader.brief.ui.glass.BriefGlass.readingGlass
    val pill = (me.ash.reader.brief.ui.style.BriefLook.readingBar - 8f).coerceAtLeast(36f).dp
    val backdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop()
    val scheme = MaterialTheme.colorScheme
    val shape = if (classic) androidx.compose.foundation.shape.RoundedCornerShape(0.dp) else CircleShape
    val content = if (useGlass) scheme.onSurface else if (classic) scheme.onSurfaceVariant else scheme.onPrimaryContainer
    Box(
        modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card))
            .background(scheme.surface),
    ) {
        // Sample article text behind the bar, so the glass has something to bend.
        androidx.compose.foundation.layout.Column(
            Modifier.matchParentSize()
                .then(if (useGlass) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(scheme.surface)
                .padding(16.dp),
        ) {
            androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_sample_article), style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            androidx.compose.material3.Text(
                if (short) "Tap the buttons below to try them." else
                "The bar below is drawn at the height you pick. Its buttons grow and shrink with it, so you can " +
                    "see how much of the page it covers before you open an article.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = if (short) 1 else Int.MAX_VALUE,
            )
        }
        Box(
            Modifier.fillMaxWidth().padding(top = if (short) 62.dp else 96.dp, bottom = if (classic) 0.dp else 12.dp), // Lede: short when pinned, the text clear of the bar
            contentAlignment = Alignment.Center,
        ) {
            val surface = if (useGlass) Modifier.glass(backdrop, shape, overText = true)
            else Modifier.clip(shape).background(if (classic) scheme.surfaceContainer else scheme.primaryContainer)
                .then(if (!classic && scheme.surface.luminance() < 0.5f) Modifier.border(1.dp, scheme.onSurface.copy(alpha = 0.16f), shape) else Modifier) // Lede (owner, 24 Dec): as the real bar at night
            CompositionLocalProvider(LocalPillSize provides pill, LocalContentColor provides content) {
                Row(
                    modifier = (if (classic) Modifier.fillMaxWidth() else Modifier).then(surface)
                        .padding(horizontal = if (classic) 0.dp else me.ash.reader.brief.ui.style.BriefLook.readingBarPadding.dp, vertical = 4.dp),
                    horizontalArrangement = if (classic) Arrangement.SpaceAround else Arrangement.spacedBy((me.ash.reader.brief.ui.style.BriefLook.readingBarPadding * 0.6f).dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Lede (owner, 21 Dec): the sample follows the bar style picked below (Arrows, Smart RSS or Sideways).
                    val style = me.ash.reader.brief.reading.ArticleButtons.barStyle
                    val S = me.ash.reader.brief.reading.ArticleButtons.BarStyle.Sideways
                    // Lede (owner, 21 Dec): the sample answers taps like the real bar: a press that springs back, and the
                    // read, star, AI and full-text buttons turning filled and back.
                    @Composable fun dot(icon: ImageVector, word: String? = null, ring: Boolean = false, onIcon: ImageVector? = null, offTint: androidx.compose.ui.graphics.Color? = null, onTint: androidx.compose.ui.graphics.Color? = null) {
                        var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                        val press = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
                        val tapScope = androidx.compose.runtime.rememberCoroutineScope()
                        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(LocalPillSize.current).then(if (style != S && ring) Modifier.padding(LocalPillSize.current * (1f - RING_PART) / 2f).clip(CircleShape).border(1.5.dp, content.copy(alpha = 0.6f), CircleShape) else Modifier)
                                    .graphicsLayer { scaleX = press.value; scaleY = press.value }
                                    .clip(CircleShape)
                                    .clickable {
                                        if (onIcon != null) on = !on
                                        tapScope.launch {
                                            press.snapTo(0.8f)
                                            press.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 500f))
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.animation.Crossfade(on && onIcon != null, label = "sampleIcon") { filled ->
                                    Icon(if (filled && onIcon != null) onIcon else icon, contentDescription = null, tint = (if (filled) onTint else offTint) ?: content, modifier = Modifier.size(barIconSize(icon)))
                                }
                            }
                            if (word != null) Text(word, style = MaterialTheme.typography.labelSmall, color = content)
                        }
                    }
                    // Lede (bar-button-picker): the buttons chosen for this style, in their order.
                    val words = me.ash.reader.brief.reading.ArticleButtons.words
                    // Lede (owner, 21 Dec, bar-arrange): hold a button and drag it sideways to move it along the bar.
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { (LocalPillSize.current + 8.dp).toPx() }
                    me.ash.reader.brief.reading.ArticleButtons.bar.forEach { item -> androidx.compose.runtime.key(item) {
                        var dx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                        var held by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                        Box(Modifier
                            .graphicsLayer { translationX = dx; val s = if (held) 1.15f else 1f; scaleX = s; scaleY = s }
                            .pointerInput(item, style) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { held = true; dx = 0f },
                                    onDragEnd = { held = false; dx = 0f },
                                    onDragCancel = { held = false; dx = 0f },
                                ) { change, drag ->
                                    change.consume()
                                    dx += drag.x
                                    val at = me.ash.reader.brief.reading.ArticleButtons.bar.indexOf(item)
                                    if (dx > stepPx) { me.ash.reader.brief.reading.ArticleButtons.shift(ctx, style, at, 1); dx -= stepPx }
                                    else if (dx < -stepPx) { me.ash.reader.brief.reading.ArticleButtons.shift(ctx, style, at, -1); dx += stepPx }
                                }
                            }) {
                        if (item.pair) androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).border(1.dp, scheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                // Lede (owner, 23 Dec): the sample pair is the real one's size (it was narrower, with smaller arrows).
                                val halves = if (item.name == "SidePair") listOf(me.ash.reader.brief.reading.ArticleButtons.Item.Back, me.ash.reader.brief.reading.ArticleButtons.Item.Forward) else listOf(me.ash.reader.brief.reading.ArticleButtons.Item.Up, me.ash.reader.brief.reading.ArticleButtons.Item.Down)
                                halves.forEach { h -> Box(Modifier.size(LocalPillSize.current * 0.8f), contentAlignment = Alignment.Center) { Icon(h.icon(), contentDescription = null, tint = content, modifier = Modifier.size(barIconSize(h.icon()))) } }
                            }
                            if (words) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_prev_next), style = MaterialTheme.typography.labelSmall, color = content)
                        } else dot(item.icon(), if (words) item.word else null, ring = item.nav, onIcon = when (item.name) {
                            "Read" -> Icons.Filled.Circle
                            "Star" -> Icons.Filled.Star
                            "Ai" -> Icons.Filled.AutoAwesome
                            "FullText" -> Icons.AutoMirrored.Filled.Article
                            else -> null
                        },
                            // Lede (star mock-up B3): the sample story is unread, so its star is blue; starred, gold.
                            // Lede (owner, 24 Dec: "go ahead"): on Expressive's blue bar at night the blue star could hardly be seen;
                            // where the blue does not stand out from the bar, the star takes the bar's own ink.
                            offTint = if (item.name == "Star") barAccent(0xFF1565C0, 0xFF64B5F6)?.takeIf { useGlass || standsOut(it, if (classic) scheme.surfaceContainer else scheme.primaryContainer) } else null,
                            onTint = if (item.name == "Star") StarGold else null,
                        )
                        }
                    } }
                }
            }
        }
    }
}
