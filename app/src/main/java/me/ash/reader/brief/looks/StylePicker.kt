package me.ash.reader.brief.looks

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.ash.reader.brief.brand.LedeWordmark
import kotlin.math.abs

/** The styles in the order Pick your style shows them. */
internal val PICK_ORDER = listOf(StartStyle.Eink, StartStyle.Expressive, StartStyle.Classic)

/**
 * Lede (startup v2, owner 14 Dec): Pick your style. Swipeable previews (each exactly the Welcome page it opens
 * into), a three-way switch in step with the swipe, "Use <style>" and Skip (Expressive).
 */
@Composable
internal fun StylePicker(onUse: (StartStyle) -> Unit, onSkip: () -> Unit) {
    val pager = rememberPagerState(initialPage = PICK_ORDER.indexOf(StartStyle.Expressive)) { PICK_ORDER.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val dark = startupDark()
    val selected = PICK_ORDER[pager.currentPage.coerceIn(0, PICK_ORDER.lastIndex)]
    // The picker's own chrome: light, or the Night opening's navy at night (the wordmark stays light on it).
    StartupTheme(StartStyle.Classic, dark) {
        val bg = if (dark) NightNavy else Color(0xFFF4F6FB)
        val ink = if (dark) Color.White else Navy
        val muted = if (dark) Color(0xB8FFFFFF) else Color(0xFF4A5878)
        LookSystemBars(!dark)
        Box(Modifier.fillMaxSize().background(bg)) {
            Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                LedeWordmark(34.dp, swish = true, showTag = false, modifier = Modifier.padding(top = 18.dp))
                Text(
                    "Pick your style", style = selected.titleStyle(28f), color = ink, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    "The whole app follows it. Change it any time in Colour & style.",
                    style = SansBody.copy(fontSize = 13.5.sp), color = muted, textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp).padding(top = 6.dp, start = 24.dp, end = 24.dp),
                )
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp)) {
                    val cardW = minOf(maxHeight * (360f / 780f), maxWidth * .62f)
                    val cardH = cardW * (780f / 360f)
                    HorizontalPager(
                        state = pager,
                        contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
                        pageSpacing = 14.dp,
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { i ->
                        val s = PICK_ORDER[i]
                        val shape = RoundedCornerShape(if (s == StartStyle.Eink) 4.dp else 24.dp)
                        Box(
                            Modifier.width(cardW).height(cardH)
                                .graphicsLayer {
                                    val off = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                    val k = 1f - .12f * off
                                    scaleX = k; scaleY = k
                                    alpha = 1f - .3f * off
                                }
                                .clip(shape)
                                .border(1.dp, if (dark) Color(0x33FFFFFF) else Color(0x1F0E244D), shape)
                                .clickable { scope.launch { pager.animateScrollToPage(i, animationSpec = tween(600, easing = EaseInOutCubic)) } },
                        ) {
                            StylePreview(s, cardW)
                        }
                    }
                }
                // The three-way switch, in step with the swipe.
                Row(
                    Modifier.padding(horizontal = 24.dp).widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(selected.buttonRadius().coerceAtMost(22.dp)))
                        .background(if (dark) Color(0x1FFFFFFF) else Color(0xFFE6EAF2)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PICK_ORDER.forEachIndexed { i, s ->
                        val on = i == pager.currentPage
                        Box(
                            Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(selected.buttonRadius().coerceAtMost(19.dp)))
                                .background(if (on) (if (dark) Color(0x33FFFFFF) else Color.White) else Color.Transparent)
                                .clickable { scope.launch { pager.animateScrollToPage(i, animationSpec = tween(600, easing = EaseInOutCubic)) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s.label, style = SansLabel.copy(fontSize = 13.5.sp), color = if (on) ink else muted, maxLines = 1)
                        }
                    }
                }
                Text(selected.line, style = SansBody.copy(fontSize = 13.sp), color = muted, modifier = Modifier.padding(top = 10.dp))
                Row(
                    Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val shape = RoundedCornerShape(selected.buttonRadius())
                    Box(
                        Modifier.weight(1f).height(52.dp).clip(shape).border(1.dp, if (dark) Color(0x55FFFFFF) else Color(0xFFC9D3E6), shape)
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.ContextClick); onSkip() },
                        contentAlignment = Alignment.Center,
                    ) { Text("Skip", style = SansLabel, color = ink) }
                    Box(
                        Modifier.weight(2f).height(52.dp).clip(shape).background(if (dark) Color.White else Navy)
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onUse(selected) },
                        contentAlignment = Alignment.Center,
                    ) { Text("Use ${selected.label}", style = SansLabel.copy(fontSize = 16.sp), color = if (dark) Navy else Color.White, maxLines = 1) }
                }
            }
        }
    }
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
