package me.ash.reader.brief.looks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import me.ash.reader.brief.brand.LedeWordmark
import kotlin.math.abs
import androidx.compose.animation.core.Animatable
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics

/** The styles in the order Pick your style shows them. */
internal val PICK_ORDER = listOf(StartStyle.Eink, StartStyle.Expressive, StartStyle.Classic)

/** Where Pick your style's pieces are (window px), for the Night opening's hand-over and the card's growth into Welcome. */
internal class PickerPlaces {
    var mark: Rect? = null
    var shape: Pair<Offset, Float>? = null
    var card: Rect? = null
}

/**
 * Lede (startup v2, owner 14 Dec): Pick your style. Swipeable previews (each exactly the Welcome page it opens
 * into), a three-way switch in step with the swipe, "Use <style>" and Skip (Expressive). One shape behind the cards
 * morphs between the styles (a still ruled page, the turning cookie, a calm breathing circle); the page's corners,
 * title face and button follow the style shown. [intro] (0..1) is the Night opening's hand-over: the chrome fades
 * in as the art dissolves into the shape and the wordmark glides onto [places].mark; [markShown] hides this page's
 * own wordmark until it has landed. [places] notes where the pieces are.
 */
@Composable
internal fun StylePicker(
    onUse: (StartStyle) -> Unit,
    onSkip: () -> Unit,
    places: PickerPlaces = remember { PickerPlaces() },
    intro: () -> Float = { 1f },
    markShown: Boolean = true,
) = StartupScale { StylePickerPage(onUse, onSkip, places, intro, markShown) }

