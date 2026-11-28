package me.ash.reader.brief.ai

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

    fun init(context: Context) {
        if (ready) return
        val name = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("mode", null)
        mode = SummaryBoxMode.entries.firstOrNull { it.name == name } ?: SummaryBoxMode.Tap
        ready = true
    }

    fun setMode(context: Context, value: SummaryBoxMode) {
        init(context); mode = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString("mode", value.name) }
    }

    /** The AI button: opens (or closes) the box for [articleId]. False when the box is off (use the sheet). */
    fun toggle(context: Context, articleId: String?): Boolean {
        init(context)
        if (mode == SummaryBoxMode.Off || articleId == null) return false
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
    val mode = SummaryBox.mode
    if (mode == SummaryBoxMode.Off || articleId == null || html.isNullOrBlank()) return
    val visible = SummaryBox.openFor == articleId || (mode == SummaryBoxMode.Auto && SummaryBox.openFor != "closed:$articleId")

    val viewModel: SummaryViewModel = hiltViewModel(key = "ai-summary-box")
    LaunchedEffect(articleId, visible) {
        if (visible) viewModel.startBox(SummaryRequest.Article(articleId = articleId, title = title, html = html))
    }
    val result by viewModel.action.collectAsState()
    val text = result?.second.orEmpty()
    val done = result?.third == true
    val ttsAny = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val reading = viewModel.textToSpeechManager.sourceKey == viewModel.readKey &&
        ttsAny is TextToSpeechManager.State.Reading
    val colours = MaterialTheme.colorScheme
    val accent = colours.primary
    var menu by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = 400f)) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp)
                .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 400f)),
            shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card),
            color = colours.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(50), color = colours.secondaryContainer) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = colours.onSecondaryContainer, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("AI", style = MaterialTheme.typography.labelMedium, color = colours.onSecondaryContainer)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (done && text.isNotBlank()) {
                        IconButton(onClick = { viewModel.readAloud(text.replace("**", "").replace("*", ""), title, accent.toArgb()) }) {
                            Icon(if (reading) Icons.Rounded.Pause else Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = if (reading) "Pause" else "Listen")
                        }
                        IconButton(onClick = { shareText(context, title, text.replace("**", "")) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                        }
                    } else {
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreHoriz, contentDescription = "More") }
                            me.ash.reader.brief.ui.BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Ask about it") }, onClick = { menu = false; onOpenSheet() })
                                DropdownMenuItem(text = { Text("Close") }, onClick = {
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = colours.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thinking\u2026", style = MaterialTheme.typography.bodyMedium, color = colours.onSurfaceVariant)
                        }
                    } else {
                        BoxText(text, streaming = !done)
                        if (done) {
                            Row(Modifier.padding(top = 6.dp)) {
                                TextButton(onClick = onOpenSheet) { Text("Ask about it") }
                                TextButton(onClick = { SummaryBox.openFor = if (mode == SummaryBoxMode.Auto) "closed:$articleId" else null }) { Text("Close") }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lede: the box's text: "Summary:" / "Background:" lead-ins in bold, headings, bullets, **bold** and *italic*. */
@Composable
private fun BoxText(text: String, streaming: Boolean) {
    val colours = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyMedium
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEachIndexed { i, raw ->
            val cursor = if (streaming && i == lines.lastIndex) " \u258D" else ""
            val heading = raw.trimEnd(':').removeSurrounding("**").trimEnd(':')
            when {
                heading.equals("Key takeaways", true) || heading.equals("Timeline", true) ->
                    Text(heading.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = colours.onSurface, modifier = Modifier.padding(top = 6.dp))
                raw.startsWith("• ") || raw.startsWith("- ") || raw.startsWith("– ") || raw.startsWith("* ") ->
                    Row {
                        Text("\u2022", style = body, color = colours.onSurface, modifier = Modifier.width(18.dp).padding(start = 4.dp))
                        Text(styled(raw.drop(2) + cursor), style = body, color = colours.onSurface)
                    }
                else -> {
                    val lead = Regex("^\\**(Summary|Background)\\**:?\\**\\s*", RegexOption.IGNORE_CASE).find(raw)
                    val shown = if (lead != null) "**" + lead.groupValues[1].replaceFirstChar { it.uppercase() } + "** " + raw.substring(lead.range.last + 1) else raw
                    Text(styled(shown + cursor), style = body, color = colours.onSurface, modifier = Modifier.padding(top = if (lead != null && i > 0) 6.dp else 0.dp))
                }
            }
        }
    }
}

/** **bold** and *italic* as styles (the stars themselves are not shown). */
private fun styled(s: String): androidx.compose.ui.text.AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
    var i = 0
    var bold = false
    var italic = false
    while (i < s.length) {
        if (s.startsWith("**", i)) { bold = !bold; i += 2; continue }
        if (s[i] == '*' && (i + 1 < s.length && s[i + 1] != ' ' || italic)) { italic = !italic; i++; continue }
        val start = length
        append(s[i])
        if (bold || italic) addStyle(
            androidx.compose.ui.text.SpanStyle(
                fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else null,
            ), start, length,
        )
        i++
    }
}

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
