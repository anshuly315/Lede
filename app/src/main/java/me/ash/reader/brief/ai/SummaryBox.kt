package me.ash.reader.brief.ai

import me.ash.reader.brief.ui.glassEdge
import me.ash.reader.brief.ui.glassGlow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import me.ash.reader.brief.readaloud.TextToSpeechManager
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.brief.backup.ledePrefs
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import me.ash.reader.brief.motion.GestureHaptics
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.Corner
import me.ash.reader.brief.ui.GlassPiece
import me.ash.reader.brief.ui.style.LedeMotion

/** Lede: where the AI summary shows when you tap the AI button. */
enum class SummaryBoxMode(val label: String, val desc: String) {
    Off("In a sheet", "The AI button opens the summary sheet over the article"),
    Tap("In the article", "Tap the AI button and the summary is written in a box under the headline"),
    Auto("In the article, on its own", "The summary box is written as soon as an article opens"),
}

object SummaryBox {
    private const val FILE = "lede_summary_box"
    var mode by mutableStateOf(SummaryBoxMode.Tap)
        private set
    private var ready = false

    /** The article whose box is open (the AI button opens it; closing it clears this). */
    var openFor by mutableStateOf<String?>(null)

    /** Lede: the article whose box is on screen, and the one whose summary is being written. */
    var shownFor by mutableStateOf<String?>(null)
    var writingFor by mutableStateOf<String?>(null)

    /** Lede: the length and style pill in the box (off: Short and Normal, no pill). Advanced settings. */
    var showPill by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (ready) return
        val p = context.applicationContext.ledePrefs(FILE)
        mode = SummaryBoxMode.entries.firstOrNull { it.name == p.getString("mode", null) } ?: SummaryBoxMode.Tap
        showPill = p.getBoolean("pill", false)
        ready = true
    }

    fun setShowPill(context: Context, value: Boolean) {
        init(context); showPill = value
        context.applicationContext.ledePrefs(FILE).edit { putBoolean("pill", value) }
    }

    fun setMode(context: Context, value: SummaryBoxMode) {
        init(context); mode = value
        context.applicationContext.ledePrefs(FILE).edit { putString("mode", value.name) }
    }

    /** Lede: a pull on the article opens the box (never closes it). False when the box is off (use the sheet). */
    fun open(context: Context, articleId: String?): Boolean {
        init(context)
        if (mode == SummaryBoxMode.Off || articleId == null) return false
        openFor = articleId
        return true
    }

    /** The AI button: opens (or closes) the box for [articleId]. False when the box is off (use the sheet). */
    fun toggle(context: Context, articleId: String?): Boolean {
        init(context)
        // Lede (owner, 9 Dec): the AI button never opens a pop-up sheet; set to "In a sheet", it now
        // switches to the box in the article.
        if (mode == SummaryBoxMode.Off) setMode(context, SummaryBoxMode.Tap)
        if (articleId == null) return false
        openFor = if (openFor == articleId) null else articleId
        return true
    }
}

/**
 * Lede (like Smart RSS): the AI summary in a box under the headline. Nothing shows until you tap the
 * AI button (or, set to "on its own", until the article opens). Then: an "AI" chip, "Thinking…",
 * and the summary written in: Summary, Key takeaways, Timeline, Background. Once done: listen,
 * share and copy; ⋯ has Ask about it (the full sheet), Write again and Close.
 */
