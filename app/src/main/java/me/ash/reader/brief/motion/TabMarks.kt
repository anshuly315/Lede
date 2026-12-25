package me.ash.reader.brief.motion

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ui.LedeBrand
import me.ash.reader.brief.ui.style.BarMotion
import me.ash.reader.brief.ui.style.ClassicCalm

/**
 * Lede (owner, 21 Dec, classic-bar-motion mock-up, ideas 0 to 4): how the bottom bar marks the chosen tab, as switches
 * the owner mixes freely, kept per style (Classic, Expressive, E-ink each have their own mix). Defaults give each style
 * what it had before: Classic a gliding pill and a press, Expressive a pill and its playful icon moves, E-ink an ink box
 * and a bold name. Not used by the compact bar.
 */
object TabMarks {
    enum class Mark { Pill, Press, Own, Bold, Underline, Tick }

    private val state = mutableStateMapOf<String, Boolean>()
    private var prefs: SharedPreferences? = null
    private val looks = listOf("classic", "expressive", "eink")

    /** Lede (26 Dec, LookReset): reads the settings file again. */
    internal fun readAgain(context: Context) { prefs = null; init(context) }

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.ledePrefs("lede_tab_marks")
        prefs = p
        ClassicCalm.init(context)
        for (l in looks) for (m in Mark.entries) {
            val k = "$l.${m.name}"
            state[k] = if (p.contains(k)) p.getBoolean(k, false) else default(l, m)
        }
    }

    /** The style whose mix is in use now. */
    fun look(): String = when {
        BriefStyle.paper -> "eink"
        BriefStyle.design == DesignStyle.Classic -> "classic"
        else -> "expressive"
    }

    private fun default(look: String, m: Mark): Boolean = when (m) {
        Mark.Pill -> true // Lede (owner, 23 Dec): Classic marks the chosen tab with a pill too (was its bold name alone)
        Mark.Press -> look != "eink"
        Mark.Own -> look == "expressive"
        Mark.Bold -> look == "eink"
        Mark.Underline, Mark.Tick -> false
    }

    /** Whether [m] makes sense in [look]: E-ink never moves; the tick needs the rule along the bar's top. */
    fun applies(m: Mark, look: String = look()): Boolean = when (m) {
        Mark.Press, Mark.Own -> look != "eink"
        Mark.Tick -> look == "eink" || look == "classic" // Lede (owner, 21 Dec): rides the bar's top edge with or without the rule
        else -> true
    }

    fun on(m: Mark, look: String = look()): Boolean = applies(m, look) && (state["$look.${m.name}"] ?: default(look, m))

    /** Lede (owner, 21 Dec): back to the style's own mix. */
    fun reset(context: Context, look: String = look()) {
        init(context)
        Mark.entries.forEach { m -> val k = "$look.${m.name}"; state.remove(k); prefs?.edit()?.remove(k)?.apply() }
    }

    fun set(context: Context, m: Mark, value: Boolean, look: String = look()) {
        init(context)
        val k = "$look.${m.name}"
        state[k] = value
        prefs?.edit()?.putBoolean(k, value)?.apply()
    }

    /** No motion: E-ink, or App animations off. */
    val still: Boolean get() = BriefStyle.paper || LedeMotion.factor <= 0f || LedeMotion.still || BriefStyle.barMotion == BarMotion.Still

    /** The colour of the underline and the tick: orange in Classic, the accent in Expressive, ink in E-ink. */
    @Composable
    fun accent(): Color = when (look()) {
        "eink" -> MaterialTheme.colorScheme.onSurface
        "classic" -> if (MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f) LedeBrand.OrangeLight else LedeBrand.Orange
        else -> MaterialTheme.colorScheme.primary
    }
}

/**
 * Lede (owner, 21 Dec, idea 2 in Classic): the icon's own quiet move. The star fills with ink from the bottom; Unread's
 * dot settles in like a full stop; All's lines set in left to right. No bounce. Deselected, the fill fades back.
 */
