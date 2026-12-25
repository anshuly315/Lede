package me.ash.reader.brief.ui

import androidx.compose.ui.graphics.nativePaint
import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import me.ash.reader.brief.backup.ledePrefs
import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.Dp
import me.ash.reader.brief.ui.style.BriefStyle

/**
 * Lede (owner, 9 Dec, bottom-bar pill mock-up): the three "glass pieces" (the bottom bar's sliding
 * pill, the AI gist box and the Triage card) share one edge and one glow, set under Bottom bar →
 * Look (hold "Look"):
 * - Edge: Off, Soft (a 1 dp inner highlight that fades from the top edge to nothing) or Clear (the
 *   same, brighter, reaching further down);
 * - Glow: how strong the halo in your colour is (0 = none), and Glow size: how far it spreads;
 * - Pill tint: how strongly the pill is filled with your colour.
 * The glow is drawn around the piece and never inside its clip, so it is not cut off or boxy.
 */
object GlassPiece {
    private const val FILE = "lede_glass_piece"
    private var ready = false

    /** 0 Off, 1 Soft, 2 Clear. */
    var edge by mutableIntStateOf(1)
        private set
    /** 0..100. */
    var glow by mutableFloatStateOf(0f)
        private set
    /** dp, 4..28. */
    var glowSize by mutableFloatStateOf(14f)
        private set
    /** % of the accent in the pill, 10..50. */
    var tint by mutableFloatStateOf(24f)
        private set

    val edgeNames = listOf("Off", "Soft", "Clear")

    /**
     * Lede (owner, 21 Dec: every option works on its own): the plain (not glass) pill's own tint and edge. A tint below 0
     * keeps the style's own pill colour; the edge starts Off, so nothing changes until it is picked.
     */
    var tintPlain by mutableFloatStateOf(-1f)
        private set
    private var edgePlainStored by mutableIntStateOf(0)
    private var edgePlainPicked by androidx.compose.runtime.mutableStateOf(false)
    /**
     * Lede (owner, 21 Dec: each look's own defaults, changeable): until an edge is picked, Classic's flat pill gets the
     * Soft line (it has no glow or glass to set it off); Expressive's filled pill and E-ink's ink outline need none.
     */
    val edgePlain: Int
        get() = if (edgePlainPicked) edgePlainStored
            else 0 // Lede (owner, 23 Dec): no edge in Classic either, until one is picked (it was the Soft line)
    fun setTintPlain(context: Context, v: Float) { init(context); tintPlain = v; prefs(context).edit { putFloat("tint_plain", v) } }
    fun setEdgePlain(context: Context, v: Int) { init(context); edgePlainStored = v.coerceIn(0, 2); edgePlainPicked = true; prefs(context).edit { putInt("edge_plain", edgePlainStored) } }

    /** Lede (owner, 21 Dec): back to Lede's own pill. */
    fun reset(context: Context) {
        init(context)
        edge = 1; glow = 0f; glowSize = 14f; tint = 24f; tintPlain = -1f; edgePlainStored = 0; edgePlainPicked = false
        prefs(context).edit { clear() }
    }

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { ready = false; init(context) }

    fun init(context: Context) {
        if (ready) return
        val p = prefs(context)
        edge = p.getInt("edge", 1)
        // The old on/off "Glow around the bar's pill" becomes a strength: on = 60, off = 0.
        val legacy = context.applicationContext.ledePrefs("brief_style")
        glow = p.getFloat("glow", if (legacy.getBoolean("pill_glow", false)) 60f else 0f)
        glowSize = p.getFloat("glow_size", 14f)
        tint = p.getFloat("tint", 24f)
        tintPlain = p.getFloat("tint_plain", -1f)
        edgePlainStored = p.getInt("edge_plain", 0)
        edgePlainPicked = p.contains("edge_plain")
        ready = true
    }

    fun setEdge(context: Context, v: Int) { init(context); edge = v.coerceIn(0, 2); prefs(context).edit { putInt("edge", edge) } }
    fun setGlow(context: Context, v: Float) { init(context); glow = v.coerceIn(0f, 100f); prefs(context).edit { putFloat("glow", glow) } }
    fun setGlowSize(context: Context, v: Float) { init(context); glowSize = v.coerceIn(4f, 28f); prefs(context).edit { putFloat("glow_size", glowSize) } }
    fun setTint(context: Context, v: Float) { init(context); tint = v.coerceIn(10f, 50f); prefs(context).edit { putFloat("tint", tint) } }

    private fun prefs(context: Context) = context.applicationContext.ledePrefs(FILE)
}

/**
 * The shared soft inner edge: a 1 dp highlight just inside [shape] that is brightest at the top and
 * fades to nothing further down (not a crisp outline). [light] is the highlight's colour.
 */
fun Modifier.glassEdge(shape: Shape, light: Color = Color.White, edge: Int = GlassPiece.edge): Modifier {
    if (edge == 0) return this
    if (BriefStyle.paper) return this // Lede (owner, 12 Dec): no light edge in E-ink (ink and paper only); the setting is kept
    val top = if (edge == 2) 0.70f else 0.38f
    val reach = if (edge == 2) 0.85f else 0.55f
    return this.border(
        1.dp,
        Brush.verticalGradient(0f to light.copy(alpha = top), reach to light.copy(alpha = 0f), 1f to light.copy(alpha = 0f)),
        shape,
    )
}

/**
 * The shared glow around a glass piece, drawn behind it and outside its clip. [lift] (0..1) brightens
 * it while a finger holds the piece. Nothing is drawn when the Glow slider is at 0.
 */
fun Modifier.glassGlow(color: Color, corner: Dp, lift: Float = 0f): Modifier {
    val strength = GlassPiece.glow / 100f
    if (strength <= 0f) return this
    return this.drawBehind { drawGlowRect(Offset.Zero, size, corner.toPx(), color, strength, lift) }
}

/** Draws the glow for a rounded rectangle at [topLeft]/[size] (used by the bar, which draws it for its pill). */
fun DrawScope.drawGlowRect(topLeft: Offset, size: Size, radius: Float, color: Color, strength: Float, lift: Float = 0f, cutOut: Boolean = false) {
    if (strength <= 0f) return
    val spread = (GlassPiece.glowSize.dp.toPx()) * (1f + 0.35f * lift)
    val alpha = (strength * (0.75f + 0.25f * lift)).coerceIn(0f, 1f)
    val r = radius.coerceAtMost(size.height / 2f)
    val draw: DrawScope.() -> Unit = {
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                this.color = color.copy(alpha = alpha)
                nativePaint.maskFilter = BlurMaskFilter(spread, BlurMaskFilter.Blur.OUTER)
            }
            canvas.drawRoundRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height, r, r, paint)
        }
    }
    if (cutOut) {
        val hole = Path().apply { addRoundRect(RoundRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height, CornerRadius(r))) }
        clipPath(hole, ClipOp.Difference) { draw() }
    } else draw()
}

