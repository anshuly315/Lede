package me.ash.reader.brief.documents

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import java.net.URLDecoder
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.ui.BriefLinearProgress
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.TonalCircleButton
import me.ash.reader.domain.service.AccountService
import me.ash.reader.infrastructure.compose.ProvideCompositionLocals
import me.ash.reader.infrastructure.preference.AccountSettingsProvider
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.theme.AppTheme

/** Lede (owner, 25 Dec): a document on the whole screen: a notice's papers, and any PDF a story links to. */
@AndroidEntryPoint
class DocumentActivity : ComponentActivity() {
    @Inject lateinit var settingsProvider: SettingsProvider
    @Inject lateinit var accountService: AccountService

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val link = intent.getStringExtra(LINK)
        if (link == null) { finish(); return }
        setContent {
            AccountSettingsProvider(accountService) {
                settingsProvider.ProvidesSettings {
                    ProvideCompositionLocals {
                        AppTheme(useDarkTheme = LocalDarkTheme.current.isDarkTheme()) {
                            DocumentScreen(link, intent.getStringExtra(TITLE).orEmpty(), intent.getIntExtra(PAGE, 0), intent.getBooleanExtra(FIND, false), ::finish)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val LINK = "link"
        private const val TITLE = "title"
        private const val PAGE = "page"
        private const val FIND = "find"

        /** Opens the document at [link], at [page] (from 0), ready to look for a word when [find]. */
        fun open(context: Context, link: String, title: String = nameIn(link), page: Int = 0, find: Boolean = false) = context.startActivity(
            Intent(context, DocumentActivity::class.java).putExtra(LINK, link).putExtra(TITLE, title).putExtra(PAGE, page).putExtra(FIND, find)
        )

        /** "Interview Notice 1" for ".../Interview%20Notice%201.pdf". */
        internal fun nameIn(link: String): String {
            val last = PageStories.plainAddress(link).substringBefore('?').trimEnd('/').substringAfterLast('/')
            val name = runCatching { URLDecoder.decode(last.replace("+", "%2B"), "UTF-8") }.getOrDefault(last)
            return name.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { name }
        }

        /** Opens [url] here when it is a document; false when it is any other link. */
        fun opens(context: Context, url: String): Boolean = PageStories.isPaper(url).also { if (it) open(context, url) }
    }
}

@Composable
private fun DocumentScreen(link: String, title: String, page: Int, find: Boolean, onClose: () -> Unit) {
    val holder = rememberDocument(link, title)
    val list = rememberLazyListState(page)
    val pages = remember { PagesState(list) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val open = holder.open
    val count = open?.document?.shapes?.size ?: 0
    var choosing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { holder.find.on = find }
    // The page called it a document, and it is a page after all: it opens where pages open.
    LaunchedEffect(holder.state) {
        if ((holder.state as? DocumentState.Failed)?.message == R.string.lede_t_document_not_one && PageStories.documentType(link) == null) runCatching { uri.openUri(link) }.onSuccess { onClose() }
    }
    BackHandler(enabled = holder.find.on) { holder.find.close() }
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (holder.find.on && open != null) FindBar(holder.find, open.document, pages)
                else {
                    TonalCircleButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = onClose)
                    Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (count > 0) Text(
                            stringResource(R.string.lede_t_document_page_n, pages.page + 1, count),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(enabled = count > 1, onClickLabel = stringResource(R.string.lede_t_document_go)) { choosing = true },
                        )
                    }
                    DocumentTools(holder, onFind = { holder.find.on = true })
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (holder.find.looking) BriefLinearProgress(Modifier.fillMaxWidth())
            Box(Modifier.weight(1f)) {
                DocumentPages(
                    document = open?.document, state = pages,
                    contentPadding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                    dark = darkPages(), marks = holder.find::on, marked = holder.find.now?.lines.orEmpty(),
                )
                if (open == null) DocumentStatus(holder, Modifier.align(Alignment.Center).padding(horizontal = 32.dp))
            }
        }
    }
    if (choosing) GoToPage(count, onDismiss = { choosing = false }) { scope.launch { pages.show(it - 1) } }
}

/** The word to look for, how many times it is there, and the way from one to the next. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.FindBar(find: DocumentFind, document: PdfDocument, pages: PagesState) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(document, find.text) {
        delay(350) // the word is still being typed
        runCatching { find.look(document, from = pages.page) }
    }
    LaunchedEffect(find.now) { find.now?.let { pages.show(it.page, it.lines.first()) } }
    TonalCircleButton(Icons.Outlined.Close, stringResource(R.string.close), onClick = find::close)
    OutlinedTextField(
        value = find.text, onValueChange = { find.text = it }, singleLine = true,
        placeholder = { Text(stringResource(R.string.lede_t_document_find_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { find.next(1) }),
        modifier = Modifier.weight(1f).padding(vertical = 4.dp).focusRequester(focus),
    )
    if (find.text.trim().length >= 2) Text(
        if (find.hits.isNotEmpty()) stringResource(R.string.lede_t_document_find_of, find.at + 1, find.hits.size)
        else if (find.looking) "" else stringResource(R.string.lede_t_document_find_none),
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
    )
    TonalCircleButton(Icons.Outlined.KeyboardArrowUp, stringResource(R.string.lede_t_document_find_previous)) { find.next(-1) }
    TonalCircleButton(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.lede_t_document_find_next)) { find.next(1) }
}

@Composable
private fun GoToPage(count: Int, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val page = typed.toIntOrNull()?.takeIf { it in 1..count }
    fun go() { if (page != null) { onDismiss(); onGo(page) } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lede_t_document_go)) },
        text = {
            OutlinedTextField(
                value = typed, onValueChange = { typed = it.filter(Char::isDigit).take(5) }, singleLine = true, placeholder = { Text("1–$count") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go() }),
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = { TextButton(onClick = ::go, enabled = page != null) { Text(stringResource(R.string.lede_t_document_go)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
