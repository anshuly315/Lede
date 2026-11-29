package me.ash.reader.brief.ui

import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/** Lede: which look progress and loading take. */
private enum class ProgressLook { Classic, Expressive, Glass, Eink }

@Composable
private fun progressLook(): ProgressLook = when {
    BriefStyle.paper -> ProgressLook.Eink
    me.ash.reader.brief.ui.glass.glassActive() -> ProgressLook.Glass
    BriefStyle.design == DesignStyle.Classic -> ProgressLook.Classic
    else -> ProgressLook.Expressive
}

/** Lede: the light track that glass puts under a progress line or ring. */
@Composable
private fun glassTrack(): Color =
    Color.White.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.16f else 0.5f)

/**
 * A linear progress bar in the current look: wavy in Expressive, straight in Classic, a soft bar
 * on a light track with glass, a thin ink line in E-ink.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BriefLinearProgress(progress: () -> Float, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val c = if (color.isSpecified) color else MaterialTheme.colorScheme.primary
    when (progressLook()) {
        ProgressLook.Eink -> LinearProgressIndicator(
            progress = progress, modifier = modifier.height(2.dp),
            color = MaterialTheme.colorScheme.onSurface, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
            strokeCap = StrokeCap.Butt, gapSize = 0.dp, drawStopIndicator = {},
        )
        ProgressLook.Glass -> LinearProgressIndicator(
            progress = progress, modifier = modifier.height(6.dp), color = c, trackColor = glassTrack(),
            strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
        )
        ProgressLook.Classic -> LinearProgressIndicator(progress = progress, modifier = modifier, color = c)
        ProgressLook.Expressive -> LinearWavyProgressIndicator(progress = progress, modifier = modifier, color = c)
    }
}

/** The same without a value (it keeps moving). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BriefLinearProgress(modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val c = if (color.isSpecified) color else MaterialTheme.colorScheme.primary
    when (progressLook()) {
        ProgressLook.Eink -> LinearProgressIndicator(
            modifier = modifier.height(2.dp), color = MaterialTheme.colorScheme.onSurface,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), strokeCap = StrokeCap.Butt, gapSize = 0.dp,
        )
        ProgressLook.Glass -> LinearProgressIndicator(
            modifier = modifier.height(6.dp), color = c, trackColor = glassTrack(), strokeCap = StrokeCap.Round, gapSize = 0.dp,
        )
        ProgressLook.Classic -> LinearProgressIndicator(modifier = modifier, color = c)
        ProgressLook.Expressive -> LinearWavyProgressIndicator(modifier = modifier, color = c)
    }
}

/**
 * A loading spinner in the current look: Expressive's turning shape, a plain turning circle in
 * Classic, a ring on a light track with glass, a thin ink ring in E-ink.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BriefLoading(modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val c = if (color.isSpecified) color else MaterialTheme.colorScheme.primary
    when (progressLook()) {
        ProgressLook.Eink -> CircularProgressIndicator(modifier = modifier, color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp)
        ProgressLook.Glass -> CircularProgressIndicator(modifier = modifier, color = c, strokeWidth = 3.dp, trackColor = glassTrack(), strokeCap = StrokeCap.Round)
        ProgressLook.Classic -> CircularProgressIndicator(modifier = modifier, color = c, strokeWidth = 3.dp)
        ProgressLook.Expressive -> LoadingIndicator(modifier = modifier, color = c)
    }
}

/**
 * Lede: a small round progress (in buttons, rows, a download) in the current look. With [progress]
 * it shows how far along; without it keeps turning. Expressive is wavy when it has a value.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BriefCircularProgress(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = 2.5.dp,
    trackColor: Color = Color.Unspecified,
) {
    val look = progressLook()
    val scheme = MaterialTheme.colorScheme
    val c = when {
        look == ProgressLook.Eink -> scheme.onSurface
        color.isSpecified -> color
        else -> scheme.primary
    }
    val track = when (look) {
        ProgressLook.Eink -> scheme.onSurface.copy(alpha = 0.2f)
        ProgressLook.Glass -> glassTrack()
        else -> if (trackColor.isSpecified) trackColor else c.copy(alpha = 0.15f)
    }
    val stroke = if (look == ProgressLook.Eink) 2.dp else strokeWidth
    if (progress == null) {
        CircularProgressIndicator(modifier = modifier, color = c, strokeWidth = stroke, trackColor = if (look == ProgressLook.Glass) track else Color.Transparent)
    } else if (look == ProgressLook.Expressive) {
        CircularWavyProgressIndicator(progress = progress, modifier = modifier, color = c, trackColor = track)
    } else {
        CircularProgressIndicator(progress = progress, modifier = modifier, color = c, strokeWidth = stroke, trackColor = track, gapSize = 0.dp)
    }
}

/** Lede: true when progress is drawn wavy (Expressive without glass or E-ink); for the few wavy bars with their own wave. */
@Composable
fun expressiveProgress(): Boolean = progressLook() == ProgressLook.Expressive
