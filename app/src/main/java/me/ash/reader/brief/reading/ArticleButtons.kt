package me.ash.reader.brief.reading

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.DragHandle
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import me.ash.reader.brief.search.searchHighlight
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.brief.ui.rowTitle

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
        Previous("Previous story", "The ‹ at the bar's start (↑ with arrows)", false),
        Unread("Read / unread", "Its own button in the Arrows and Smart RSS bars", false),
        Ai("AI summary", "Hold it for the AI settings", false),
        FullText("Full article", "Hold it to open in the browser", false),
        Star("Star", "Hold it to mark read or unread", false),
        Next("Next story", "The › at the bar's end (↓ with arrows)", false),
    }

    /**
     * Lede (owner, 21 Dec, article-buttons mock-up): how the bar is laid out.
     * Sideways: ‹ and › at the ends, the story sliding the way the arrow points (as before).
     * Arrows: the next story rises from below, the previous comes down from above, quickly (as Folo).
     * SmartRss: the same with both arrows. (Owner, 26 Dec: the two had the same buttons since his order of 22 Dec, so
     *   they were one choice under two names; now one has ↓ and the other ↑ and ↓. The names they are stored under stay.)
     */
    enum class BarStyle(val label: String, val line: String) {
        Arrows("One arrow", "↓ in the middle opens the next story"),
        SmartRss("Two arrows", "↑ goes back, ↓ opens the next story"),
        Sideways("Sideways", "‹ and › at the two ends; stories slide sideways"),
    }
    var barStyle by androidx.compose.runtime.mutableStateOf(BarStyle.Arrows)
        private set
    fun setBarStyle(context: Context, style: BarStyle) {
        barStyle = style
        context.applicationContext.ledePrefs(FILE).edit { putString("barStyle", style.name) }
    }

    /** Lede (owner, 21 Dec): a word under each button; off by default, for any style. */
    var words by androidx.compose.runtime.mutableStateOf(false)
        private set
    fun setWords(context: Context, on: Boolean) {
        words = on
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("words", on) }
    }

    /**
     * Lede (round 8 review, 21 Dec): the plain ring in the Arrows bar has no word, so its first three taps say what
     * they did ("Marked as read"). True while that is still to happen; counts the tap.
     */
    fun tellUnread(context: Context): Boolean {
        val prefs = context.applicationContext.ledePrefs(FILE)
        val n = prefs.getInt("unreadTold", 0)
        if (n >= 3) return false
        prefs.edit { putInt("unreadTold", n + 1) }
        return true
    }

    /** Set by the ↑ ↓ buttons just before the story changes, so the change moves up or down (read once). */
    var verticalChange = false

    /** The story an up/down change is going to: Compose asks for the transition several times for one change. */
    var verticalTo: String? = null

    private const val FILE = "lede_article_buttons"
    private val shown = mutableStateMapOf<Button, Boolean>()
    private var ready = false

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; items.clear(); init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.ledePrefs(FILE)
        Button.entries.forEach { shown[it] = p.getBoolean(it.name, true) }
        words = p.getBoolean("words", false)
        barStyle = p.getString("barStyle", null)?.let { n -> BarStyle.entries.firstOrNull { it.name == n } } ?: BarStyle.Arrows
        // Lede (owner, 22 Dec): his new order is the start for the two arrow styles once; it can be rearranged again after.
        if (!p.getBoolean("order22Dec", false)) p.edit { remove("items_" + BarStyle.Arrows.name); remove("items_" + BarStyle.SmartRss.name); putBoolean("order22Dec", true) }
        val bar = Button.entries.filter { !it.top }
        val saved = p.getString("barOrder", null)?.split(",")?.mapNotNull { n -> bar.firstOrNull { it.name == n } }.orEmpty().distinct()
        barOrder.clear(); barOrder.addAll(saved + bar.filter { it !in saved })
        // Lede (bar-button-picker): each style's own list; the first time, it starts from the buttons switched on before.
        BarStyle.entries.forEach { st ->
            val raw = p.getString("items_" + st.name, null)
            if (raw != null) items[st] = raw.split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } }.distinct()
                // Lede (owner, 21 Dec, B3): ○ leaves the bars it was in once; it can be added back from the list.
                .let { l -> if (!p.getBoolean("readGone", false)) l - Item.Read else l }
            else {
                fun was(b: Button) = p.getBoolean(b.name, true)
                val start = if (st == BarStyle.Sideways) barOrder.filter { it != Button.Unread && was(it) }.map {
                    when (it) { Button.Previous -> Item.Back; Button.Next -> Item.Forward; Button.Ai -> Item.Ai; Button.FullText -> Item.FullText; else -> Item.Star }
                } else defaultItems(st).filter { i ->
                    when (i) {
                        Item.Read -> was(Button.Unread); Item.Star -> was(Button.Star); Item.Ai -> was(Button.Ai); Item.FullText -> was(Button.FullText)
                        Item.Up -> was(Button.Previous); Item.Down -> was(Button.Next); Item.UpDown -> was(Button.Previous) || was(Button.Next)
                        else -> true
                    }
                }
                if (start != defaultItems(st)) items[st] = start
            }
        }
        if (!p.getBoolean("readGone", false)) p.edit {
            items.forEach { (st, l) -> putString("items_" + st.name, l.joinToString(",") { it.name }) }
            putBoolean("readGone", true)
        }
        ready = true
    }

    fun on(b: Button): Boolean = shown[b] ?: true

    /**
     * Lede (owner, 21 Dec, bar-button-picker mock-ups): what can sit in the bar. Any action the article page has, and
     * the ways to change story: ‹ › slide the story sideways, ↑ ↓ move it up or down, alone or as a joined pair.
     */
    enum class Item(val label: String, val word: String, val pair: Boolean = false, val nav: Boolean = false) {
        Read("Read / unread", "Read"),
        Star("Star", "Star"),
        Ai("AI summary", "AI"),
        FullText("Full article", "Full text"),
        Share("Share link", "Share"),
        ReadAloud("Read aloud", "Listen"),
        Translate("Translate", "Translate"),
        Browser("Open in browser", "Browser"),
        CopyLink("Copy link", "Copy"),
        Picture("Share as a picture", "Picture"),
        ReadingSettings("Reading settings", "Text"),
        Back("‹  Previous story (slides sideways)", "Previous", nav = true),
        Forward("›  Next story (slides sideways)", "Next", nav = true),
        Up("↑  Previous story (moves down)", "Previous", nav = true),
        Down("↓  Next story (moves up)", "Next", nav = true),
        SidePair("‹ ›  joined (slide sideways)", "", pair = true, nav = true),
        UpDown("↑ ↓  joined (move up and down)", "", pair = true, nav = true);

        /** Lede (25 Dec): the name without the arrows drawn before it, for TalkBack. */
        val said: String get() = label.trimStart('‹', '›', '↑', '↓', ' ')
    }

    /** The most buttons the bar takes (a joined pair counts as two). */
    const val MOST = 7

    private val items = mutableStateMapOf<BarStyle, List<Item>>()

    fun defaultItems(style: BarStyle): List<Item> = when (style) {
        // Lede (owner, 21 Dec, star mock-up B3): no ○; the star shows read and unread too (hold it to change).
        // Lede (owner, 22 Dec): listen, full article, next story, AI, star, left to right; the top keeps ✕, translate, share.
        BarStyle.Arrows -> listOf(Item.ReadAloud, Item.FullText, Item.Down, Item.Ai, Item.Star)
        BarStyle.SmartRss -> listOf(Item.ReadAloud, Item.FullText, Item.Up, Item.Down, Item.Ai, Item.Star) // Lede (owner, 26 Dec, mock-up)
        BarStyle.Sideways -> listOf(Item.Back, Item.Ai, Item.FullText, Item.Star, Item.Forward)
    }

    /** The bar's buttons for [style], in order. */
    fun itemsFor(style: BarStyle): List<Item> = items[style] ?: defaultItems(style)

    /** The bar's buttons for the style in use. */
    val bar: List<Item> get() = itemsFor(barStyle)

    fun weight(list: List<Item>) = list.sumOf { if (it.pair) 2 else 1 }

    private fun save(context: Context, style: BarStyle, list: List<Item>) {
        items[style] = list
        context.applicationContext.ledePrefs(FILE).edit { putString("items_" + style.name, list.joinToString(",") { it.name }) }
    }

    /** Puts [item] at [index] (an item already elsewhere in the bar swaps places with the one there); null removes. */
    fun put(context: Context, style: BarStyle, index: Int, item: Item?) {
        val list = itemsFor(style).toMutableList()
        if (index !in list.indices) return
        if (item == null) { list.removeAt(index); save(context, style, list); return }
        val j = list.indexOf(item)
        if (j >= 0) { list[j] = list[index]; list[index] = item }
        else {
            if (weight(list) - (if (list[index].pair) 2 else 1) + (if (item.pair) 2 else 1) > MOST) return
            list[index] = item
        }
        save(context, style, list)
    }

    fun add(context: Context, style: BarStyle, item: Item) {
        val list = itemsFor(style)
        if (item in list || weight(list) + (if (item.pair) 2 else 1) > MOST) return
        save(context, style, list + item)
    }

    fun shift(context: Context, style: BarStyle, index: Int, by: Int) {
        val list = itemsFor(style).toMutableList()
        val j = index + by
        if (index !in list.indices || j !in list.indices) return
        val it = list.removeAt(index); list.add(j, it)
        save(context, style, list)
    }

    fun reset(context: Context, style: BarStyle) {
        items.remove(style)
        context.applicationContext.ledePrefs(FILE).edit { remove("items_" + style.name) }
    }

    /** Lede (owner, 21 Dec, board 4): the bar's buttons in the order you set (drag the handles on Bar & buttons). */
    val barOrder = androidx.compose.runtime.mutableStateListOf<Button>()

    fun move(context: Context, b: Button, by: Int) {
        val i = barOrder.indexOf(b); val j = i + by
        if (i < 0 || j !in barOrder.indices) return
        barOrder.removeAt(i); barOrder.add(j, b)
        context.applicationContext.ledePrefs(FILE).edit { putString("barOrder", barOrder.joinToString(",") { it.name }) }
    }

    fun set(context: Context, b: Button, value: Boolean) {
        init(context)
        shown[b] = value
        context.applicationContext.ledePrefs(FILE).edit { putBoolean(b.name, value) }
    }

    /** How many buttons the bar shows (a joined pair counts as two). */
    val barCount: Int get() = weight(bar)

    /** True when the bottom bar has nothing left to show. */
    val barEmpty: Boolean get() = bar.isEmpty()
}

