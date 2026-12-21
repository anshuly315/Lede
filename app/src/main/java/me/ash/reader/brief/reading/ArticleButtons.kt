package me.ash.reader.brief.reading

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.DragHandle
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (owner, 21 Dec, note 9): which buttons the article page shows. Every button can be taken away, mainly the ones
 * at the top (Read aloud, Translate, Share); Close and the ⋮ menu always stay, and a hidden Share moves into ⋮ so
 * nothing is lost. All on by default, so nothing changes until one is switched off.
 */
object ArticleButtons {
    enum class Button(val label: String, val line: String, val top: Boolean) {
        ReadAloud("Read aloud", "The speaker at the top", true),
        Translate("Translate", "Shows for articles in another language", true),
        Share("Share", "When off, Share link moves into the ⋮ menu", true),
        Previous("Previous story", "The ‹ at the bar's start", false),
        Ai("AI summary", "Hold it for the AI settings", false),
        FullText("Full article", "Hold it to open in the browser", false),
        Star("Star", "Hold it to mark read or unread", false),
        Next("Next story", "The › at the bar's end", false),
    }

    private const val FILE = "lede_article_buttons"
    private val shown = mutableStateMapOf<Button, Boolean>()
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        Button.entries.forEach { shown[it] = p.getBoolean(it.name, true) }
        val bar = Button.entries.filter { !it.top }
        val saved = p.getString("barOrder", null)?.split(",")?.mapNotNull { n -> bar.firstOrNull { it.name == n } }.orEmpty().distinct()
        barOrder.clear(); barOrder.addAll(saved + bar.filter { it !in saved })
        ready = true
    }

    fun on(b: Button): Boolean = shown[b] ?: true

    /** Lede (owner, 21 Dec, board 4): the bar's buttons in the order you set (drag the handles on Bar & buttons). */
    val barOrder = androidx.compose.runtime.mutableStateListOf<Button>()

    fun move(context: Context, b: Button, by: Int) {
        val i = barOrder.indexOf(b); val j = i + by
        if (i < 0 || j !in barOrder.indices) return
        barOrder.removeAt(i); barOrder.add(j, b)
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("barOrder", barOrder.joinToString(",") { it.name }) }
    }

    fun set(context: Context, b: Button, value: Boolean) {
        init(context)
        shown[b] = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putBoolean(b.name, value) }
    }

    /** How many of the bar's buttons are on. */
    val barCount: Int get() = Button.entries.count { !it.top && on(it) }

    /** True when the bottom bar has nothing left to show. */
    val barEmpty: Boolean get() = Button.entries.none { !it.top && on(it) }
}

/** The switches, for Bar & buttons: the top of the article, then its bar. */
@Composable
fun ArticleButtonSwitches() {
    val context = LocalContext.current
    ArticleButtons.init(context)
    val step = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    @Composable
    fun rows(top: Boolean) {
        (if (top) ArticleButtons.Button.entries.filter { it.top } else ArticleButtons.barOrder.toList()).forEach { b ->
            androidx.compose.runtime.key(b) {
                val on = ArticleButtons.on(b)
                SettingItem(title = b.label, desc = b.line, onClick = { ArticleButtons.set(context, b, !on) }) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        // The handle: drag it up or down and the row steps past its neighbours.
                        if (!top) androidx.compose.material3.Icon(
                            androidx.compose.material.icons.Icons.Outlined.DragHandle,
                            contentDescription = "Drag to reorder ${b.label}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp).size(28.dp).pointerInput(b) {
                                var acc = 0f
                                detectDragGestures(onDragStart = { acc = 0f }) { change, drag ->
                                    change.consume()
                                    acc += drag.y
                                    if (acc > step) { ArticleButtons.move(context, b, 1); acc -= step }
                                    else if (acc < -step) { ArticleButtons.move(context, b, -1); acc += step }
                                }
                            },
                        )
                        RYSwitch(activated = on) { ArticleButtons.set(context, b, !on) }
                    }
                }
            }
        }
    }
    Text("Top of the article", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 2.dp))
    me.ash.reader.brief.ui.SettingGroup { rows(true) }
    Text("The article's bar · drag ≡ to reorder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 2.dp))
    me.ash.reader.brief.ui.SettingGroup { rows(false) }
}
