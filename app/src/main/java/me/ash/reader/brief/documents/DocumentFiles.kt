package me.ash.reader.brief.documents

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.ash.reader.brief.feeds.PageStories
import me.ash.reader.brief.feeds.SignedLinks
import me.ash.reader.brief.feeds.WebPages
import me.ash.reader.brief.readlater.BrowserSites
import okhttp3.OkHttpClient
import okhttp3.coroutines.executeAsync

/**
 * Lede (owner, 25 Dec: "if its a pdf, open as a pdf document viewer"): the documents opened in Lede. One is downloaded
 * when somebody opens it, never ahead, and kept in the cache so it opens at once the next time and with no internet.
 */
@Singleton
class DocumentFiles
@Inject
constructor(
    @param:ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {
    /** The site answered with a web page (a sign-in, a notice that the file has gone), not with a document. */
    class NotADocument : IOException("The site sent a web page, not a document")

    class TooLarge : IOException("The document is too large to open here")

    /** A scan, whose pages are pictures of words. */
    class NoWords : IOException("There are no words to read in this document")

    private val folder get() = File(context.cacheDir, "documents").apply { mkdirs() }

    /** Two places asking for one document wait for one download. */
    private val turns = ConcurrentHashMap<String, Mutex>()

    @OptIn(ExperimentalStdlibApi::class)
    private fun fileFor(link: String) =
        File(folder, MessageDigest.getInstance("SHA-256").digest(PageStories.plainAddress(link).toByteArray()).toHexString().take(40) + ".pdf")

    /** The document at [link] when it is here already. */
    fun kept(link: String): File? = fileFor(link).takeIf { it.length() > 0 }

    /** The document at [link], downloaded unless it is here. [onProgress]: how much has come, of how much (0 when the site doesn't say). */
    suspend fun get(link: String, onProgress: (got: Long, all: Long) -> Unit = { _, _ -> }): File = withContext(Dispatchers.IO) {
        val file = fileFor(link)
        turns.getOrPut(file.name) { Mutex() }.withLock {
            if (file.length() > 0) return@withLock file.also { it.setLastModified(System.currentTimeMillis()) }
            val part = File(folder, file.name + ".part")
            try {
                fetch(PageStories.plainAddress(link), part, onProgress)
                if (!part.renameTo(file)) throw IOException("The document couldn't be kept")
            } finally {
                part.delete()
            }
            makeRoom(file)
            file
        }
    }

    /** A file whose address needs a pass is asked for with the one its page last gave, and once more with a new one if that has run out. */
    private suspend fun fetch(address: String, to: File, onProgress: (Long, Long) -> Unit) {
        val pass = SignedLinks.of(context, address) ?: return download(address, to, onProgress)
        try {
            download(pass.signed, to, onProgress)
        } catch (e: IOException) {
            if (e !is WebPages.Refused && e !is WebPages.Answered) throw e
            WebPages.html(context, client, pass.page)
            val again = SignedLinks.of(context, address)?.signed?.takeIf { it != pass.signed } ?: throw e
            download(again, to, onProgress)
        }
    }

    private suspend fun download(address: String, to: File, onProgress: (Long, Long) -> Unit) {
        BrowserSites.init(context)
        client.newCall(BrowserSites.pageRequest(PageStories.fileAddress(address))).executeAsync().use { answer ->
            if (!answer.isSuccessful) throw if (answer.code == 403) WebPages.Refused() else WebPages.Answered(answer.code)
            val all = answer.body.contentLength()
            if (all > LARGEST) throw TooLarge()
            val source = answer.body.source()
            source.request(1024)
            source.peek().use { s -> s.request(1024); s.buffer.readByteArray(minOf(s.buffer.size, 1024L)) }.let { start -> if (!isPdf(start, start.size)) throw NotADocument() }
            val buffer = ByteArray(64 * 1024)
            var got = 0L
            source.inputStream().use { from ->
                to.outputStream().use { out ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = from.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        got += n
                        if (got > LARGEST) throw TooLarge()
                        onProgress(got, all.coerceAtLeast(0))
                    }
                }
            }
            if (got == 0L || (all > 0 && got < all)) throw IOException("The document didn't arrive whole")
        }
    }

    /** The oldest go once all of them together take too much room. */
    private fun makeRoom(keep: File) {
        var room = KEPT
        folder.listFiles().orEmpty().filter { it.name.endsWith(".pdf") }.sortedByDescending { if (it == keep) Long.MAX_VALUE else it.lastModified() }
            .forEach { f -> room -= f.length(); if (room < 0 && f != keep) f.delete() }
    }

    /** A copy of [file] with a name people can read, to hand to another app. */
    suspend fun namedCopy(file: File, title: String): File = withContext(Dispatchers.IO) {
        val shared = File(context.cacheDir, "shared/documents").apply { deleteRecursively(); mkdirs() }
        file.copyTo(File(shared, fileName(title)), overwrite = true)
    }

    /** What is written in the document at [link], as a story to read, or [NoWords]. */
    suspend fun story(link: String): String {
        if (!PdfDocument.readsWords) throw NoWords()
        return PdfDocument.open(context, get(link)).use { document ->
            val pages = List(min(document.shapes.size, READ_PAGES)) { document.words(it) }
            DocumentText.story(pages).ifBlank { throw NoWords() }
        }
    }

    companion object {
        private const val LARGEST = 150L * 1024 * 1024
        private const val KEPT = 250L * 1024 * 1024

        /** A summary or a reading aloud goes no further into a book than this. */
        private const val READ_PAGES = 80

        /** A PDF says so in its first bytes; some have a few strays before that. */
        internal fun isPdf(start: ByteArray, length: Int): Boolean = "%PDF-" in String(start, 0, min(length, 1024), Charsets.ISO_8859_1)

        internal fun fileName(title: String): String {
            val plain = title.replace(Regex("[^\\p{L}\\p{M}\\p{N}() ,.&_-]+"), " ").replace(Regex("\\s+"), " ").trim(' ', '.', ',', '-')
            return (if (plain.length <= 80) plain else plain.take(80).substringBeforeLast(' ')).ifBlank { "Document" } + ".pdf"
        }

        fun of(context: Context): DocumentFiles = EntryPointAccessors.fromApplication(context.applicationContext, DocumentsEntryPoint::class.java).documentFiles()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DocumentsEntryPoint {
    fun documentFiles(): DocumentFiles
}
