package me.ash.reader.brief.reading

import android.content.Context
import android.os.Build
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lede (owner, 5 Dec): whether the article is in a language other than the app's, so that the top
 * bar shows Translate only then. Uses Android's own language detection; when it can't tell, the
 * answer is yes, so the button is never lost.
 */
@Composable
fun rememberForeignArticle(articleId: String?, title: String?, html: String?): Boolean {
    val context = LocalContext.current
    val app = context.resources.configuration.locales[0].language
    var foreign by remember(articleId) { mutableStateOf(false) }
    LaunchedEffect(articleId, html?.length, app) {
        if (title.isNullOrBlank() && html.isNullOrBlank()) return@LaunchedEffect
        foreign = withContext(Dispatchers.Default) { isForeign(context, plainStart(title, html), app) }
    }
    return foreign
}

private fun plainStart(title: String?, html: String?): String =
    (title.orEmpty() + ". " + html.orEmpty().take(8_000))
        .replace(Regex("<[^>]*>"), " ")
        .replace(Regex("&[#a-zA-Z0-9]+;"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(1_500)

private fun isForeign(context: Context, text: String, app: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && text.length >= 20) {
        val found = runCatching {
            val classifier = context.getSystemService(TextClassificationManager::class.java).textClassifier
            val result = classifier.detectLanguage(TextLanguage.Request.Builder(text).build())
            if (result.localeHypothesisCount == 0) null
            else result.getLocale(0).let { it.language to result.getConfidenceScore(it) }
        }.getOrNull()
        if (found != null && found.second >= 0.6f) return found.first != app
    }
    // No detector, or it is unsure: recognise plain English by its commonest words.
    if (app == "en") {
        val words = text.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        val common = setOf("the", "and", "of", "to", "is", "in", "that", "for", "with", "on")
        if (words.size >= 12 && words.count { it in common } * 100 / words.size >= 12) return false
    }
    return true
}
