package me.ash.reader.brief.list

import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.North
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.SouthEast
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.CallToAction
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Restore
import me.ash.reader.brief.ui.selectedLookClip
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.DensityLarge
import androidx.compose.material.icons.outlined.DensitySmall
import androidx.compose.foundation.layout.width
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import me.ash.reader.brief.ui.LedeFilterChip as FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import kotlinx.coroutines.flow.first
import me.ash.reader.brief.media.ArticleMedia
import me.ash.reader.brief.media.MediaFiles
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.style.BriefLook
import me.ash.reader.brief.ui.style.ListDensity
import me.ash.reader.brief.ui.style.ListMode
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.FlowArticleListFeedIconPreference
import me.ash.reader.infrastructure.preference.FlowArticleListFeedNamePreference
import me.ash.reader.infrastructure.preference.FlowArticleListImagePreference
import me.ash.reader.infrastructure.preference.FlowArticleListTimePreference
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.page.nav3.key.Route

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from ViewMenu.kt, which had grown to 1130 lines.

/** Lede (owner, 10 Dec): the colour line part: a thick bar in the app colour beside three short lines. */
@Composable
internal fun colourLineIcon(): androidx.compose.ui.graphics.vector.ImageVector {
    val bar = MaterialTheme.colorScheme.primary
    val lines = MaterialTheme.colorScheme.onSurfaceVariant
    return remember(bar, lines) {
        androidx.compose.ui.graphics.vector.ImageVector.Builder("ColourLine", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString("M4 4h3.5v16H4z").toNodes(), fill = androidx.compose.ui.graphics.SolidColor(bar))
            addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString("M11 7h9M11 12h9M11 17h6").toNodes(),
                stroke = androidx.compose.ui.graphics.SolidColor(lines), strokeLineWidth = 2f, strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round)
        }.build()
    }
}

/** Lede: while the Show filter hides stories, a pill says so, with ✕ to show everything again. */
@Composable
fun ShowFilterPill() {
    val f = ListLook.show
    if (f == ShowFilter.Everything) return
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 104.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = me.ash.reader.brief.ui.Corner.Pill,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = if (viewPaper) 0.dp else 4.dp,
        ) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Showing: ${f.label}", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = { ListLook.show = ShowFilter.Everything }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Show everything")
                }
            }
        }
    }
}

/**
 * Lede: a podcast or video feed opened for the first time, with no layout of its own, starts as
 * Cards: decided once from its first stories (two of the first six with an episode or a video).
 */
@Composable
fun AutoCardsCheck(feedId: String?, pagingItems: LazyPagingItems<ArticleFlowItem>) {
    val context = LocalContext.current
    LaunchedEffect(feedId) {
        if (feedId == null) return@LaunchedEffect
        ListLook.init(context)
        if (ListLook.isAutoCards(feedId) || ListLook.style("feed:$feedId").mode != null) return@LaunchedEffect
        val first = snapshotFlow {
            (0 until minOf(12, pagingItems.itemCount)).mapNotNull { (pagingItems.peek(it) as? ArticleFlowItem.Article)?.articleWithFeed?.article }.take(6)
        }.first { it.size >= 6 || (it.isNotEmpty() && pagingItems.itemCount <= 12) }
        var media = 0
        for (a in first) {
            val yes = MediaFiles.isMedia(a.img) || me.ash.reader.brief.webview.LedeYouTube.videoId(a.link) != null ||
                ArticleMedia.of(a.id, a.img)?.let { it.isAudio || it.isVideo } == true
            if (yes) media++
        }
        if (media >= minOf(2, first.size)) ListLook.markAutoCards(context, feedId)
    }
}


/**
 * Lede (owner, 6 Dec evening): the list's four gaps as one small drawing of two story rows: tap a gap
 * (or its chip) and the slider under it changes that gap; the drawing follows as you slide.
 */
