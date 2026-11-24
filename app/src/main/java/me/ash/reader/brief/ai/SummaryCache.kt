package me.ash.reader.brief.ai

import android.content.Context
import java.io.File

/**
 * Lede: article summaries kept on the phone, so opening a summary again shows it at once instead
 * of asking the AI again (and using your key again). One small file per article and summary
 * language; the oldest are removed past [MAX]. "Write again" in the sheet replaces the saved one.
 */
object SummaryCache {
    private const val MAX = 400

    private fun dir(context: Context) = File(context.filesDir, "lede_summaries").apply { mkdirs() }

    private fun file(context: Context, articleId: String, language: String): File {
        val name = (articleId + "|" + language).hashCode().toUInt().toString(16) + "_" +
            articleId.filter { it.isLetterOrDigit() }.takeLast(24)
        return File(dir(context), "$name.txt")
    }

    fun get(context: Context, articleId: String, language: String): String? =
        runCatching { file(context, articleId, language).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() } }.getOrNull()

    fun put(context: Context, articleId: String, language: String, text: String) {
        if (text.isBlank()) return
        runCatching {
            file(context, articleId, language).writeText(text)
            val files = dir(context).listFiles().orEmpty()
            if (files.size > MAX) files.sortedBy { it.lastModified() }.take(files.size - MAX).forEach { it.delete() }
        }
    }

    fun remove(context: Context, articleId: String, language: String) {
        runCatching { file(context, articleId, language).delete() }
    }

    /** Lede: how many summaries are saved, and how much room they take (bytes). */
    fun usage(context: Context): Pair<Int, Long> =
        runCatching { dir(context).listFiles().orEmpty().let { f -> f.size to f.sumOf { it.length() } } }.getOrDefault(0 to 0L)

    fun clear(context: Context) {
        runCatching { dir(context).deleteRecursively() }
    }
}