@Composable
private fun StylePickerPage(onUse: (StartStyle) -> Unit, onSkip: () -> Unit, places: PickerPlaces, intro: () -> Float, markShown: Boolean) {
    val pager = rememberPagerState(initialPage = PICK_ORDER.indexOf(StartStyle.Expressive)) { PICK_ORDER.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val dark = startupDark()
    val selected = PICK_ORDER[pager.currentPage.coerceIn(0, PICK_ORDER.lastIndex)]
    val which = { (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 2f) }
    // Lede (owner, 23 Dec): the shape behind the cards trails the swipe on a soft spring, so it changes form smoothly
    // even when a tap sends the cards across quickly.
    val shapeAt = remember { Animatable(which()) }
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { which() }.collectLatest {
            shapeAt.animateTo(it, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 55f))
        }
    }
    // The shape's own slow clock (still for E-ink, which is the only one shown still anyway).
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (LedeMotion.factor <= 0f) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.floatValue = (it - start).toFloat() }
    }
    val chrome = { fadeInOf(intro()) }
    // Lede (owner, 24 Dec: "build the startup changes"): the heading sits where the opening's wordmark travels through
    // on its way to the top, and it used to fade in from the half-way point, so for a moment the two lay over each
    // other. It now waits until the wordmark has passed (about 0.8 of the hand-over) and arrives after it.
    val heading = { seg(intro(), .8f, 1f) }
    // The picker's own colours: light, or the Night opening's navy at night (the wordmark stays light on it).
    StartupTheme(StartStyle.Classic, dark) {
        // Lede (owner, 22 Dec, as the approved mock-up): the page, its text and the phone's frame take the colours of
        // the style shown: paper and ink for E-ink, soft lilac for Expressive, cool white and navy for Classic.
        val ink by animateColorAsState(selected.pickerInk(dark), tween(320), label = "pickerInk")
        val muted = ink.copy(alpha = .75f)
        LookSystemBars(!dark)
        Box(
            Modifier.fillMaxSize().drawBehind {
                val w = which()
                drawRect(pageTint(w, dark))
                if (!dark) drawExpressivePatches(false, 1f - abs(w - 1f).coerceIn(0f, 1f))
            },
        ) {
            Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.padding(top = 6.dp).onGloballyPositioned { places.mark = it.boundsInWindow() }.graphicsLayer { alpha = if (markShown) 1f else 0f }) {
                    LedeWordmark(52.dp, swish = true, showTag = false)
                }
                Column(Modifier.graphicsLayer { alpha = heading(); translationY = (1f - heading()) * 14.dp.toPx() }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_pick_your_style), style = selected.titleStyle(if (selected == StartStyle.Expressive) 29f else 30f).copy(fontWeight = if (selected == StartStyle.Expressive) FontWeight.Bold else FontWeight.SemiBold), color = ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp))
                    Text(
                        "The whole app follows it. Change it any time in Colour & style.",
                        style = SansBody.copy(fontSize = 13.5.sp, lineHeight = 19.sp), color = muted, textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp).padding(top = 8.dp, start = 24.dp, end = 24.dp),
                    )
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp)) {
                    val cardW = minOf(maxHeight * (360f / 780f), maxWidth * .62f)
                    val cardH = cardW * (780f / 360f)
                    // The one shape behind the cards (the mock-up's 150 on a 360 wide page).
                    val cardHalf = with(LocalDensity.current) { cardH.toPx() } / 2f
                    Canvas(
                        Modifier.fillMaxSize().onGloballyPositioned {
                            val o = it.positionInWindow()
                            places.shape = Offset(o.x + it.size.width / 2f, o.y + it.size.height / 2f) to minOf(it.size.width * (150f / 360f), it.size.height * .43f)
                        }.graphicsLayer { alpha = eIO(seg(intro(), .3f, 1f)) },
                    ) {
                        drawPickerShape(Offset(size.width / 2f, size.height / 2f), minOf(size.width * (150f / 360f), size.height * .43f), shapeAt.value.coerceIn(0f, 2f), clock.floatValue, dark, cardHalf)
                    }
                    HorizontalPager(
                        state = pager,
                        contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = chrome(); translationY = (1f - chrome()) * 14.dp.toPx() },
                        verticalAlignment = Alignment.CenterVertically,
                    ) { i ->
                        val s = PICK_ORDER[i]
                        // Each preview is a small phone: a frame in the style's own button colour (thickest on the
                        // one in front), corners that follow the style shown, and a soft shadow under it.
                        Box(
                            Modifier.width(cardW).height(cardH)
                                .graphicsLayer {
                                    val off = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                    val k = 1f - .14f * off
                                    scaleX = k; scaleY = k
                                    alpha = 1f - .3f * off
                                    shadowElevation = (14f - 8f * off).dp.toPx()
                                    shape = RoundedCornerShape(cardCorner(which()).dp.toPx())
                                    clip = true
                                }
                                .then(if (i == pager.currentPage) Modifier.onGloballyPositioned { places.card = it.boundsInWindow() } else Modifier)
                                .drawWithContent {
                                    drawContent()
                                    val off = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                    val wpx = (1.5f + 1.5f * (1f - off)).dp.toPx()
                                    val r = (cardCorner(which()).dp.toPx() - wpx / 2f).coerceAtLeast(0f)
                                    drawRoundRect(buttonFill(which(), dark), Offset(wpx / 2f, wpx / 2f), Size(size.width - wpx, size.height - wpx), CornerRadius(r), style = Stroke(wpx))
                                }
                                // Lede (audit, 24 Dec, accessibility): the preview is a picture of a page. A screen reader was offered
                                // its small Skip, Begin and Restore as buttons that do nothing; it now passes over the previews and
                                // chooses with the three tabs below, which do the same as a tap here.
                                .clearAndSetSemantics { }
                                .clickable { scope.launch { pager.animateScrollToPage(i, animationSpec = tween(800, easing = EaseInOutCubic)) } },
                        ) {
                            StylePreview(s, cardW)
                        }
                    }
                }
                Column(Modifier.graphicsLayer { alpha = chrome(); translationY = (1f - chrome()) * 14.dp.toPx() }, horizontalAlignment = Alignment.CenterHorizontally) {
                    // The three-way switch, in step with the swipe; its corners follow the style shown.
                    val radius = selected.buttonRadius().coerceAtMost(22.dp)
                    Row(
                        Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(radius))
                            .background(ink.copy(alpha = if (dark) .12f else .08f)).border(1.dp, ink.copy(alpha = .18f), RoundedCornerShape(radius)).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PICK_ORDER.forEachIndexed { i, s ->
                            val on = i == pager.currentPage
                            Box(
                                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape((radius - 3.dp).coerceAtLeast(2.dp)))
                                    // Lede (owner, 23 Dec): Expressive's chosen tab wears its blue, as its button does.
                                    .background(if (!on) Color.Transparent else if (s == StartStyle.Expressive) buttonFill(1f, dark) else if (dark) Color(0x33FFFFFF) else Color.White)
                                    // Lede (audit, 24 Dec, accessibility): read out as a tab, with which one is chosen.
                                    .selectable(selected = on, role = Role.Tab) { scope.launch { pager.animateScrollToPage(i, animationSpec = tween(800, easing = EaseInOutCubic)) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(s.label, style = SansLabel.copy(fontSize = 13.5.sp), color = if (on && s == StartStyle.Expressive) (if (dark) Navy else Color.White) else if (on) ink else muted, maxLines = 1)
                            }
                        }
                    }
                    Text(selected.line, style = selected.titleStyle(14f).copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal, fontStyle = if (selected == StartStyle.Eink) FontStyle.Italic else FontStyle.Normal), color = ink.copy(alpha = .85f), modifier = Modifier.padding(top = 10.dp))
                    Row(
                        Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val shape = RoundedCornerShape(selected.buttonRadius())
                        // The Use button wears the style's own button colour: E-ink ink, Expressive blue, Classic navy.
                        val fill = buttonFill(which(), dark)
                        Box(
                            Modifier.weight(1f).height(52.dp).clip(shape).border(1.5.dp, ink.copy(alpha = .8f), shape)
                                .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.ContextClick); onSkip() },
                            contentAlignment = Alignment.Center,
                        ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_skip), style = SansLabel, color = ink) }
                        Box(
                            Modifier.weight(2f).height(52.dp).clip(shape).background(fill)
                                .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onUse(selected) },
                            contentAlignment = Alignment.Center,
                        ) { Text("Use ${selected.label}  →", style = SansLabel.copy(fontSize = 16.sp), color = if (dark && fill.luminanceIsHigh()) Navy else Color.White, maxLines = 1) }
                    }
                }
            }
        }
    }
}