/** The switches, for Bar & buttons: the top of the article, then its bar. */
@Composable
fun ArticleButtonSwitches() {
    val context = LocalContext.current
    ArticleButtons.init(context)
    val step = with(LocalDensity.current) { 56.dp.toPx() }
    @Composable
    fun rows(top: Boolean) {
        (if (top) ArticleButtons.Button.entries.filter { it.top } else ArticleButtons.barOrder.toList()).forEach { b ->
            androidx.compose.runtime.key(b) {
                val on = ArticleButtons.on(b)
                SettingItem(title = b.label, desc = b.line, onClick = { ArticleButtons.set(context, b, !on) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // The handle: drag it up or down and the row steps past its neighbours.
                        if (!top) Icon(
                            Icons.Outlined.DragHandle,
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
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_top_of_the_article), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 2.dp))
    SettingGroup { rows(true) }
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_article_s_bar), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 2.dp))
    // Lede (owner, 26 Dec, mock-up): each choice shows its own bar, with the buttons it has now.
    SettingGroup {
        ArticleButtons.BarStyle.entries.forEach { st ->
            Row(
                Modifier.fillMaxWidth().searchHighlight(st.label)
                    .pickOne(ArticleButtons.barStyle == st) { ArticleButtons.setBarStyle(context, st) }
                    .padding(start = 20.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(st.label, style = MaterialTheme.typography.rowTitle)
                    Text(st.line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MiniArticleBar(st, Modifier.padding(top = 8.dp))
                }
                RadioButton(selected = ArticleButtons.barStyle == st, onClick = null, modifier = Modifier.padding(start = 16.dp, end = 4.dp))
            }
        }
    }
    SettingGroup {
        SettingItem(title = "Words under the buttons", desc = "Read, Star, AI… under each one", onClick = { ArticleButtons.setWords(context, !ArticleButtons.words) }) {
            RYSwitch(activated = ArticleButtons.words) { ArticleButtons.setWords(context, !ArticleButtons.words) }
        }
    }
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_its_buttons_switch_on_or_off), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 2.dp))
    BarButtonsEditor()
}
