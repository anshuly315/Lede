package me.ash.reader.brief.looks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.glass.glassActive
import me.ash.reader.brief.ui.style.BriefStyle
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import me.ash.reader.brief.ui.style.LedeMotion

// Lede (startup v2): what is left of the 12 Dec looks: the Night edition opening (the first start's opening
// and the opening after an update), its colours, and the system bars that follow a full-screen look.

/** A look's own colours beside its colour scheme. */
internal class LookPalette(
    val kicker: Color,
    val accent: Color,
    val button: Brush,
    val onButton: Color,
    val rule: Color,
    val muted: Color,
    val glow: Color?,
    val paper: Boolean,
)

internal val LocalLookPalette = staticCompositionLocalOf {
    LookPalette(Orange, Orange, Brush.linearGradient(listOf(Navy, Navy)), Color.White, Navy, Color.Gray, null, false)
}

/**
 * The look's colours: Front page is paper and ink, Night edition white on navy, Signal line navy on light
 * (white on navy in a dark theme). E-ink keeps the app's own ink-on-paper scheme.
 */
@Composable
internal fun LookTheme(look: StartupLook, content: @Composable () -> Unit) {
    val app = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val dark = app.surface.luminance() < .5f
    val (scheme, palette) = when {
        paper -> app to LookPalette(app.onSurface, app.onSurface, Brush.linearGradient(listOf(app.onSurface, app.onSurface)), app.surface, app.onSurface, app.onSurfaceVariant, null, true)
        look == StartupLook.FrontPage -> app.copy(
            primary = Ink, onPrimary = Paper, primaryContainer = Color(0xFFE8DFCF), onPrimaryContainer = Ink,
            secondaryContainer = Color(0xFFE8DFCF), onSecondaryContainer = Ink,
            surface = Paper, onSurface = Ink, onSurfaceVariant = Color(0xFF555555), background = Paper, onBackground = Ink,
            surfaceContainerLowest = Color(0xFFFAF6EE), surfaceContainerLow = Color(0xFFEFE8DB), surfaceContainer = Color(0xFFECE5D7),
            surfaceContainerHigh = Color(0xFFE8E0D0), surfaceContainerHighest = Color(0xFFE2D9C7),
            outline = Ink, outlineVariant = Color(0xFFCFC6B5),
        ) to LookPalette(Color(0xFFC24100), Orange, Brush.linearGradient(listOf(Ink, Ink)), Paper, Ink, Color(0xFF555555), null, false)
        look == StartupLook.Night -> app.copy(
            primary = Color(0xFFFF8A2A), onPrimary = Color.White, primaryContainer = Color(0xFF3A2A33), onPrimaryContainer = Color(0xFFFFD2B0),
            secondaryContainer = Color(0xFF233D75), onSecondaryContainer = Color(0xFFFFB347),
            surface = Navy, onSurface = Color.White, onSurfaceVariant = Color(0xB8FFFFFF), background = Navy, onBackground = Color.White,
            surfaceContainerLowest = Color(0xFF0A1B3D), surfaceContainerLow = Color(0xFF13285A), surfaceContainer = Color(0xFF172E62),
            surfaceContainerHigh = Color(0xFF1C356C), surfaceContainerHighest = Color(0xFF223D77),
            outline = Color(0x66FFFFFF), outlineVariant = Color(0x38FFFFFF),
        ) to LookPalette(Color(0xFFFFB347), Color(0xFFFFB347), Brush.verticalGradient(listOf(Color(0xFFFF8A2A), Orange)), Color.White, Color(0x24FFFFFF), Color(0xB8FFFFFF), Orange, false)
        dark -> app.copy(
            primary = Color(0xFF8FB8FF), onPrimary = Navy, primaryContainer = Color(0xFF1E3A70), onPrimaryContainer = Color.White,
            secondaryContainer = Color(0xFF3A2416), onSecondaryContainer = OrangeLight,
            surface = Color(0xFF0A1A3A), onSurface = Color.White, onSurfaceVariant = Color(0xFFC9D6F2), background = Color(0xFF0A1A3A), onBackground = Color.White,
            surfaceContainerLowest = Color(0xFF081530), surfaceContainerLow = Color(0xFF0F2045), surfaceContainer = Color(0xFF13254D),
            surfaceContainerHigh = Color(0xFF172B55), surfaceContainerHighest = Color(0xFF1D3361),
            outline = Color(0xFF6B7FA8), outlineVariant = Color(0xFF33456B),
        ) to LookPalette(OrangeLight, OrangeLight, Brush.linearGradient(listOf(BrandBlue, BrandBlue)), Color.White, Color(0xFF33456B), Color(0xFFC9D6F2), null, false)
        else -> app.copy(
            primary = Navy, onPrimary = Color.White, primaryContainer = Color(0xFFDCE7FA), onPrimaryContainer = Navy,
            secondaryContainer = Color(0xFFFDEBDD), onSecondaryContainer = Orange,
            surface = Color(0xFFF7F9FD), onSurface = Navy, onSurfaceVariant = Color(0xFF4A5878), background = Color(0xFFF7F9FD), onBackground = Navy,
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF2F5FB), surfaceContainer = Color(0xFFEEF2F9),
            surfaceContainerHigh = Color(0xFFE9EEF7), surfaceContainerHighest = Color(0xFFE2E8F3),
            outline = Color(0xFF8E9BB5), outlineVariant = Color(0xFFC9D3E6),
        ) to LookPalette(Orange, Orange, Brush.linearGradient(listOf(Navy, Navy)), Color.White, Color(0xFFC9D3E6), Color(0xFF4A5878), null, false)
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalLookPalette provides palette, LocalContentColor provides scheme.onSurface, content = content)
    }
}

