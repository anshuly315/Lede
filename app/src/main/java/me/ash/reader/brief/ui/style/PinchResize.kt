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
import me.ash.reader.brief.list.ListLook
import me.ash.reader.brief.list.LocalListKey

/**
 * Lede: two fingers pinch the article list bigger or smaller. One finger is left alone (it scrolls
 * and taps as before); only while two fingers are down are the moves taken here, so the list does
 * not scroll under a pinch. See [BriefLook.setLevel] for what each size means.
 */
fun Modifier.pinchToResizeList(): Modifier = composed {
    val context = LocalContext.current.applicationContext
    val on = rememberUpdatedState(BriefLook.pinchResize)
    val listKey = rememberUpdatedState(LocalListKey.current) // Lede
    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            BriefLook.init(context)
            ListLook.init(context) // Lede
            val key = listKey.value // Lede: a list with a layout of its own keeps it to itself
            var level = BriefLook.level(ListLook.mode(key))
            // Lede: a list with its own layout (or a podcast/video feed that started as Cards) changes only itself.
            val own = key != null && (ListLook.style(key).mode != null || ListLook.mode(key) != BriefLook.effectiveMode) // Lede (adaptive UI): the wide default isn't a look of its own
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (on.value && event.changes.count { it.pressed } >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom > 0f && zoom != 1f) {
                        level = (level + ln(zoom) * 2.2f).coerceIn(0f, BriefLook.maxLevel())
                        val m = BriefLook.setLevel(context, level, changeMode = !own)
                        if (own) ListLook.setMode(context, key, m)
                    }
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}
