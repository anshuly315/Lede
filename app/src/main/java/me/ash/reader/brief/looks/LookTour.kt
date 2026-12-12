package me.ash.reader.brief.looks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.tour.Interests
import me.ash.reader.brief.ui.GoogleSansFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.adaptive.LocalLedeWindow
import me.ash.reader.brief.ui.glass.glassActive
import me.ash.reader.brief.ui.style.BriefStyle
import kotlin.math.abs

/** The tour's four pages. */
internal enum class TourKind { Welcome, Topics, Calm, Hold }

/**
 * Everything a look's tour screen shows and does: the real behaviour stays in BriefTour (Restore, following
 * the picked topics, the live pickers and hold row, the terms). The look only draws it.
 */
internal class TourUi(
    val firstRun: Boolean,
    val restoring: Boolean,
    val restored: Boolean?,
    val restoredWhat: String?,
    val chosen: Set<String>,
    val applied: Boolean,
    val onRestore: () -> Unit,
    val onSkip: () -> Unit,
    val onNext: () -> Unit,
    val onToggle: (String) -> Unit,
    val onTerms: () -> Unit,
    val summary: @Composable () -> Unit,
    val calm: @Composable () -> Unit,
    val hold: @Composable () -> Unit,
)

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

/** How far (dp) each look's header reaches below the status bar; the pages start under it. */
private fun headerOf(look: StartupLook): Dp = when (look) {
    StartupLook.FrontPage -> 70.dp
    StartupLook.Night -> 64.dp
    StartupLook.Signal -> 0.dp // Signal line's pages sit on its sheet (see signalSheetTop)
}

/**
 * Lede (phone check, 12 Dec): while a look fills the screen, the status and navigation bar icons follow its background
 * (light icons on Night edition, dark on Front page and Signal line); the app's own setting comes back afterwards.
 */
