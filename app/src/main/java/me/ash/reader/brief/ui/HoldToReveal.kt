package me.ash.reader.brief.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

/**
 * Lede (owner, 9 Dec): hold anywhere on a card (its buttons included) to show or hide its hidden
 * options, with the rising [LedeHaptics.reveal] buzz. A tap still reaches the buttons; a finger that
 * moves (a scroll) cancels the hold; after a hold the release is swallowed, so nothing under the finger
 * is pressed.
 */
fun Modifier.holdToReveal(
    interaction: androidx.compose.foundation.interaction.MutableInteractionSource? = null, // Lede (9 Dec): drives a hold hint's filling ring
    onHold: () -> Unit,
): Modifier =
    this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val press = androidx.compose.foundation.interaction.PressInteraction.Press(down.position)
            interaction?.tryEmit(press)
            val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                }
            }
            interaction?.tryEmit(androidx.compose.foundation.interaction.PressInteraction.Release(press))
            if (ended == null) {
                LedeHaptics.reveal()
                onHold()
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    }

/**
 * Lede (owner, 9 Dec): whether a row's held options are open. Kept across scrolling, and opened by
 * itself when the settings search lands on one of [keys] (the titles inside).
 */
@androidx.compose.runtime.Composable
fun rememberHoldOpen(keys: List<String>): androidx.compose.runtime.MutableState<Boolean> {
    val open = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val searched = me.ash.reader.brief.search.SettingsSearch.target
    androidx.compose.runtime.LaunchedEffect(searched) { if (searched != null && searched in keys) open.value = true }
    return open
}

/**
 * Lede (owner, 9 Dec): the options a held row unfolds, in place under it: a slim heading and the rows
 * in a joined card, sliding open.
 */
@androidx.compose.runtime.Composable
fun HoldOptions(open: Boolean, title: String = "More options", grouped: Boolean = true, content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.animation.AnimatedVisibility(visible = open) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            androidx.compose.material3.Text(
                title,
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                modifier = androidx.compose.ui.Modifier.padding(start = 28.dp, bottom = 6.dp),
            )
            // Lede (owner, 21 Dec, notes 14 and 15): content that brings its own headed groups is not wrapped in one more card.
            if (grouped) SettingGroup { content() } else content()
        }
    }
}
