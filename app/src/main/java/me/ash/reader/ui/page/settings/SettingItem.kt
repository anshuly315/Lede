/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.page.settings

import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import me.ash.reader.brief.motion.holdHint
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow // Brief You
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.search.searchHighlight // Brief You
import me.ash.reader.ui.theme.palette.LocalTonalPalettes
import me.ash.reader.ui.theme.palette.onDark
import me.ash.reader.brief.ui.rowTitle // Brief You (Lede): design system type role
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.ui.LedeAdvanced
import me.ash.reader.brief.ui.LocalInSettingGroup
import me.ash.reader.brief.ui.PickAnchor
import me.ash.reader.brief.ui.RevealTitle
import me.ash.reader.brief.ui.SettingIconTile

val LocalInteractionSources = compositionLocalOf<MutableInteractionSource?> { null }

/** Lede (round 1, 21 Dec): the name a switch reads out with a screen reader; its row's title. Was a nameless "switch". */
val LocalSwitchLabel = compositionLocalOf<String?> { null }

@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: String,
    desc: String? = null,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    separatedActions: Boolean = false,
    /** The title's color; the usual one when unspecified. */ // Brief You
    titleColor: Color = Color.Unspecified,
    /** How many lines the description may take before it ends with "…": all it needs. */
    descMaxLines: Int = Int.MAX_VALUE, // Lede (owner, 9 and 25 Dec): long explanations were cut off
    /** Brief You: an icon is picked from the title when none is given (not for tick-mark choice rows). */
    autoIcon: Boolean = true,
    /** Lede (owner, 14 Dec): a drawn icon of its own (in place of [icon]), e.g. Colour mood's two-tone tiles. */
    iconContent: (@Composable () -> Unit)? = null,
    /** Lede (9 Dec): a long press, for rows that show hidden options when held. Buzzes with [LedeHaptics.reveal]. */
    onLongClick: (() -> Unit)? = null,
    /** Lede (owner, 9 Dec): whether the options [onLongClick] shows are open (the title's pill stays filled). */
    revealOpen: Boolean = false,
    onClick: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val tonalPalettes = LocalTonalPalettes.current
    LedeAdvanced.init(LocalContext.current)
    // Lede (owner, 12 Dec): the Descriptions switch is gone; rows inside pages always show their line.
    val interactionSource = remember { MutableInteractionSource() }
    val rowBounds = remember { androidx.compose.runtime.mutableStateOf<Rect?>(null) }
    val inGroup = LocalInSettingGroup.current // Brief You: in a joined card

    Surface(
        modifier = modifier
            .searchHighlight(title) // Brief You: the setting picked in the settings search blinks
            .then(
                // Lede (owner, 9 Dec): the row itself never reacts to a hold; only its dotted title does (RevealTitle)
                Modifier.onGloballyPositioned { rowBounds.value = it.boundsInWindow() } // Lede (21 Dec, round 5): where a short picker drops from
                    .clickable(enabled = enabled, interactionSource = interactionSource) { PickAnchor.note(rowBounds.value); onClick() }
            )
            .alpha(if (enabled) 1f else 0.5f),
        color = Color.Unspecified
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (inGroup) 20.dp else 24.dp, if (inGroup) 11.dp else 13.dp, 16.dp, if (inGroup) 11.dp else 13.dp), // Brief You: the card's padding (Lede: slimmer rows, 5 Dec)
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brief You: the icon sits in a tile that follows the design style (Smart RSS-like rows)
            val shownIcon = icon ?: if (iconContent == null && iconPainter == null && inGroup && autoIcon) me.ash.reader.brief.ui.settingIconFor(title) else null
            if (iconContent != null) {
                Box(Modifier.padding(end = if (inGroup) 16.dp else 24.dp)) { iconContent() }
            } else if (shownIcon != null) {
                SettingIconTile(shownIcon, null, Modifier.padding(end = if (inGroup) 16.dp else 24.dp)) // Lede (25 Dec): no name of its own, TalkBack read every row's name twice; (owner, 9 Dec): the hold mark moved from the icon to the title word
            } else {
                iconPainter?.let {
                    Icon(
                        modifier = Modifier
                            .padding(end = if (inGroup) 16.dp else 24.dp) // Brief You
                            .size(24.dp),
                        painter = it,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                if (onLongClick != null && enabled) {
                    RevealTitle(
                        text = title,
                        open = revealOpen,
                        onToggle = onLongClick,
                        onTap = onClick,
                        color = titleColor,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 4.dp),
                    )
                } else Text(
                    text = title,
                    color = titleColor, // Brief You
                    maxLines = 3, // Lede (owner, 9 Dec): long titles wrap instead of being cut off
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.rowTitle // Brief You (Lede): the row title role, 16 sp like every row
                )
                desc?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = descMaxLines, // Brief You
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            action?.let {
                if (separatedActions) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .size(1.dp, 32.dp),
                        color = tonalPalettes neutralVariant 80 onDark (tonalPalettes neutralVariant 30)
                    )
                }
                CompositionLocalProvider(LocalInteractionSources provides (if (separatedActions) null else interactionSource), LocalSwitchLabel provides title) {
                    Box(Modifier.padding(start = 16.dp)) {
                        it()
                    }
                }
            }
        }
    }
}
