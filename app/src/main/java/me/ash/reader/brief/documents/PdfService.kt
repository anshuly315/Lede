package me.ash.reader.brief.documents

import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import android.os.ParcelFileDescriptor
import androidx.core.os.BundleCompat

/**
 * Lede (owner, 25 Dec: "if its a pdf, open as a pdf document viewer"): draws the pages of a PDF, in a process of its own
 * that has no rights at all: no network, no files, nothing of Lede's (`isolatedProcess` in the manifest). A document
 * comes from somewhere on the web; one that is broken, or made to do harm, can then only stop this process. Lede hands
 * it the open file and gets pictures and words back, through [PdfDocument].
 */
class PdfService : Service() {
    private val worker = HandlerThread("pdf pages").apply { start() }

    /** The documents open now, by the reader that asked. Touched on [worker] only. */
    private val open = HashMap<IBinder, PdfRenderer>()
    private val desk by lazy { Handler(worker.looper, ::answer) }
    private val door by lazy { Messenger(desk) }

    override fun onBind(intent: Intent): IBinder = door.binder

    override fun onDestroy() {
        desk.post { open.values.forEach { runCatching { it.close() } }; open.clear() }
        worker.quitSafely()
        super.onDestroy()
    }

    private fun answer(asked: Message): Boolean {
        val to = asked.replyTo ?: return true
        if (asked.what == CLOSE) {
            open.remove(to.binder)?.let { runCatching { it.close() } }
            return true
        }
        val reply = Message.obtain(null, DONE, asked.arg1, 0)
        try {
            reply.data = when (asked.what) {
                OPEN -> opened(to.binder, asked.data)
                PICTURE -> picture(open.getValue(to.binder), asked.data)
                WORDS -> words(open.getValue(to.binder), asked.data.getInt(PAGE))
                FIND -> find(open.getValue(to.binder), asked.data.getInt(PAGE), asked.data.getString(TEXT).orEmpty())
                else -> Bundle.EMPTY
            }
        } catch (_: SecurityException) {
            reply.what = LOCKED // Android's word for "it wants a password"
        } catch (_: Throwable) {
            reply.what = BROKEN
        }
        runCatching { to.send(reply) } // the reader may have closed the document meanwhile
        return true
    }

    private fun opened(reader: IBinder, data: Bundle): Bundle {
        val file = BundleCompat.getParcelable(data, FILE, ParcelFileDescriptor::class.java) ?: error("no file")
        val pdf = try { PdfRenderer(file) } catch (e: Throwable) { runCatching { file.close() }; throw e }
        open.put(reader, pdf)?.close()
        val sizes = IntArray(pdf.pageCount * 2)
        for (i in 0 until pdf.pageCount) pdf.openPage(i).use { sizes[i * 2] = it.width; sizes[i * 2 + 1] = it.height }
        return Bundle().apply { putIntArray(SIZES, sizes) }
    }

    /** A page, or the [PART] of it that is on the screen (left, top, right, bottom, each 0 to 1), as a picture. */
    private fun picture(pdf: PdfRenderer, data: Bundle): Bundle = pdf.openPage(data.getInt(PAGE)).use { page ->
        val part = data.getFloatArray(PART) ?: floatArrayOf(0f, 0f, 1f, 1f)
        val picture = Bitmap.createBitmap(data.getInt(WIDTH), data.getInt(HEIGHT), Bitmap.Config.ARGB_8888)
        picture.eraseColor(Color.WHITE) // a PDF has no paper of its own
        val place = Matrix().apply {
            postTranslate(-part[0] * page.width, -part[1] * page.height)
            postScale(picture.width / (page.width * (part[2] - part[0])), picture.height / (page.height * (part[3] - part[1])))
        }
        page.render(picture, null, place, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        Bundle().apply { putParcelable(PICTURE_OF, picture) }
    }

    private fun words(pdf: PdfRenderer, index: Int): Bundle = pdf.openPage(index).use { page ->
        Bundle().apply { putString(TEXT, if (Build.VERSION.SDK_INT >= WORDS_FROM) page.textContents.joinToString("\n") { it.text } else "") }
    }

    /** Where [text] stands on a page: five numbers a line (which find it belongs to, then left, top, right, bottom, each 0 to 1). */
    private fun find(pdf: PdfRenderer, index: Int, text: String): Bundle = pdf.openPage(index).use { page ->
        val finds = if (Build.VERSION.SDK_INT >= WORDS_FROM && text.isNotBlank()) page.searchText(text).map { it.bounds } else emptyList()
        val places = finds.flatMapIndexed { i, lines ->
            lines.flatMap { listOf(i.toFloat(), it.left / page.width, it.top / page.height, it.right / page.width, it.bottom / page.height) }
        }
        Bundle().apply { putFloatArray(PLACES, places.toFloatArray()) }
    }

    companion object {
        /** Android 15: the first that can say what is written on a page. */
        const val WORDS_FROM = Build.VERSION_CODES.VANILLA_ICE_CREAM

        internal const val OPEN = 1
        internal const val PICTURE = 2
        internal const val WORDS = 3
        internal const val FIND = 4
        internal const val CLOSE = 5

        internal const val DONE = 10
        internal const val LOCKED = 11
        internal const val BROKEN = 12

        internal const val FILE = "file"
        internal const val SIZES = "sizes"
        internal const val PAGE = "page"
        internal const val PART = "part"
        internal const val WIDTH = "width"
        internal const val HEIGHT = "height"
        internal const val PICTURE_OF = "picture"
        internal const val TEXT = "text"
        internal const val PLACES = "places"
    }
}