@Composable
fun ArticleSummaryBox(
    articleId: String?,
    title: String?,
    html: String?,
    onOpenSheet: () -> Unit,
) {
    val context = LocalContext.current
    SummaryBox.init(context)
    GlassPiece.init(context)
    val mode = SummaryBox.mode
    if (mode == SummaryBoxMode.Off || articleId == null || html.isNullOrBlank()) return
    val visible = SummaryBox.openFor == articleId || (mode == SummaryBoxMode.Auto && SummaryBox.openFor != "closed:$articleId")

    val viewModel: SummaryViewModel = hiltViewModel(key = "ai-summary-box")
    // Lede: the summary's length (Short by default) and style, both changed right in the box.
    @Suppress("UNUSED_VARIABLE") val lengthVersion = SummaryLength.version
    val length = if (SummaryBox.showPill) SummaryLength.current(context) else SummaryLength.Short // pill off: always Short
    val boxStyle by viewModel.boxStyle.collectAsState()
    LaunchedEffect(articleId, visible) {
        if (visible) viewModel.startBox(SummaryRequest.Article(articleId = articleId, title = title, html = html), length)
    }
    // Lede (9 Dec, #36): a swell as the box opens from the AI button (not when it opens on its own).
    LaunchedEffect(visible) { if (visible && SummaryBox.openFor == articleId) GestureHaptics.swell() }
    val result by viewModel.action.collectAsState()
    val onPhone by viewModel.actionOnPhone.collectAsState()
    val text = result?.second.orEmpty()
    val done = result?.third == true
    val ttsAny = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val reading = viewModel.textToSpeechManager.sourceKey == viewModel.readKey &&
        ttsAny is TextToSpeechManager.State.Reading
    val colours = MaterialTheme.colorScheme
    val accent = colours.primary
    var menu by remember { mutableStateOf(false) }
    // Lede: tells the article bar's AI button whether the box is up and whether it is still writing.
    DisposableEffect(articleId, visible, done) {
        if (visible) SummaryBox.shownFor = articleId else if (SummaryBox.shownFor == articleId) SummaryBox.shownFor = null
        if (visible && !done) SummaryBox.writingFor = articleId else if (SummaryBox.writingFor == articleId) SummaryBox.writingFor = null
        onDispose {
            if (SummaryBox.shownFor == articleId) SummaryBox.shownFor = null
            if (SummaryBox.writingFor == articleId) SummaryBox.writingFor = null
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(spring(dampingRatio = LedeMotion.bounce(0.9f), stiffness = 400f)) + fadeIn(), // Lede (polish 10): no bounce in Classic and E-ink
        exit = shrinkVertically() + fadeOut(),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp)
                .glassGlow(accent, Corner.Card) // Lede (owner, 9 Dec): the glass pieces' shared glow and edge
                .glassEdge(RoundedCornerShape(Corner.Card))
                .animateContentSize(spring(dampingRatio = LedeMotion.bounce(0.9f), stiffness = 400f)), // Lede (polish 10): no bounce in Classic and E-ink
            shape = RoundedCornerShape(Corner.Card),
            color = colours.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    // Lede (owner, 8 Dec): hold the AI label to show or hide the length and style choice.
                    val boxContext = LocalContext.current
                    val boxHaptics = LocalHapticFeedback.current
                    Surface(
                        shape = RoundedCornerShape(50), color = colours.secondaryContainer,
                        modifier = Modifier.clip(RoundedCornerShape(50)).combinedClickable(onClick = {}, onLongClick = {
                            boxHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            SummaryBox.setShowPill(boxContext, !SummaryBox.showPill)
                        }),
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = colours.onSecondaryContainer, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ai), style = MaterialTheme.typography.labelMedium, color = colours.onSecondaryContainer)
                        }
                    }
                    if (SummaryBox.showPill) { // Lede: "Short · Normal ▾": length and style in one menu (Advanced settings)
                        var pillMenu by remember { mutableStateOf(false) }
                        Box(Modifier.padding(start = 6.dp)) {
                            Surface(
                                onClick = { pillMenu = true },
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, colours.outlineVariant),
                            ) {
                                Text(
                                    (if (boxStyle == SummaryStyle.Normal) length.label + " · " else "") + boxStyle.label + " ▾",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            BriefDropdownMenu(expanded = pillMenu, onDismissRequest = { pillMenu = false }) {
                                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_length), style = MaterialTheme.typography.labelSmall, color = colours.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                SummaryLength.entries.forEach { l ->
                                    DropdownMenuItem(
                                        text = { Text((if (l == length && boxStyle == SummaryStyle.Normal) "✓ " else "") + l.label + when (l) { SummaryLength.Short -> " · gist and 3 points"; SummaryLength.Standard -> " · 5 points"; SummaryLength.Detailed -> " · takeaways, timeline" }) },
                                        onClick = { pillMenu = false; SummaryLength.set(context, l); viewModel.runBox(l, SummaryStyle.Normal, null) },
                                    )
                                }
                                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_style), style = MaterialTheme.typography.labelSmall, color = colours.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                SummaryStyle.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text((if (st == boxStyle) "✓ " else "") + st.label) },
                                        onClick = { pillMenu = false; viewModel.runBox(length, st, if (st == SummaryStyle.Normal) null else SummaryStyle.promptOf(context, st)) },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (done && text.isNotBlank()) {
                        IconButton(onClick = { viewModel.readAloud(text.replace("**", "").replace("*", ""), title, accent.toArgb()) }) {
                            Icon(if (reading) Icons.Rounded.Pause else Icons.Outlined.Headphones, contentDescription = if (reading) "Pause" else "Listen")
                        }
                        IconButton(onClick = { shareText(context, title, text.replace("**", "")) }) {
                            Icon(Icons.Outlined.IosShare, contentDescription = "Share")
                        }
                    } else {
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreHoriz, contentDescription = "More") }
                            BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ask_about_it)) }, onClick = { menu = false; onOpenSheet() })
                                DropdownMenuItem(text = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_close)) }, onClick = {
                                    menu = false
                                    SummaryBox.openFor = if (mode == SummaryBoxMode.Auto) "closed:$articleId" else null
                                })
                            }
                        }
                    }
                    IconButton(onClick = { copyText(context, text.replace("**", "")) }, enabled = text.isNotBlank()) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                    }
                }
                Column(Modifier.padding(end = 10.dp)) {
                    if (text.isBlank()) {
                        ThinkingRow(colours.onSurfaceVariant, colours.primary)
                    } else {
                        BoxText(text, streaming = !done)
                    }
                    // Lede (owner, 25 Dec): with no internet the AI on the phone writes it, and the box says so.
                    if (onPhone) Text(
                        androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_written_on_the_phone),
                        style = MaterialTheme.typography.labelSmall, color = colours.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                    )
                    if (text.isNotBlank()) {
                        if (done) {
                            Row(Modifier.padding(top = 6.dp)) {
                                TextButton(onClick = onOpenSheet) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_ask_about_it)) }
                                TextButton(onClick = { SummaryBox.openFor = if (mode == SummaryBoxMode.Auto) "closed:$articleId" else null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_close)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lede: the box's text, read as Markdown (see AiText.kt). */
@Composable
private fun BoxText(text: String, streaming: Boolean) = AiMarkdown(text, streaming, shine = true) // Lede (8 Dec motion batch): shines in

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("AI summary", text))
}

private fun shareText(context: Context, title: String?, text: String) {
    val body = listOfNotNull(title?.takeIf { it.isNotBlank() }, text).joinToString("\n\n")
    context.startActivity(
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body),
            null,
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/**
 * Lede (like Smart RSS): "Thinking…" while the AI writes: in the
 * accent colour, four dots going round, and a light runs along the word.
 */
@Composable
private fun ThinkingRow(ink: Color, accent: Color) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "thinking")
    val sweep by t.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400, easing = LinearEasing)), label = "sweep")
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        // Lede AI's mark: one dot sweeps the empty part of the quarter-circle and back.
        LedeAiMark(Modifier.size(18.dp), dots = ink, orbit = true)
        Spacer(Modifier.width(8.dp))
        val width = 220f
        val brush = Brush.linearGradient(
            colors = listOf(ink, accent, ink),
            start = Offset(width * sweep - 60f, 0f),
            end = Offset(width * sweep + 60f, 0f),
        )
        Text("Thinking\u2026", style = MaterialTheme.typography.bodyMedium.copy(brush = brush))
    }
}
