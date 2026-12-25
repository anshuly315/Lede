/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.component.base

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import me.ash.reader.ui.page.settings.LocalInteractionSources
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.contrastRatio
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.ui.page.settings.LocalSwitchLabel

@Composable
fun RYSwitch(
    modifier: Modifier = Modifier,
    activated: Boolean,
    enable: Boolean = true,
    /** Lede (audit, 24 Dec, A11Y-01): what a screen reader calls this switch, for one that is not inside a settings row (those name it themselves). */
    label: String? = null,
    onClick: (() -> Unit)? = null,
) {
    // Lede: drawn in the current look, so every switch in the app matches it.
    val style = BriefStyle
    val scheme = MaterialTheme.colorScheme
    val paper = style.paper
    // Lede (round 1, 21 Dec): named after its row for a screen reader.
    val spoken = label ?: LocalSwitchLabel.current
    val named = if (spoken.isNullOrBlank()) modifier else modifier.semantics { contentDescription = spoken }
    val glass = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val classic = !paper && style.design == DesignStyle.Classic
    val dark = scheme.surface.luminance() < 0.5f
    // Lede (owner, 10 Dec): E-ink draws its own square switch (Material's is always a round pill).
    if (paper) {
        EinkSwitch(modifier = named, activated = activated, enable = enable, onClick = onClick)
        return
    }
    val colors = when {
        // Glass: a see-through track with a light rim and a white thumb.
        glass -> SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = scheme.primary.copy(alpha = 0.7f), checkedBorderColor = Color.White.copy(alpha = 0.5f),
            checkedIconColor = scheme.primary,
            // Lede (6 Dec): in light mode an off switch was white on white; give it a grey thumb and rim.
            uncheckedThumbColor = if (dark) Color.White.copy(alpha = 0.9f) else scheme.outline,
            uncheckedTrackColor = (if (dark) Color.White.copy(alpha = 0.12f) else scheme.surfaceContainerHighest),
            uncheckedBorderColor = if (dark) Color.White.copy(alpha = 0.35f) else scheme.outline,
        )
        // Lede (26 Dec): by night the tick was near-black on the dark thumb (1.3 : 1); where it can't be read it takes the track's colour.
        else -> SwitchDefaults.colors(checkedIconColor = scheme.onPrimaryContainer.takeIf { contrastRatio(it, scheme.onPrimary) >= 4.5f } ?: scheme.primary)
    }
    Switch(
        modifier = named,
        checked = activated,
        enabled = enable,
        onCheckedChange = { onClick?.invoke() },
        // Classic: a plain thumb (no tick), like Material's classic switch; the others keep the tick.
        thumbContent = if (classic) null else ({ SwitchThumbIcon(checked = activated) }),
        colors = colors,
        interactionSource = LocalInteractionSources.current
    )
}

/**
 * Lede (owner, 10 Dec): the E-ink switch: a nearly square ink-outlined track and a square thumb,
 * ink when on and paper when off, the same size and tap behaviour as Material's switch. No ripple
 * and no slide, like the rest of E-ink.
 */
@Composable
private fun EinkSwitch(
    modifier: Modifier,
    activated: Boolean,
    enable: Boolean,
    onClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (enable) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f)
    val paperColor = scheme.surface
    val corner = Corner.Inner
    val shared = LocalInteractionSources.current
    val interaction = shared ?: androidx.compose.runtime.remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = activated,
                enabled = enable,
                role = Role.Switch,
                interactionSource = interaction,
                indication = null,
                onValueChange = { onClick?.invoke() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Material's switch size (52 x 32 dp), so rows don't shift between looks.
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .background(if (activated) ink else paperColor, RoundedCornerShape(corner))
                .border(1.5.dp, ink, RoundedCornerShape(corner))
                .padding(4.dp),
            contentAlignment = if (activated) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(if (activated) paperColor else ink, RoundedCornerShape(corner)),
                contentAlignment = Alignment.Center,
            ) {
                if (activated) Icon(Icons.Outlined.Check, contentDescription = null, tint = ink, modifier = Modifier.size(SwitchDefaults.IconSize))
            }
        }
    }
}

@Composable
fun SwitchThumbIcon(checked: Boolean, modifier: Modifier = Modifier) {
    val sizeModifier = modifier.size(SwitchDefaults.IconSize)
    if (checked) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            modifier = sizeModifier
        )
    }
}