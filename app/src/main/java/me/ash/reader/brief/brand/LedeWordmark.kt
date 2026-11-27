package me.ash.reader.brief.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.BuildConfig
import me.ash.reader.brief.ui.GoogleSansWideFontFamily

/** Lede's brand colours: the orange of the RSS waves and the blue of the swish. */
val LedeOrange = Color(0xFFE8743B)
val LedeSwishBlue = Color(0xFF2F6FE4)

/** "Nightly" or "Dev" on test builds, null on Lede itself. */
fun ledeBuildTag(): String? = when {
    BuildConfig.APPLICATION_ID.endsWith(".nightly") -> "Nightly"
    BuildConfig.APPLICATION_ID.endsWith(".dev") -> "Dev"
    else -> null
}

/**
 * Lede: the wordmark. "Lede" in the theme's text colour (dark on light themes, white on dark and
 * AMOLED), the orange RSS waves rising beside the last "e", and, when [swish] is on, the blue swish
 * underneath. [height] is the height of the letters. Flat shapes, no gradient or shadow.
 */
@Composable
fun LedeWordmark(height: Dp, swish: Boolean, modifier: Modifier = Modifier, showTag: Boolean = true) {
    val ink = MaterialTheme.colorScheme.onSurface
    val fontSize = (height.value * 1.25f).sp
    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "Lede",
                style = TextStyle(
                    fontFamily = GoogleSansWideFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    letterSpacing = (-0.03f * fontSize.value).sp,
                    color = ink,
                ),
            )
            // The waves: a dot and two arcs, sitting up against the last letter.
            val wave = height * 0.62f
            Canvas(Modifier.size(wave).offset(x = height * 0.04f, y = -height * 0.42f)) {
                val w = this.size.width
                val stroke = Stroke(width = w * 0.15f, cap = StrokeCap.Round)
                val origin = Offset(w * 0.16f, w * 0.84f)
                drawCircle(LedeOrange, radius = w * 0.11f, center = origin)
                for (i in 1..2) {
                    val r = w * (0.36f + 0.33f * (i - 1))
                    drawArc(
                        color = LedeOrange,
                        startAngle = 270f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(origin.x - r, origin.y - r),
                        size = Size(2 * r, 2 * r),
                        style = stroke,
                    )
                }
            }
            val tag = if (showTag) ledeBuildTag() else null
            if (tag != null) {
                Spacer(Modifier.width(height * 0.12f))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(bottom = height * 0.12f),
                ) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
        if (swish) {
            // The swish: a thin crescent that sweeps up from left to right under the letters.
            Canvas(Modifier.width(height * 3.1f).height(height * 0.36f).offset(y = -height * 0.02f)) {
                val w = this.size.width
                val h = this.size.height
                // Thin at both tips, about a third of its height thick in the middle.
                val p = Path().apply {
                    moveTo(w * 0.01f, h * 0.78f)
                    quadraticBezierTo(w * 0.52f, h * 0.62f, w * 0.99f, h * 0.06f)
                    quadraticBezierTo(w * 0.56f, h * 1.10f, w * 0.01f, h * 0.78f)
                    close()
                }
                drawPath(p, LedeSwishBlue)
            }
        }
    }
}
