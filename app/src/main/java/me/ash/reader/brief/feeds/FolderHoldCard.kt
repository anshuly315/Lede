package me.ash.reader.brief.feeds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.domain.model.group.Group
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.SelectedLook

/**
 * Lede (owner, 14 Dec): asks the folder options sheet (which owns the icon dialog and its picture picker) to open
 * the full icon picker for the folder it has fetched. Set from the hold card's "All icons"; the sheet clears it.
 */
object FolderIconRequest {
    var open by mutableStateOf(false)
}

/**
 * Lede (owner, 14 Dec): a held folder's menu as ONE card (it replaced the short list Open / Mark all as read /
 * Options / Colour and icon, which opened three different places): the folder with its counts and a pencil to
 * rename; Open, Mark read, Clear and More (the options sheet, for everything else); then, applied at once, its
 * colour, how that colour shows on this folder (side line, row tint, and in Expressive light feeds), and its icon.
 * In E-ink the colour rows are left out (folders have no colour there).
 *
 * Shown through the hold menu ([me.ash.reader.brief.motion.openHoldMenu] with `wide = true`), so the folder lifts
 * and the card sits right beside it, above when there is no room below.
 */
@Composable
fun ColumnScope.FolderHoldCard(
    group: Group,
    unread: Int,
    feedCount: Int,
    canRename: Boolean,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    onClear: () -> Unit,
    onRename: () -> Unit,
    onMore: () -> Unit,
    close: () -> Unit,
    /** Lede (owner, 26 Dec): the folder's feeds, where Lede reads them itself: a fifth button leaves them all out of refreshes. */
    pausable: List<String> = emptyList(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { GroupColours.load(context); GroupIcons.load(context); FeedsLayoutPrefs.init(context) }
    val paper = BriefStyle.paper
    val classic = BriefStyle.design == DesignStyle.Classic
    val scheme = MaterialTheme.colorScheme
    val colour = GroupColours.colourOf(group.id)
    val edge = colour ?: scheme.primary
    // Lede (owner, 18 Dec): the lifted folder is a still picture, so the card's own top shows this folder's side line and
    // row tint as they are now: a chip below changes them here at once (they were invisible until the card closed).
    val look = folderRowLook(group.id)
    Column(
        Modifier.fillMaxWidth()
            // The folder's colour down the card's start edge, like the side line on its row (only while it is on).
            .drawBehind { if (look?.line == true) drawRoundRect(look.colour, Offset(0f, 10.dp.toPx()), Size(3.dp.toPx(), 44.dp.toPx()), CornerRadius(2.dp.toPx())) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        // 1. Which folder this is: its icon and colour (they change live as you pick below), counts, rename.
        Row(
            // Lede (26 Dec): the tint is drawn rounded; the row itself isn't cut, which took the corners off E-ink's square pencil button.
            Modifier.drawBehind {
                if (look?.tint == true) drawRoundRect(look.colour.copy(alpha = if (scheme.surface.luminance() < 0.5f) 0.16f else 0.11f), cornerRadius = CornerRadius((if (paper) 4.dp else 12.dp).toPx()))
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GroupIconTile(group.id, size = 38.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$unread unread · " + if (feedCount == 1) "1 feed" else "$feedCount feeds",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (canRename) RoundButton(Icons.Outlined.Edit, "Rename", size = 36.dp, tint = null) { close(); onRename() }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.outlineVariant))
        Spacer(Modifier.height(10.dp))

        // 2. The four actions, each one line.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Action(Icons.Outlined.FolderOpen, "Open", tint = if (paper) null else edge) { close(); onOpen() }
            Action(Icons.Outlined.DoneAll, "Mark read", tint = null) { close(); onMarkRead() }
            Action(Icons.Outlined.DeleteSweep, "Clear", tint = null) { close(); onClear() }
            if (pausable.isNotEmpty()) {
                val paused = Paused.version.let { pausable.all(Paused::isPaused) }
                // The box stays open: the button turns into "Resume", so it shows what happened.
                Action(if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, if (paused) "Resume" else "Pause", tint = null) { Paused.setAll(pausable, !paused) }
            }
            Action(Icons.Outlined.MoreHoriz, "More", tint = null) { close(); onMore() }
        }

        // 3. Colour: Auto, then the palette, in one row that scrolls sideways. Not in E-ink.
        if (!paper) {
            Label("Colour")
            val chosen = GroupColours.colours[group.id]
            val dark = scheme.surface.luminance() < 0.5f
            val ring = SelectedLook.ring(true)
            val outline = scheme.outline
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Dot("Auto", null, chosen == null, ring, outline) { GroupColours.clear(context, group.id) }
                GroupColours.palette.forEach { (key, name, source) ->
                    val fill = remember(key, dark) { FeedAccent.toned(source, dark) }
                    Dot(name, fill, chosen == key, ring, outline) { GroupColours.set(context, group.id, key) }
                }
            }
        }

        // 4. How colour shows on THIS folder, right under the colours it applies to (owner, 24 Dec, mock-up "folder box",
        // pick 2: it sat below Icon under a heading of its own, "Show colour as"). A screen reader still hears that
        // heading with each chip. Owner, 18 Dec: they were switches for every folder, so a tap on one folder's
        // card changed all of them). Settings keeps the switches for all folders, which a folder follows until set here.
        if (!paper) {
            Spacer(Modifier.height(8.dp))
            val id = group.id
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val line = look?.line == true
                val tint = look?.tint == true
                Chip("Side line", "Show colour as: Side line", line) { GroupColours.setLine(context, id, !line) }
                Chip("Row tint", "Show colour as: Row tint", tint) { GroupColours.setTint(context, id, !tint) }
                if (!classic) {
                    val light = GroupColours.lightOn(id)
                    Chip("Light feeds", "Show colour as: Light feeds", light) { GroupColours.setLight(context, id, !light) }
                }
            }
        }

        // 5. Icon: the folder, a few quick picks, and the full picker.
        Label("Icon")
        val current = GroupIcons.icons[group.id]
        val quick = listOf("newspaper", "public", "computer", "science")
        val ink = colour ?: scheme.onSurfaceVariant
        val ring = SelectedLook.ring(true)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconPick("Folder", current == null, ring, { GroupIcons.clear(context, group.id) }) {
                Icon(FolderClosedIconSmall, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            }
            quick.forEach { name ->
                val v = SymbolIcons.of(SymbolIcons.PREFIX + name) ?: return@forEach
                IconPick(name.replaceFirstChar { it.uppercase() }, current == SymbolIcons.PREFIX + name, ring, { GroupIcons.setSymbol(context, group.id, name) }) {
                    Icon(v, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            // Not three dots (More above is three dots): a grid, for "every icon".
            IconPick("All icons", false, ring, { close(); FolderIconRequest.open = true }, outlined = true) {
                Icon(Icons.Outlined.Apps, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Row(Modifier.padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RoundButton(icon: ImageVector, name: String, size: Dp, tint: Color?, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = BriefStyle.design == DesignStyle.Classic
    val shape = if (paper) RoundedCornerShape(4.dp) else CircleShape
    Box(
        Modifier.size(size).clip(shape)
            .then(
                when {
                    paper -> Modifier.border(1.dp, scheme.onSurface, shape)
                    tint != null -> Modifier.background(tint.copy(alpha = 0.24f))
                    classic -> Modifier.border(1.dp, scheme.outlineVariant, shape)
                    else -> Modifier.background(scheme.surfaceContainerHighest)
                },
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(size * 0.46f)) }
}

@Composable
private fun RowScope.Action(icon: ImageVector, label: String, tint: Color?, onClick: () -> Unit) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { // four or five share the row, also on a narrow phone
        RoundButton(icon, label, size = 46.dp, tint = tint, onClick = onClick)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

@Composable
private fun Dot(name: String, fill: Color?, on: Boolean, ring: Color, outline: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name; selected = on },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(28.dp)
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

@Composable
private fun IconPick(name: String, on: Boolean, ring: Color, onClick: () -> Unit, outlined: Boolean = false, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(if (paper) 4.dp else if (BriefStyle.design == DesignStyle.Classic) 6.dp else 12.dp)
    Box(
        Modifier.size(38.dp).clip(shape)
            .then(
                when {
                    on -> Modifier.border(2.dp, ring, shape)
                    outlined || paper -> Modifier.border(1.dp, scheme.outlineVariant, shape)
                    else -> Modifier.background(scheme.surfaceContainerHighest)
                },
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name; selected = on },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Chip(label: String, said: String, on: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = Corner.Pill
    Box(
        Modifier.clip(shape)
            .then(if (on) Modifier.background(scheme.primary) else Modifier.border(1.dp, scheme.outlineVariant, shape))
            .clickable(role = Role.Switch, onClick = onClick)
            .semantics { selected = on; contentDescription = said }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(label, modifier = Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (on) scheme.onPrimary else scheme.onSurface, maxLines = 1)
    }
}
