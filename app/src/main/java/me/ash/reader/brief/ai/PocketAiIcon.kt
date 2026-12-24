package me.ash.reader.brief.ai

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import me.ash.reader.brief.backup.ledePrefs
import android.graphics.PathMeasure
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.ui.semantics.clearAndSetSemantics

/** Lede (owner, 8 Dec): how Pocket AI's brain is coloured. E-ink always draws the outline. */
enum class PocketAiLook(val label: String) { Glow("Glow"), LedeColours("Lede colours") }

object PocketAiPrefs {
    var look by mutableStateOf(PocketAiLook.Glow); private set
    private var ready = false
    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.ledePrefs("lede_pocket_ai")
        look = PocketAiLook.entries.getOrElse(p.getInt("look", 0)) { PocketAiLook.Glow }
        ready = true
    }
    fun setLook(context: Context, value: PocketAiLook) {
        init(context); look = value
        context.applicationContext.ledePrefs("lede_pocket_ai").edit().putInt("look", value.ordinal).apply()
    }
}

private val HEMISPHERE = "M48 15C44 10 36 10 33 15C26 13 19 18 20 25C13 28 11 36 15 42C9 47 10 56 16 60C13 67 17 75 24 76C25 83 33 88 40 85C43 89 48 89 48 86Z"
private val FOLDS = "M24 31q6 2 9-3M18 49q7 0 9-5M23 66q6-1 8 4M31 79q4-4 9-2"
private val TRACES = "M44 42H38L33 36M44 58H38L33 64M50 33V24"
private val STAR = "M0-14C1.5-4 4-1.5 14 0C4 1.5 1.5 4 0 14C-1.5 4-4 1.5-14 0C-4-1.5-1.5-4 0-14Z"
private val NODES = listOf(Offset(33f, 36f), Offset(33f, 64f), Offset(67f, 36f), Offset(67f, 64f), Offset(50f, 24f), Offset(50f, 76f))

private class Paint(
    val tile: Color, val tileEdge: Color, val brainA: Color, val brainB: Color, val edge: Color,
    val trace: Color, val node: Color, val starIn: Color, val starOut: Color, val ring: Color, val fillBrain: Boolean,
)

/**
 * Lede (owner, 8 Dec): Pocket AI's icon. A two-halved brain with circuit lines; in the middle the
 * Lede ring (with a gap), a cream star and two small sparkles. At rest only the brain breathes and
 * the ring turns slowly; while thinking everything moves faster; when the model becomes ready, and
 * on every tap once it is, it plays one burst: the brain swells, the star grows and turns with a
 * bounce, the ring closes its gap and the sparkles pop out. Grey and still before the download (a
 * ring fills round it while downloading). Below 40 dp the lines, sparkles and glow are left out.
 * E-ink, or app animations off: an outline that doesn't move.
 */