@Composable
internal fun MarginsPicture(side: Float, gap: Float, padH: Float, padV: Float, onSide: (Float) -> Unit, onGap: (Float) -> Unit, onPadH: (Float) -> Unit, onPadV: (Float) -> Unit) {
    var pick by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val scheme = MaterialTheme.colorScheme
    // Lede (owner, 11 Dec): short names without numbers so the four chips fit ("Betwee", two "Inside" before);
    // the chosen gap's size shows in the value pill, like Text size and Line spacing.
    val names = listOf("Sides", "Between", "Inside", "Top")
    val values = listOf(side, gap, padH, padV)
    val maxes = listOf(32f, 24f, 32f, 32f)
    val sets = listOf(onSide, onGap, onPadH, onPadV)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_margins), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_tap_a_gap_then_slide), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp))
            ValuePill("${names[pick]} · ${values[pick].toInt()} dp")
        }
        androidx.compose.foundation.Canvas(
            Modifier.fillMaxWidth().height(84.dp).padding(vertical = 4.dp).viewSample(viewCorner(12.dp), scheme.surfaceContainerHighest)
                .pointerInput(Unit) {
                    detectTapGestures { o ->
                        val w = size.width; val h = size.height
                        pick = when {
                            o.x < w * 0.12f || o.x > w * 0.88f -> 0
                            o.y in h * 0.42f..h * 0.58f -> 1
                            o.y < h * 0.25f -> 3
                            else -> 2
                        }
                    }
                },
        ) {
            val k = 1.2.dp.toPx()
            val s = side * k; val g = gap * k; val ph = padH * k; val pv = padV * k
            val rowH = (size.height - g) / 2f
            val hi = scheme.primary
            for (r in 0..1) {
                val top = r * (rowH + g)
                drawRoundRect(scheme.surface, topLeft = Offset(s, top), size = androidx.compose.ui.geometry.Size(size.width - 2 * s, rowH), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                // the content inside the row: a picture and two lines
                val cx = s + ph; val cy = top + pv
                val ih = (rowH - 2 * pv).coerceAtLeast(4f)
                drawRoundRect(scheme.primaryContainer, topLeft = Offset(cx, cy), size = androidx.compose.ui.geometry.Size(ih, ih), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
                drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.5f), topLeft = Offset(cx + ih + 6.dp.toPx(), cy + ih * 0.15f), size = androidx.compose.ui.geometry.Size((size.width - 2 * s - 2 * ph - ih - 6.dp.toPx()) * 0.8f, 5.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                drawRoundRect(scheme.onSurfaceVariant.copy(alpha = 0.3f), topLeft = Offset(cx + ih + 6.dp.toPx(), cy + ih * 0.55f), size = androidx.compose.ui.geometry.Size((size.width - 2 * s - 2 * ph - ih - 6.dp.toPx()) * 0.5f, 5.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
            }
            // the chosen gap, lit in the accent colour
            when (pick) {
                0 -> { drawRect(hi.copy(alpha = 0.35f), size = androidx.compose.ui.geometry.Size(s.coerceAtLeast(2f), size.height)); drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(size.width - s.coerceAtLeast(2f), 0f), size = androidx.compose.ui.geometry.Size(s.coerceAtLeast(2f), size.height)) }
                1 -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(0f, rowH), size = androidx.compose.ui.geometry.Size(size.width, g.coerceAtLeast(2f)))
                2 -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(s, 0f), size = androidx.compose.ui.geometry.Size(ph.coerceAtLeast(2f), rowH))
                else -> drawRect(hi.copy(alpha = 0.35f), topLeft = Offset(s, 0f), size = androidx.compose.ui.geometry.Size(size.width - 2 * s, pv.coerceAtLeast(2f)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            names.forEachIndexed { i, n ->
                // Lede (owner, 12 Dec): "Between" was cut off (bold when chosen); the name now shrinks a little only when it doesn't fit.
                FilterChip(selected = pick == i, onClick = { pick = i }, label = {
                    Text(n, maxLines = 1, softWrap = false,
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp))
                }, modifier = Modifier.weight(1f))
            }
        }
        // Lede (11 Dec): lined up with the Text size and Line spacing sliders (same 28 dp ends).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(28.dp))
            me.ash.reader.brief.ui.BriefSlider( // Lede (7 Dec): the app's own slider, per design
                value = values[pick].coerceIn(0f, maxes[pick]),
                onValueChange = { sets[pick](kotlin.math.round(it)) },
                valueRange = 0f..maxes[pick],
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            Spacer(Modifier.width(28.dp))
        }
    }
}

/** Lede (owner, 9 Dec): a slider with a label saying what it changes and its value; a light tick per step. */
@Composable
internal fun TextSlider(name: String, hint: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, start: @Composable () -> Unit, end: @Composable () -> Unit, onChange: (Float) -> Unit) {
    var last by remember { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        // Lede (owner, 10 Dec): name, a short hint, and the value in a small pill, on one line.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp))
            ValuePill(valueText)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { start() }
            // Lede (owner, 11 Dec): the app's own slider, as Margins uses, so all three match in every look
            // (Material's dotted Expressive slider looked different). BriefSlider gives the haptic tick per stop.
            me.ash.reader.brief.ui.BriefSlider(
                value = value.coerceIn(range),
                onValueChange = { raw ->
                    val v = (Math.round((raw - range.start) / step) * step + range.start).coerceIn(range)
                    if (v != last) { last = v; onChange(v) }
                },
                valueRange = range,
                steps = ((range.endInclusive - range.start) / step).roundToInt() - 1,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { end() }
        }
    }
}

/** Lede (11 Dec): the small value pill beside a slider's name (Text size, Line spacing, Margins). */
@Composable
private fun ValuePill(text: String) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val classic = !paper && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val shape = RoundedCornerShape(if (paper) 2.dp else if (classic) 6.dp else 10.dp)
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
        color = if (paper || classic) scheme.onSurface else scheme.onSecondaryContainer,
        modifier = Modifier.clip(shape)
            .then(if (paper || classic) Modifier.border(1.dp, if (paper) scheme.onSurface else scheme.outlineVariant, shape) else Modifier.background(scheme.secondaryContainer))
            .padding(horizontal = 8.dp, vertical = 2.dp))
}