@Composable
internal fun LookSystemBars(lightBackground: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    val context = LocalContext.current
    androidx.compose.runtime.DisposableEffect(lightBackground) {
        var c = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val controller = (c as? android.app.Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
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
 * Lede (owner, 12 Dec): the tour drawn in [look]. The stage (background, wordmark, rules, progress) is one
 * Canvas behind; the pages, the summary card and the buttons sit on it. [introMs] is the opening's clock:
 * the welcome page rises in as the opening glides into the header. [preview] draws it small and still for
 * Pick your look.
 */
@Composable
internal fun LookTourScreen(
    look: StartupLook,
    pager: PagerState,
    kinds: List<TourKind>,
    introMs: () -> Float,
    ui: TourUi,
    preview: Boolean = false,
) {
    val appScheme = MaterialTheme.colorScheme
    val sys = WindowInsets.systemBars.asPaddingValues()
    val top = if (preview) 24.dp else sys.calculateTopPadding()
    val bottom = if (preview) 16.dp else sys.calculateBottomPadding()
    val pos = { pager.currentPage + pager.currentPageOffsetFraction }
    val density = LocalDensity.current
    LookTheme(look) {
        if (!preview) LookSystemBars(MaterialTheme.colorScheme.surface.luminance() > .5f)
        Box(Modifier.fillMaxSize()) {
            LookStage(look, introMs, pos, StageMode.Intro, top, bottom, pages = kinds.size)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val fullH = with(density) { maxHeight.toPx() }
                val topPx = with(density) { top.toPx() }
                val wide = !preview && (maxWidth >= 720.dp || LocalLedeWindow.current.isShort)
                val mid = !wide && maxWidth >= 600.dp
                val current = kinds[pager.currentPage.coerceIn(0, kinds.lastIndex)]
                val last = pager.currentPage == kinds.lastIndex
                // Signal line: where its sheet's top is, in the content's own coordinates, for a page or the live position.
                fun sheetLocal(b: Float): Float = signalSheetTop(fullH, topPx, density.density, b) - topPx
                val rise = Modifier.graphicsLayer {
                    val t = introMs()
                    val r = introRise(look, t)
                    alpha = if (look == StartupLook.Signal) (if (t < 2200f) 0f else 1f) else r
                    translationY = (1f - r) * introTravel(look).dp.toPx()
                }
                Row(Modifier.fillMaxSize().padding(top = top, bottom = bottom)) {
                    if (wide) {
                        // Wide windows and short ones: the page's heading in a side panel, the page on the right.
                        Column(
                            Modifier.weight(.42f).fillMaxHeight().padding(start = 32.dp, end = 16.dp, top = headerOf(look) + 24.dp).then(rise),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            LookHeading(look, kinds[pager.settledPage.coerceIn(0, kinds.lastIndex)], ui.chosen.size)
                        }
                    }
                    Column(
                        Modifier.weight(if (wide) .58f else 1f).fillMaxHeight()
                            .then(if (mid) Modifier.wrapContentWidth().widthIn(max = 560.dp) else Modifier),
                    ) {
                        Spacer(Modifier.height(headerOf(look)))
                        HorizontalPager(state = pager, modifier = Modifier.weight(1f).then(rise), userScrollEnabled = !preview) { page ->
                            val kind = kinds[page]
                            val sheetTop = if (look == StartupLook.Signal) with(density) { sheetLocal(if (page == 0) 0f else 1f).toDp() } + 22.dp else 0.dp
                            Box(
                                Modifier.fillMaxSize().graphicsLayer {
                                    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                                    alpha = 1f - (abs(offset) * 1.6f).coerceIn(0f, 1f)
                                    // Signal line: the page rides on the sheet as it moves.
                                    if (look == StartupLook.Signal) translationY = sheetLocal(pos()) - sheetLocal(if (page == 0) 0f else 1f)
                                }.padding(top = sheetTop),
                            ) {
                                LookPage(look, kind, ui, side = wide, appScheme = appScheme)
                            }
                        }
                        AnimatedVisibility(visible = current == TourKind.Topics && ui.chosen.isNotEmpty() && !ui.applied, modifier = rise) {
                            Box(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 10.dp)) { ui.summary() }
                        }
                        Box(Modifier.then(rise)) { LookButtons(look, current, last, ui) }
                        if (current == TourKind.Welcome && (ui.restoring || ui.restored != null)) {
                            Text(
                                when {
                                    ui.restoring -> stringResource(R.string.tour_restoring)
                                    ui.restored == true -> ui.restoredWhat ?: stringResource(R.string.tour_restore_done)
                                    else -> "That file isn't a Lede backup. Try another one."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ui.restored == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
                            )
                        }
                    }
                }
                TopActions(look, current, last, ui, top, pos, introMs)
            }
        }
    }
}

/** The small actions in the header: Front page's "Restore a backup", Night edition's and Signal line's Skip. */
@Composable
private fun TopActions(look: StartupLook, kind: TourKind, last: Boolean, ui: TourUi, top: Dp, pos: () -> Float, introMs: () -> Float) {
    val scheme = MaterialTheme.colorScheme
    val style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    Box(Modifier.fillMaxWidth().padding(top = top, end = 12.dp)) {
        @Composable
        fun Action(text: String, y: Dp, fade: () -> Float, onClick: () -> Unit) {
            Text(
                text, style = style, color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = y)
                    .graphicsLayer { alpha = introChrome(look, introMs()) * fade() }
                    .clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        when (look) {
            StartupLook.FrontPage -> if (kind == TourKind.Welcome && ui.restored != true) {
                Action(if (ui.restoring) stringResource(R.string.tour_restoring) else "Restore a backup", 12.dp, { (1f - pos() * 2f).coerceIn(0f, 1f) }) { if (!ui.restoring) ui.onRestore() }
            }
            StartupLook.Night -> if (!last) Action(stringResource(R.string.tour_skip), 18.dp, { 1f }) { ui.onSkip() }
            StartupLook.Signal -> if (kind == TourKind.Welcome) Action(stringResource(R.string.tour_skip), 2.dp, { (1f - pos()).coerceIn(0f, 1f) }) { ui.onSkip() }
        }
    }
}

/** The kicker, title and line of a page, per look. */
private class Heading(val kicker: String?, val title: String, val accent: String?, val body: String)

private fun headingOf(look: StartupLook, kind: TourKind, picked: Int): Heading {
    val count = if (picked == 0) "Pick a few. You can change this later." else "$picked picked. You can change this later."
    return when (kind) {
        TourKind.Welcome -> when (look) {
            StartupLook.FrontPage -> Heading("Welcome", "All your news on one calm front page.", null, "Your feeds, and the AI that sums them up, stay on this phone. Three quick pages and you are reading.")
            StartupLook.Night -> Heading(null, "Welcome to Lede", null, "Your feeds, and the AI that sums them up, stay on this phone.")
            StartupLook.Signal -> Heading("Welcome to Lede", "Read what matters.", "Skip the rest.", "Your feeds, and the AI that sums them up, stay on this phone.")
        }
        TourKind.Topics -> Heading(if (look == StartupLook.Night) null else if (look == StartupLook.FrontPage) "Sections" else "Your signal", "What do you read about?", null, count)
        TourKind.Calm -> Heading(if (look == StartupLook.Night) null else "Your look", "Make it yours", null, "Pick a style and a colour. Change them any time in Settings.")
        TourKind.Hold -> Heading(if (look == StartupLook.Night) null else "Good to know", "Hold for more", null, "Many things in Lede do more when you hold them.")
    }
}

@Composable
private fun LookHeading(look: StartupLook, kind: TourKind, picked: Int) {
    val h = headingOf(look, kind, picked)
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    val centred = look == StartupLook.Night && kind == TourKind.Welcome
    val welcome = kind == TourKind.Welcome
    val align = if (centred) TextAlign.Center else TextAlign.Start
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start) {
        if (h.kicker != null) {
            Text(
                h.kicker.uppercase(),
                style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = if (look == StartupLook.FrontPage) 11.sp else 12.sp, letterSpacing = if (look == StartupLook.FrontPage) .14.em else .08.em),
                color = pal.kicker,
            )
            Spacer(Modifier.height(if (look == StartupLook.FrontPage) 10.dp else 8.dp))
        }
        val size = when (look) {
            StartupLook.FrontPage -> if (welcome) 38.sp else 31.sp
            StartupLook.Night -> if (welcome) 34.sp else 30.sp
            StartupLook.Signal -> 30.sp
        }
        Text(
            buildAnnotatedString {
                append(h.title)
                if (h.accent != null) {
                    append("\n")
                    withStyle(SpanStyle(color = if (pal.paper) scheme.onSurface else BrandBlue)) { append(h.accent) }
                }
            },
            style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = size, lineHeight = size * 1.08f, letterSpacing = (-.01).em),
            color = scheme.onSurface,
            textAlign = align,
        )
        Spacer(Modifier.height(if (look == StartupLook.FrontPage && welcome) 14.dp else 8.dp))
        Text(
            h.body,
            style = if (look == StartupLook.FrontPage && welcome) TextStyle(fontFamily = NewsreaderFontFamily, fontSize = 16.5.sp, lineHeight = 24.sp)
            else TextStyle(fontFamily = GoogleSansFontFamily, fontSize = if (look == StartupLook.Night && welcome) 15.sp else 14.sp, lineHeight = 21.sp),
            color = if (look == StartupLook.FrontPage && welcome) scheme.onSurface.copy(alpha = .86f) else pal.muted,
            textAlign = align,
        )
    }
}

