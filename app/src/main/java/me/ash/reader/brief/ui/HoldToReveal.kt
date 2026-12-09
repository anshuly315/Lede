package me.ash.reader.brief.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull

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