/**
 * Lede (owner, 11 Dec, ViewFix boards): "Use All lists' look" as a small outlined pill with a reset arrow, under the
 * list chip at the top of the View sheet. Glass: frosted; Classic 6 dp corners, E-ink 2 dp.
 */
@Composable
internal fun ResetLookPill(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val glass = !paper && me.ash.reader.brief.ui.glass.glassActive()
    val classic = !paper && me.ash.reader.brief.ui.style.BriefStyle.design == me.ash.reader.brief.ui.style.DesignStyle.Classic
    val shape = RoundedCornerShape(if (paper) 2.dp else if (classic) 6.dp else 16.dp)
    val light = scheme.surface.luminance() > 0.5f
    val tint = if (paper) scheme.onSurface else scheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clip(shape)
            .then(if (glass) Modifier.background(if (light) Color.White.copy(alpha = 0.5f) else scheme.surface.copy(alpha = 0.45f)) else Modifier)
            .border(1.dp, if (glass && light) Color.White.copy(alpha = 0.9f) else if (paper) scheme.onSurface else scheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(androidx.compose.material.icons.Icons.Outlined.Restore, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_use_all_lists_look), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
    }
}

@Composable
internal fun MutedNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
}

/**
 * Lede (owner, 10 Dec): one sample story drawn with the list's text styles at this size, line spacing and
 * font: the feed colour line, a meta line (feed icon, name, time), the title and (when on) the preview.
 */
