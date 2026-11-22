package me.ash.reader.brief.ui.style

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Lede: a number setting in the same slider design as the glass settings (icon, name, the value in
 * a pill, then the slider). Saves as you drag.
 */
@Composable
fun StepSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) = LookSlider(
    icon = icon,
    label = label,
    value = value,
    range = range,
    steps = (((range.endInclusive - range.start) / step).toInt() - 1).coerceAtLeast(0),
    onChange = onChange,
    format = format,
)
