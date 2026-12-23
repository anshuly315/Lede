package me.ash.reader.brief.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Lede: the mark for a feed or folder whose list has a look of its own (theme, layout, text size…
 * chosen in its View menu): a small dot after its name on the Feeds page.
 */
@Composable
fun OwnLookDot(key: String?, modifier: Modifier = Modifier) {
    ListLook.init(LocalContext.current)
    @Suppress("UNUSED_VARIABLE") val v = ListLook.version
    if (!ListLook.hasOwn(key)) return
    Box(
        modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
    )
}

/** Lede: "Own look · Reset" in a feed's or folder's options, only when it has one. */
@Composable
fun OwnLookRow(key: String?, onReset: () -> Unit = {}) {
    val context = LocalContext.current
    ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val v = ListLook.version
    if (key == null || !ListLook.hasOwn(key)) return
    val s = ListLook.style(key)
    val parts = buildList {
        s.mode?.let { add(it.name.lowercase().replaceFirstChar(Char::uppercase)) }
        s.theme?.let { add(it.name) }
        if (s.ascending != null) add("its own order")
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_own_look), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                if (parts.isEmpty()) "Its own text and spacing" else parts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = { ListLook.reset(context, key); onReset() }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_reset)) }
    }
}
