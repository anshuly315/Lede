package me.ash.reader.brief.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.colourLook // Lede (15 Dec)
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.infrastructure.preference.AmoledDarkThemePreference
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeButtons
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.infrastructure.preference.ReadingTextFontSizePreference
import me.ash.reader.ui.component.base.RYSwitch

/**
 * Lede (owner, 11 Dec): Day / Night from the reading page, as the top row of its ⋮ menu, so no new
 * icon goes in the bar. It writes the app's own Theme mode (the same setting as Settings → Theme mode),
 * so the whole app flips. "Follow phone" = Use device theme. E-ink shows its papers instead:
 * White | Sepia | Dark | Black, the same picks as Color & style. Tapping a choice leaves the menu open,
 * so the change shows straight away.
 */
@Composable
fun DayNightMenuRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode = LocalDarkTheme.current
    val dark = mode.isDarkTheme()
    val black = LocalAmoledDarkTheme.current.value
    val followPhone = mode == DarkThemePreference.UseDeviceTheme
    val ink = BriefStyle.paper
    // Lede (review, 13 Dec): the app's corner tokens: E-ink and Classic get the small Badge corner, Expressive a pill.
    val corner: Shape =
        if (ink || BriefStyle.design == DesignStyle.Classic) RoundedCornerShape(Corner.Badge)
        else Corner.Full

    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Surface(
            shape = corner,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, if (ink) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row {
                if (ink) {
                    val white = BriefStyle.paperWhite
                    listOf(
                        "White" to (!dark && white), "Sepia" to (!dark && !white),
                        "Dark" to (dark && !black), "Black" to (dark && black),
                    ).forEachIndexed { i, (label, on) ->
                        Segment(label, null, on, corner, Modifier.weight(1f)) {
                            if (i < 2) {
                                DarkThemePreference.OFF.put(context, scope)
                                BriefStyle.setPaperWhite(context, i == 0)
                            } else {
                                DarkThemePreference.ON.put(context, scope)
                                (if (i == 3) AmoledDarkThemePreference.ON else AmoledDarkThemePreference.OFF).put(context, scope)
                            }
                        }
                    }
                } else {
                    // Lede (owner, 15 Dec): with a colour look on, Day and Night switch within its pair and name each half.
                    val pair = if (LocalThemeIndex.current == 4)
                        LocalCustomPrimaryColor.current.colourLook()
                    else null
                    Segment("Day", Icons.Outlined.LightMode, !dark, corner, Modifier.weight(1f), sub = pair?.forDark(false)?.label) { DarkThemePreference.OFF.put(context, scope) }
                    Segment("Night", Icons.Outlined.DarkMode, dark, corner, Modifier.weight(1f), sub = pair?.forDark(true)?.label) { DarkThemePreference.ON.put(context, scope) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Follow phone",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            // Lede (review, 13 Dec): the app's own switch, so E-ink draws its square one here too.
            RYSwitch(
                activated = followPhone,
                label = "Follow phone",
                modifier = Modifier.scale(0.75f),
                onClick = {
                    if (!followPhone) DarkThemePreference.UseDeviceTheme.put(context, scope)
                    else (if (dark) DarkThemePreference.ON else DarkThemePreference.OFF).put(context, scope)
                },
            )
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun Segment(label: String, icon: ImageVector?, selected: Boolean, corner: Shape, modifier: Modifier, sub: String? = null, onClick: () -> Unit) {
    val ink = BriefStyle.paper
    Surface(
        onClick = onClick,
        shape = corner,
        color = when {
            !selected -> Color.Transparent
            ink -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        border = if (selected && !ink) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = when {
                !selected -> MaterialTheme.colorScheme.onSurface
                ink -> MaterialTheme.colorScheme.surface
                else -> MaterialTheme.colorScheme.onSecondaryContainer
            }
            if (icon != null) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    label,
                    maxLines = 1,
                    color = tint,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
                if (sub != null) Text(sub, maxLines = 1, color = tint.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * Lede (owner, 13 Dec): two fingers swiped down over the article flip Day ↔ Night (the same app-wide
 * Theme mode as the ⋮ row). Off unless switched on in Gestures → Article page. It only watches the
 * touch until the swipe is clear (two fingers, mostly downwards, ~140 dp), then takes the rest of that
 * touch so the article doesn't also scroll; one-finger scrolling, page turns and links are untouched.
 */
fun Modifier.articleTwoFingerTheme(): Modifier = composed {
    if (!LedeGestures.twoFingerTheme) return@composed Modifier
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val darkNow by androidx.compose.runtime.rememberUpdatedState(LocalDarkTheme.current.isDarkTheme())
    Modifier.pointerInput(Unit) {
        val pass = PointerEventPass.Initial
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = pass)
            val need = 140.dp.toPx() // Lede (owner, 14 Dec): a longer pull, so a small two-finger move doesn't flip it
            var startX = 0f
            var startY = Float.NaN
            var done = false
            while (true) {
                val event = awaitPointerEvent(pass)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break
                if (pressed.size == 2 && !done) {
                    val x = (pressed[0].position.x + pressed[1].position.x) / 2f
                    val y = (pressed[0].position.y + pressed[1].position.y) / 2f
                    if (startY.isNaN()) {
                        startX = x; startY = y
                    } else {
                        val dy = y - startY
                        val dx = x - startX
                        if (dy > need && dy > kotlin.math.abs(dx) * 1.5f && !PinchState.pinching) { // Lede (19 Dec): not during a pinch
                            done = true
                            val night = !darkNow
                            (if (night) DarkThemePreference.ON else DarkThemePreference.OFF).put(context, scope)
                            if (LedeGestures.haptics) LedeHaptics.confirm() // Lede (polish 12): through Lede's haptics, so it follows the strength setting
                            me.ash.reader.brief.motion.ledeToast(context, if (night) "Night" else "Day")
                        }
                    }
                } else if (pressed.size != 2) {
                    startY = Float.NaN // a finger lifted or a third came down: start measuring again
                }
                if (done) event.changes.forEach { it.consume() }
            }
        }
    }
}

/**
 * Lede (owner, 17-19 Dec): two fingers pinching on the article change its text size, one step (1 sp)
 * for every ~9% change in the gap between them, from 12 to 32 (the range the menu's − + had). No
 * bubble: the text itself grows and shrinks (owner, 19 Dec). It only takes the touch once the gap has
 * clearly changed, so the two-finger Day/Night swipe (fingers moving together, gap steady) and
 * one-finger scrolling are left alone. Saved like the old menu row (ReadingTextFontSizePreference).
 * Settings → Gestures → "Pinch to change text size" (on by default).
 */
fun Modifier.articlePinchText(): Modifier = composed {
    if (!LedeButtons.pinchText) return@composed Modifier
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val size by androidx.compose.runtime.rememberUpdatedState(LocalReadingTextFontSize.current)
    Modifier.pointerInput(Unit) {
        val pass = PointerEventPass.Initial
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = pass)
            var startGap = Float.NaN
            var startMid = Offset.Zero
            var pinching = false
            var baseSize = size
            var lastSize = size
            while (true) {
                val event = awaitPointerEvent(pass)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break
                if (pressed.size == 2) {
                    val a = pressed[0].position
                    val b = pressed[1].position
                    val gap = (a - b).getDistance()
                    val mid = (a + b) / 2f
                    if (startGap.isNaN() || startGap < 1f) {
                        startGap = gap; startMid = mid; baseSize = size; lastSize = size
                    } else {
                        val gapMove = kotlin.math.abs(gap - startGap)
                        val midMove = (mid - startMid).getDistance()
                        // A pinch: the gap changes clearly, and more than the two fingers travel together.
                        if (!pinching && gapMove > 36.dp.toPx() && gapMove > midMove) {
                            pinching = true
                            PinchState.pinching = true
                        }
                        if (pinching) {
                            val ratio = gap / startGap
                            val steps = (kotlin.math.ln(ratio) / kotlin.math.ln(1.09f)).toInt()
                            val target = (baseSize + steps).coerceIn(12, 32)
                            if (target != lastSize) {
                                lastSize = target
                                ReadingTextFontSizePreference.put(context, scope, target)
                                if (LedeGestures.haptics) LedeHaptics.tick()
                            }
                        }
                    }
                } else if (pressed.size != 2) {
                    startGap = Float.NaN // a finger lifted or a third came down: measure afresh
                }
                if (pinching) event.changes.forEach { it.consume() }
            }
            PinchState.pinching = false
        }
    }
}

/** Lede (19 Dec): a pinch is under way, so the two-finger Day/Night swipe stands aside. */
internal object PinchState {
    @Volatile var pinching: Boolean = false
}
