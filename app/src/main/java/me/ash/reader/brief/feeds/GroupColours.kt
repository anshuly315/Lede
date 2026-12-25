package me.ash.reader.brief.feeds

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.brief.backup.ledePrefs
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.SheetSection
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.component.base.RYSwitch

/**
 * Lede (owner, 13 Dec, card "A: icon only"): a colour chosen for a folder. Like [GroupIcons], folders have
 * no field of their own for it, so the choice is kept here by group id (a palette key, not a colour, so it
 * is worked out for the theme when drawn). The folder's small icon and its soft tile take the colour; the
 * row, its count and its text stay as they are. E-ink shows no colour (the choice is kept). Backups carry
 * the colours by group name ([export], [restore]).
 */
object GroupColours {
    private const val PREFS = "group_colours"
    /** Keys for "this folder's stories take its colour too" (commit 2): stored beside the colour. */
    private const val STORIES = "stories:"
    /** Lede (owner, 18 Dec): this folder's own side line / row tint / light feeds, set from its hold card. A folder
     *  with no entry follows the switch for all folders (Settings). Stored as true or false beside the colour. */
    private const val LINE = "line:"
    private const val TINT = "tint:"
    private const val LIGHT = "light:"
    private val PREFIXES = listOf(STORIES, LINE, TINT, LIGHT)
    private fun idOf(key: String): String = PREFIXES.firstOrNull { key.startsWith(it) }?.let { key.removePrefix(it) } ?: key

    /** The palette: key, name, source colour. Auto (no key) is today's look. */
    val palette: List<Triple<String, String, Int>> = listOf(
        Triple("blue", "Blue", 0xFF3D6FD9.toInt()),
        Triple("purple", "Purple", 0xFF8A5BD6.toInt()),
        Triple("pink", "Pink", 0xFFD6559B.toInt()),
        Triple("red", "Red", 0xFFD64550.toInt()),
        Triple("orange", "Orange", 0xFFE8622C.toInt()),
        Triple("amber", "Amber", 0xFFC28A1A.toInt()),
        Triple("green", "Green", 0xFF2E9E6B.toInt()),
        Triple("teal", "Teal", 0xFF1F9AA8.toInt()),
        Triple("slate", "Slate", 0xFF5F6B7A.toInt()),
    )

