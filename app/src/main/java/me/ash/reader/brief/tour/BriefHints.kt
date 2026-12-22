package me.ash.reader.brief.tour

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import me.ash.reader.brief.ui.TextButton // Brief You
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.edit
import kotlinx.coroutines.delay
import me.ash.reader.R

/** Where a hint sits: above what it points at, or inside it near the bottom. */
enum class HintPlacement { Above, InsideBottom, Below } // Lede (21 Dec, note 12): Below, for things at the top of a page

/**
 * One-time hints: a small bubble the first time you reach something whose best part is easy to
 * miss (holding a Triage card, the AI button, Triage itself). "Got it" and it never shows again;
 * one at a time. Remembered on the phone.
 */
object BriefHints {
    const val TRIAGE_HOLD = "triage_hold"
    const val READING_AI = "reading_ai"
    const val UNREAD_TRIAGE = "unread_triage"
    // Lede (owner, 21 Dec, note 12): the first-start hints, one at a time in this order; they name the long presses.
    const val HOME_TOP = "home_top"
    const val HOME_FOLDER = "home_folder"
    const val HOME_SETTINGS = "home_settings"
    const val READING_HOLDS = "reading_holds"
    val firstStart = listOf(HOME_TOP, HOME_FOLDER, HOME_SETTINGS, READING_HOLDS)

    /** "Skip all": every first-start hint counts as seen. */
    fun skipFirstStart(context: Context) {
        prefs(context).edit { firstStart.forEach { putBoolean(it, true) } }
        changes++
        showing = null
    }

    /** The hint on screen now, so two never show at once. */
    internal var showing by mutableStateOf<String?>(null)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("brief_hints", Context.MODE_PRIVATE)

    /**
     * Bumped whenever a hint is seen or the hints are reset. Every bubble reads it, so one made
     * before "Got it" (the next Triage card, a page kept nearby) sees the change too, instead of
     * showing again later.
     */
    private var changes by mutableStateOf(0)

    fun seen(context: Context, key: String): Boolean {
        changes
        return prefs(context).getBoolean(key, false)
    }

    fun markSeen(context: Context, key: String) {
        prefs(context).edit { putBoolean(key, true) }
        changes++
        if (showing == key) showing = null
    }

    /** Shows the hints again (Settings → Tips & support). */
    fun reset(context: Context) {
        prefs(context).edit { clear() }
        changes++
        showing = null
    }
}

/**
 * A one-time hint for whatever this is placed in (put it inside the Box of the thing it points
 * at: the bubble is placed against that). Shown a moment after [enabled] turns on, if it wasn't
 * seen before and no other hint is showing.
 */
@Composable
fun BriefHint(key: String, text: AnnotatedString, enabled: Boolean = true, placement: HintPlacement = HintPlacement.Above, order: Int = 0) {
    val context = LocalContext.current
    val seen = BriefHints.seen(context, key)
    var ready by remember(key) { mutableStateOf(false) }
    // Leaving the screen before "Got it" frees the slot (and it shows again next time).
    androidx.compose.runtime.DisposableEffect(key) {
        onDispose { if (BriefHints.showing == key) BriefHints.showing = null }
    }
    // Lede (note 12): when the hint on screen is dismissed, the next one waiting on this page takes its turn ([order]).
    val free = (BriefHints.showing == null || BriefHints.showing == key) && !me.ash.reader.brief.looks.EinkEdition.showing // Lede (23 Dec): not over the E-ink masthead
    LaunchedEffect(key, enabled, seen, free) {
        if (BriefHints.showing == key) return@LaunchedEffect // already up
        ready = false
        if (!enabled || seen || !free) return@LaunchedEffect
        // After the screen has settled, and only if nothing else is pointing at something.
        delay(900L + order * 200L)
        if (BriefHints.showing == null) {
            BriefHints.showing = key
            ready = true
        }
    }
    if (!ready || !enabled || seen) return
    val pop = remember(key) { Animatable(0.85f) }
    LaunchedEffect(key) { pop.animateTo(1f, spring(dampingRatio = me.ash.reader.brief.ui.style.LedeMotion.bounce(0.55f), stiffness = Spring.StiffnessMediumLow)) }
    val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 10.dp.roundToPx() }
    val provider =
        remember(placement, gap) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize,
                ): IntOffset {
                    val x =
                        (anchorBounds.center.x - popupContentSize.width / 2)
                            .coerceIn(gap, (windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap))
                    val y =
                        when (placement) {
                            HintPlacement.Above -> anchorBounds.top - popupContentSize.height - gap
                            HintPlacement.InsideBottom -> anchorBounds.bottom - popupContentSize.height - gap * 2
                            HintPlacement.Below -> anchorBounds.bottom + gap
                        }.coerceAtLeast(gap)
                    return IntOffset(x, y)
                }
            }
        }
    Popup(popupPositionProvider = provider, properties = PopupProperties(focusable = false)) {
        Surface(
            // Material's rich tooltip colours: a raised surface in the theme's own tone (dark in
            // dark mode), not the inverse colours of a one-line tooltip.
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 3.dp,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 6.dp,
            modifier =
                Modifier.widthIn(max = 260.dp).graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    alpha = ((pop.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                },
        ) {
            Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
                androidx.compose.foundation.layout.Row(Modifier.align(Alignment.End)) {
                    // Lede (note 12): the first-start hints can all be skipped at once.
                    if (key in BriefHints.firstStart) TextButton(
                        onClick = { BriefHints.skipFirstStart(context) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    ) { Text("Skip all") }
                    TextButton(
                        onClick = {
                            BriefHints.markSeen(context, key)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Text(stringResource(R.string.hint_got_it))
                    }
                }
            }
        }
    }
}

/** "**Bold** rest": the hint's first words in bold, the way the bubbles read. */
fun hintText(bold: String, rest: String): AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        append(bold)
        pop()
        append(' ')
        append(rest)
    }

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
internal interface HintDependencies {
    fun summarizer(): me.ash.reader.brief.ai.GemmaSummarizer
}

/** Whether the AI model is ready, for hints about AI features. */
@Composable
fun rememberHasModel(): Boolean {
    val context = LocalContext.current
    val summarizer =
        remember {
            dagger.hilt.android.EntryPointAccessors.fromApplication(context.applicationContext, HintDependencies::class.java)
                .summarizer()
        }
    val state by summarizer.modelState.collectAsState()
    return state is me.ash.reader.brief.ai.ModelState.Ready
}

/**
 * "Show hints again", under the round buttons in Tips & support: the bubbles show once more, each
 * the next time you reach its place.
 */
@Composable
fun ShowHintsAgain() {
    val context = LocalContext.current
    TextButton(
        onClick = {
            BriefHints.reset(context)
            me.ash.reader.brief.motion.ledeToast(context, R.string.hint_reset_done)
        },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        Text(stringResource(R.string.hint_show_again))
    }
}
