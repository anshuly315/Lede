package me.ash.reader.brief.feeds

import java.net.URLDecoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Date
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Lede (owner, 25 Dec): the dates written on a page, for [PageStories]. A notice board says when each notice came out
 * in words ("22/12/2026", "14-08-2026", "25th December, 2026"), hardly ever in a form meant for machines, and without
 * them every notice looked as if it had arrived today.
 *
 * A date is only taken where it can be the day a notice came out: alone in its own place, at the start or end of the
 * title behind a dash or bracket, or after a word like "Posted". "Exam on 12/01/2027" in a title is not such a date,
 * nor is a last day, nor any day still to come.
 *
 * Dates in other languages and scripts are first put the way English writes them ([western]).
 */
class PageDates(doc: Document) {
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now()
    private val tomorrow = today.plusDays(1)

    /** 12/22/2026 on the page means it writes the month first; otherwise the day comes first, as in most of the world. */
    private val monthFirst: Boolean = run {
        val pairs = NUMBERS.findAll(digits(doc.body().text().take(200_000))).map { it.groupValues[1].toInt() to it.groupValues[2].toInt() }.toList()
        pairs.any { (a, b) -> a in 1..12 && b in 13..31 } && pairs.none { (a, b) -> a in 13..31 && b in 1..12 }
    }

    fun day(year: Int, month: Int, day: Int): Date? {
        val y = if (year < 100) 2000 + year else year
        val on = runCatching { LocalDate.of(y, month, day) }.getOrNull() ?: return null
        return if (y < 2000 || on > tomorrow) null else Date.from(on.atStartOfDay(zone).toInstant())
    }

    private fun placed(d: Date) = d.toInstant().atZone(zone)

    /** A day with no hour of its own. The first second of a day is room enough for the order of its stories. */
    fun isWholeDay(d: Date) = placed(d).toLocalTime() < LocalTime.of(0, 0, 1)

    fun sameDay(a: Date, b: Date) = placed(a).toLocalDate() == placed(b).toLocalDate()

    private fun read(m: MatchResult): Date? {
        val g = m.groupValues
        return when {
            g[1].isNotEmpty() -> day(g[1].toInt(), g[2].toInt(), g[3].toInt())
            g[4].isNotEmpty() -> { val a = g[4].toInt(); val b = g[5].toInt(); if (monthFirst) day(g[6].toInt(), a, b) else day(g[6].toInt(), b, a) }
            g[7].isNotEmpty() -> day(g[9].filter(Char::isDigit).toInt(), month(g[8]), g[7].toInt())
            g[10].isNotEmpty() -> day(g[12].toInt(), month(g[10]), g[11].toInt())
            else -> day(g[13].toInt(), month(g[14]), g[15].toInt())
        }
    }

    private fun month(name: String) = MONTHS.indexOf(name.take(3).lowercase()) + 1

    /** The date when [text] is nothing but a date ("Published 22 Dec 2026, 10:30 AM", "Dec 22", "2 days ago"). */
    fun only(said: String): Date? {
        if (said.length !in 5..60 || (said.none(Char::isDigit) && !SPOKEN.containsMatchIn(said))) return null
        val text = western(said)
        fun alone(m: MatchResult) = text.removeRange(m.range).replace(TIME, " ").replace(LABEL, " ").replace(WEEKDAY, " ").none(Char::isLetterOrDigit)
        ANY.find(text)?.let { return if (alone(it)) read(it) else null }
        NO_YEAR.find(text)?.let { return if (alone(it)) lately(it) else null }
        return (AGO.find(text) ?: SPOKEN.find(text))?.takeIf(::alone)?.let(::since)
    }

    /** The year over the stories being read, where the page writes it once for all of them. */
    var year: Int? = null

    /** "Dec 22" is the last 22 December, unless that is long ago: then it is rather a day still to come. */
    private fun lately(m: MatchResult): Date? {
        val g = m.groupValues
        val month = month(g[1].ifEmpty { g[4] })
        val dayOfMonth = g[2].ifEmpty { g[3] }.toInt()
        year?.let { return day(it, month, dayOfMonth) }
        val on = runCatching { LocalDate.of(today.year, month, dayOfMonth) }.getOrNull() ?: return null
        val last = if (on > tomorrow) on.minusYears(1) else on
        return if (last < today.minusDays(240)) null else day(last.year, last.monthValue, last.dayOfMonth)
    }