    /** Group id → palette key, observed by the Feeds page. */
    val colours = mutableStateMapOf<String, String>()
    /** Group ids whose stories take the folder's colour on their feed colour line. */
    val stories = mutableStateMapOf<String, Boolean>()
    /** Group id → this folder's own choice (absent = follow the switch for all folders). */
    val lines = mutableStateMapOf<String, Boolean>()
    val tints = mutableStateMapOf<String, Boolean>()
    val lights = mutableStateMapOf<String, Boolean>()
    private fun mapFor(prefix: String) = when (prefix) { LINE -> lines; TINT -> tints; else -> lights }
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.ledePrefs(PREFS)

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        prefs(context).all.forEach { (k, v) ->
            if (k.startsWith(STORIES)) { if (v == true) stories[k.removePrefix(STORIES)] = true }
            else if (k.startsWith(LINE) || k.startsWith(TINT) || k.startsWith(LIGHT)) {
                val prefix = PREFIXES.first { k.startsWith(it) }
                if (v is Boolean) mapFor(prefix)[k.removePrefix(prefix)] = v
            }
            else if (v is String && palette.any { it.first == v }) colours[k] = v
        }
    }

    fun set(context: Context, groupId: String, key: String) {
        if (palette.none { it.first == key }) return
        prefs(context).edit { putString(groupId, key) }
        colours[groupId] = key
    }

    /** Back to Auto (today's look). The stories switch goes with it. */
    fun clear(context: Context, groupId: String) {
        prefs(context).edit { remove(groupId); remove(STORIES + groupId) }
        colours.remove(groupId)
        stories.remove(groupId)
    }

    fun setStories(context: Context, groupId: String, on: Boolean) {
        prefs(context).edit { if (on) putBoolean(STORIES + groupId, true) else remove(STORIES + groupId) }
        if (on) stories[groupId] = true else stories.remove(groupId)
    }

    private fun setOwn(context: Context, prefix: String, groupId: String, on: Boolean) {
        prefs(context).edit { putBoolean(prefix + groupId, on) }
        mapFor(prefix)[groupId] = on
    }

    /** This folder's side line, row tint and (Expressive) light feeds: its own choice, else the switch for all folders. */
    fun lineOn(groupId: String): Boolean = lines[groupId] ?: FeedsLayoutPrefs.folderLine
    fun tintOn(groupId: String): Boolean = tints[groupId] ?: FeedsLayoutPrefs.folderTint
    fun lightOn(groupId: String): Boolean = lights[groupId] ?: FeedsLayoutPrefs.lightFeeds
    fun setLine(context: Context, groupId: String, on: Boolean) = setOwn(context, LINE, groupId, on)
    fun setTint(context: Context, groupId: String, on: Boolean) = setOwn(context, TINT, groupId, on)
    fun setLight(context: Context, groupId: String, on: Boolean) = setOwn(context, LIGHT, groupId, on)

    /** The group was deleted: its colour and its own choices go. */
    fun forget(context: Context, groupId: String) {
        clear(context, groupId)
        prefs(context).edit { remove(LINE + groupId); remove(TINT + groupId); remove(LIGHT + groupId) }
        lines.remove(groupId); tints.remove(groupId); lights.remove(groupId)
    }

    /** Forgets the colours of groups that no longer exist ([groupIds]: every group's id). */
    fun sweep(context: Context, groupIds: Collection<String>) {
        val known = groupIds.toHashSet()
        val gone = prefs(context).all.keys.filterNot { idOf(it) in known }
        if (gone.isNotEmpty()) {
            prefs(context).edit { gone.forEach { remove(it) } }
            Handler(Looper.getMainLooper()).post {
                gone.forEach {
                    val id = idOf(it)
                    when {
                        it.startsWith(STORIES) -> stories.remove(id)
                        it.startsWith(LINE) -> lines.remove(id)
                        it.startsWith(TINT) -> tints.remove(id)
                        it.startsWith(LIGHT) -> lights.remove(id)
                        else -> colours.remove(id)
                    }
                }
            }
        }
    }

    /** The folders' colours for a backup, by group name: name → key, and "stories:" + name → "on". */
    suspend fun export(context: Context, groups: List<Pair<String, String>>): Map<String, String> =
        withContext(Dispatchers.IO) {
            val p = prefs(context)
            val out = LinkedHashMap<String, String>()
            for ((id, name) in groups) {
                p.getString(id, null)?.let { out[name] = it }
                if (p.getBoolean(STORIES + id, false)) out[STORIES + name] = "on"
                for (prefix in listOf(LINE, TINT, LIGHT)) if (p.contains(prefix + id)) out[prefix + name] = if (p.getBoolean(prefix + id, false)) "on" else "off"
            }
            out
        }

    /** Puts a backup's colours back on the groups with the same names; unknown keys are skipped. */
    suspend fun restore(context: Context, groups: List<Pair<String, String>>, saved: Map<String, String>) =
        withContext(Dispatchers.Main) {
            load(context)
            for ((id, name) in groups) {
                saved[name]?.let { set(context, id, it) }
                if (saved[STORIES + name] == "on" && colours[id] != null) setStories(context, id, true)
                for (prefix in listOf(LINE, TINT, LIGHT)) saved[prefix + name]?.let { setOwn(context, prefix, id, it == "on") }
            }
        }

    /** The folder's colour for this theme, or null for Auto (and always null in E-ink). */
    @Composable
    fun colourOf(groupId: String?): Color? {
        if (groupId == null || BriefStyle.paper) return null
        val context = LocalContext.current
        LaunchedEffect(Unit) { load(context) }
        val key = colours[groupId] ?: FeedsSample.colours[groupId] ?: return null
        val source = palette.firstOrNull { it.first == key }?.third ?: return null
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        // The palette's own hue and strength at a tone that reads on light, dark and AMOLED pages.
        return remember(key, dark) { FeedAccent.toned(source, dark) }
    }

    /** True when this folder's stories take its colour on their feed colour line. */
    fun storiesOn(groupId: String?): Boolean = groupId != null && stories[groupId] == true && colours[groupId] != null
}

/** The soft wash a coloured folder's tile takes (about 17 % of the colour over the surface). */
/** Lede (owner, 14 Dec): whether an open folder's feeds are drawn as lighter cards on the folder's card: Expressive only, and the switch on. */
@Composable
fun lightFeedCards(groupId: String? = null): Boolean {
    val context = LocalContext.current
    FeedsLayoutPrefs.init(context)
    LaunchedEffect(Unit) { GroupColours.load(context) }
    // Lede (owner, 18 Dec): per folder: the folder's own choice (its hold card), else the switch for all folders.
    val on = if (groupId.isNullOrEmpty()) FeedsLayoutPrefs.lightFeeds else GroupColours.lightOn(groupId)
    return on && !BriefStyle.paper &&
        BriefStyle.design != DesignStyle.Classic
}