/**
 * Lede (phone check, 12 Dec): while a look fills the screen, the status and navigation bar icons follow its background
 * (light icons on Night edition, dark on Front page and Signal line); the app's own setting comes back afterwards.
 */
@Composable
internal fun LookSystemBars(lightBackground: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(lightBackground) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        // Lede (26 Dec): Help & info's Quick tour is a window of its own; its clock stayed white on the light pages.
        val window = (view.parent as? DialogWindowProvider)?.window ?: (c as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val status = controller?.isAppearanceLightStatusBars
        val nav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = lightBackground
        controller?.isAppearanceLightNavigationBars = lightBackground
        onDispose {
            if (status != null) controller.isAppearanceLightStatusBars = status
            if (nav != null) controller.isAppearanceLightNavigationBars = nav
        }
    }
}

/**
 * Lede (owner, 12 Dec): a look's opening on later starts (and its preview in Advanced settings). It plays the
 * look's opening, then ends in the middle: the mark grows about 6 % and everything fades, revealing Feeds.
 */
@Composable
fun LookOpening(look: StartupLook, onFinished: () -> Unit, modifier: Modifier = Modifier, preview: Boolean = false) {
    val clock = remember { Animatable(0f) }
    // Lede (owner, 22 Dec, opening-book mock-up): the icon becomes the book before the Night edition opening.
    // Not on paper (E-ink stays still) and not with animations off.
    val book = remember { look == StartupLook.Night && !preview && !BriefStyle.paper && LedeMotion.factor > 0f }
    val total = STARTUP_HOLD + END_MS + if (book) BOOK_MS else 0f
    LaunchedEffect(Unit) {
        // Let the app's first heavy frames pass before the clock starts (as the other openings do).
        withFrameNanos { }
        withFrameNanos { }
        if (preview && LedeMotion.factor <= 0f) { clock.snapTo(STARTUP_HOLD.toFloat()); return@LaunchedEffect } // Lede (polish 11): the full picture (before it fades) with Motion off
        if (preview) {
            while (true) {
                clock.snapTo(0f)
                clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
                kotlinx.coroutines.delay(900)
            }
        }
        clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        onFinished()
    }
    val sys = WindowInsets.systemBars.asPaddingValues()
    LookTheme(look) {
        if (!preview) LookSystemBars(MaterialTheme.colorScheme.surface.luminance() > .5f)
        LookStage(
            look, { clock.value }, { 0f }, StageMode.Startup,
            if (preview) 0.dp else sys.calculateTopPadding(), if (preview) 0.dp else sys.calculateBottomPadding(),
            modifier,
            book = book,
        )
    }
}
