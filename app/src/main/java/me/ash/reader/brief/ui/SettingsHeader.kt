package me.ash.reader.brief.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import me.ash.reader.brief.ui.style.BriefStyle

/** Lede: the looks of the Settings header (owner's placeholders, 28 Nov). */
private enum class HeaderLook { Light, Dark, Amoled, Eink, Glass }

/**
 * Lede: the Settings header: a deep navy-to-blue banner behind the status bar with a big serif
 * "Settings", its lower edge a soft curve with Lede's orange line glowing along it. Dark adds the
 * orange line across the top too; AMOLED is black with the line turning cyan; E-ink is charcoal on
 * paper with an orange halftone edge; Glass is lighter, for the frosted search bar to sit over.
 */
@Composable
fun SettingsHeader(title: String, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val look = when {
        BriefStyle.paper -> HeaderLook.Eink
        scheme.surface == Color.Black -> HeaderLook.Amoled
        me.ash.reader.brief.ui.glass.glassActive() -> HeaderLook.Glass
        scheme.surface.luminance() < 0.5f -> HeaderLook.Dark
        else -> HeaderLook.Light
    }
    // White status bar icons over the banner while this page is shown.
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(Unit) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }
    Box(Modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // The lower edge: high on the left, sweeping down to the right, then a gentle lift.
            val edge = Path().apply {
                moveTo(0f, h * 0.92f)
                cubicTo(w * 0.35f, h * 0.80f, w * 0.70f, h * 0.84f, w, h * 0.70f)
            }
            val shape = Path().apply {
                moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h * 0.70f)
                cubicTo(w * 0.70f, h * 0.84f, w * 0.35f, h * 0.80f, 0f, h * 0.92f)
                close()
            }
            val (top, bottom) = when (look) {
                HeaderLook.Light -> Color(0xFF0B2457) to Color(0xFF2A5FD6)
                HeaderLook.Glass -> Color(0xFF1B3E8C) to Color(0xFF4D7FE0)
                HeaderLook.Dark -> Color(0xFF0A1C45) to Color(0xFF2350C0)
                HeaderLook.Amoled -> Color.Black to Color(0xFF0B1F4D)
                HeaderLook.Eink -> Color(0xFF1C1C1C) to Color(0xFF2B2B2B)
            }
            clipPath(shape) {
                drawRect(Brush.linearGradient(listOf(top, bottom), start = Offset(0f, 0f), end = Offset(w, h)))
                if (look != HeaderLook.Eink) {
                    // Soft sheens, like light on curved glass.
                    drawCircle(Color.White.copy(alpha = 0.06f), radius = w * 0.55f, center = Offset(w * 0.95f, h * 0.05f))
                    drawCircle(Color.White.copy(alpha = 0.04f), radius = w * 0.40f, center = Offset(w * 0.20f, h * 0.55f))
                } else {
                    // Orange halftone along the edge.
                    val step = 9.dp.toPx()
                    var y = h * 0.55f
                    while (y < h) {
                        var x = 0f
                        while (x < w) {
                            val edgeY = h * 0.92f + (h * 0.70f - h * 0.92f) * (x / w)
                            val near = 1f - ((edgeY - y) / (h * 0.30f)).coerceIn(0f, 1f)
                            if (near > 0.05f) drawCircle(Color(0xFFE0703A), radius = step * 0.42f * near, center = Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
                if (look == HeaderLook.Dark) {
                    // A thin orange line across the top, as in the dark placeholder.
                    val topLine = Path().apply {
                        moveTo(0f, h * 0.20f)
                        cubicTo(w * 0.30f, h * 0.14f, w * 0.55f, h * 0.40f, w, h * 0.42f)
                    }
                    drawPath(topLine, Color(0xFFF2A15A).copy(alpha = 0.75f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            if (look != HeaderLook.Eink) {
                val line = if (look == HeaderLook.Amoled)
                    Brush.horizontalGradient(listOf(Color(0xFFF25200), Color(0xFFFF931E), Color(0xFF2EE6FF)))
                else Brush.horizontalGradient(listOf(Color(0xFFFF931E).copy(alpha = 0.6f), Color(0xFFF25200)))
                // Glow, then the line itself.
                drawPath(edge, line, alpha = 0.25f, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.SrcOver)
                drawPath(edge, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                title,
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 48.sp),
                color = if (look == HeaderLook.Eink) Color(0xFFF4EFE6) else Color.White,
                modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 56.dp),
            )
        }
    }
}