@Composable
fun groupTileWash(colour: Color): Color = colour.copy(alpha = 0.18f).compositeOver(MaterialTheme.colorScheme.surface)

/**
 * Lede (owner, 13 Dec): the "Colour" row in a folder's options: Auto (a dashed ring) and the nine colours as
 * round swatches; a tap applies at once. In E-ink a short note instead (colours show in Classic and Expressive).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupColourPicker(
    groupId: String?,
    /** Lede (owner, 13 Dec): the same row at the top of the folder's icon dialog (tap the folder in its options),
     *  so icon and colour are chosen in one place: a dialog-style label, smaller swatches, no stories switch. */
    inDialog: Boolean = false,
    /** Lede (owner, 13 Dec): the sheet's "Icon" row, drawn under the colours and above the stories switch. */
    iconRow: (@Composable () -> Unit)? = null,
) {
    if (groupId.isNullOrEmpty()) return
    if (inDialog && BriefStyle.paper) return
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupColours.load(context) }
    Column(Modifier.fillMaxWidth().padding(bottom = if (inDialog) 12.dp else 20.dp)) {
        if (inDialog) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_colour), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(4.dp))
        } else SheetSection("Colour")
        if (BriefStyle.paper) {
            Text(
                "Colours show in Classic and Expressive",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            iconRow?.invoke()
            return@Column
        }
        val chosen = GroupColours.colours[groupId]
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val ring = SelectedLook.ring(true)
        val outline = MaterialTheme.colorScheme.outline
        val target = if (inDialog) 40.dp else 44.dp
        val dot = if (inDialog) 28.dp else 32.dp
        FlowRow(horizontalArrangement = Arrangement.spacedBy(if (inDialog) 0.dp else 4.dp), verticalArrangement = Arrangement.spacedBy(if (inDialog) 0.dp else 4.dp)) {
            @Composable
            fun Swatch(name: String, fill: Color?, on: Boolean, onClick: () -> Unit) {
                Box(
                    Modifier.size(target).clip(CircleShape)
                        .clickable(role = Role.RadioButton, onClick = onClick)
                        .semantics { contentDescription = name; selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(dot)
                            .then(if (on) Modifier.border(2.dp, ring, CircleShape).padding(4.dp) else Modifier)
                            .clip(CircleShape)
                            .then(
                                if (fill != null) Modifier.background(fill)
                                else Modifier.drawBehind {
                                    val w = 1.5.dp.toPx()
                                    drawCircle(outline, radius = size.minDimension / 2f - w / 2f, style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                                },
                            ),
                    )
                }
            }
            Swatch("Auto", null, chosen == null) { GroupColours.clear(context, groupId) }
            GroupColours.palette.forEach { (key, name, source) ->
                val fill = remember(key, dark) { FeedAccent.toned(source, dark) }
                Swatch(name, fill, chosen == key) { GroupColours.set(context, groupId, key) }
            }
        }
        iconRow?.invoke()
        if (!inDialog) GroupColourStoriesRow(groupId, Modifier.padding(top = 8.dp))
    }
}

/**
 * Lede (13 Dec, an extra, off by default): the folder's stories take its colour on their feed colour line. Only a
 * folder with a colour of its own has the switch. Its own piece since 24 Dec, so the folder's "More" page can keep
 * it when it leaves the colours out (they are in the long-press box).
 */
@Composable
fun GroupColourStoriesRow(groupId: String?, modifier: Modifier = Modifier) {
    if (groupId.isNullOrEmpty() || BriefStyle.paper) return
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupColours.load(context) }
    if (GroupColours.colours[groupId] == null) return
    val on = GroupColours.stories[groupId] == true
    Row(
        modifier.fillMaxWidth()
            .clickable(role = Role.Switch) { GroupColours.setStories(context, groupId, !on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_colour_its_stories_too), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "The feed colour line on this folder's stories uses the folder's colour",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RYSwitch(activated = on, label = androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_colour_its_stories_too)) { GroupColours.setStories(context, groupId, !on) }
    }
}