/** One page: the heading (unless it is in the side panel), then its content down to the buttons. */
@Composable
private fun LookPage(look: StartupLook, kind: TourKind, ui: TourUi, side: Boolean, appScheme: androidx.compose.material3.ColorScheme) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        if (!side) {
            Spacer(Modifier.height(if (look == StartupLook.Signal) 0.dp else 16.dp))
            LookHeading(look, kind, ui.chosen.size)
        }
        Spacer(Modifier.height(if (kind == TourKind.Topics) 14.dp else 20.dp))
        val scroll = rememberScrollState()
        Column(
            Modifier.weight(1f).fillMaxWidth().then(if (kind != TourKind.Topics) Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0) else Modifier),
        ) {
            when (kind) {
                TourKind.Welcome -> WelcomeContent(look)
                TourKind.Topics -> {
                    LookTopics(look, ui.chosen, ui.onToggle, Modifier.weight(1f))
                    if (ui.applied) Text(
                        "Following your picks; they appear on Feeds in a moment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalLookPalette.current.muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                TourKind.Calm -> AppWindowCard(look, appScheme) { ui.calm() }
                TourKind.Hold -> {
                    LookCard(look) { ui.hold() }
                    if (ui.firstRun) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.brief_tos_tips),
                            style = if (look == StartupLook.FrontPage) TextStyle(fontFamily = NewsreaderFontFamily, fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 20.sp) else MaterialTheme.typography.bodyMedium,
                            color = LocalLookPalette.current.muted,
                        )
                        TextButton(onClick = ui.onTerms) {
                            Text(stringResource(R.string.terms_of_service), color = LocalLookPalette.current.accent)
                        }
                    }
                }
            }
        }
    }
}