    /** "3 hours ago", "2d ago", "yesterday". */
    private fun since(m: MatchResult): Date? {
        val n = m.groupValues.getOrNull(1)?.toLongOrNull() ?: 1L
        val unit = m.groupValues.getOrNull(2).orEmpty().lowercase()
        fun on(d: LocalDate) = day(d.year, d.monthValue, d.dayOfMonth)
        return when {
            unit.startsWith("mo") -> on(today.minusMonths(n))
            unit.startsWith("m") -> Date(System.currentTimeMillis() - n * 60_000L)
            unit.startsWith("h") -> Date(System.currentTimeMillis() - n * 3_600_000L)
            unit.startsWith("d") -> on(today.minusDays(n))
            unit.startsWith("w") -> on(today.minusWeeks(n))
            unit.startsWith("y") -> on(today.minusYears(n))
            m.value.equals("yesterday", true) -> on(today.minusDays(1))
            else -> on(today)
        }
    }

    /** The day in a `<time>`: for machines, or in words, where "3h" is enough. */
    private fun timed(t: Element): Date? {
        val said = t.text().trim()
        return machine(t.attr("datetime")) ?: only(said) ?: BRIEFLY.find(said)?.let(::since)
    }

    /** A day written over the stories that came out on it ("December 25", "Fri, 25 Dec 2026 (showing 50 of 240)"). */
    fun over(text: String): Date? = if (text.length > 80) null else only(text.substringBefore('(').trim())

    /** A year written over its stories. */
    fun yearOver(text: String): Int? = if (text.length > 8) null else digits(text).trim().takeIf { YEAR.matches(it) }?.toInt()

    /** The last day of a year gone by, for a story of which only the year is known. */
    fun endOf(year: Int): Date? = day(year, 12, 31)

    /** The month [box] names by itself ("December 2026"): its first day, no better than likely. */
    fun monthIn(box: Element): Date? = box.allElements.firstNotNullOfOrNull { e ->
        val text = e.text()
        if (text.length > 16) null else MONTH_ONLY.find(text)?.let { day(it.groupValues[2].toInt(), month(it.groupValues[1]), 1) }
    }

    /** A cell that says only "December", beside a paper kept under its year ("/2026/137_Notification.pdf"). */
    fun monthOf(cell: String, link: String): Date? {
        val month = MONTH_ALONE.find(cell)?.groupValues?.get(1) ?: return null
        val year = YEAR.findAll(link).lastOrNull()?.value?.toInt() ?: return null
        return day(year, month(month), 1)
    }

    /** The date in a place of its own inside [box], or in a form meant for machines. */
    fun within(box: Element): Date? {
        box.select("time").firstNotNullOfOrNull(::timed)?.let { return it }
        box.allElements.forEach { e ->
            val text = e.text().trim()
            if (text.length in 5..60) {
                val found = only(text)
                if (found != null && !LAST_DAY.containsMatchIn(e.previousElementSibling()?.text()?.takeLast(40).orEmpty()) && !LAST_DAY.containsMatchIn(e.className())) return found
            }
        }
        // "Uploaded on 22.12.2026" or "Published: 22 Dec 2026" in the middle of the words.
        return POSTED.find(western(box.text().take(1200)))?.let { m -> ANY.find(m.value)?.let(::read) }
    }

    /** A date at the start or end of a title, set apart from it: "22/12/2026 – Holiday notice", "Convocation (17.09.2026)". */
    fun atEdge(title: String): Date? = edges(western(title)).firstNotNullOfOrNull { (_, said) -> ANY.find(said)?.let(::read) }

    /** "Order dated 22.12.2026": the day of the paper a title speaks of, often but not always the notice itself. */
    fun spokenOf(title: String): Date? = DATED.findAll(western(title)).lastOrNull()?.let { m -> ANY.find(m.value)?.let(::read) }

