package me.ash.reader.brief.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import me.ash.reader.R

/**
 * Lede (25 Dec, TalkBack): the dimmed page behind a menu, which a tap closes. It holds no words, so it was read as
 * "unlabelled". Only for a cover that stands on its own: words inside it would no longer be read.
 */
@Composable
fun Modifier.tapCloses(enabled: Boolean = true, onClose: () -> Unit): Modifier {
    val close = stringResource(R.string.close)
    return clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled, onClickLabel = close, onClick = onClose)
        .semantics { contentDescription = close }
}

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

/** Lede (25 Dec): one of several, drawn as chosen or not. A plain click let TalkBack say its name and never which one is chosen. */
fun Modifier.pickOne(on: Boolean, onPick: () -> Unit): Modifier = selectable(selected = on, role = Role.RadioButton, onClick = onPick)

/** Lede (25 Dec): one of several that are on or off each for itself (the topics to follow). */
fun Modifier.pickAny(on: Boolean, onFlip: () -> Unit): Modifier = toggleable(value = on, role = Role.Checkbox, onValueChange = { onFlip() })

/** Lede (25 Dec): beside the tap of a row that folds something open under it: TalkBack says "expanded" or "collapsed" with its name. */
fun Modifier.foldsOpen(open: Boolean, onFlip: () -> Unit): Modifier =
    semantics { if (open) collapse { onFlip(); true } else expand { onFlip(); true } }

/** Lede (25 Dec): for a Surface with `selected`, one of several: its state is told by the Surface, what it is by this. */
fun Modifier.asOneOfSeveral(): Modifier = semantics { role = Role.RadioButton }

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
