package me.ash.reader.brief.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.R
import me.ash.reader.brief.backup.ledePrefs

/** Which pages have their preview folded away; each page keeps its own answer (prefs `lede_advanced`). */
object PreviewFolds {
    private const val KEY = "previewFolded_"
    private val now = mutableStateMapOf<String, Boolean>()

    private fun prefs(context: Context) = context.applicationContext.ledePrefs("lede_advanced")

    fun isFolded(context: Context, page: String): Boolean = now[page] ?: prefs(context).getBoolean(KEY + page, false)

    fun set(context: Context, page: String, folded: Boolean) {
        now[page] = folded
        prefs(context).edit { putBoolean(KEY + page, folded) }
    }
}

/** A part of a preview that is only looked at: it takes no taps, and TalkBack doesn't stop at its buttons that do nothing. */
fun Modifier.onlyAPicture(): Modifier = clearAndSetSemantics { }.pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
}

/**
 * Lede (owner, 26 Dec: "maybe the big previews can be collapsible"): a settings page's pinned preview with a small
 * handle under it. A tap on the handle folds the preview to one slim strip, a tap on the strip brings it back. The
 * handle stands where the gap under the preview was, so an open preview takes no more room than before.
 */
@Composable
fun FoldingPreview(page: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val folded = PreviewFolds.isFolded(context, page)
    val flip = { LedeHaptics.tap(); PreviewFolds.set(context, page, !folded) }
    val scheme = MaterialTheme.colorScheme
    val name = stringResource(R.string.lede_t_preview_2)
    val opens = expandVertically(tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + fadeIn(tween(LedeDuration.Quick, delayMillis = 60))
    val closes = shrinkVertically(tween(LedeDuration.Standard, easing = FastOutSlowInEasing)) + fadeOut(tween(LedeDuration.Quick))
    Column(modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = !folded, enter = opens, exit = closes) {
            Column(Modifier.fillMaxWidth()) {
                content()
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(96.dp).height(26.dp).clip(Corner.Full)
                        .clickable(role = Role.Button, onClick = flip).foldsOpen(true, flip)
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.ExpandLess, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
            }
        }
        AnimatedVisibility(visible = folded, enter = opens, exit = closes) {
            val shape = RoundedCornerShape(Corner.Small)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).heightIn(min = 40.dp).clip(shape)
                    .border(1.dp, scheme.outlineVariant, shape)
                    .clickable(role = Role.Button, onClick = flip).foldsOpen(false, flip)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            }
        }
    }
}