    /** The first date in a few words beside a title, unless they speak of a last day. */
    fun published(words: String): Date? = if (LAST_DAY.containsMatchIn(words)) null else western(words).let { said -> ANY.find(said)?.let(::read) ?: AGO.find(said)?.let(::since) }

    /** The day in a file's name ("NOTICE_22122026.pdf", "Schedule 22.12.26.pdf") or the month in its folder ("/2026/12/"). */
    fun inAddress(link: String): Date? {
        val name = runCatching { URLDecoder.decode(link.substringBefore('?').substringAfterLast('/').replace("+", "%2B"), "UTF-8") }.getOrDefault("").substringBeforeLast('.')
        val spaced = name.replace('_', ' ')
        return ANY.find(spaced)?.let(::read)
            ?: DAY_RUN.find(spaced)?.destructured?.let { (d, m, y) -> day(y.take(4).toInt(), m.toInt(), d.toInt()) }
            ?: YEAR_RUN.find(spaced)?.destructured?.let { (y, m, d) -> day(y.toInt(), m.toInt(), d.toInt()) }
            // "1798087745_advt07.pdf": the second it was put on the site.
            ?: SECONDS.find(spaced)?.destructured?.let { (s) -> Instant.ofEpochSecond(s.toLong()).atZone(zone).toLocalDate().let { day(it.year, it.monthValue, it.dayOfMonth) } }
            ?: FOLDER.find(link)?.destructured?.let { (y, m) -> day(y.toInt(), m.toInt(), 1) }
    }

    private fun machine(s: String): Date? = if (s.isBlank()) null else parsed(s)?.takeIf { placed(it).toLocalDate() <= tomorrow }

    private fun parsed(s: String): Date? = runCatching { Date.from(OffsetDateTime.parse(s).toInstant()) }.getOrNull()
        ?: runCatching { Date.from(Instant.parse(s)) }.getOrNull()
        ?: runCatching { Date.from(LocalDateTime.parse(s.replace(' ', 'T')).atZone(zone).toInstant()) }.getOrNull()
        ?: runCatching { Date.from(LocalDate.parse(s.take(10)).atStartOfDay(zone).toInstant()) }.getOrNull()

