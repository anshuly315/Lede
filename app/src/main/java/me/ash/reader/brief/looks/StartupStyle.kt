package me.ash.reader.brief.looks

import android.content.Context
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import androidx.compose.animation.core.AnimationSpec

/**
 * Lede (owner, 14 Dec, startup v2): the app's three design styles as the startup shows them. Picking one on the
 * first start sets the app's design style: E-ink is the paper look, Expressive and Classic the two designs.
 */
enum class StartStyle(val label: String, val line: String) {
    Eink("E-ink", "Paper and ink. Square, calm, no motion."),
    Expressive("Expressive", "Shapes, colour and gentle motion."),
    Classic("Classic", "Clean Material. Light and quiet."),
    ;

    /** Makes this the app's design style (E-ink keeps Classic's design underneath, as Color & style does). */
    fun apply(context: Context) {
        BriefStyle.init(context)
        // Lede (14 Dec): through setLook, so the fonts follow the look here too (fonts remembered per look).
        when (this) {
            Eink -> BriefStyle.setLook(context, null)
            Expressive -> BriefStyle.setLook(context, DesignStyle.Expressive)
            Classic -> BriefStyle.setLook(context, DesignStyle.Classic)
        }
    }

    companion object {
        /** The app's design style now. */
        fun current(): StartStyle = when {
            BriefStyle.paper -> Eink
            BriefStyle.design == DesignStyle.Classic -> Classic
            else -> Expressive
        }
    }
}

/** A style's own colours beside its colour scheme. */
internal class StylePalette(
    val style: StartStyle,
    val dark: Boolean,
    /** The kicker over a title (orange in Classic, ink in E-ink). */
    val kicker: Color,
    /** The brand's orange (ink in E-ink). */
    val accent: Color,
    /** The second line of Classic's headline, Expressive's buttons. */
    val blue: Color,
    val rule: Color,
    val hairline: Color,
    val muted: Color,
)

internal val LocalStylePalette = staticCompositionLocalOf {
    StylePalette(StartStyle.Classic, false, Orange, Orange, Color(0xFF2D5BD8), Navy, Color(0xFFD3DAE6), Color(0xFF4A5878))
}

/** The startup's Navy for Pick your style in a dark theme (the Night opening's sky). */
internal val NightNavy = Color(0xFF0B1B3F)

/**
 * The style's real light and dark colour scheme for the startup pages (never an inversion): E-ink paper and ink
 * (near-black paper with warm-white ink at night), Expressive soft lilac with a blue primary (deep violet at
 * night), Classic navy on near-white (deep navy with pale ink at night).
 */
