package me.ash.reader.brief.ui.style

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.round

/**
 * Lede: a number setting as a label with its value, then a slider with a minus and a plus button
 * (from the reading-settings mockup). The value is saved when you let go, or press a button.
 */
@Composable
fun StepSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    var drag by remember(value) { mutableFloatStateOf(value) }
    fun snap(v: Float) = (round(v / step) * step).coerceIn(range.start, range.endInclusive)
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(format(drag), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(onClick = { drag = snap(drag - step); onChange(drag) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.Remove, contentDescription = "Less")
            }
            Slider(
                value = drag,
                onValueChange = { drag = snap(it) },
                onValueChangeFinished = { onChange(drag) },
                valueRange = range,
                steps = (((range.endInclusive - range.start) / step).toInt() - 1).coerceAtLeast(0),
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(onClick = { drag = snap(drag + step); onChange(drag) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "More")
            }
        }
    }
}
