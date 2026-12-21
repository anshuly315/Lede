@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package me.ash.reader.brief.reading

import androidx.compose.foundation.border
import me.ash.reader.brief.ui.adaptive.ledeEdgeRules // Lede

import me.ash.reader.brief.motion.starBurst
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.StarOutline
import me.ash.reader.brief.tour.rememberHasModel
import me.ash.reader.brief.tour.hintText
import me.ash.reader.brief.tour.BriefHints
import me.ash.reader.brief.tour.BriefHint
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.widthIn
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
                    val bAi: @Composable () -> Unit = { Box {
                    PillButton(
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
                        onSummarize()
                    }
                    // The first article with the AI ready: what this button does (once).
                    BriefHint(
                        key = BriefHints.READING_AI,
                        text = hintText(stringResource(R.string.hint_reading_ai_bold), stringResource(R.string.hint_reading_ai)),
                        enabled = rememberHasModel(),
                    )
                    // Lede (owner, 21 Dec, note 12): the bar's long presses, once.
                    BriefHint(
                        key = BriefHints.READING_HOLDS,
                        text = hintText("Hold a button for more.", " The star: mark read or unread. The page: open in the browser. This one: AI settings."),
                        order = 1,
                    )
                    } }
                    val bFullText: @Composable () -> Unit = { PillButton(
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
                        tint = if (isStarred) StarGold else null, // Lede: a gold star
                        burst = isStarred, // Lede (8 Dec motion batch): a star burst when starred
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
                    val bUnread: @Composable () -> Unit = { PillButton(
                        icon = if (isUnread) Icons.Filled.Circle else Icons.Outlined.Circle,
                        tint = if (isUnread) barAccent(0xFF1565C0, 0xFF64B5F6) else null,
                        description = if (isUnread) "Mark as read" else "Mark as unread",
                        hint = if (isUnread) "Marked as read" else "Marked as unread",
                        iconSize = if (isUnread) 16.dp else 22.dp,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onUnread(!isUnread)
                    } }
                    val style = ab.barStyle
                    val wide = ledeEdge || classic
                    if (style != me.ash.reader.brief.reading.ArticleButtons.BarStyle.Sideways) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalRing provides true) {
                            val words = style == me.ash.reader.brief.reading.ArticleButtons.BarStyle.SmartRss
                            @Composable fun item(b: me.ash.reader.brief.reading.ArticleButtons.Button, word: String, content: @Composable () -> Unit) {
                                if (!ab.on(b)) return
                                if (!words) { content(); return }
                                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    content()
                                    Text(word, style = MaterialTheme.typography.labelSmall, color = LocalContentColor.current.copy(alpha = 0.8f), maxLines = 1)
                                }
                            }
                            item(me.ash.reader.brief.reading.ArticleButtons.Button.Unread, if (isUnread) "Unread" else "Read") { bUnread() }
                            item(me.ash.reader.brief.reading.ArticleButtons.Button.Star, if (isStarred) "Starred" else "Star") { bStar() }
                            item(me.ash.reader.brief.reading.ArticleButtons.Button.Ai, "AI") { bAi() }
                            item(me.ash.reader.brief.reading.ArticleButtons.Button.FullText, "Full text") { bFullText() }
                            if (words) item(me.ash.reader.brief.reading.ArticleButtons.Button.Next, "Next") { bNext() }
                            else if (ab.on(me.ash.reader.brief.reading.ArticleButtons.Button.Previous) || ab.on(me.ash.reader.brief.reading.ArticleButtons.Button.Next)) {
                                if (wide) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) else androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                                // ↑ ↓ joined as one pair.
                                Row(
                                    Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(50)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    androidx.compose.runtime.CompositionLocalProvider(LocalRing provides false) {
                                        if (ab.on(me.ash.reader.brief.reading.ArticleButtons.Button.Previous)) PillButton(
                                            icon = Icons.Outlined.KeyboardArrowUp,
                                            description = "Previous article",
                                            enabled = isPreviousArticleAvailable,
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            me.ash.reader.brief.reading.ArticleButtons.verticalChange = true
                                            onPreviousArticle()
                                        }
                                        if (ab.on(me.ash.reader.brief.reading.ArticleButtons.Button.Next)) PillButton(
                                            icon = Icons.Outlined.KeyboardArrowDown,
                                            description = stringResource(R.string.next_article),
                                            enabled = isNextArticleAvailable,
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            me.ash.reader.brief.reading.ArticleButtons.verticalChange = true
                                            onNextArticle()
                                        }
                                    }
                                }
                                if (wide) androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                            }
                        }
                    } else
                    // Lede (owner, 21 Dec, board 4): drawn in the order set on Bar & buttons.
                    ab.barOrder.forEach { b ->
                        if (ab.on(b)) androidx.compose.runtime.key(b) {
                            when (b) {
                                me.ash.reader.brief.reading.ArticleButtons.Button.Previous -> bPrevious()
                                me.ash.reader.brief.reading.ArticleButtons.Button.Ai -> bAi()
                                me.ash.reader.brief.reading.ArticleButtons.Button.FullText -> bFullText()
                                me.ash.reader.brief.reading.ArticleButtons.Button.Star -> bStar()
                                me.ash.reader.brief.reading.ArticleButtons.Button.Next -> bNext()
                                else -> {}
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
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    onClick: () -> Unit,
) {
    val ring = LocalRing.current
    val paperRing = me.ash.reader.brief.ui.style.BriefStyle.paper
    var label by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(label) {
        if (label != null) { kotlinx.coroutines.delay(1400); label = null }
    }
    Box(
        modifier =
            Modifier.size(LocalPillSize.current)
                .then(if (ring) Modifier.padding(4.dp) else Modifier)
                .clip(CircleShape)
                .then(
                    if (!ring) Modifier
                    else if (paperRing) Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    else Modifier.background(LocalContentColor.current.copy(alpha = 0.08f), CircleShape)
                )
                .combinedClickable(
                    enabled = true,
                    role = Role.Button,
                    onClickLabel = description,
                    onLongClick = {
                        if (onLongClick != null) { onLongClick(); label = hint ?: description }
                        else label = description
                    },
                    onClick = { if (enabled) onClick() },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            modifier = Modifier.size(iconSize).then(if (working) workingMotion() else Modifier)
                .then(if (burst != null) Modifier.starBurst(burst, circle = burstCircle, sparks = burstSparks) else Modifier),
            tint = tint ?: if (enabled) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f),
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
fun ArticleBarPreview(modifier: Modifier = Modifier) {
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
            androidx.compose.material3.Text("Sample article", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            androidx.compose.material3.Text(
                "The bar below is drawn at the height you pick. Its buttons grow and shrink with it, so you can " +
                    "see how much of the page it covers before you open an article.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier.fillMaxWidth().padding(top = 96.dp, bottom = if (classic) 0.dp else 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val surface = if (useGlass) Modifier.glass(backdrop, shape, overText = true)
            else Modifier.clip(shape).background(if (classic) scheme.surfaceContainer else scheme.primaryContainer)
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
                    @Composable fun dot(icon: ImageVector, word: String? = null) {
                        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(LocalPillSize.current).then(if (style != S) Modifier.padding(4.dp).clip(CircleShape).background(content.copy(alpha = 0.08f)) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) { Icon(icon, contentDescription = null, tint = content) }
                            if (word != null) Text(word, style = MaterialTheme.typography.labelSmall, color = content)
                        }
                    }
                    when (style) {
                        S -> listOf(Icons.Outlined.ChevronLeft, Icons.Outlined.AutoAwesome, Icons.AutoMirrored.Outlined.Article, Icons.Outlined.StarOutline, Icons.Outlined.ChevronRight).forEach { dot(it) }
                        me.ash.reader.brief.reading.ArticleButtons.BarStyle.SmartRss -> {
                            dot(Icons.Outlined.Circle, "Read"); dot(Icons.Outlined.StarOutline, "Star"); dot(Icons.Outlined.AutoAwesome, "AI")
                            dot(Icons.AutoMirrored.Outlined.Article, "Full text"); dot(Icons.Outlined.ChevronRight, "Next")
                        }
                        else -> {
                            dot(Icons.Outlined.Circle); dot(Icons.Outlined.StarOutline); dot(Icons.Outlined.AutoAwesome); dot(Icons.AutoMirrored.Outlined.Article)
                            Row(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).border(1.dp, scheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(50))) {
                                Box(Modifier.size(LocalPillSize.current), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.KeyboardArrowUp, null, tint = content) }
                                Box(Modifier.size(LocalPillSize.current), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.KeyboardArrowDown, null, tint = content) }
                            }
                        }
                    }
                }
            }
        }
    }
}
