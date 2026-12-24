package me.ash.reader.brief.tour

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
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
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import me.ash.reader.brief.ai.GemmaSummarizer
import me.ash.reader.brief.ai.ModelState
import me.ash.reader.brief.ui.LedeBrand
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion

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
        context.applicationContext.ledePrefs("brief_hints")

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

    /**
     * Lede (owner, 23 Dec): a tip the first time you use something. Nothing shows on arrival; the first tap
     * brings one short line in Lede's own message card, which goes by itself. Said once.
     */
    fun firstUse(context: Context, key: String, tip: String) {
        if (prefs(context).getBoolean(key, false)) return
        markSeen(context, key)
        me.ash.reader.brief.motion.ledeToast(context, "Tip: $tip", long = true)
    }

    /** Shows the hints again (Settings → Tips & support). */
    fun reset(context: Context) {
        prefs(context).edit { clear() }
        changes++
        showing = null
    }
}

/**
 * Lede (owner, 23 Dec): a tip as one quiet line in the page, under the thing it explains. It scrolls with
 * the page, covers nothing and blocks no taps; the small cross closes it for good. This replaces the
 * floating bubble (which sat over the page and could follow you to another one).
 */
@Composable
fun HintLine(key: String, text: AnnotatedString, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val context = LocalContext.current
    val seen = BriefHints.seen(context, key)
    val still = LedeMotion.still
    androidx.compose.animation.AnimatedVisibility(
        visible = enabled && !seen,
        enter = if (still) EnterTransition.None else androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
        exit = if (still) ExitTransition.None else androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
    ) {
        val scheme = MaterialTheme.colorScheme
        val paper = BriefStyle.paper
        val shape = RoundedCornerShape(
            if (paper) 0.dp else if (BriefStyle.design == DesignStyle.Expressive) 14.dp else 6.dp
        )
        Row(
            modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(shape)
                .then(
                    if (paper) Modifier.border(1.5.dp, scheme.onSurface, shape)
                    else Modifier.background(scheme.surfaceContainerHigh)
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.width(if (paper) 4.dp else 3.dp).fillMaxHeight().background(LedeBrand.Orange)
            )
            Text(
                text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = scheme.onSurface,
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 9.dp, bottom = 9.dp),
            )
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { BriefHints.markSeen(context, key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close this tip",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** "**Bold** rest": the hint's first words in bold, the way the bubbles read. */
fun hintText(bold: String, rest: String): AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
        append(bold)
        pop()
        append(' ')
        append(rest)
    }

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface HintDependencies {
    fun summarizer(): GemmaSummarizer
}

/** Whether the AI model is ready, for hints about AI features. */
@Composable
fun rememberHasModel(): Boolean {
    val context = LocalContext.current
    val summarizer =
        remember {
            EntryPointAccessors.fromApplication(context.applicationContext, HintDependencies::class.java)
                .summarizer()
        }
    val state by summarizer.modelState.collectAsState()
    return state is ModelState.Ready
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