/** The page behind Pick your style at swipe position [which]: paper, soft lilac, cool white (each style's night page in a dark theme). */
private fun pageTint(which: Float, dark: Boolean): Color {
    val stops = if (dark) listOf(InkNight, NightNavy, Color(0xFF0B1A36)) else listOf(Color(0xFFF4EFE6), Color(0xFFF6F2FD), Color(0xFFF3F6FB))
    val i = which.toInt().coerceIn(0, 1)
    return lerp(stops[i], stops[i + 1], (which - i).coerceIn(0f, 1f))
}

/** The picker's text colour for the style shown: ink, deep violet-navy, navy (light ones at night). */
private fun StartStyle.pickerInk(dark: Boolean): Color = when {
    dark -> if (this == StartStyle.Eink) WarmWhite else Color.White
    this == StartStyle.Eink -> Ink
    this == StartStyle.Expressive -> Color(0xFF14183A)
    else -> Navy
}

/** The preview phone's corner (dp) at swipe position [which]: 3, 30, 14 (the mock-up's). */
private fun cardCorner(which: Float): Float {
    val stops = floatArrayOf(3f, 30f, 14f)
    val i = which.toInt().coerceIn(0, 1)
    return mixf(stops[i], stops[i + 1], (which - i).coerceIn(0f, 1f))
}

private fun Color.luminanceIsHigh() = (red * .2126f + green * .7152f + blue * .0722f) > .6f

/** The Use button's colour at swipe position [which]: E-ink ink, Expressive blue, Classic navy (light ones at night). */
private fun buttonFill(which: Float, dark: Boolean): Color {
    val stops = if (dark) listOf(WarmWhite, Color(0xFFB4C6FF), Color(0xFFD6E2F8)) else listOf(Ink, ExpBlue, Navy)
    val i = which.toInt().coerceIn(0, 1)
    return lerp(stops[i], stops[i + 1], (which - i).coerceIn(0f, 1f))
}

/** A style's Welcome page laid out on a 360 dp wide phone and scaled down to [width]. */
@Composable
internal fun StylePreview(style: StartStyle, width: Dp) {
    val ui = remember { previewTourUi() }
    Layout(content = {
        Box(Modifier.fillMaxSize()) { StyleTour(style, { 0f }, ui, previewNav, preview = true) }
    }) { measurables, constraints ->
        val pw = 360.dp.roundToPx()
        val ph = 780.dp.roundToPx()
        val placeable = measurables.first().measure(Constraints.fixed(pw, ph))
        val s = width.toPx() / pw
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(0, 0) {
                scaleX = s; scaleY = s
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}
