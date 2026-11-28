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
import androidx.compose.material.icons.outlined.Forum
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

/** Lede: when the summary box at the top of an article shows, and whether it writes on its own. */
enum class SummaryBoxMode(val label: String, val desc: String) {
    Off("Off", "No box; the AI button still opens the summary"),
    Tap("Tap to write", "A small box under the headline; tap it to write the summary"),
    Auto("Write on its own", "The summary is written as soon as the article opens"),
}

object SummaryBox {
    private const val FILE = "lede_summary_box"
    var mode by mutableStateOf(SummaryBoxMode.Tap)
        private set
    private var ready = false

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
}

/**
 * Lede (roadmap item 2, like Smart RSS): the AI summary as a box at the top of the article, under
 * the headline. An "AI" chip and a title; once written, listen / copy / share, and a button that
 * opens the full summary sheet (to ask questions and run your actions). Tap the title to fold it.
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

    val viewModel: SummaryViewModel = hiltViewModel(key = "ai-summary-box")
    var started by rememberSaveable(articleId) { mutableStateOf(mode == SummaryBoxMode.Auto) }
    var open by rememberSaveable(articleId) { mutableStateOf(true) }
    LaunchedEffect(articleId, started) {
        if (started) viewModel.start(SummaryRequest.Article(articleId = articleId, title = title, html = html))
    }
    DisposableEffect(articleId) { onDispose { viewModel.stop() } }

    val state = viewModel.state.collectAsStateValue()
    val streaming = state as? SummaryUiState.Streaming
    val done = streaming?.done == true
    val ttsAny = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val reading = viewModel.textToSpeechManager.sourceKey == viewModel.readKey &&
        ttsAny is TextToSpeechManager.State.Reading
    val colours = MaterialTheme.colorScheme
    val accent = colours.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .animateContentSize(spring(dampingRatio = 0.9f, stiffness = 400f)),
        shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Tile),
        color = colours.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = if (started && open) 14.dp else 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (!started) started = true else open = !open },
            ) {
                Surface(shape = RoundedCornerShape(50), color = colours.primary) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = colours.onPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI", style = MaterialTheme.typography.labelMedium, color = colours.onPrimary)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "Summary",
                    style = MaterialTheme.typography.titleSmall,
                    color = colours.onSurface,
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                )
                when {
                    !started -> TextButton(onClick = { started = true }) { Text("Write") }
                    done && open -> {
                        val text = streaming!!.text
                        IconButton(onClick = { viewModel.readAloud(text, title, accent.toArgb()) }) {
                            Icon(if (reading) Icons.Rounded.Pause else Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = if (reading) "Pause" else "Listen")
                        }
                        IconButton(onClick = { copyText(context, text) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                        }
                        IconButton(onClick = { shareText(context, title, text) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = onOpenSheet) {
                            Icon(Icons.Outlined.Forum, contentDescription = "Ask and more")
                        }
                    }
                    else -> IconButton(onClick = { open = !open }) {
                        Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (open) "Fold" else "Unfold")
                    }
                }
            }
            AnimatedVisibility(
                visible = started && open,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (state) {
                        is SummaryUiState.Streaming -> SummaryCards(text = state.text, streaming = !state.done)
                        is SummaryUiState.Thinking, is SummaryUiState.Importing -> Row(verticalAlignment = Alignment.CenterVertically) {
                            me.ash.reader.brief.ui.BriefLoading(Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Reading the article…", style = MaterialTheme.typography.bodyMedium, color = colours.onSurfaceVariant)
                        }
                        is SummaryUiState.Error -> Column {
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = colours.onSurfaceVariant)
                            TextButton(onClick = viewModel::retry) { Text("Try again") }
                        }
                        SummaryUiState.NeedsModel -> Column {
                            Text("Choose an AI first: on this phone or online, in Settings → AI.", style = MaterialTheme.typography.bodyMedium, color = colours.onSurfaceVariant)
                            TextButton(onClick = onOpenSheet) { Text("Set up") }
                        }
                    }
                }
            }
        }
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