// ---- Welcome ----

private val WELCOME_POINTS = listOf(
    Triple(Icons.Outlined.Interests, "Pick what you read about", "Pick your sections" to "Topics you read about"),
    Triple(Icons.Outlined.Palette, "Choose a look, change it any time", "Set your look" to "Change it any time"),
    Triple(Icons.Outlined.TouchApp, "Hold things for more", "Hold for more" to "Long press does more"),
)

@Composable
private fun WelcomeContent(look: StartupLook) {
    val scheme = MaterialTheme.colorScheme
    val pal = LocalLookPalette.current
    when (look) {
        StartupLook.FrontPage -> Column {
            // Three columns between rules, numbered like a contents box.
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.rule))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 12.dp)) {
                listOf("I", "II", "III").forEachIndexed { i, n ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(pal.rule))
                    Column(Modifier.weight(1f).padding(start = if (i == 0) 0.dp else 10.dp, end = 10.dp)) {
                        Text(n, style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = .14.em), color = scheme.onSurface)
                        Text(WELCOME_POINTS[i].third.first, style = TextStyle(fontFamily = NewsreaderFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 18.sp), color = scheme.onSurface, modifier = Modifier.padding(top = 6.dp))
                        Text(WELCOME_POINTS[i].third.second, style = TextStyle(fontFamily = GoogleSansFontFamily, fontSize = 12.sp, lineHeight = 16.sp), color = pal.muted, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.rule))
        }
        StartupLook.Night -> GlassCard {
            WELCOME_POINTS.forEachIndexed { i, (icon, text, _) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.rule))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (pal.paper) scheme.surfaceContainerHigh else Color(0x24FFFFFF)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = pal.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(text, style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp), color = scheme.onSurface)
                }
            }
        }
        StartupLook.Signal -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            WELCOME_POINTS.forEach { (icon, text, _) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(text, style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp), color = scheme.onSurface)
                }
            }
        }
    }
}

// ---- Cards ----

/**
 * Night edition's frosted card: a light translucent fill and a hairline edge over the sky (the sky is a soft
 * gradient, so a real backdrop blur would look the same and cost a layer). With Glass off, a flat fill.
 */