@Composable
fun PocketAiIcon(
    size: Dp,
    progress: Float?,
    ready: Boolean,
    thinking: Boolean = false,
    modifier: Modifier = Modifier,
    tappable: Boolean = true,
) {
    val context = LocalContext.current
    PocketAiPrefs.init(context)
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.red + scheme.surface.green + scheme.surface.blue < 1.5f
    val paper = BriefStyle.paper
    val still = paper || LedeMotion.factor == 0f
    val off = !ready
    val simple = size < 40.dp
    val paint = remember(PocketAiPrefs.look, dark, paper, off, scheme.primary) {
        val ink = if (dark) Color(0xFFE5E7EB) else Color(0xFF111827)
        when {
            paper -> Paint(Color.Transparent, ink, ink, ink, ink, ink, ink, Color.Transparent, ink, ink, false)
            off -> if (dark) Paint(Color(0xFF1F2430), Color(0xFF2B3240), Color(0xFF6B7280), Color(0xFF4B5563), Color(0xFF9CA3AF), Color(0xFFD1D5DB), Color(0xFF9CA3AF), Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF9CA3AF), true)
                   else Paint(Color(0xFFEEF0F3), Color(0xFFE2E5EA), Color(0xFFC3C8D0), Color(0xFF9CA3AF), Color(0xFF9CA3AF), Color.White, Color(0xFF9CA3AF), Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF9CA3AF), true)
            PocketAiPrefs.look == PocketAiLook.LedeColours -> Paint(
                scheme.primaryContainer, scheme.primaryContainer, scheme.primary.copy(alpha = 0.75f), scheme.primary,
                scheme.primary, scheme.onPrimary.copy(alpha = 0.85f), Color(0xFFEE8A4E), Color(0xFFFFF4E8), Color(0xFFEE8A4E), Color(0xFFEE8A4E), true,
            )
            dark -> Paint(Color(0xFF0E1726), Color(0xFF1E293B), Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFF7DD3FC), Color(0xFFE0F2FE), Color(0xFFFB923C), Color(0xFFFFF4E8), Color(0xFFF25200), Color(0xFFF25200), true)
            else -> Paint(Color(0xFFEAF4FF), Color(0xFFCFE3FA), Color(0xFF8FD3FA), Color(0xFF8B91F2), Color(0xFF4F9FE0), Color.White, Color(0xFFF97316), Color(0xFFFFF4E8), Color(0xFFF25200), Color(0xFFF25200), true)
        }
    }
    val hemisphere = remember { PathParser().parsePathString(HEMISPHERE).toPath() }
    val folds = remember { PathParser().parsePathString(FOLDS).toPath() }
    val traces = remember { PathParser().parsePathString(TRACES).toPath() }
    val star = remember { PathParser().parsePathString(STAR).toPath() }

    // Rest and thinking: a breath, a slow ring, and (thinking only) the star's quarter turns.
    val moving = !still && !off
    val t = rememberInfiniteTransition(label = "pocketAi")
    val breathMs = if (thinking) 1100 else 3600
    val breath by t.animateFloat(0f, 1f, infiniteRepeatable(tween(breathMs, easing = LinearEasing), RepeatMode.Restart), label = "breath")
    val ringTurn by t.animateFloat(0f, 360f, infiniteRepeatable(tween(if (thinking) 3000 else 14000, easing = LinearEasing)), label = "ring")
    val starSpin by t.animateFloat(0f, 90f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "spin")

    // The burst: when the model becomes ready, and on each tap once it is.
    val burst = remember { Animatable(1f) }
    var plays by remember { mutableIntStateOf(0) }
    var wasReady by remember { mutableStateOf(ready) }
    LaunchedEffect(ready) {
        if (ready && !wasReady && !still) { burst.snapTo(0f); burst.animateTo(1f, tween(1300, easing = LinearEasing)) }
        wasReady = ready
    }
    LaunchedEffect(plays) {
        if (plays > 0 && !still && ready) { burst.snapTo(0f); burst.animateTo(1f, tween(1300, easing = LinearEasing)) }
    }
    // Lede (audit, 24 Dec, accessibility): the tap only plays with the picture. A screen reader was offered it as a
    // button with no name; it is now left out of what a screen reader sees (the card beside it says what this is).
    val tapMod = if (tappable) Modifier.clearAndSetSemantics { }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
        LedeHaptics.tap()
        plays++
    } else Modifier

    Canvas(modifier.size(size).then(tapMod)) {
        val b = burst.value
        // Keyframes of the burst (0..1 over 1.3 s), all back to rest by the end.
        fun keys(vararg pairs: Pair<Float, Float>): Float {
            for (i in 1 until pairs.size) {
                val (t0, v0) = pairs[i - 1]; val (t1, v1) = pairs[i]
                if (b <= t1) { val f = ((b - t0) / (t1 - t0)).coerceIn(0f, 1f); val e = 0.5f - 0.5f * kotlin.math.cos(f * PI.toFloat()); return v0 + (v1 - v0) * e }
            }
            return pairs.last().second
        }
        val bursting = b < 1f
        val breathScale = if (moving) 1f - 0.05f * (0.5f - 0.5f * kotlin.math.cos(breath * 2f * PI.toFloat())) else 1f
        val brainScale = if (bursting) keys(0f to 1f, 0.11f to 1.08f, 0.22f to 0.95f, 0.33f to 1.01f, 0.45f to 1f, 1f to 1f) else breathScale
        val starScale = if (bursting) keys(0f to 1f, 0.11f to 1.45f, 0.22f to 0.88f, 0.33f to 1.06f, 0.45f to 1f, 1f to 1f)
                        else if (thinking && moving) 0.9f + 0.26f * (0.5f - 0.5f * kotlin.math.cos(breath * 2f * PI.toFloat())) else 1f
        val starTurn = if (bursting) keys(0f to 0f, 0.11f to 65f, 0.22f to 100f, 0.33f to 90f, 1f to 90f) else if (thinking && moving) starSpin else 0f
        val gapClose = if (bursting) keys(0f to 0f, 0.11f to 1f, 0.22f to 1f, 0.33f to 0f, 1f to 0f) else 0f
        val sparkPop = if (bursting) keys(0f to 1f, 0.11f to 1.45f, 0.33f to 1f, 1f to 1f) else 1f
        val sparkA = if (bursting) keys(0f to 0f, 0.11f to 1f, 0.33f to 0.7f, 1f to 0.7f) else if (thinking && moving) 0.6f + 0.4f * sin(breath * 2f * PI.toFloat()) else 0.75f
        val sparkB = if (bursting) keys(0f to 0f, 0.11f to 0.4f, 0.22f to 1f, 0.33f to 0.7f, 1f to 0.7f) else if (thinking && moving) 0.6f - 0.4f * sin(breath * 2f * PI.toFloat()) else 0.75f
        val glow = if (bursting) keys(0f to 0f, 0.11f to 0.9f, 0.22f to 0.5f, 0.33f to 0.3f, 1f to 0.25f) else 0.25f

        val u = this.size.minDimension / 100f
        scale(u, u, pivot = Offset.Zero) {
            // Tile, and the download ring round it.
            drawRoundRect(paint.tile, Offset(3f, 3f), Size(94f, 94f), CornerRadius(22f))
            drawRoundRect(paint.tileEdge, Offset(3f, 3f), Size(94f, 94f), CornerRadius(22f), style = Stroke(1.5f))
            if (progress != null && !ready) {
                val p = Path().apply { addRoundRect(RoundRect(1.5f, 1.5f, 98.5f, 98.5f, CornerRadius(23.5f))) }
                val m = PathMeasure(p.asAndroidPath(), false)
                val seg = android.graphics.Path(); m.getSegment(0f, m.length * progress.coerceIn(0f, 1f), seg, true)
                drawPath(seg.asComposePath(), if (paper) paint.ring else Color(0xFF38BDF8), style = Stroke(3f, cap = StrokeCap.Round))
            }
            // The brain.
            scale(brainScale, brainScale, pivot = Offset(50f, 50f)) {
                for (mirror in listOf(1f, -1f)) {
                    scale(mirror, 1f, pivot = Offset(50f, 50f)) {
                        if (paint.fillBrain) drawPath(hemisphere, Brush.linearGradient(listOf(paint.brainA, paint.brainB), Offset(0f, 0f), Offset(100f, 100f)))
                        drawPath(hemisphere, paint.edge, style = Stroke(if (paper) 2f else 1.4f, join = StrokeJoin.Round))
                        if (!simple) {
                            drawPath(folds, paint.trace.copy(alpha = paint.trace.alpha * 0.85f), style = Stroke(1.6f, cap = StrokeCap.Round))
                            drawPath(traces, paint.trace.copy(alpha = paint.trace.alpha * 0.85f), style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                if (!simple) NODES.forEach { drawCircle(paint.node, 2f, it) }
            }
            // A soft glow behind the centre.
            if (!simple && !paper && !off) drawCircle(Brush.radialGradient(listOf(paint.starOut.copy(alpha = glow), Color.Transparent), Offset(50f, 50f), 20f), 20f, Offset(50f, 50f))
            // The centre: ring with a gap, star, sparkles.
            translate(50f, 50f) {
                rotate(if (moving || bursting) ringTurn else 0f, pivot = Offset.Zero) {
                    val gap = 14.5f * (1f - gapClose)
                    val sweep = 360f * (78.5f - gap) / 78.5f
                    drawArc(paint.ring, 0f, sweep, false, Offset(-12.5f, -12.5f), Size(25f, 25f), style = Stroke(3f, cap = StrokeCap.Round))
                }
                rotate(starTurn, pivot = Offset.Zero) {
                    scale(0.68f * starScale, 0.68f * starScale, pivot = Offset.Zero) {
                        if (!paper) drawPath(star, paint.starIn)
                        drawPath(star, paint.starOut, style = Stroke(if (paper) 3f else 1.8f, join = StrokeJoin.Round))
                    }
                }
                if (!simple) scale(sparkPop, sparkPop, pivot = Offset.Zero) {
                    sparkle(star, Offset(13f, -13f), 0.32f, paint.ring.copy(alpha = if (paper) 1f else sparkA))
                    sparkle(star, Offset(-14f, 12f), 0.24f, paint.ring.copy(alpha = if (paper) 1f else sparkB))
                }
            }
        }
    }
}

private fun DrawScope.sparkle(star: Path, at: Offset, s: Float, colour: Color) {
    translate(at.x, at.y) { scale(s, s, pivot = Offset.Zero) { drawPath(star, colour) } }
}

