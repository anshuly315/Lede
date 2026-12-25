package me.ash.reader.brief.documents

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.app.hasInternet
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.feeds.WebPages
import me.ash.reader.brief.motion.ledeToast
import me.ash.reader.brief.ui.openOrSay

/** A document on its way to the screen. */
sealed interface DocumentState {
    /** [got] of [all] bytes have come ([all] is 0 when the site doesn't say). */
    data class Coming(val got: Long, val all: Long) : DocumentState

    class Open(val document: PdfDocument, val file: File) : DocumentState

    /** [message] says why. [file]: the document came, and another app may still be able to show it. */
    class Failed(val message: Int, val file: File?) : DocumentState
}

/** One document on the screen: its state, what is looked for in it, and what can be done with it. */
@Stable
class DocumentHolder(val link: String, val title: String) {
    var state by mutableStateOf<DocumentState>(DocumentState.Coming(0, 0))
        internal set
    val open: DocumentState.Open? get() = state as? DocumentState.Open
    val find = DocumentFind()

    internal var round by mutableIntStateOf(0)
    fun again() { round++ }
}

/** [link]'s document, downloaded if it isn't here, and open for as long as this is on the screen. */
@Composable
fun rememberDocument(link: String, title: String): DocumentHolder {
    val context = LocalContext.current
    val holder = remember(link) { DocumentHolder(link, title) }
    LaunchedEffect(holder, holder.round) {
        holder.state = DocumentState.Coming(0, 0)
        var file: File? = null
        var document: PdfDocument? = null
        try {
            file = DocumentFiles.of(context).get(link) { got, all -> holder.state = DocumentState.Coming(got, all) }
            document = PdfDocument.open(context, file)
            holder.state = DocumentState.Open(document, file)
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            holder.state = DocumentState.Failed(documentProblem(context, e), file)
        } finally {
            document?.close()
        }
    }
    return holder
}

/** Why a document can't be shown or read, in words. */
fun documentProblem(context: Context, e: Throwable): Int = when (e) {
    is DocumentFiles.NoWords -> if (PdfDocument.readsWords) R.string.lede_t_document_no_words else R.string.lede_t_document_no_words_android
    is DocumentFiles.NotADocument -> R.string.lede_t_document_not_one
    is DocumentFiles.TooLarge -> R.string.lede_t_document_too_large
    is PdfDocument.Locked -> R.string.lede_t_document_locked
    is PdfDocument.Broken -> R.string.lede_t_document_broken
    is WebPages.Refused -> R.string.lede_t_document_refused
    is WebPages.Answered -> if (e.code == 404 || e.code == 410) R.string.lede_t_document_gone else R.string.lede_t_document_refused
    else -> if (context.hasInternet()) R.string.lede_t_document_not_here else R.string.lede_t_no_internet_connection
}

/** Looking for words in a document: a name in a list of results, a date. */
@Stable
class DocumentFind {
    /** One find: its page, and the lines it runs over. */
    class Hit(val page: Int, val lines: List<Rect>)

    var on by mutableStateOf(false)
    var text by mutableStateOf("")
    var hits by mutableStateOf<List<Hit>>(emptyList())
        private set
    var at by mutableIntStateOf(0)
        private set
    var looking by mutableStateOf(false)
        private set

    val now: Hit? get() = hits.getOrNull(at)
    private val byPage by derivedStateOf { hits.groupBy({ it.page }, { it.lines }).mapValues { it.value.flatten() } }
    fun on(page: Int): List<Rect> = byPage[page].orEmpty()

    fun next(step: Int) { if (hits.isNotEmpty()) at = (at + step).mod(hits.size) }

    fun close() { on = false; text = ""; hits = emptyList(); at = 0 }

    /** Goes through the whole document, and starts at the first find from page [from] on. */
    suspend fun look(document: PdfDocument, from: Int) {
        hits = emptyList(); at = 0
        val words = text.trim()
        if (words.length < 2) return
        looking = true
        try {
            var started = false
            for (page in document.shapes.indices) {
                val here = document.find(page, words).map { Hit(page, it) }
                if (here.isEmpty()) continue
                if (!started && page >= from) { started = true; at = hits.size }
                hits = hits + here
                if (hits.size >= MOST) break
            }
        } finally {
            looking = false
        }
    }

    private companion object {
        const val MOST = 500
    }
}

/** Whether PDFs are shown white on black while Lede is dark. */
object DocumentLook {
    var darkPages by mutableStateOf(false)
        private set
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        ready = true
        darkPages = context.ledePrefs("lede_documents").getBoolean("darkPages", false)
    }

    fun setDarkPages(context: Context, on: Boolean) {
        darkPages = on
        context.ledePrefs("lede_documents").edit().putBoolean("darkPages", on).apply()
    }
}

private suspend fun handOver(context: Context, file: File, title: String): Uri {
    val copy = DocumentFiles.of(context).namedCopy(file, title)
    return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", copy)
}

/** The document itself, for a chat or a mail: a link to a notice is often gone in a month. */
suspend fun shareDocument(context: Context, file: File, title: String) = context.openOrSay {
    val uri = handOver(context, file, title)
    val send = Intent(Intent.ACTION_SEND).setType(PDF).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, null))
}

suspend fun openDocumentElsewhere(context: Context, file: File, title: String) = context.openOrSay {
    val uri = handOver(context, file, title)
    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, PDF).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}

suspend fun saveDocument(context: Context, file: File, to: Uri) {
    val done = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.openOutputStream(to)!!.use { out -> file.inputStream().use { it.copyTo(out) } } }.isSuccess
    }
    ledeToast(context, if (done) R.string.lede_t_document_saved else R.string.lede_t_document_not_saved)
}

const val PDF = "application/pdf"