@Composable
fun QuietOwnIcon(outline: ImageVector, filled: ImageVector, index: Int, selected: Boolean, description: String, modifier: Modifier = Modifier) {
    val p = remember { Animatable(if (selected) 1f else 0f) }
    val factor = LedeMotion.factor.coerceAtLeast(0.05f)
    LaunchedEffect(selected) {
        if (TabMarks.still) { p.snapTo(if (selected) 1f else 0f); return@LaunchedEffect }
        if (selected) {
            p.snapTo(0f)
            val ms = when (index) { 0 -> 300; 1 -> 280; else -> 300 }
            p.animateTo(1f, tween((ms * factor).toInt(), easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        } else p.animateTo(0f, tween((160 * factor).toInt()))
    }
    Box(modifier) {
        Icon(outline, contentDescription = description)
        Icon(
            filled, contentDescription = null,
            modifier = Modifier
                .graphicsLayer {
                    val v = p.value
                    if (index == 1) { alpha = v; translationY = -6.dp.toPx() * (1f - v) }
                    else if (!selected) alpha = v
                }
                .drawWithContent {
                    val v = p.value
                    when (index) {
                        0 -> clipRect(top = size.height * (1f - v)) { this@drawWithContent.drawContent() }
                        1 -> drawContent()
                        else -> clipRect(right = size.width * v) { this@drawWithContent.drawContent() }
                    }
                },
        )
    }
}

/** Lede (owner, 21 Dec, idea 1): a 2 dp rule that draws in under the chosen tab's name, left to right. */
@Composable
fun Modifier.tabUnderline(selected: Boolean, colour: Color): Modifier {
    val p = remember { Animatable(if (selected) 1f else 0f) }
    val factor = LedeMotion.factor.coerceAtLeast(0.05f)
    LaunchedEffect(selected) {
        if (TabMarks.still) { p.snapTo(if (selected) 1f else 0f); return@LaunchedEffect }
        if (selected) { p.snapTo(0f); p.animateTo(1f, tween((300 * factor).toInt(), delayMillis = (60 * factor).toInt(), easing = FastOutSlowInEasing)) }
        else p.animateTo(0f, tween((200 * factor).toInt()))
    }
    return drawWithContent {
        drawContent()
        val v = p.value
        if (v > 0f) drawRect(colour.copy(alpha = v), topLeft = Offset(0f, size.height + 2.dp.toPx()), size = Size(size.width * v, 2.dp.toPx()))
    }
}

/** Lede (owner, 21 Dec, idea 4): a short mark on the rule along the bar's top, over the chosen tab. */
fun Modifier.tabTick(x: () -> Float, colour: Color): Modifier = drawWithContent {
    drawContent()
    val cx = x()
    if (cx > 0f) drawRect(colour, topLeft = Offset(cx - 15.dp.toPx(), 0f), size = Size(30.dp.toPx(), 4.dp.toPx()))
}

/** The switches, in Bar & buttons' hold options: only the ones that make sense in the style in use. */
@Composable
fun TabMarkSwitches() {
    val context = LocalContext.current
    TabMarks.init(context)
    val look = TabMarks.look()
    val styleName = when (look) { "eink" -> "E-ink"; "classic" -> "Classic"; else -> "Expressive" }
    Text(
        "How the chosen tab shows · $styleName",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp),
    )
    fun row(m: TabMarks.Mark): Pair<String, String> = when (m) {
        TabMarks.Mark.Pill -> "Pill" to (if (look == "eink") "A square ink box round the chosen tab" else "A soft pill behind the chosen tab")
        TabMarks.Mark.Press -> "Press" to "The icon presses in and eases back"
        TabMarks.Mark.Own -> "Icon's own move" to (if (look == "classic") "The star fills, the dot settles, the lines set in" else "The star turns, the dot pops, the lines hop")
        TabMarks.Mark.Bold -> "Bold name" to "The icon turns solid and the name bold"
        TabMarks.Mark.Underline -> "Underline" to "A rule draws in under the name"
        TabMarks.Mark.Tick -> "Tick along the top" to "A short mark rides along the top of the bar"
    }
    TabMarks.Mark.entries.filter { TabMarks.applies(it, look) }.forEach { m ->
        val (title, desc) = row(m)
        val on = TabMarks.on(m, look)
        SettingItem(title = title, desc = desc, onClick = { TabMarks.set(context, m, !on, look) }) {
            RYSwitch(activated = on) { TabMarks.set(context, m, !on, look) }
        }
    }
}