@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (pal.paper) 6.dp else 22.dp)
    val fill: Brush = when {
        pal.paper -> Brush.linearGradient(listOf(scheme.surface, scheme.surface))
        glassActive() -> Brush.linearGradient(listOf(Color(0x29FFFFFF), Color(0x0FFFFFFF)), start = Offset(0f, 0f), end = Offset(400f, 700f))
        else -> Brush.linearGradient(listOf(Color(0xFF1B3468), Color(0xFF1B3468)))
    }
    Column(
        modifier.fillMaxWidth().clip(shape).background(fill).border(1.dp, if (pal.paper) scheme.onSurface.copy(alpha = .55f) else Color(0x38FFFFFF), shape).padding(vertical = 4.dp),
        content = content,
    )
}

/** The look's card for the hold rows: rules (Front page), glass (Night edition), a plain group (Signal line). */
@Composable
private fun LookCard(look: StartupLook, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    when (look) {
        StartupLook.FrontPage -> Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(pal.rule))
            Column(Modifier.padding(vertical = 6.dp), content = content)
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.rule))
        }
        StartupLook.Night -> GlassCard(content = content)
        StartupLook.Signal -> Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(scheme.surfaceContainer).padding(vertical = 6.dp),
            content = content,
        )
    }
}

/**
 * "Make it yours": the real style and colour pickers and the sample list, in the app's own colours (they show
 * what the app will look like), on a card that sits in the look.
 */
@Composable
private fun AppWindowCard(look: StartupLook, appScheme: androidx.compose.material3.ColorScheme, content: @Composable () -> Unit) {
    val pal = LocalLookPalette.current
    val shape = RoundedCornerShape(if (look == StartupLook.FrontPage || pal.paper) 6.dp else 22.dp)
    MaterialTheme(colorScheme = appScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        CompositionLocalProvider(LocalContentColor provides appScheme.onSurface) {
            Column(
                Modifier.fillMaxWidth().clip(shape).background(appScheme.surface).border(1.dp, pal.rule.copy(alpha = .5f), shape).padding(vertical = 10.dp, horizontal = 4.dp),
            ) { content() }
        }
    }
}

// ---- Topics ----

/** The interest's 3-D picture (the Fluent emoji Add feeds uses) for Night edition's tiles. */
private fun emojiOf(key: String): Int = when (key) {
    Interests.MIX -> R.drawable.emoji3d_uplifting
    "technology" -> R.drawable.emoji3d_tech
    "data science & analytics" -> R.drawable.emoji3d_programming
    "science" -> R.drawable.emoji3d_science
    "psychology & mental health", "wellness & self-care", "relationships & dating", "parenting" -> R.drawable.emoji3d_health
    "finance", "economics", "real estate", "business", "career & job market" -> R.drawable.emoji3d_money
    "cryptocurrency & web3" -> R.drawable.emoji3d_crypto
    "entrepreneurship & startups" -> R.drawable.emoji3d_startups
    "food & cooking" -> R.drawable.emoji3d_food
    "travel" -> R.drawable.emoji3d_travel
    "sports", "automotive" -> R.drawable.emoji3d_sport
    "health & fitness" -> R.drawable.emoji3d_fitness
    "news & politics", "law & legal", "military & defense" -> R.drawable.emoji3d_politics
    "books & reading", "education", "history", "philosophy", "religion & spirituality" -> R.drawable.emoji3d_books
    "film & television", "entertainment", "true crime" -> R.drawable.emoji3d_movies
    "anime & manga" -> R.drawable.emoji3d_comics
    "comedy & humor", "internet culture & social media" -> R.drawable.emoji3d_humor
    "music" -> R.drawable.emoji3d_music
    "gaming" -> R.drawable.emoji3d_gaming
    "photography" -> R.drawable.emoji3d_photography
    "space & astronomy" -> R.drawable.emoji3d_space
    "agriculture", "environment & sustainability", "weather & climate", "pets & animals" -> R.drawable.emoji3d_planet
    "architecture", "home & garden", "lifestyle", "diy & crafts", "hobbies & collections" -> R.drawable.emoji3d_home
    "arts & culture", "design" -> R.drawable.emoji3d_arts
    "fashion & beauty" -> R.drawable.emoji3d_fashion
    "productivity & organization" -> R.drawable.emoji3d_focus
    else -> R.drawable.emoji3d_world
}