internal fun styleScheme(style: StartStyle, dark: Boolean, base: ColorScheme): Pair<ColorScheme, StylePalette> = when (style) {
    StartStyle.Eink -> if (!dark) base.copy(
        primary = Ink, onPrimary = Paper, primaryContainer = Color(0xFFE6DECF), onPrimaryContainer = Ink,
        secondaryContainer = Color(0xFFE6DECF), onSecondaryContainer = Ink, tertiary = Ink, onTertiary = Paper,
        surface = Paper, onSurface = Ink, onSurfaceVariant = Color(0xFF4F4A42), background = Paper, onBackground = Ink,
        surfaceContainerLowest = Color(0xFFFAF6EE), surfaceContainerLow = Color(0xFFEFE8DB), surfaceContainer = Color(0xFFECE5D7),
        surfaceContainerHigh = Color(0xFFE6DECF), surfaceContainerHighest = Color(0xFFDDD4C2),
        outline = Ink, outlineVariant = Color(0xFFC9BFAC), error = Color(0xFF8A1C10),
    ) to StylePalette(style, false, Ink, Ink, Ink, Ink, Color(0xFFC9BFAC), Color(0xFF4F4A42))
    else base.copy(
        primary = WarmWhite, onPrimary = InkNight, primaryContainer = Color(0xFF2B2824), onPrimaryContainer = WarmWhite,
        secondaryContainer = Color(0xFF2B2824), onSecondaryContainer = WarmWhite, tertiary = WarmWhite, onTertiary = InkNight,
        surface = InkNight, onSurface = WarmWhite, onSurfaceVariant = Color(0xFFB9B1A3), background = InkNight, onBackground = WarmWhite,
        surfaceContainerLowest = Color(0xFF0D0C0B), surfaceContainerLow = Color(0xFF1A1816), surfaceContainer = Color(0xFF1F1D1A),
        surfaceContainerHigh = Color(0xFF26231F), surfaceContainerHighest = Color(0xFF2E2B26),
        outline = WarmWhite, outlineVariant = Color(0xFF4A453D), error = Color(0xFFFFB4A8),
    ) to StylePalette(style, true, WarmWhite, WarmWhite, WarmWhite, WarmWhite, Color(0xFF4A453D), Color(0xFFB9B1A3))
    StartStyle.Expressive -> if (!dark) base.copy(
        primary = ExpBlue, onPrimary = Color.White, primaryContainer = Color(0xFFDCE4FF), onPrimaryContainer = Color(0xFF0E2A78),
        secondaryContainer = Color(0xFFEDE6F8), onSecondaryContainer = Color(0xFF2A2350), tertiary = Orange, onTertiary = Color.White,
        surface = Color(0xFFFAF6FB), onSurface = Color(0xFF1C1A2B), onSurfaceVariant = Color(0xFF5B5672), background = Color(0xFFFAF6FB), onBackground = Color(0xFF1C1A2B),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF5F0FA), surfaceContainer = Color(0xFFF0EAF7),
        surfaceContainerHigh = Color(0xFFEAE3F4), surfaceContainerHighest = Color(0xFFE3DBEF),
        outline = Color(0xFF8C86A3), outlineVariant = Color(0xFFD9D1E6),
    ) to StylePalette(style, false, Orange, Orange, ExpBlue, Color(0xFFD9D1E6), Color(0xFFE3DBEF), Color(0xFF5B5672))
    else base.copy(
        primary = Color(0xFFB4C6FF), onPrimary = Color(0xFF102A6B), primaryContainer = Color(0xFF2C3D86), onPrimaryContainer = Color(0xFFDCE4FF),
        secondaryContainer = Color(0xFF2B2450), onSecondaryContainer = Color(0xFFE6DEFF), tertiary = OrangeLight, onTertiary = Color(0xFF3A1600),
        surface = Color(0xFF15112A), onSurface = Color(0xFFEDE8FB), onSurfaceVariant = Color(0xFFBBB3D6), background = Color(0xFF15112A), onBackground = Color(0xFFEDE8FB),
        surfaceContainerLowest = Color(0xFF0F0C20), surfaceContainerLow = Color(0xFF1C1735), surfaceContainer = Color(0xFF211B3D),
        surfaceContainerHigh = Color(0xFF292246), surfaceContainerHighest = Color(0xFF312A51),
        outline = Color(0xFF8E87AB), outlineVariant = Color(0xFF3B3460),
    ) to StylePalette(style, true, OrangeLight, OrangeLight, Color(0xFFB4C6FF), Color(0xFF3B3460), Color(0xFF312A51), Color(0xFFBBB3D6))
    StartStyle.Classic -> if (!dark) base.copy(
        primary = Navy, onPrimary = Color.White, primaryContainer = Color(0xFFDCE7FA), onPrimaryContainer = Navy,
        secondaryContainer = Color(0xFFFDEBDD), onSecondaryContainer = Navy, tertiary = Orange, onTertiary = Color.White, // Lede (owner, 22 Dec): the feeds card reads in navy, orange stays an accent
        surface = Color(0xFFF5F7FB), onSurface = Navy, onSurfaceVariant = Color(0xFF4A5878), background = Color(0xFFF5F7FB), onBackground = Navy,
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF0F3F9), surfaceContainer = Color(0xFFEAEFF7),
        surfaceContainerHigh = Color(0xFFE4EAF4), surfaceContainerHighest = Color(0xFFDCE3F0),
        outline = Color(0xFF8E9BB5), outlineVariant = Color(0xFFD3DAE6),
    ) to StylePalette(style, false, Orange, Orange, Color(0xFF2D5BD8), Navy, Color(0xFFD3DAE6), Color(0xFF4A5878))
    else base.copy(
        primary = Color(0xFFD6E2F8), onPrimary = Navy, primaryContainer = Color(0xFF1E3566), onPrimaryContainer = Color(0xFFE3EBFA),
        secondaryContainer = Color(0xFF3A2416), onSecondaryContainer = OrangeLight, tertiary = OrangeLight, onTertiary = Color(0xFF3A1600),
        surface = Color(0xFF0B1A36), onSurface = Color(0xFFE6ECF8), onSurfaceVariant = Color(0xFFA9B7D3), background = Color(0xFF0B1A36), onBackground = Color(0xFFE6ECF8),
        surfaceContainerLowest = Color(0xFF07122A), surfaceContainerLow = Color(0xFF0F2042), surfaceContainer = Color(0xFF13264B),
        surfaceContainerHigh = Color(0xFF182C54), surfaceContainerHighest = Color(0xFF1E335E),
        outline = Color(0xFF6B7FA8), outlineVariant = Color(0xFF2A3B5E),
    ) to StylePalette(style, true, OrangeLight, OrangeLight, Color(0xFF9DB6FF), Color(0xFFE6ECF8), Color(0xFF2A3B5E), Color(0xFFA9B7D3))
}

