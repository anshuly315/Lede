package me.ash.reader.brief.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Lede (owner, 9 Dec): the one look for "this is the chosen one", used by every picker (colour
 * swatches, design style tiles, glass looks, contrast, choice sheets, Advanced pills, the bottom
 * bar's pill), so they can't drift apart again.
 *
 * Selected: a soft secondaryContainer fill, a 2 dp primary ring and a bold label in
 * onSecondaryContainer. Unselected: no fill and a 1 dp outlineVariant hairline, regular weight.
 * E-ink: grey fill (surfaceContainerHigh) and an ink ring.
 */
object SelectedLook {
    @Composable
    fun fill(selected: Boolean): Color {
        val scheme = MaterialTheme.colorScheme
        val target = when {
            !selected -> Color.Transparent
            BriefStyle.paper -> scheme.surfaceContainerHigh
            else -> scheme.secondaryContainer
        }
        return animateColorAsState(target, label = "selectedFill").value
    }

    @Composable
    fun ring(selected: Boolean): Color {
        val scheme = MaterialTheme.colorScheme
        val target = when {
            !selected -> scheme.outlineVariant
            BriefStyle.paper -> scheme.onSurface
            else -> scheme.primary
        }
        return animateColorAsState(target, label = "selectedRing").value
    }

    @Composable
    fun content(selected: Boolean): Color {
        val scheme = MaterialTheme.colorScheme
        val target = if (selected && !BriefStyle.paper) scheme.onSecondaryContainer else scheme.onSurface
        return animateColorAsState(target, label = "selectedContent").value
    }

    fun weight(selected: Boolean): FontWeight = if (selected) FontWeight.Bold else FontWeight.Normal

    val Ring = 2.dp
    val Hairline = 1.dp
}

/** The shared selected look as a modifier: soft fill and 2 dp ring when [selected], a hairline when not. */
fun Modifier.selectedLook(selected: Boolean, shape: Shape, hairline: Boolean = true): Modifier = composed {
    val fill = SelectedLook.fill(selected)
    val ring = SelectedLook.ring(selected)
    val width by animateDpAsState(if (selected) SelectedLook.Ring else SelectedLook.Hairline, label = "selectedWidth")
    this.background(fill, shape)
        .then(if (selected || hairline) Modifier.border(width, ring, shape) else Modifier)
}

/** [selectedLook] and then a clip to [shape], for clickable tiles and pills. */
fun Modifier.selectedLookClip(selected: Boolean, shape: Shape, hairline: Boolean = true): Modifier =
    this.selectedLook(selected, shape, hairline).then(Modifier.clip(shape))

/**
 * Lede (owner, 9 Dec): Material's FilterChip in the shared selected look: soft fill, 2 dp primary
 * ring and a bold label when chosen; a hairline and regular weight when not. Files import it as
 * `FilterChip`, so every chip in the app looks the same.
 */
/**
 * Lede (owner, 25 Dec): the ink of a banner that chips are drawn on (the Front page's time-of-day header); null
 * anywhere else, where a chip keeps the page's ink.
 */
val LocalBannerInk = androidx.compose.runtime.compositionLocalOf<Color?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedeFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // Lede (owner, 25 Dec, the Front page's top in Classic): on a banner the chip not chosen takes the banner's ink.
    // Its words were the page's dark ink on the night sky (1.2 : 1).
    val bannerInk = LocalBannerInk.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontWeight = SelectedLook.weight(selected)),
            ) { label() }
        },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        // Lede (owner, 10 Dec): E-ink chips are nearly square, like its other controls.
        shape = if (BriefStyle.paper) RoundedCornerShape(Corner.Inner) else FilterChipDefaults.shape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SelectedLook.fill(true),
            selectedLabelColor = SelectedLook.content(true),
            selectedLeadingIconColor = SelectedLook.content(true),
            selectedTrailingIconColor = SelectedLook.content(true),
            containerColor = Color.Transparent,
            labelColor = bannerInk ?: scheme.onSurface,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = bannerInk?.copy(alpha = 0.6f) ?: SelectedLook.ring(false),
            selectedBorderColor = SelectedLook.ring(true),
            borderWidth = SelectedLook.Hairline,
            selectedBorderWidth = SelectedLook.Ring,
        ),
    )
}
