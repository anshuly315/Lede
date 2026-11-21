package me.ash.reader.brief.ui.style

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlin.math.ln

/**
 * Lede: two fingers pinch the article list bigger or smaller. One finger is left alone (it scrolls
 * and taps as before); only while two fingers are down are the moves taken here, so the list does
 * not scroll under a pinch. See [BriefLook.setLevel] for what each size means.
 */
fun Modifier.pinchToResizeList(): Modifier = composed {
    val context = LocalContext.current.applicationContext
    val on = rememberUpdatedState(BriefLook.pinchResize)
    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            BriefLook.init(context)
            var level = BriefLook.level()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (on.value && event.changes.count { it.pressed } >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom > 0f && zoom != 1f) {
                        level = (level + ln(zoom) * 2.2f).coerceIn(0f, 3f)
                        BriefLook.setLevel(context, level)
                        level = BriefLook.level() // Classic stops earlier: carry on from where it ended
                    }
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}