/**
 * Lede (owner, 13 Dec): the folder sheet's "Icon" row, so the common choices are one tap away: the icon in use
 * (selected), the plain folder and a few symbols, then More for the full dialog (emoji, a picture, every symbol).
 * A tap applies at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupIconQuickRow(groupId: String?, onMore: () -> Unit) {
    if (groupId.isNullOrEmpty()) return
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupIcons.load(context) }
    val current = GroupIcons.icons[groupId]
    val quick = listOf("newspaper", "public", "computer", "science", "money")
    val ink = GroupColours.colourOf(groupId) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val ring = SelectedLook.ring(true)
    Text(
        "Icon",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        @Composable
        fun Tile(name: String, on: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .then(if (on) Modifier.border(2.dp, ring, CircleShape) else Modifier)
                    .clickable(role = Role.RadioButton, onClick = onClick)
                    .semantics { contentDescription = name; selected = on },
                contentAlignment = Alignment.Center,
            ) { content() }
        }
        // A chosen emoji, picture or other symbol first, as it is.
        val custom = current != null && quick.none { SymbolIcons.PREFIX + it == current }
        if (custom) Tile("Current icon", true, {}) { GroupIconTile(groupId, size = 36.dp) }
        Tile("Folder", current == null, { GroupIcons.clear(context, groupId) }) {
            Icon(FolderClosedIconSmall, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        }
        quick.forEach { name ->
            val v = SymbolIcons.of(SymbolIcons.PREFIX + name) ?: return@forEach
            Tile(name.replaceFirstChar { it.uppercase() }, current == SymbolIcons.PREFIX + name, { GroupIcons.setSymbol(context, groupId, name) }) {
                Icon(v, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
            }
        }
        Tile("More icons", false, onMore) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Lede (owner, 14 Dec): folder names on the Feeds page are serif in Classic, like the masthead and the headlines;
 * every other style (and E-ink) keeps the app's own font. Null = leave the style's font alone.
 */
fun folderNameFont(): FontFamily? =
    if (BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper)
        FontFamily.Serif
    else null

/** Lede (owner, 18 Dec): what a folder's row shows: its colour, and whether the side line and the tint are on. */
class FolderRowLook(val colour: Color, val line: Boolean, val tint: Boolean)

/**
 * Lede (owner, 18 Dec): a folder's side line and tint follow its own choice (hold card) or the switch for all folders.
 * A coloured folder shows them in its colour. A folder on Auto shows only what was switched on for it alone (else a
 * tap on its hold card would seem to do nothing), in the theme's main colour. Null in E-ink, or when nothing shows.
 */
@Composable
fun folderRowLook(groupId: String): FolderRowLook? {
    if (BriefStyle.paper) return null
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupColours.load(context) }
    val own = GroupColours.colourOf(groupId)
    val line = if (own != null) GroupColours.lineOn(groupId) else GroupColours.lines[groupId] == true
    val tint = if (own != null) GroupColours.tintOn(groupId) else GroupColours.tints[groupId] == true
    if (!line && !tint) return null
    return FolderRowLook(own ?: MaterialTheme.colorScheme.primary, line, tint)
}

/**
 * Lede (owner, 13 Dec): a coloured folder's row on the Feeds page: the side line (Settings, on by default) and the
 * soft tint (off by default), each a switch for all folders. Nothing for folders on Auto, and nothing in E-ink.
 */
@Composable
fun Modifier.groupRowColour(groupId: String, line: Boolean = true): Modifier {
    val context = LocalContext.current
    FeedsLayoutPrefs.init(context)
    val look = folderRowLook(groupId) ?: return this
    val colour = look.colour
    val showLine = line && look.line
    val tint = look.tint
    if (!showLine && !tint) return this
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val classic = BriefStyle.design == DesignStyle.Classic
    // Faint, so the name and count keep their contrast: a little more on dark pages, subtler in Classic.
    val wash = (if (dark) 0.12f else 0.08f) * (if (classic) 0.7f else 1f)
    return this.drawBehind {
        if (tint) drawRect(colour.copy(alpha = wash))
        if (showLine) {
            val w = 3.dp.toPx()
            val inset = 8.dp.toPx()
            if (size.height > inset * 2) drawRoundRect(
                colour,
                Offset(4.dp.toPx(), inset),
                Size(w, size.height - inset * 2),
                CornerRadius(w / 2f),
            )
        }
    }
}
