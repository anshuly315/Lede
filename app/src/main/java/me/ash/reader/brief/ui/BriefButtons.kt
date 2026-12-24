package me.ash.reader.brief.ui

import me.ash.reader.brief.motion.menuJelly
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.glass.glassActive
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme

/**
 * Brief You: the app's buttons. They look like Material's, but follow the chosen design: in
 * Classic they are flat, square-cornered and lose their shadow (like Smart RSS); in Expressive
 * they are exactly Material's; with glass on, tonal buttons turn translucent. Used in place of
 * androidx.compose.material3's Button, FilledTonalButton, OutlinedButton and TextButton (same
 * parameters, so only the import differs).
 */
private val ClassicButtonShape = RoundedCornerShape(4.dp)

@Composable private fun classicButtons(): Boolean = BriefStyle.design == DesignStyle.Classic

/**
 * Lede (owner, 12 Dec): the shape for a Material button drawn directly (not through the buttons here):
 * nearly square in E-ink ([Corner.Inner]), Classic's 4 dp for a plain button, [default] (Material's pill) in Expressive.
 */
@Composable
fun ledeButtonShape(default: Shape = ButtonDefaults.shape): Shape = when {
    BriefStyle.paper -> RoundedCornerShape(Corner.Inner)
    // Lede (owner, 19 Dec, classic-buttons-mockup B): in Classic a plain button takes Classic's square corners,
    // like the buttons above; a caller's own shape (a circle…) stays as it is, and pills/chips are unchanged.
    classicButtons() && default == ButtonDefaults.shape -> ClassicButtonShape
    else -> default
}

@Composable
private fun tonalColors(colors: ButtonColors?): ButtonColors {
    if (colors != null) return colors
    val base = ButtonDefaults.filledTonalButtonColors()
    return if (glassActive()) base.copy(containerColor = base.containerColor.copy(alpha = 0.62f)) else base
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val classic = classicButtons()
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: if (classic) ClassicButtonShape else ButtonDefaults.shape,
        colors = colors,
        elevation = if (classic) null else elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Button(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (classicButtons()) {
        Button(onClick, modifier, enabled, ClassicButtonShape, colors, null, border, contentPadding, interactionSource, content)
    } else {
        androidx.compose.material3.Button(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val classic = classicButtons()
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: if (classic) ClassicButtonShape else ButtonDefaults.shape,
        colors = tonalColors(colors),
        elevation = if (classic) null else elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (classicButtons()) {
        FilledTonalButton(onClick, modifier, enabled, ClassicButtonShape, colors, null, border, contentPadding, interactionSource, content)
    } else {
        androidx.compose.material3.FilledTonalButton(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            colors = tonalColors(colors),
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: if (classicButtons()) ClassicButtonShape else ButtonDefaults.shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (classicButtons()) {
        OutlinedButton(onClick, modifier, enabled, ClassicButtonShape, colors, elevation, border, contentPadding, interactionSource, content)
    } else {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: if (classicButtons()) ClassicButtonShape else ButtonDefaults.textShape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TextButton(
    onClick: () -> Unit,
    shapes: ButtonShapes,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (classicButtons()) {
        TextButton(onClick, modifier, enabled, ClassicButtonShape, colors, elevation, border, contentPadding, interactionSource, content)
    } else {
        androidx.compose.material3.TextButton(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

/** Brief You: Material's drop-down menu, following the design (flat and outlined in Classic, see-through with glass). */
@Composable
fun BriefDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val classic = classicButtons()
    val glass = glassActive()
    val base = MaterialTheme.colorScheme.surfaceContainer
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(if (BriefStyle.paper) 2.dp else if (classic) 4.dp else 20.dp), // Lede (8 Dec): E-ink: square, an ink outline, no shadow
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, // Lede (owner, 6 Dec): solid, always readable (glass made it see-through)
        border = if (BriefStyle.paper) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface) else if (classic || glass) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        shadowElevation = if (classic || BriefStyle.paper) 0.dp else 6.dp,
    ) {
        // Lede (owner, 6 Dec): the hold menu's jelly on every dropdown menu; narrow (owner, 6 Dec evening:
        // the menus were too wide), Material's own item text.
        Column(
            Modifier.menuJelly(expanded).widthIn(min = 140.dp, max = 260.dp).width(IntrinsicSize.Max).padding(vertical = 4.dp),
            content = content,
        )
    }
}
