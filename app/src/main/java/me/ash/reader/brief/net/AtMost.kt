package me.ash.reader.brief.net

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody

/** An answer that goes on beyond what was sensible to read: a radio station, a film, a page that never ends. */
class TooLongException(most: Long) : IOException("More than ${most / (1024 * 1024)} MB came, so it was left")

/** What came says of itself that it is a sound, a film, a picture or a packed file: there is nothing to read in it. */
class NotToReadException : IOException("That address holds a sound, a film, a picture or a packed file, not a page or a feed")

/** Copies to [out], and gives up with [TooLongException] once more than [most] bytes have come. */
fun InputStream.copyAtMost(out: OutputStream, most: Long): Long {
    val chunk = ByteArray(16 * 1024)
    var all = 0L
    use { from ->
        while (true) {
            val n = from.read(chunk)
            if (n < 0) return all
            all += n
            if (all > most) throw TooLongException(most)
            out.write(chunk, 0, n)
        }
    }
}

/** The whole answer, unless it is longer than [most] bytes ([TooLongException]). */
fun ResponseBody.bytesAtMost(most: Long): ByteArray = ByteArrayOutputStream().also { byteStream().copyAtMost(it, most) }.toByteArray()

/** The same as text, in the letters the answer names (as OkHttp's own `string()` reads it). */
fun ResponseBody.textAtMost(most: Long): String = bytesAtMost(most).toResponseBody(contentType()).string()

/**
 * Lede (audit, 26 Dec, F03): a radio station's or a film's address, pasted as a feed or linked by a story, was read to its
 * end, which a station never reaches. Such an answer is left at once, by its own word for what it is.
 */
fun Response.readable(): Response {
    val type = body.contentType() ?: return this
    if (type.type !in FILES && type.subtype !in PACKED || type.subtype == "svg+xml") return this
    close()
    throw NotToReadException()
}

private val FILES = setOf("audio", "video", "image")
private val PACKED = setOf("zip", "x-zip-compressed", "x-7z-compressed", "x-rar-compressed", "vnd.android.package-archive")
