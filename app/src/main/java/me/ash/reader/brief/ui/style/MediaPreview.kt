package me.ash.reader.brief.ui.style

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.Corner

/**
 * Lede: a live sample for the Images and Videos pages: a bit of an article with a picture (or a
 * video frame with a play button) drawn at the chosen corner rounding and side padding. With
 * "Maximize" on it runs edge to edge, as in the article. Drawn, not downloaded, so it works offline.
 */
@Composable
fun MediaPreview(corners: Int, padding: Int, maximize: Boolean, video: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val textPad = 20.dp
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(Corner.Card))
            .background(scheme.surfaceContainerLow)
            .padding(vertical = 18.dp)
    ) {
        Text(
            if (video) "A short film about the sea" else "The quiet coast",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface,
            modifier = Modifier.padding(horizontal = textPad),
        )
        Spacer(Modifier.height(8.dp))
        listOf(1f, 0.92f, 0.7f).forEach { w ->
            Box(Modifier.padding(horizontal = textPad, vertical = 3.dp).fillMaxWidth(w).height(6.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.35f)))
        }
        Spacer(Modifier.height(12.dp))
        val shape = RoundedCornerShape(corners.dp) // Lede (8 Dec): Maximise keeps the corners, as in the article
        Box(
            Modifier
                .padding(horizontal = if (maximize) padding.dp else (textPad + padding.dp))
                .fillMaxWidth()
                .aspectRatio(if (video) 16f / 9f else 3f / 2f)
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            val sky = scheme.primaryContainer
            val sun = scheme.tertiary
            val far = scheme.secondary.copy(alpha = 0.55f)
            val near = scheme.primary
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.verticalGradient(listOf(sky, sky.copy(alpha = 0.6f))))
                drawCircle(sun, radius = size.minDimension * 0.12f, center = Offset(size.width * 0.72f, size.height * 0.32f))
                val hills = Path().apply {
                    moveTo(0f, size.height * 0.7f)
                    quadraticTo(size.width * 0.3f, size.height * 0.45f, size.width * 0.6f, size.height * 0.68f)
                    quadraticTo(size.width * 0.8f, size.height * 0.8f, size.width, size.height * 0.6f)
                    lineTo(size.width, size.height); lineTo(0f, size.height); close()
                }
                drawPath(hills, far)
                val front = Path().apply {
                    moveTo(0f, size.height * 0.85f)
                    quadraticTo(size.width * 0.5f, size.height * 0.7f, size.width, size.height * 0.88f)
                    lineTo(size.width, size.height); lineTo(0f, size.height); close()
                }
                drawPath(front, near)
            }
            if (video) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            }
        }
        Spacer(Modifier.height(12.dp))
        listOf(1f, 0.85f).forEach { w ->
            Box(Modifier.padding(horizontal = textPad, vertical = 3.dp).fillMaxWidth(w).height(6.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.35f)))
        }
    }
}