/** The topics, drawn in the look: a contents list (Front page), frosted tiles (Night edition) or chips (Signal line). */
@Composable
private fun LookTopics(look: StartupLook, chosen: Set<String>, onToggle: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val all = remember { Interests.all(context) }
    var expanded by remember { mutableStateOf(false) }
    val toggle: (String) -> Unit = { me.ash.reader.brief.ui.LedeHaptics.tick(); onToggle(it) }
    // Popular first; any picks from further down stay in view; then the rest.
    fun ordered() = (all.take(Interests.FIRST) + all.drop(Interests.FIRST).filter { it.key in chosen } + all.drop(Interests.FIRST)).distinct()
    when (look) {
        StartupLook.FrontPage -> ContentsTopics(all, ordered(), chosen, toggle, expanded, { expanded = true }, modifier)
        StartupLook.Night -> FrostedTopics(all, ordered(), chosen, toggle, expanded, { expanded = true }, modifier)
        StartupLook.Signal -> ChipTopics(all, ordered(), chosen, toggle, expanded, { expanded = true }, modifier)
    }
}

@Composable
private fun MoreLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
        color = LocalLookPalette.current.kicker,
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
    )
}

/** Front page: a two-column contents list with dotted leaders and ink tick boxes. */
@Composable
private fun ContentsTopics(all: List<Interests.Interest>, ordered: List<Interests.Interest>, chosen: Set<String>, onToggle: (String) -> Unit, expanded: Boolean, onExpand: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    @Composable
    fun Entry(interest: Interests.Interest, m: Modifier) {
        val on = interest.key in chosen
        Row(m.height(40.dp).clickable { onToggle(interest.key) }, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).drawBehind {
                    // The dotted leader runs under the name to the box; the name's own background hides it behind the letters.
                    var x = 0f
                    val y = size.height * .68f
                    while (x < size.width - 6.dp.toPx()) { drawCircle(scheme.onSurface.copy(alpha = .45f), radius = .9.dp.toPx(), center = Offset(x, y)); x += 4.dp.toPx() }
                },
            ) {
                Text(
                    interest.name.replaceFirstChar { it.uppercase() },
                    style = TextStyle(fontFamily = NewsreaderFontFamily, fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                    color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.background(scheme.surface).padding(end = 6.dp),
                )
            }
            Box(
                Modifier.size(18.dp).clip(RoundedCornerShape(2.dp)).background(if (on) scheme.onSurface else Color.Transparent).border(1.5.dp, scheme.onSurface, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Rounded.Check, null, tint = scheme.surface, modifier = Modifier.size(14.dp)) }
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val rows = if (expanded) Int.MAX_VALUE else ((maxHeight - 40.dp) / 40.dp).toInt().coerceIn(1, 12)
        val shown = if (expanded) all else ordered.take(rows * 2)
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxSize().then(if (expanded) Modifier.verticalScroll(scroll) else Modifier)) {
            shown.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    pair.forEach { Entry(it, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (!expanded && all.size > shown.size) MoreLink("All ${all.size} sections", onExpand)
        }
    }
}

/** Night edition: frosted tiles with the 3-D topic pictures; picked ones get an orange ring and glow. */
@Composable
private fun FrostedTopics(all: List<Interests.Interest>, ordered: List<Interests.Interest>, chosen: Set<String>, onToggle: (String) -> Unit, expanded: Boolean, onExpand: () -> Unit, modifier: Modifier) {
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    val grey = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val tileH = 84.dp
    val gap = 10.dp
    @Composable
    fun Tile(interest: Interests.Interest, m: Modifier) {
        val on = interest.key in chosen
        val shape = RoundedCornerShape(if (pal.paper) 6.dp else 18.dp)
        Column(
            m.height(tileH)
                .then(if (on && pal.glow != null) Modifier.shadow(12.dp, shape, ambientColor = pal.glow, spotColor = pal.glow) else Modifier)
                .clip(shape)
                .background(if (pal.paper) (if (on) scheme.surfaceContainerHigh else scheme.surface) else if (on) Color(0x2EFF8A2A) else Color(0x17FFFFFF))
                .border(if (on) 1.5.dp else 1.dp, if (pal.paper) (if (on) scheme.onSurface else scheme.onSurface.copy(alpha = .4f)) else if (on) Color(0xFFFF8A2A) else Color(0x2EFFFFFF), shape)
                .clickable { onToggle(interest.key) }
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(emojiOf(interest.key)), null, Modifier.size(32.dp), colorFilter = if (pal.paper) grey else null)
            Text(
                interest.name.replaceFirstChar { it.uppercase() },
                style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontSize = 12.5.sp),
                color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    if (expanded) {
        LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            items(all.size, key = { all[it].key }) { i -> Tile(all[i], Modifier.fillMaxWidth()) }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val rows = ((maxHeight - 40.dp + gap) / (tileH + gap)).toInt().coerceIn(1, 6)
        val shown = ordered.take(rows * 3)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            shown.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { Tile(it, Modifier.weight(1f)) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (all.size > shown.size) MoreLink("All ${all.size} topics", onExpand, Modifier.align(Alignment.End))
        }
    }
}

/** Signal line: chips with a small colour dot each; picked chips turn navy with an orange dot. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipTopics(all: List<Interests.Interest>, ordered: List<Interests.Interest>, chosen: Set<String>, onToggle: (String) -> Unit, expanded: Boolean, onExpand: () -> Unit, modifier: Modifier) {
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < .5f
    val shown = if (expanded) all else ordered.take(17)
    val scroll = rememberScrollState()
    Column(modifier.fillMaxWidth().verticalScroll(scroll)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            shown.forEach { interest ->
                val on = interest.key in chosen
                val chip = RoundedCornerShape(if (pal.paper) 4.dp else 19.dp)
                val onFill = if (pal.paper) scheme.onSurface else if (dark) BrandBlue else Navy
                Row(
                    Modifier.heightIn(min = 38.dp).clip(chip)
                        .background(if (on) onFill else if (dark) Color(0x14FFFFFF) else Color.White)
                        .border(1.5.dp, if (on) onFill else scheme.outlineVariant, chip)
                        .clickable { onToggle(interest.key) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (pal.paper) (if (on) scheme.surface else scheme.onSurface) else if (on) OrangeLight else Interests.colour(interest, all.indexOf(interest))))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        interest.name.replaceFirstChar { it.uppercase() },
                        style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
                        color = if (on) (if (pal.paper) scheme.surface else Color.White) else scheme.onSurface,
                    )
                }
            }
            if (!expanded && all.size > shown.size) {
                val dash = scheme.outline
                Box(
                    Modifier.heightIn(min = 38.dp).clip(RoundedCornerShape(19.dp))
                        .drawBehind {
                            drawRoundRect(dash, cornerRadius = androidx.compose.ui.geometry.CornerRadius(19.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                        }
                        .clickable(onClick = onExpand).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+ ${all.size - shown.size} more", style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp), color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---- Buttons ----

private fun labelOf(look: StartupLook, kind: TourKind, last: Boolean, ui: TourUi, next: String): String {
    val n = ui.chosen.size
    return when {
        last -> "Start reading"
        kind == TourKind.Topics && n > 0 && !ui.applied -> when (look) {
            StartupLook.FrontPage -> "Follow $n ${if (n == 1) "section" else "sections"}"
            StartupLook.Night -> "Next · $n picked"
            StartupLook.Signal -> "Follow $n ${if (n == 1) "topic" else "topics"}"
        }
        look == StartupLook.FrontPage -> "Turn the page"
        look == StartupLook.Night && kind == TourKind.Welcome -> "Begin"
        else -> next
    }
}

/** A pill button in the look's colours. */
@Composable
private fun LookPill(text: String, modifier: Modifier = Modifier, radius: Dp = 26.dp, onClick: () -> Unit) {
    val pal = LocalLookPalette.current
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.height(52.dp)
            .then(if (pal.glow != null) Modifier.shadow(16.dp, shape, ambientColor = pal.glow, spotColor = pal.glow) else Modifier)
            .clip(shape).background(pal.button).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp), color = pal.onButton, maxLines = 1)
    }
}