internal val ExpBlue = Color(0xFF2D5BD8)
internal val InkNight = Color(0xFF121110)
internal val WarmWhite = Color(0xFFEDE6D8)

/** The whole startup follows the phone's light or dark setting. */
@Composable
internal fun startupDark(): Boolean = isSystemInDarkTheme()

/** Draws [content] in [style]'s own colours; [dark] defaults to the phone's setting. */
@Composable
internal fun StartupTheme(style: StartStyle, dark: Boolean = startupDark(), content: @Composable () -> Unit) {
    val (scheme, palette) = styleScheme(style, dark, MaterialTheme.colorScheme)
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalStylePalette provides palette, LocalContentColor provides scheme.onSurface, content = content)
    }
}

// ---- Type, corners and motion per style ----

/** The style's headline face: serif for E-ink and Classic, Google Sans for Expressive. */
internal fun StartStyle.titleFamily(): FontFamily = if (this == StartStyle.Expressive) GoogleSansFontFamily else NewsreaderFontFamily

internal fun StartStyle.titleStyle(size: Float): TextStyle = TextStyle(
    fontFamily = titleFamily(),
    fontWeight = if (this == StartStyle.Expressive) FontWeight.SemiBold else FontWeight.SemiBold,
    fontSize = size.sp, lineHeight = (size * 1.1f).sp,
)

internal val SansBody = TextStyle(fontFamily = GoogleSansFontFamily, fontSize = 14.5.sp, lineHeight = 21.sp)
internal val SansLabel = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

/** Button corners: square-ish E-ink, 10 dp Classic, full pill Expressive. */
internal fun StartStyle.buttonRadius(): Dp = when (this) {
    StartStyle.Eink -> 2.dp
    StartStyle.Classic -> 10.dp
    StartStyle.Expressive -> 28.dp
}

/** Card corners. */
internal fun StartStyle.cardRadius(): Dp = when (this) {
    StartStyle.Eink -> 2.dp
    StartStyle.Classic -> 10.dp
    StartStyle.Expressive -> 24.dp
}

/** True when nothing may move: E-ink, or the app's animations are off. */
internal fun StartStyle.still(): Boolean = this == StartStyle.Eink || LedeMotion.factor <= 0f || LedeMotion.still

/** The page change: 900 ms ease in and out (scaled by the app's animation speed); a step in E-ink. */
internal fun <T> StartStyle.pageSpec(ms: Int = PAGE_MS): AnimationSpec<T> =
    if (still()) snap() else tween((ms * LedeMotion.factor).toInt().coerceAtLeast(1), easing = EaseInOutCubic)

internal const val PAGE_MS = 900

/**
 * A page turning into the next. Lede (owner, 23 Dec): in E-ink this is a soft fade through paper (0.7 s, nothing
 * moves, no flicker) instead of a hard step; the other styles as [pageSpec].
 */
