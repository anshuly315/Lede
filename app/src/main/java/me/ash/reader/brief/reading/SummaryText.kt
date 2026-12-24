package me.ash.reader.brief.reading

import org.jsoup.parser.Parser

/**
 * Lede (24 Dec): some feeds escape their summaries twice, so a stored summary can still hold "&nbsp;" or "&amp;" as
 * plain words (seen in Triage on a Mint story: "... surged sharply.&nbsp;"). A summary passes through here on its way
 * to the screen, a widget or a notification. The stored summary and the reading of feeds are not changed.
 */
internal fun String.shownSummary(): String =
    if ('&' !in this || ';' !in this) this
    else Parser.unescapeEntities(this, false).replace('\u00A0', ' ').replace(Regex(" {2,}"), " ").trim()
