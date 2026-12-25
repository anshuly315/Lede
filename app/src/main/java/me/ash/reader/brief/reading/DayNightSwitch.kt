package me.ash.reader.brief.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeButtons
import me.ash.reader.brief.ui.LedeGestures
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.pickOne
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
    val scheme = MaterialTheme.colorScheme
    val classic = BriefStyle.design == DesignStyle.Classic
    val pick: (DarkThemePreference) -> Unit = { it.put(context, scope) }

    // Lede (owner, 26 Dec, mock-up): the chosen half touched the frame at the side and not above or below. It fills its
    // place now: right to the frame in Classic, a pill with the same 4 dp all round in Expressive, one of four even boxes
    // in E-ink. (It was a Material Surface; one lower than 48 dp gets a 48 dp place, which made the gaps.)
    val frame: Shape = if (ink) RoundedCornerShape(Corner.Badge) else if (classic) RoundedCornerShape(8.dp) else RoundedCornerShape(22.dp)
    Row(
        Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp).fillMaxWidth()
            .height(IntrinsicSize.Min).heightIn(min = 44.dp).clip(frame)
            .then(
                if (ink) Modifier.border(1.dp, scheme.onSurface, frame)
                else if (classic) Modifier.border(1.dp, scheme.outlineVariant, frame)
                else Modifier.background(scheme.onSurface.copy(alpha = 0.1f)).padding(4.dp)
            )
            .selectableGroup(),
    ) {
        if (ink) {
            val white = BriefStyle.paperWhite
            listOf(
                "White" to (!dark && white), "Sepia" to (!dark && !white),
                "Dark" to (dark && !black), "Black" to (dark && black),
            ).let { papers ->
                papers.forEachIndexed { i, (label, on) ->
                    // a thin line between two boxes; the filled one needs none
                    if (i > 0) Box(Modifier.fillMaxHeight().width(1.dp).background(if (on || papers[i - 1].second) Color.Transparent else scheme.onSurface))
                    Choice(label, null, on, RoundedCornerShape(0.dp)) {
                        if (i < 2) {
                            pick(DarkThemePreference.OFF)
                            BriefStyle.setPaperWhite(context, i == 0)
                        } else {
                            pick(DarkThemePreference.ON)
                            (if (i == 3) AmoledDarkThemePreference.ON else AmoledDarkThemePreference.OFF).put(context, scope)
                        }
                    }
                }
            }
        } else {
            // Lede (owner, 15 Dec): with a colour look on, Day and Night switch within its pair and name each half.
            val pair = if (LocalThemeIndex.current == 4) LocalCustomPrimaryColor.current.colourLook() else null
            val half = if (classic) frame else RoundedCornerShape(18.dp)
            Choice("Day", Icons.Outlined.LightMode, !dark, half, sub = pair?.forDark(false)?.label) { pick(DarkThemePreference.OFF) }
            Choice("Night", Icons.Outlined.DarkMode, dark, half, sub = pair?.forDark(true)?.label) { pick(DarkThemePreference.ON) }
        }
    }
    // Lede (owner, 26 Dec, mock-up): a row like the menu's own: icon, name, and the switch at the end.
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Smartphone, null, tint = scheme.onSurfaceVariant)
        Text("Follow phone", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        // Lede (review, 13 Dec): the app's own switch, so E-ink draws its square one here too.
        RYSwitch(
            activated = followPhone,
            label = "Follow phone",
            modifier = Modifier.scale(0.75f),
            onClick = { pick(if (!followPhone) DarkThemePreference.UseDeviceTheme else if (dark) DarkThemePreference.ON else DarkThemePreference.OFF) },
        )
    }
    HorizontalDivider(Modifier.padding(vertical = 4.dp), color = scheme.outlineVariant)
}

/** One choice of the Day / Night switch: it fills its share of the frame; the chosen one is filled and, on a screen, ringed. */
@Composable
private fun RowScope.Choice(label: String, icon: ImageVector?, on: Boolean, shape: Shape, sub: String? = null, onPick: () -> Unit) {
    val ink = BriefStyle.paper
    val scheme = MaterialTheme.colorScheme
    val fill = when {
        !on -> Color.Transparent
        ink -> scheme.onSurface
        BriefStyle.design == DesignStyle.Classic -> scheme.secondaryContainer
        // Expressive: lighter than the track by day, stronger than it at night
        else -> if (scheme.surface.luminance() > 0.5f) lerp(scheme.surface, scheme.secondaryContainer, 0.4f) else scheme.secondaryContainer
    }
    // The words stay in the menu's own ink on every fill: the fill's own ink came to 3.5:1 on some pictures' colours.
    val tint = if (on && ink) scheme.surface else scheme.onSurface
    Row(
        Modifier.weight(1f).fillMaxHeight().clip(shape).background(fill)
            .then(if (on && !ink) Modifier.border(2.dp, scheme.primary, shape) else Modifier)
            .pickOne(on, onPick).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, maxLines = 1, color = tint, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            if (sub != null) Text(sub, maxLines = 1, color = tint.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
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
