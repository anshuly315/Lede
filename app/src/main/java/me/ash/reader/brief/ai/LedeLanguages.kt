package me.ash.reader.brief.ai

import java.util.Locale

/**
 * Lede: the languages the owner reads or is learning, shown first in every language list
 * (Translate, Summary language, Read aloud, Learn a language). "All languages" opens the rest.
 */
object LedeLanguages {
    /** English, Hindi, then the languages being learnt. */
    val SHORT = listOf("en", "hi", "es", "pt", "fr", "de")

    /** The languages a Learn session can teach (everything short except English, the reader's own). */
    val LEARNABLE = listOf("es", "pt", "fr", "de", "hi")

    /** Everything else offered under "All languages". */
    val MORE = listOf("it", "nl", "ar", "ur", "bn", "ta", "te", "mr", "gu", "pa", "tr", "ru", "pl", "zh", "ja", "ko", "id", "vi", "th", "sv")

    val ALL = SHORT + MORE

    fun isShort(tag: String?): Boolean = tag != null && Locale.forLanguageTag(tag).language in SHORT

    /** The name in English ("Spanish"), as the AI is told and as the lists show it. */
    fun englishName(tag: String): String = Locale.forLanguageTag(tag).getDisplayLanguage(Locale.ENGLISH)

    /** The language's own name ("Español"). */
    fun ownName(tag: String): String =
        Locale.forLanguageTag(tag).let { it.getDisplayLanguage(it) }.replaceFirstChar { it.uppercase() }

    /** "Español · Spanish", or just "English". */
    fun label(tag: String): String {
        val own = ownName(tag)
        val en = englishName(tag)
        return if (own.equals(en, ignoreCase = true)) en else "$en · $own"
    }

    /** The tag for an English name ("Spanish" → "es"), or null. */
    fun tagOf(englishName: String): String? =
        ALL.firstOrNull { englishName(it).equals(englishName, ignoreCase = true) }

    /** Orders locales so the short languages come first, in [SHORT]'s order. */
    fun <T> shortFirst(items: List<T>, tagOf: (T) -> String): List<T> =
        items.sortedBy { SHORT.indexOf(Locale.forLanguageTag(tagOf(it)).language).let { i -> if (i < 0) 99 else i } }
}
