package me.ash.reader.brief.splash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.brief.looks.StartStyle
import me.ash.reader.brief.ui.Button
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.LedeFillColumn
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.asOneOfSeveral
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.brief.ui.lookCardFill
import me.ash.reader.brief.ui.pickOne
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold

/** The big preview shows a page this many dp tall, drawn smaller to its room; the three small ones a shorter page. */
private val BIG_PAGE = 590.dp
private val SMALL_PAGE = 390.dp

/**
 * Lede (owner, 6 Dec evening): the opening animation's page (Colour & style, hold Design style, Start-up animation).
 * Lede (owner, 26 Dec: "now we have three for three style and it still plays the expressive rather than one for each",
 * his mock-up): the preview plays the opening of the style in use, the three pictures under the choice are the three
 * styles' openings (a tap plays that one above), and "Play full screen" plays the one shown. The preview takes the
 * height the rest doesn't need; a tap on it plays it again.
 */
@Composable
fun OpeningPage(onBack: () -> Unit) {
    val context = LocalContext.current
    OpeningPrefs.init(context)
    BriefStyle.init(context)
    val inUse = StartStyle.current()
    var shown by rememberSaveable(inUse) { mutableStateOf(inUse) }
    val kind = OpeningPrefs.kind
    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            LedeFillColumn(
                Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 12.dp),
                gap = 14.dp, grow = 1, growMin = 200.dp,
            ) {
                DisplayText(text = stringResource(R.string.opening_animation), desc = "")
                BigPicture(shown, kind, Modifier.padding(horizontal = 16.dp).fillMaxSize())
                Row(Modifier.padding(horizontal = 16.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KindChoice(OpeningKind.Icon, stringResource(R.string.lede_t_opening_icon_line), Modifier.weight(1f))
                    KindChoice(OpeningKind.Style, stringResource(R.string.lede_t_opening_style_line), Modifier.weight(1f))
                }
                StylePictures(shown, inUse, kind) { shown = it }
                Button(
                    shape = ledeButtonShape(),
                    onClick = { OpeningPrefs.playOnce(shown) },
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.lede_t_play_full_screen))
                }
            }
        },
    )
}

/** The opening of [style], playing again and again onto a small page of its own; a tap starts it anew. */
@Composable
private fun BigPicture(style: StartStyle, kind: OpeningKind, modifier: Modifier) {
    var round by remember { mutableIntStateOf(0) }
    val said = stringResource(R.string.lede_t_opening_preview, style.label)
    Box(
        modifier.clip(RoundedCornerShape(Corner.Card))
            .clickable(onClickLabel = stringResource(R.string.lede_t_opening_again)) { round++ }
            .semantics { contentDescription = said },
    ) {
        key(style, kind, round) { OpeningPicture(style, kind, OpeningPlay.Loop, BIG_PAGE, Modifier.fillMaxSize()) }
    }
}

/** One opening as a picture: a page [page] tall drawn smaller to fit the box, in its own style's colours. TalkBack passes over it. */
@Composable
private fun OpeningPicture(style: StartStyle, kind: OpeningKind, play: OpeningPlay, page: Dp, modifier: Modifier) {
    BoxWithConstraints(modifier.clearAndSetSemantics { }.consumeWindowInsets(WindowInsets.systemBars)) {
        val smaller = (maxHeight / page).coerceIn(.05f, 1f)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * smaller, 1f)) {
            InStyle(style) {
                if (play == OpeningPlay.Loop) FeedsSketch(style)
                StyleOpening(style, kind, onFinished = {}, play = play)
            }
        }
    }
}

/** What an opening opens onto here: a hint of the Feeds page, its bar's logo place left free for the name to land on. */
@Composable
private fun FeedsSketch(style: StartStyle) {
    val scheme = MaterialTheme.colorScheme
    val mark = scheme.onSurface.copy(alpha = .13f)
    val card = scheme.surfaceContainerHigh
    Canvas(Modifier.fillMaxSize().background(scheme.surface)) {
        fun box(x: Float, y: Float, w: Float, h: Float, r: Float, colour: androidx.compose.ui.graphics.Color) =
            drawRoundRect(colour, Offset(x.dp.toPx(), y.dp.toPx()), Size(w.dp.toPx(), h.dp.toPx()), CornerRadius(r.dp.toPx()))
        val wide = size.width.toDp().value
        for (i in 0 until 3) box(wide - 40f - i * 44f, 20f, 24f, 24f, 12f, mark)
        box(16f, 76f, 132f, 22f, if (style == StartStyle.Eink) 2f else 8f, mark)
        var y = 118f
        while (y.dp.toPx() < size.height) {
            when (style) {
                StartStyle.Expressive -> box(12f, y, wide - 24f, 64f, 22f, card)
                StartStyle.Classic -> {}
                StartStyle.Eink -> box(16f, y + 70f, wide - 32f, 1f, 0f, scheme.onSurface)
            }
            box(28f, y + 14f, 36f, 36f, if (style == StartStyle.Eink) 2f else 18f, mark)
            box(78f, y + 17f, (wide - 140f) * .62f, 11f, 5f, mark)
            box(78f, y + 37f, (wide - 140f) * .40f, 9f, 4f, mark)
            y += 72f
        }
    }
}

/** One of the two kinds of opening, with a line that says what it is and how long it takes. */
@Composable
private fun KindChoice(kind: OpeningKind, line: String, modifier: Modifier) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val on = OpeningPrefs.kind == kind
    Surface(
        selected = on,
        onClick = { OpeningPrefs.setKind(context, kind) },
        shape = RoundedCornerShape(14.dp),
        color = if (on) SelectedLook.fill(true) else lookCardFill().first, // Lede (owner, 9 Dec): the shared selected look
        border = if (on) BorderStroke(SelectedLook.Ring, SelectedLook.ring(true)) else null,
        modifier = modifier.fillMaxHeight().asOneOfSeveral(),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (kind == OpeningKind.Icon) Icons.Outlined.Newspaper else Icons.Outlined.Category, contentDescription = null, tint = if (on) scheme.primary else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(kind.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = SelectedLook.weight(on)))
            }
            Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** The three styles' openings as small pictures; the one played above has the ring. */
@Composable
private fun StylePictures(shown: StartStyle, inUse: StartStyle, kind: OpeningKind, onShow: (StartStyle) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Row(Modifier.widthIn(max = 480.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (style in listOf(StartStyle.Classic, StartStyle.Expressive, StartStyle.Eink)) {
                val on = style == shown
                val shape = RoundedCornerShape(Corner.Small)
                Column(Modifier.weight(1f).pickOne(on) { onShow(style) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(shape)
                            .border(if (on) 2.5f.dp else 1.dp, if (on) SelectedLook.ring(true) else scheme.outlineVariant, shape)
                            .padding(if (on) 2.5f.dp else 1.dp),
                    ) {
                        key(style, kind) { OpeningPicture(style, kind, OpeningPlay.Still, SMALL_PAGE, Modifier.fillMaxSize()) }
                    }
                    Text(
                        if (style == inUse) stringResource(R.string.lede_t_opening_in_use, style.label) else style.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = SelectedLook.weight(on)),
                        color = scheme.onSurface, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )
                }
            }
        }
        Text(
            if (shown == inUse) stringResource(R.string.lede_t_opening_own_line)
            else stringResource(R.string.lede_t_opening_other_line, shown.label, inUse.label),
            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp),
        )
    }
}