internal suspend fun androidx.compose.animation.core.Animatable<Float, *>.turnTo(style: StartStyle, target: Float, ms: Int = PAGE_MS) {
    if (style == StartStyle.Eink) fadeTo(target, 700) else animateTo(target, style.pageSpec(ms))
}

/**
 * Runs to [target] in [ms] of real time, frame by frame. E-ink switches the app's animations off, which would make
 * an ordinary animation finish at once; its soft fades and its printing pages keep their time this way.
 */
internal suspend fun androidx.compose.animation.core.Animatable<Float, *>.fadeTo(target: Float, ms: Int, maxStepMs: Float = Float.POSITIVE_INFINITY) {
    val from = value
    var last = -1L
    var elapsed = 0f
    while (true) {
        val now = androidx.compose.runtime.withFrameNanos { it }
        // [maxStepMs]: the most one frame may add. Left alone, this is plain real time; set, a frame that came late
        // (the app busy starting) holds the picture instead of leaping over the ones in between.
        if (last >= 0L) elapsed += stepMs(now - last, maxStepMs)
        last = now
        val k = (elapsed / ms.coerceAtLeast(1)).coerceIn(0f, 1f)
        snapTo(from + (target - from) * k)
        if (k >= 1f) break
    }
}

/**
 * Lede (audit, 25 Dec): an opening's clock on real time that cannot be leapt over at its start and cannot hang later.
 * In its first [heldMs] a late frame counts as [maxStepMs] at most (the app's first frames after the launch page come
 * late, and the opening's first pictures were never seen), but only until [budgetMs] of waiting has been forgiven in
 * all; after that, and after [heldMs], it is plain real time. Recorded on the owner's phone: with every late frame
 * held, a phone that was busy for two seconds showed the opening in slow motion, a frame a second.
 */
internal class HeldClock(private val heldMs: Float, private val maxStepMs: Float, private val budgetMs: Float) {
    var forgiven = 0f
        private set

    /** What a frame [dtMs] after the one before adds, with the clock standing at [atMs]. */
    fun step(atMs: Float, dtMs: Float): Float {
        val dt = dtMs.coerceAtLeast(0f)
        if (atMs >= heldMs || dt <= maxStepMs || forgiven >= budgetMs) return dt
        val give = minOf(dt - maxStepMs, budgetMs - forgiven)
        forgiven += give
        return dt - give
    }
}

/**
 * Runs this clock from its value to [target] in [ms] of real time, times [factor] (the Animation setting's own, as a
 * tween has it), held at its start as [HeldClock] says.
 */
internal suspend fun androidx.compose.animation.core.Animatable<Float, *>.playHeld(
    target: Float, ms: Float, factor: Float = 1f, heldMs: Float = 700f, maxStepMs: Float = 50f, budgetMs: Float = 400f,
) {
    val from = value
    val total = ms * factor
    if (total <= 0f) { snapTo(target); return }
    val held = HeldClock(heldMs * factor, maxStepMs, budgetMs)
    var last = -1L
    var at = 0f
    while (true) {
        val now = androidx.compose.runtime.withFrameNanos { it }
        if (last >= 0L) at += held.step(at, (now - last) / 1_000_000f)
        last = now
        val k = (at / total).coerceIn(0f, 1f)
        snapTo(from + (target - from) * k)
        if (k >= 1f) break
    }
}

/** How much one frame, [nanos] after the one before, adds to a [fadeTo] clock. */
internal fun stepMs(nanos: Long, maxStepMs: Float): Float = (nanos / 1_000_000f).coerceIn(0f, maxStepMs)

/** The old page's text: gone in the first 45 % of a page change. */
internal fun fadeOutOf(g: Float): Float = 1f - seg(g, 0f, .45f)

/** The new page's text: in from 50 %. */
internal fun fadeInOf(g: Float): Float = seg(g, .5f, 1f)

/** How a page at [index] shows at tour position [pos]: alpha and the vertical drift (in units of 14 dp). */
internal fun pageShow(index: Int, pos: Float): Pair<Float, Float> {
    val d = pos - index
    return when {
        d <= -1f || d >= 1f -> 0f to 0f
        d < 0f -> { val g = 1f + d; fadeInOf(g) to (1f - g) }
        else -> fadeOutOf(d) to -d
    }
}