    companion object {
        private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        private const val MONTH = "(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sept?(?:ember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)"
        private val NUMBERS = Regex("(?<![\\d./-])(\\d{1,2})[./-](\\d{1,2})[./-](20\\d\\d|[23]\\d)(?!\\d)")

        /**
         * 2026-12-22, 2026. 12. 22. · 22/12/2026, 22.12.26 (not "2.4.21": that is a version) · 22nd December, 2026,
         * 22-Dec-26, 22 de December de 2026 · December 22, 2026 · 2026 December 22.
         */
        private const val DATE = "(?:(?<![\\d./-])(20\\d\\d)[./-]\\s?(\\d{1,2})[./-]\\s?(\\d{1,2})(?![\\d/])" +
            "|(?<![\\d./-])(?!\\d\\.\\d\\.\\d\\d(?!\\d))(\\d{1,2})\\s?[./-]\\s?(\\d{1,2})\\s?[./-]\\s?(20\\d\\d|[23]\\d)(?![\\d/]|-\\d)" +
            "|(?<!\\d)(\\d{1,2})(?:st|nd|rd|th|er|º)?[\\s.,-]*(?:(?:of|de|del|di)\\s+)?\\b($MONTH)\\b[\\s.,-]*(?:(?:de|del)\\s+)?(20\\d\\d|['’]?[23]\\d(?!\\s*(?:st|nd|rd|th|[ap]\\.?m|[:./-]\\s*\\d|$MONTH)))(?!\\d)" +
            "|\\b($MONTH)\\b\\.?\\s*(\\d{1,2})(?:st|nd|rd|th)?,?\\s+(20\\d\\d)(?!\\d)" +
            "|(?<!\\d)(20\\d\\d)[\\s,.-]+\\b($MONTH)\\b[\\s.,-]*(\\d{1,2})(?!\\d))"
        private val ANY = Regex("(?i)$DATE")
        private val TIME = Regex("(?i)\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:[ap]\\.?m\\.?)?|\\b(?:ist|gmt|utc)\\b")
        private val WEEKDAY = Regex("(?i)\\b(?:mon|tues?|wed(?:nes)?|thu(?:rs)?|fri|sat(?:ur)?|sun)(?:day)?\\b|[（(][月火水木金土日월화수목금토일][)）]")
        private val NO_YEAR = Regex("(?i)\\b($MONTH)\\b\\.?\\s*(\\d{1,2})(?:st|nd|rd|th)?(?!\\d)|(?<!\\d)(\\d{1,2})(?:st|nd|rd|th|er|º)?[\\s.-]*(?:de\\s+)?\\b($MONTH)\\b")
        private const val UNIT = "m|mins?|minutes?|h|hrs?|hours?|d|days?|w|wks?|weeks?|months?|y|yrs?|years?"
        private val AGO = Regex("(?i)\\b(\\d{1,3}|an?|one)\\s*($UNIT)\\s+ago\\b")
        private val BRIEFLY = Regex("(?i)^(\\d{1,3})\\s*(m|min|h|hrs?|d|w)$")
        private val SPOKEN = Regex("(?i)\\b(?:yesterday|today|just now)\\b")
        private val MONTH_ONLY = Regex("(?i)^\\W*($MONTH)[\\s,.'’-]*(20\\d\\d)\\W*$")
        private val MONTH_ALONE = Regex("(?i)^\\W*($MONTH)(?:\\W*\\1)*\\W*$")
        private val YEAR = Regex("(?<!\\d)20[0-3]\\d(?!\\d)")
        private val DAY_RUN = Regex("(?<!\\d)(\\d\\d)(\\d\\d)(20\\d\\d(?:\\d{4}|\\d{6})?|2\\d)(?!\\d)")
        private val YEAR_RUN = Regex("(?<!\\d)(20\\d\\d)(\\d\\d)(\\d\\d)(?:\\d{4}|\\d{6})?(?!\\d)")
        private val SECONDS = Regex("(?<!\\d)(1[5-9]\\d{8})(?:\\d{3})?(?!\\d)")
        private val FOLDER = Regex("/(20[0-3]\\d)/(0[1-9]|1[0-2])/")
        private const val SAID = "published|posted|dated?|updated|uploa?ded|released|issued|created|start(?:ing)?|on|at|by|the|publié|publicado|pubblicato|veröffentlicht|le|am|el|il|em|del|vom|uhr|प्रकाशित|दिनांक|掲載|更新|公開|発表|发布|등록|입력|게시"
        private val LABEL = Regex("(?i)(?<![\\p{L}\\p{M}])(?:$SAID)(?![\\p{L}\\p{M}])")
        private val POSTED = Regex("(?i)\\b(?:published|posted|uploa?ded|released|issued)\\b(?:\\s+(?:on|date))?[^\\p{L}\\p{M}\\p{N}]{0,4}$DATE")
        private val DATED = Regex("(?i)(?:\\bdated\\b|\\bdt\\b|दिनांकः?)[^\\p{L}\\p{M}\\p{N}]{0,5}$DATE")
        private val LAST_DAY = Regex("(?i)\\b(?:last|clos(?:es?|ing)|end|deadline|due|valid|expir\\w*|till|until|up ?to)\\b")
        private val FRONT = Regex("(?i)^[^\\p{L}\\p{M}\\p{N}]{0,2}(?:dated?[^\\p{L}\\p{M}\\p{N}]{0,3})?$DATE[^\\p{L}\\p{M}\\p{N}]{0,2}\\s*[-–—:|)\\]]\\s*")
        private val BACK = Regex("(?i)(?:[\\s,]*दिनांकः?)?\\s*[-–—|:(\\[]\\s*(?:(?:$SAID)[^\\p{L}\\p{M}\\p{N}]{0,3}){0,2}$DATE[^\\p{L}\\p{M}\\p{N}]{0,2}$")

        /** Month names in the languages of the sites this was tried on, January first. Left out: those that are English words ("set", "out", "ago"). */
        private val MONTHS_ELSEWHERE: Map<String, String> = listOf(
            "janvier janv januar jänner januari enero ene janeiro gennaio января янв ocak जनवरी জানুয়ারি يناير جنوری",
            "février févr fév februar februari febrero feb fevereiro fev febbraio febbr февраля фев şubat फरवरी फ़रवरी ফেব্রুয়ারি فبراير فروری",
            "mars märz mrz maart marzo março марта мар maret mart मार्च মার্চ مارس مارچ",
            "avril avr april abril abr aprile апреля апр nisan अप्रैल এপ্রিল أبريل ابريل اپریل",
            "mai maj mei mayo maio maggio мая mayıs मई মে مايو مئی",
            "juin juni junio junho giugno июня июн haziran जून জুন يونيو جون",
            "juillet juil juli julio julho luglio июля июл temmuz जुलाई জুলাই يوليو جولائی",
            "août aout august augusti augustus agosto agustus августа авг ağustos अगस्त আগস্ট أغسطس اگست",
            "septembre september septiembre setiembre setembro settembre sett сентября сен eylül सितंबर सितम्बर সেপ্টেম্বর سبتمبر ستمبر",
            "octobre oktober okt octubre outubro ottobre ott октября окт ekim अक्टूबर अक्तूबर অক্টোবর أكتوبر اکتوبر",
            "novembre november noviembre novembro ноября ноя kasım नवंबर नवम्बर নভেম্বর نوفمبر نومبر",
            "décembre déc dezember dez december diciembre dic dezembro dicembre desember декабря дек aralık दिसंबर दिसम्बर ডিসেম্বর ديسمبر دسمبر",
        ).flatMapIndexed { at, names -> names.split(' ').map { it to MONTHS[at] } }.toMap()
        private val WORDS = Regex("[\\p{L}\\p{M}]{3,}")

        /** 2026年12月25日, 令和8年12月25日 (the year since 2018), 2026년 12월 25일; and the same without a year. */
        private val EAST = Regex("(?:(?:(20\\d\\d)|令和\\s?(\\d{1,2}|元))\\s?[年년]\\s?)?(\\d{1,2})\\s?[月월]\\s?(\\d{1,2})\\s?[日일]")

        private const val FIRST_FOREIGN_DIGIT = '\u0660'

        /** Every script's digits as 0–9 (২৪/১২/২০২৬, २४/१२/२०२६, ２０２６): as long as before, letter for letter. */
        private fun digits(s: String): String =
            if (s.none { it >= FIRST_FOREIGN_DIGIT && it.isDigit() }) s
            else buildString(s.length) { s.forEach { append(if (it >= FIRST_FOREIGN_DIGIT && it.isDigit()) '0' + Character.digit(it, 10) else it) } }

        /** [s] with its dates put the way English writes them. */
        private fun western(s: String): String {
            if (s.none(Char::isDigit)) return s
            val said = digits(s)
            val east = if (said.any { it == '月' || it == '월' }) said.replace(EAST) { m ->
                val (y, reiwa, month, day) = m.destructured
                val year = y.toIntOrNull() ?: if (reiwa == "元") 2019 else reiwa.toIntOrNull()?.plus(2018)
                if (year != null) "$year-$month-$day" else MONTHS.getOrNull(month.toInt() - 1)?.let { "$it $day" } ?: m.value
            } else said
            return east.replace(WORDS) { MONTHS_ELSEWHERE[it.value.lowercase()] ?: it.value }
        }

        /** The dates set apart at a title's start and end. "(Last date: 4 January 2027)" is the title's own news. */
        private fun edges(title: String): List<Pair<IntRange, String>> {
            if (title.none(Char::isDigit)) return emptyList()
            val front = FRONT.find(title)?.let { it.range to it.value }
            val from = (title.length - 80).coerceAtLeast(0) // the end is all it needs to look at
            val back = BACK.find(title.substring(from))?.let { (it.range.first + from..it.range.last + from) to it.value }
            return listOfNotNull(front, back?.takeUnless { LAST_DAY.containsMatchIn(title.substring(0, it.first.first).takeLast(25)) })
        }

        /** [title] without a date set apart at its start or end, unless too little would be left. */
        fun withoutEdgeDate(title: String): String {
            var cut = title
            edges(digits(title)).reversed().forEach { (at, _) -> if (at.last < cut.length) cut = cut.removeRange(at) }
            return cut.trim().takeIf { it.length >= 12 } ?: title
        }
    }
}
