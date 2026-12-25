package me.ash.reader.brief.documents

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.brief.ui.ledeButtonShape
import me.ash.reader.brief.ui.openOrSay

/** Whether the pages are shown white on black: only while Lede itself is dark, and only when asked for. */
@Composable
fun darkPages(): Boolean {
    DocumentLook.init(LocalContext.current)
    return DocumentLook.darkPages && MaterialTheme.colorScheme.surface.luminance() < 0.5f
}

/** What can be done with an open document, on the story's page and in the full screen. */
@Composable
fun DocumentTools(holder: DocumentHolder, onFind: () -> Unit, onFullScreen: (() -> Unit)? = null) {
    val file = holder.open?.file ?: return
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF)) { to ->
        if (to != null) scope.launch { saveDocument(context, file, to) }
    }
    if (PdfDocument.readsWords) TonalCircleButton(Icons.Outlined.Search, stringResource(R.string.lede_t_document_find)) { onFind() }
    TonalCircleButton(Icons.Outlined.Share, stringResource(R.string.lede_t_document_share)) { scope.launch { shareDocument(context, file, holder.title) } }
    Box {
        TonalCircleButton(Icons.Outlined.MoreVert, stringResource(R.string.more)) { menu = true }
        BriefDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            @Composable fun item(text: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, ticked: Boolean = false, run: () -> Unit) = DropdownMenuItem(
                text = { Text(stringResource(text)) }, leadingIcon = { Icon(icon, null) },
                trailingIcon = if (ticked) { { Icon(Icons.Outlined.Check, null) } } else null,
                onClick = { menu = false; run() },
            )
            onFullScreen?.let { item(R.string.lede_t_document_full_screen, Icons.Outlined.Fullscreen, run = it) }
            item(R.string.lede_t_document_save, Icons.Outlined.SaveAlt) { context.openOrSay { save.launch(DocumentFiles.fileName(holder.title)) } }
            item(R.string.lede_t_document_another_app, Icons.AutoMirrored.Outlined.OpenInNew) { scope.launch { openDocumentElsewhere(context, file, holder.title) } }
            item(R.string.lede_t_document_browser, Icons.Outlined.Language) { context.openOrSay { uri.openUri(holder.link) } }
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) item(R.string.lede_t_document_dark, Icons.Outlined.DarkMode, ticked = DocumentLook.darkPages) {
                DocumentLook.setDarkPages(context, !DocumentLook.darkPages)
            }
        }
    }
}

/** While a document is on its way, and when it can't be shown: what happened, and what to do about it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentStatus(holder: DocumentHolder, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    when (val state = holder.state) {
        is DocumentState.Coming -> Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (state.got == 0L || state.all == 0L) stringResource(R.string.lede_t_document_coming)
                else stringResource(R.string.lede_t_document_coming_of, Formatter.formatShortFileSize(context, state.got), Formatter.formatShortFileSize(context, state.all)),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.all > 0) BriefLinearProgress({ state.got.toFloat() / state.all }, Modifier.fillMaxWidth()) else BriefLinearProgress(Modifier.fillMaxWidth())
        }
        is DocumentState.Failed -> Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(state.message), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.file == null) FilledTonalButton(onClick = holder::again, shape = ledeButtonShape()) { Text(stringResource(R.string.player_try_again)) }
                else FilledTonalButton(onClick = { scope.launch { openDocumentElsewhere(context, state.file, holder.title) } }, shape = ledeButtonShape()) { Text(stringResource(R.string.lede_t_document_another_app)) }
                OutlinedButton(onClick = { context.openOrSay { uri.openUri(holder.link) } }, shape = ledeButtonShape()) { Text(stringResource(R.string.lede_t_document_browser)) }
            }
        }
        is DocumentState.Open -> Unit
    }
}
