package me.ash.reader.brief.reading

import android.graphics.BitmapFactory
import android.webkit.URLUtil
import java.io.File
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale

/**
 * Lede (audit, 26 Dec, F104): what saving a story's picture needs to know about a file: whether it is a picture at all, and
 * a name for it. Whatever a site answered used to be saved as one, a "not found" page too.
 */
internal object PictureFiles {
    /** The picture written out in a `data:` address itself, or null when [url] isn't one that can be read. */
    fun fromData(url: String): ByteArray? {
        if (!url.startsWith("data:", ignoreCase = true) || ',' !in url) return null
        val body = url.substringAfter(',')
        return runCatching {
            if (url.substringBefore(',').endsWith(";base64", ignoreCase = true)) Base64.getMimeDecoder().decode(URLDecoder.decode(body.replace("+", "%2B"), "UTF-8"))
            else URLDecoder.decode(body.replace("+", "%2B"), "UTF-8").toByteArray()
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    /** The kind of picture in [file], told by its contents ("image/png"), or null when it holds something else. */
    fun kind(file: File): String? {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        file.inputStream().buffered().use { BitmapFactory.decodeStream(it, null, size) }
        size.outMimeType?.takeIf { size.outWidth > 0 && it.startsWith("image/") }?.let { return it }
        val start = file.inputStream().use { s -> ByteArray(1024).let { b -> String(b, 0, s.read(b).coerceAtLeast(0)) } }
        return if ("<svg" in start && "<html" !in start.lowercase()) "image/svg+xml" else null
    }

    /** A file name for the gallery: the picture's own, else one with today's date. */
    fun name(url: String, disposition: String?, kind: String, now: Date = Date()): String {
        val ending = when (val type = kind.substringAfter('/').substringBefore('+')) {
            "jpeg" -> "jpg"
            "x-ms-bmp" -> "bmp"
            "x-icon", "vnd.microsoft.icon" -> "ico"
            else -> type
        }
        if (url.startsWith("data:", ignoreCase = true)) return "Lede-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now) + "." + ending
        val stem = URLUtil.guessFileName(url, disposition, kind).substringBeforeLast('.').take(80).ifBlank { "Lede" }
        return "$stem.$ending"
    }
}