@Composable
internal fun ViewTextSample(fontPct: Float, linePct: Float, font: ListFont, showDesc: Boolean, mode: ListMode) {
    val scheme = MaterialTheme.colorScheme
    fun androidx.compose.ui.text.TextStyle.sized(): androidx.compose.ui.text.TextStyle {
        val scaled = copy(fontSize = fontSize * (fontPct / 100f), lineHeight = lineHeight * (fontPct / 100f) * (linePct / 100f))
        return font.family?.let { scaled.copy(fontFamily = it) } ?: scaled
    }
    val headlines = mode == ListMode.Headlines
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).viewSample(viewCorner(16.dp), scheme.surfaceContainerHigh)
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(Modifier.fillMaxHeight().width(3.dp).clip(RoundedCornerShape(2.dp)).background(scheme.primary))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(scheme.tertiary))
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_verge_2_h), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
            }
            Text(SAMPLE_TITLE, style = (if (headlines) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium.merge(lineHeight = 22.sp)).sized(),
                maxLines = if (headlines) 1 else 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            if (showDesc && !headlines) Text(SAMPLE_DESC, style = MaterialTheme.typography.bodySmall.sized(), color = scheme.onSurfaceVariant, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private const val SAMPLE_TITLE = "Night trains are back across Europe, and the new sleepers are full"
private const val SAMPLE_DESC = "Operators add routes as more people swap short flights for a bed and a morning arrival in the city centre."

/** Lede (owner, 10 Dec): a small caption above a control; holding it opens the matching settings page. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Caption(text: String, onLongClick: () -> Unit) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp).clip(RoundedCornerShape(6.dp)).combinedClickable(onClick = {}, onLongClick = onLongClick).padding(horizontal = 2.dp))
}

/** The parts of a story the Layout tab's preview can show; each toggles the same setting as its chip. */
internal class StoryParts(
    val author: Boolean, val desc: Boolean, val image: Boolean, val icon: Boolean, val name: Boolean, val time: Boolean, val line: Boolean,
    val toggle: (String) -> Unit,
)

/**
 * Lede (owner, 10 Dec): one sample story in the chosen layout showing the parts that are on; parts that
 * are off are faint ghosts. Tapping a part shows or hides it, the same as its chip below.
 */
@Composable
internal fun LayoutPreview(mode: ListMode, p: StoryParts) {
    val scheme = MaterialTheme.colorScheme
    fun Modifier.part(on: Boolean, id: String) = this
        .graphicsLayer { alpha = if (on) 1f else 0.15f }
        .clip(RoundedCornerShape(4.dp))
        .clickable { me.ash.reader.brief.ui.LedeHaptics.tick(); p.toggle(id) }
    @Composable fun Thumb(m: Modifier) = Box(m.part(p.image, "image").clip(RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Inner else 10.dp)).background(
        Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer))))
    @Composable fun Meta() = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.part(p.icon, "icon").size(16.dp).background(scheme.tertiary, RoundedCornerShape(4.dp)))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_the_verge), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.name, "name"))
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_jane_doe), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.author, "author"))
        Spacer(Modifier.weight(1f))
        Text("2 h", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.time, "time"))
    }
    @Composable fun Title(lines: Int) = Text(SAMPLE_TITLE, style = MaterialTheme.typography.titleSmall, maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    @Composable fun Desc() = Text(SAMPLE_DESC, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.part(p.desc, "desc"))
    Row(
        Modifier.fillMaxWidth().viewSample(viewCorner(16.dp), scheme.surfaceContainerHighest)
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(10.dp),
    ) {
        Box(Modifier.part(p.line, "line").fillMaxHeight().width(8.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxHeight().width(3.dp).background(scheme.primary, RoundedCornerShape(2.dp)))
        }
        Spacer(Modifier.width(6.dp))
        when (mode) {
            ListMode.Headlines -> Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.part(p.icon, "icon").size(16.dp).background(scheme.tertiary, RoundedCornerShape(4.dp)))
                Box(Modifier.weight(1f)) { Title(1) }
                Text("2 h", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.part(p.time, "time"))
            }
            ListMode.Cards, ListMode.Video, ListMode.Pictures -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Thumb(Modifier.fillMaxWidth().height(if (mode == ListMode.Pictures) 120.dp else 96.dp))
                Meta(); Title(2); if (mode != ListMode.Pictures) Desc()
            }
            ListMode.Magazine -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Thumb(Modifier.size(84.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Meta(); Title(2); Desc() }
            }
            else -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Meta(); Title(2); Desc() }
                Thumb(Modifier.size(64.dp))
            }
        }
    }
}

// Lede (owner, 13 Dec): E-ink draws this sheet's pills, cards and samples nearly square, flat paper with a thin ink
// line; the other looks keep their rounded, tinted ones.
internal val viewPaper: Boolean get() = me.ash.reader.brief.ui.style.BriefStyle.paper

/** [dp] corners, or E-ink's [me.ash.reader.brief.ui.Corner.Small]. */
internal fun viewCorner(dp: androidx.compose.ui.unit.Dp) = RoundedCornerShape(if (viewPaper) me.ash.reader.brief.ui.Corner.Small else dp)

/** A sample's background: the tinted fill, or in E-ink flat paper inside a 1 dp ink hairline. */
@Composable
internal fun Modifier.viewSample(shape: androidx.compose.ui.graphics.Shape, tint: Color): Modifier =
    if (viewPaper) clip(shape).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.onSurface, shape)
    else clip(shape).background(tint)
