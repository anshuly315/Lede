package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import android.content.Context
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import me.ash.reader.brief.ui.LedeDuration

/**
 * Lede (8 Dec motion batch): short messages ("Copied", "Already followed"…) drop in from the top as
 * a card in the app's look (glass when glass is on) instead of Android's grey toast, after
 * SwiftMessages by SwiftKick Mobile (MIT): shown on a spring with damping 0.8 in 0.4 s, hidden
 * upward in 0.2 s, tap to dismiss. While Lede is not on screen, Android's toast is used as before.
 */
object LedeToast {
    internal class Message(val text: String, val long: Boolean, val id: Long, val action: String? = null, val onAction: (() -> Unit)? = null)

    internal var current by mutableStateOf<Message?>(null)
    private var active = false
    private var next = 0L

    /** Shows [text] in the app; false when the app isn't on screen (use a toast then). */
    fun show(text: String?, long: Boolean): Boolean {
        if (!active || text.isNullOrBlank()) return false
        if (Looper.myLooper() != Looper.getMainLooper()) return false
        current = Message(text, long, ++next)
        return true
    }

    /** Lede (round 8): [text] with a button (such as Undo), shown a little longer; false when the app isn't on screen. */
    fun showWithAction(text: String, action: String, onAction: () -> Unit): Boolean {
        if (!active || Looper.myLooper() != Looper.getMainLooper()) return false
        current = Message(text, true, ++next, action, onAction)
        return true
    }

    internal fun setActive(on: Boolean) { active = on }
}

/** Draws the message over the app (in BriefRoot). */
@Composable
fun LedeToastHost() {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> LedeToast.setActive(true)
                Lifecycle.Event.ON_PAUSE -> LedeToast.setActive(false)
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) LedeToast.setActive(true)
        onDispose { owner.lifecycle.removeObserver(obs); LedeToast.setActive(false) }
    }
    LedeToastCard()
}

/**
 * The message itself. Lede (audit, 25 Dec): Add feeds draws it as well: that page is a window of its own over the app,
 * so "Couldn't follow this" dropped in behind it and a follow that failed seemed to do nothing.
 */
@Composable
fun LedeToastCard() {
    val m = LedeToast.current ?: return
    val drop = remember(m.id) { Animatable(0f) }
    var leaving by remember(m.id) { mutableStateOf(false) }
    LaunchedEffect(m.id, leaving) {
        if (!leaving) {
            drop.animateTo(1f, spring(dampingRatio = LedeMotion.bounce(0.8f), stiffness = 420f))
            kotlinx.coroutines.delay(if (m.action != null) 5000 else if (m.long) 3500 else 2000)
        }
        drop.animateTo(0f, tween(LedeDuration.Quick, easing = FastOutLinearInEasing))
        if (LedeToast.current?.id == m.id) LedeToast.current = null
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        val colours = MaterialTheme.colorScheme
        val glass = BriefStyle.glass && !LedeMotion.still
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (glass) colours.surfaceContainerHigh.copy(alpha = 0.82f) else colours.inverseSurface,
            contentColor = if (glass) colours.onSurface else colours.inverseOnSurface,
            border = if (glass) BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)) else if (BriefStyle.paper) BorderStroke(1.5.dp, colours.onSurface) else null,
            shadowElevation = if (BriefStyle.paper) 0.dp else 6.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val d = drop.value
                    translationY = -(size.height + 24.dp.toPx()) * (1f - d)
                    alpha = if (BriefStyle.paper) (if (d > 0.5f) 1f else 0f) else d.coerceIn(0f, 1f)
                }
                .clickable { leaving = true },
        ) {
            if (m.action == null) {
                Text(m.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(start = 18.dp, top = 14.dp, bottom = 14.dp))
                    TextButton(
                        onClick = { m.onAction?.invoke(); leaving = true },
                        modifier = Modifier.padding(end = 6.dp),
                    ) { Text(m.action, color = if (glass) colours.primary else colours.inversePrimary) }
                }
            }
        }
    }
}

/**
 * Lede (polish 6, 19 Dec): a short message in Lede's own card while Lede is on screen, Android's toast
 * otherwise. Use this instead of Toast.makeText(…).show().
 */
fun ledeToast(context: Context, text: CharSequence?, long: Boolean = false) {
    val s = text?.toString()
    if (LedeToast.show(s, long)) return
    Toast.makeText(context, s, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
}

fun ledeToast(context: Context, text: Int, long: Boolean = false) = ledeToast(context, context.getString(text), long)
