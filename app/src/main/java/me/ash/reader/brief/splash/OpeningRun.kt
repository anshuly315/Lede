package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.brief.brand.LogoAnchor
import me.ash.reader.brief.brand.MARK_H
import me.ash.reader.brief.brand.MARK_W
import me.ash.reader.brief.looks.playHeld
import me.ash.reader.brief.ui.style.LedeMotion

/** How an opening is shown. */
internal enum class OpeningPlay {
    /** Over the app as it starts, out of the launch page when there was one. */
    Start,
    /** Over the app because the Opening animation page asked for it ("Play full screen"): at its own speed, whatever the app's motion is. */
    Asked,
    /** On that page, again and again. */
    Loop,
    /** On that page, one small picture of the whole of it; nothing moves. */
    Still,
    ;

    /** A picture on a page: nothing of the app itself (its logo, its scale, the system's bars) is touched. */
    val picture: Boolean get() = this == Loop || this == Still

    /** What the opening's times are multiplied by. E-ink switches the app's motion off, which would end another style's opening at once. */
    fun speed(app: Float = LedeMotion.factor): Float = if (this == Start || (this == Asked && app > 0f)) app else 1f
}

/** Where the name goes at the opening's end: the Feeds bar's logo; on a picture, the same place on the small page under it. */
internal fun Density.openingAnchor(play: OpeningPlay): Rect? = when {
    play.picture -> Rect(Offset(16.dp.toPx(), 14.dp.toPx()), Size(84.dp.toPx(), 84.dp.toPx() * MARK_H / MARK_W))
    LogoAnchor.away -> null
    else -> LogoAnchor.bounds
}

/** The icon fades in and stands a moment where no launch page showed it before (ms). */
internal const val ICON_COMES_MS = 260f
internal const val ICON_LEAD_MS = 420f
/** Between two rounds on the Opening animation page (ms). */
internal const val LOOP_REST_MS = 900L

/** The clocks of an opening that grows out of the launch icon. */
internal class OpeningRun(
    val clock: Animatable<Float, AnimationVector1D>,
    private val lead: Animatable<Float, AnimationVector1D>,
    private val dayIn: Animatable<Float, AnimationVector1D>,
    private val fromLaunch: Boolean,
    private val lookIsDark: Boolean,
) {
    /** The icon's ink: whole from the first frame when the launch page showed it already. */
    val icon: Float get() = OpeningMath.ease(OpeningMath.span(lead.value * ICON_LEAD_MS, 0f, ICON_COMES_MS))

    /**
     * Lede (audit, 25 Dec): where the launch page was dark under a light look (the owner's phone in night mode), the
     * page starts on that dark colour and turns to its own as the launch page lifts ([LaunchIcon.darkStart]).
     */
    val launchDark: Color? get() = if (fromLaunch && dayIn.value < 1f) LaunchIcon.darkStart(lookIsDark) else null
    val day: Float get() = OpeningMath.ease(dayIn.value)
}

/**
 * Runs an opening [total] ms long that starts from the launch page's icon as it stands (Classic's and Expressive's "By
 * style"). [whole] is the moment (ms) a picture that does not move shows: one at which everything is there.
 *
 * It lets the app's own first, heavy frames pass before the clock starts: started at once, the opening's first
 * pictures were spent on dropped frames. After the launch page it waits until that page is off (two seconds at most)
 * instead of running under it, and a late frame at its start counts as 50 ms at most (audit, 25 Dec; recorded on the
 * owner's phone in night mode). With no launch icon before it, the icon fades in and stands a moment first.
 */
@Composable
internal fun rememberOpeningRun(play: OpeningPlay, total: Float, whole: Float, onFinished: () -> Unit): OpeningRun {
    val lookIsDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val fromLaunch = remember { play == OpeningPlay.Start && LaunchIcon.take(asItStands = true) }
    val still = play == OpeningPlay.Still || (play == OpeningPlay.Loop && LedeMotion.switchedOff)
    val clock = remember(if (still) whole else 0f) { Animatable(if (still) whole else 0f) }
    val lead = remember { Animatable(if (still || fromLaunch) 1f else 0f) }
    val dayIn = remember { Animatable(if (fromLaunch) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        while (play == OpeningPlay.Loop) {
            clock.snapTo(0f)
            lead.snapTo(0f)
            lead.playHeld(1f, ICON_LEAD_MS)
            clock.playHeld(total, total)
            delay(LOOP_REST_MS)
        }
        val speed = play.speed()
        if (fromLaunch) {
            kotlinx.coroutines.withTimeoutOrNull(2000L) { while (!LaunchIcon.lifted) withFrameNanos { } }
            launch { dayIn.playHeld(1f, LaunchIcon.DAY_MS, heldMs = LaunchIcon.DAY_MS, maxStepMs = LaunchIcon.DAY_STEP_MS, budgetMs = LaunchIcon.DAY_WAITS_MS) }
        } else lead.playHeld(1f, ICON_LEAD_MS, speed)
        // Real time, at the speed the Animation setting asks for; only its start is held.
        clock.playHeld(total, total, speed)
        onFinished()
    }
    return remember(clock, lookIsDark) { OpeningRun(clock, lead, dayIn, fromLaunch, lookIsDark) }
}
