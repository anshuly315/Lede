package me.ash.reader.brief.webview

/**
 * Brief You's touches to how an article's text and links look in the reading web view (on top of
 * Read You's style, WebViewStyle):
 * - Links have the weight of the text around them (Read You made every link semi-bold, so links
 *   outshone the writer's own bold) and a thin, softer underline a little below the letters (a
 *   thick one ran through the stretched gaps of justified text).
 * - With justified text, English articles are hyphenated, so narrow lines (list items) don't get
 *   wide gaps. Only English: hyphenation needs the article's language, and the owner's feeds are
 *   English; other articles look as before ([looksEnglish]).
 */
object ReadingText {

    fun css(justified: Boolean): String = buildString {
        append(
            """
/* Brief You: links (see ReadingText) */
article a:not([href]), article a[href=""], article a[href="#"] { text-decoration: none !important; pointer-events: none; }
article a {
    font-weight: inherit !important;
    color: inherit !important; /* Lede (owner, 21 Dec): quieter links, the text's own ink */
    text-decoration-line: underline;
    text-decoration-thickness: 1px;
    text-underline-offset: 0.22em;
    text-decoration-color: color-mix(in srgb, var(--link-text-color) 45%, transparent);
}
"""
        )
        // Lede (8 Dec): no extra letter spacing in scripts whose letters join (Indian scripts,
        // Arabic, Thai...): spacing pulls the vowel signs away from their letters.
        append(
            """
article :is(p, li, td, th, blockquote, figcaption, div, span):lang(hi), html[data-joined] article * {
    letter-spacing: 0 !important;
}
"""
        )
        if (justified) {
            append(
                """
/* Brief You: English articles are hyphenated when justified (see ReadingText) */
html[lang="en"] article {
    -webkit-hyphens: auto;
    hyphens: auto;
}
"""
            )
        }
    }

    private val TAG = Regex("<[^>]*>")
    private val JOINED = Regex("[\\u0600-\\u06FF\\u0900-\\u0DFF\\u0E00-\\u0E7F\\u1000-\\u109F]")

    /** Lede (8 Dec): whether the article is written in a script whose letters join (see [css]). */
    fun joinedScript(html: String): Boolean {
        val text = TAG.replace(html.take(12_000), " ")
        return JOINED.findAll(text).take(20).count() >= 20
    }
    private val WORD = Regex("[A-Za-z']+")

    /** Words common in English and rare as words in other languages written in Latin letters. */
    private val ENGLISH = setOf("the", "and", "of", "to", "that", "with", "this", "for", "was", "are", "is", "it", "have", "from")

    /**
     * Whether an article is in English, from its first few thousand characters: at least one word
     * in eight is one of English's most common ones (running English text is near one in four;
     * other languages are near none). Short articles (under 30 words) aren't hyphenated anyway.
     */
    fun looksEnglish(html: String): Boolean {
        val text = TAG.replace(html.take(12_000), " ")
        var words = 0
        var common = 0
        for (m in WORD.findAll(text)) {
            words++
            if (m.value.lowercase() in ENGLISH) common++
            if (words >= 400) break
        }
        return words >= 30 && common * 8 >= words
    }
}
