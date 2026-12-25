package me.ash.reader.brief.documents

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import androidx.compose.ui.geometry.Rect
import androidx.core.os.BundleCompat
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** A PDF open in [PdfService]: how many pages it has and their shapes, their pictures and their words. */
class PdfDocument private constructor(private val app: Context) : Closeable {

    /** The document asks for a password. */
    class Locked : IOException("The document is locked with a password")

    /** Not a PDF Android can draw, or one that stopped the process drawing it. */
    class Broken : IOException("The document can't be shown")

    /** Each page's width for a height of 1. */
    var shapes: List<Float> = emptyList()
        private set

    private val service = CompletableDeferred<Messenger>()
    private val asked = ConcurrentHashMap<Int, CompletableDeferred<Bundle>>()
    private val ids = AtomicInteger()

    /** One question at a time: a page scrolled past before its turn is never drawn. */
    private val turn = Mutex()
    @Volatile private var gone = false

    private val inbox = Messenger(Handler(Looper.getMainLooper()) { m ->
        asked.remove(m.arg1)?.let { waiting ->
            when (m.what) {
                PdfService.DONE -> waiting.complete(m.data)
                PdfService.LOCKED -> waiting.completeExceptionally(Locked())
                else -> waiting.completeExceptionally(Broken())
            }
        }
        true
    })

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) { service.complete(Messenger(binder)) }
        override fun onServiceDisconnected(name: ComponentName) = lost()
        override fun onBindingDied(name: ComponentName) = lost()
        override fun onNullBinding(name: ComponentName) = lost()
    }

    /** The process that drew the pages has stopped; a new one would know nothing of this document. */
    private fun lost() {
        gone = true
        service.completeExceptionally(Broken())
        asked.keys.toList().forEach { asked.remove(it)?.completeExceptionally(Broken()) }
    }

    private suspend fun ask(what: Int, fill: Bundle.() -> Unit): Bundle = turn.withLock {
        if (gone) throw Broken()
        val id = ids.incrementAndGet()
        val waiting = CompletableDeferred<Bundle>()
        asked[id] = waiting
        try {
            withTimeoutOrNull(ANSWER_MS) {
                service.await().send(Message.obtain(null, what, id, 0).apply { data = Bundle().apply(fill); replyTo = inbox })
                waiting.await()
            } ?: throw Broken()
        } finally {
            asked.remove(id)
        }
    }

    private suspend fun start(file: File) {
        if (!app.bindService(Intent(app, PdfService::class.java), connection, Context.BIND_AUTO_CREATE)) throw Broken()
        val sizes = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { open ->
            ask(PdfService.OPEN) { putParcelable(PdfService.FILE, open) }.getIntArray(PdfService.SIZES)
        } ?: throw Broken()
        shapes = sizes.toList().chunked(2).map { (width, height) -> width.toFloat().coerceAtLeast(1f) / height.coerceAtLeast(1) }
        if (shapes.isEmpty()) throw Broken()
    }

    /** Page [index] (from 0), or [part] of it (its sides from 0 to 1), as a picture [width] by [height]. */
    suspend fun picture(index: Int, width: Int, height: Int, part: Rect? = null): Bitmap = ask(PdfService.PICTURE) {
        putInt(PdfService.PAGE, index)
        putInt(PdfService.WIDTH, width.coerceAtLeast(1))
        putInt(PdfService.HEIGHT, height.coerceAtLeast(1))
        part?.let { putFloatArray(PdfService.PART, floatArrayOf(it.left, it.top, it.right, it.bottom)) }
    }.let { BundleCompat.getParcelable(it, PdfService.PICTURE_OF, Bitmap::class.java) } ?: throw Broken()

    /** What is written on page [index]. Empty for a scan, and before Android 15. */
    suspend fun words(index: Int): String = ask(PdfService.WORDS) { putInt(PdfService.PAGE, index) }.getString(PdfService.TEXT).orEmpty()

    /** Where [text] stands on page [index]: each find, line by line, with the sides of a line from 0 to 1. */
    suspend fun find(index: Int, text: String): List<List<Rect>> = ask(PdfService.FIND) {
        putInt(PdfService.PAGE, index)
        putString(PdfService.TEXT, text)
    }.getFloatArray(PdfService.PLACES)?.toList().orEmpty().chunked(5).groupBy({ it[0] }, { (_, l, t, r, b) -> Rect(l, t, r, b) }).values.toList()

    override fun close() {
        if (service.isCompleted && !gone) runCatching {
            @Suppress("OPT_IN_USAGE") service.getCompleted().send(Message.obtain(null, PdfService.CLOSE).apply { replyTo = inbox })
        }
        gone = true
        runCatching { app.unbindService(connection) }
    }

    companion object {
        /** Longer than the slowest page; a document that takes this long is one built to. */
        private const val ANSWER_MS = 30_000L

        /** Whether this Android can say what is written in a PDF. */
        val readsWords get() = android.os.Build.VERSION.SDK_INT >= PdfService.WORDS_FROM

        suspend fun open(context: Context, file: File): PdfDocument {
            val document = PdfDocument(context.applicationContext)
            try {
                document.start(file)
            } catch (e: Throwable) {
                document.close()
                throw e
            }
            return document
        }
    }
}
