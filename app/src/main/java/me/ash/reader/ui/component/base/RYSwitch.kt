/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.component.base

import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import me.ash.reader.ui.page.settings.LocalInteractionSources

@Composable
fun RYSwitch(
    modifier: Modifier = Modifier,
    activated: Boolean,
    enable: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    // Lede: drawn in the current look, so every switch in the app matches it.
    val style = me.ash.reader.brief.ui.style.BriefStyle
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val paper = style.paper
    val glass = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val classic = !paper && style.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val dark = scheme.surface.luminance() < 0.5f
    val colors = when {
        // E-ink: ink and paper only, with an ink outline either way.
        paper -> SwitchDefaults.colors(
            checkedThumbColor = scheme.surface, checkedTrackColor = scheme.onSurface, checkedBorderColor = scheme.onSurface,
            checkedIconColor = scheme.onSurface,
            uncheckedThumbColor = scheme.onSurface, uncheckedTrackColor = scheme.surface, uncheckedBorderColor = scheme.onSurface,
        )
        // Glass: a see-through track with a light rim and a white thumb.
        glass -> SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = scheme.primary.copy(alpha = 0.7f), checkedBorderColor = Color.White.copy(alpha = 0.5f),
            checkedIconColor = scheme.primary,
            // Lede (6 Dec): in light mode an off switch was white on white; give it a grey thumb and rim.
            uncheckedThumbColor = if (dark) Color.White.copy(alpha = 0.9f) else scheme.outline,
            uncheckedTrackColor = (if (dark) Color.White.copy(alpha = 0.12f) else scheme.surfaceContainerHighest),
            uncheckedBorderColor = if (dark) Color.White.copy(alpha = 0.35f) else scheme.outline,
        )
        else -> SwitchDefaults.colors()
    }
    Switch(
        modifier = modifier,
        checked = activated,
        enabled = enable,
        onCheckedChange = { onClick?.invoke() },
        // Classic: a plain thumb (no tick), like Material's classic switch; the others keep the tick.
        thumbContent = if (classic) null else ({ SwitchThumbIcon(checked = activated) }),
        colors = colors,
        interactionSource = LocalInteractionSources.current
    )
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