@Composable
private fun LookButtons(look: StartupLook, kind: TourKind, last: Boolean, ui: TourUi) {
    val pal = LocalLookPalette.current
    val scheme = MaterialTheme.colorScheme
    val label = labelOf(look, kind, last, ui, stringResource(R.string.tour_next))
    val restoreHere = kind == TourKind.Welcome && ui.restored != true
    val sans = TextStyle(fontFamily = GoogleSansFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    when (look) {
        StartupLook.FrontPage -> Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = FrontPageGeometry.BOTTOM_PAD.dp)) {
            // The folio is drawn on the stage at this row's left; Skip is a text link with an orange underline.
            Row(Modifier.fillMaxWidth().height(FrontPageGeometry.ROW.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                if (!last) Text(
                    stringResource(R.string.tour_skip), style = sans, color = scheme.onSurface,
                    modifier = Modifier.clickable(onClick = ui.onSkip).drawBehind {
                        drawRect(pal.accent, topLeft = Offset(0f, size.height - 2.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
                    },
                )
            }
            Spacer(Modifier.height(FrontPageGeometry.GAP.dp))
            LookPill(label, Modifier.fillMaxWidth(), onClick = ui.onNext)
        }
        StartupLook.Night -> Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 20.dp)) {
            if (restoreHere) {
                Text(
                    buildAnnotatedString {
                        append("Coming from another phone? ")
                        withStyle(SpanStyle(color = pal.accent)) { append(if (ui.restoring) stringResource(R.string.tour_restoring) else stringResource(R.string.tour_restore)) }
                    },
                    style = sans.copy(fontWeight = FontWeight.Medium), color = pal.muted, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).clickable { if (!ui.restoring) ui.onRestore() }.padding(vertical = 8.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            LookPill(label, Modifier.fillMaxWidth(), onClick = ui.onNext)
        }
        StartupLook.Signal -> {
            // Restore (first page) or Skip on the left, Next on the right; on the last page the left one folds away.
            val split by animateFloatAsState(if (last) 0f else 1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow), label = "signal buttons")
            BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 20.dp)) {
                val left = (maxWidth - 10.dp) / 3f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (split > .01f) {
                        Box(
                            Modifier.width(left * split).height(52.dp).graphicsLayer { alpha = split }
                                .clip(RoundedCornerShape(16.dp)).border(1.5.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { if (restoreHere) { if (!ui.restoring) ui.onRestore() } else ui.onSkip() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when { restoreHere && ui.restoring -> stringResource(R.string.tour_restoring); restoreHere -> stringResource(R.string.tour_restore); else -> stringResource(R.string.tour_skip) },
                                style = sans.copy(fontSize = 15.sp), color = scheme.onSurface, maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(10.dp * split))
                    }
                    LookPill(label, Modifier.weight(1f), radius = 16.dp, onClick = ui.onNext)
                }
            }
        }
    }
}

/** For Pick your look: a page that shows and does nothing. */
internal fun previewUi(): TourUi = TourUi(
    firstRun = false, restoring = false, restored = null, restoredWhat = null, chosen = emptySet(), applied = false,
    onRestore = {}, onSkip = {}, onNext = {}, onToggle = {}, onTerms = {},
    summary = {}, calm = {}, hold = {},
)

