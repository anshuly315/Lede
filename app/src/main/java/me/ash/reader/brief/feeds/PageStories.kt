package me.ash.reader.brief.feeds

import java.net.URI
import java.net.URLDecoder
import java.util.Date
import java.util.IdentityHashMap
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Entities
import org.jsoup.safety.Safelist
import me.ash.reader.brief.feeds.PageWords.HEADS
import me.ash.reader.brief.feeds.PageWords.NEWS
import me.ash.reader.brief.feeds.PageWords.isBadge
import me.ash.reader.brief.feeds.PageWords.isGeneric
import me.ash.reader.brief.feeds.PageWords.plain
import me.ash.reader.brief.feeds.PageWords.reach
import me.ash.reader.brief.feeds.PageWords.shortTo
import me.ash.reader.brief.feeds.PageWords.titleFrom

/**
 * Lede (owner, 25 Dec: "improve the app page reader as needed"): finds the list on a page that has no RSS, for
 * [WebFeed]. The first reader (6 Dec) knew one shape, a group of links with long headlines, which suits a news site.
 * Notice boards of colleges, hospitals and offices are written in other ways, so three shapes are looked for and the
 * one that reads most like a list of news wins:
 *
 * - Links: headlines that are links. A link that only says "View" or "Download" takes its title from the words beside it.
 * - Rows: a table with a notice in each row. Its named papers ("Interview Notice 2", "Result 1") are stories of their
 *   own, because a new paper in an old row is the news a reader waits for.
 * - Blocks: headings that open in place, with the text and pictures under them and no page of their own.
 *
 * The site's menus, header and footer are left out unless the page holds nothing else and they read like news. What a
 * link is called is worked out by [PageTitles], and its day by [PageDates]. Only this file decides what a story is;
 * nothing here touches the network or Android.
 */
object PageStories {

    enum class Kind { Links, Rows, Blocks }

    /** One story. [date] is written on the page; [guess] is only likely (the row's date, or one in the file's name). */
    data class Story(val title: String, val link: String, val date: Date?, val html: String, val guess: Date? = null)

    /** A list found on the page. Most lists are only weighed: the rest is worked out when first asked for. */
    class Found(val kind: Kind, val count: Int, val score: Double, val samples: List<String>, name: () -> String?, read: () -> List<Story>) {
        /** Finds the same list again at every refresh. */
        val selector: String? by lazy(name)
        val stories: List<Story> by lazy(read)
    }

    /** The part of a story's address that names an entry with no page of its own: the page, then this and a fingerprint. */
    const val ENTRY = "#lede-i="

    /** The same for a story whose page is a fixed one ("recruitment.php"): its words tell it from the next one there. */
    const val PLACE = "#lede-p="

    /** On a link the page calls a document ("Download") when its address doesn't say so. The site never sees it. */
    const val PAPER = "#lede-d"

    /** [link] as the site knows it, without Lede's own marks. */
    fun plainAddress(link: String): String = link.substringBefore("#lede-")

    /** Whether [link] opens a PDF, or something its page called a document. */
    fun isPaper(link: String): Boolean = link.endsWith(PAPER) || documentType(link) == "PDF" || fileAddress(link) != plainAddress(link)

    private val DRIVE_FILE = Regex("https?://drive\\.google\\.com/(?:file/(?:u/\\d+/)?d/|(?:open|uc)\\?(?:[^#]*&)?id=)([\\w-]{10,}).*")
    private val DRIVE_TEXT = Regex("https?://docs\\.google\\.com/document/(?:u/\\d+/)?d/([\\w-]{10,})(?:/.*)?")

    /** Where the document itself is. Many small offices keep their notices on Google Drive, whose links open a page around them. */
    fun fileAddress(link: String): String {
        val plain = plainAddress(link)
        DRIVE_FILE.matchEntire(plain)?.let { return "https://drive.google.com/uc?export=download&id=" + it.groupValues[1] }
        DRIVE_TEXT.matchEntire(plain)?.let { return "https://docs.google.com/document/d/" + it.groupValues[1] + "/export?format=pdf" }
        return plain
    }

    /** The classes that mark a story's facts ("Last date: 5 January") and its papers, for the notice layout. */
    const val FACT_CLASS = "lede-fact"
    const val PAPER_CLASS = "lede-paper"

    private const val MOST = 40
    private const val MOST_ROWS = 60

    /** The stories on [doc]. [hint]: a CSS selector, words every story must have in its title or address, or nothing. */
    fun find(doc: Document, page: String, hint: String = ""): List<Story> {
        val at = Page(doc, page)
        val selector = hint.takeIf(::isSelector)
        if (selector != null) return at.bySelector(selector)
        val words = hint.lowercase().split(' ').filter { it.isNotBlank() }
        fun wanted(s: Story) = words.all { it in s.link.lowercase() || it in s.title.lowercase() }
        val lists = at.lists()
        if (words.isNotEmpty()) {
            fun most(of: List<Found>) = of.map { it.stories.filter(::wanted) }.filter { it.size >= 3 }.maxByOrNull { it.size }
            return most(lists) ?: most(at.lists(menusToo = true)) ?: at.loose().filter(::wanted).take(MOST)
        }
        val best = lists.maxByOrNull { it.score }
        if (best != null && best.score >= WEAK) return best.stories
        // Little stands outside the menus: a list inside them is the page itself on some old sites, if it reads like news.
        // Most often it doesn't: the page fills its list in with scripts, and only its menus are here.
        val inMenus = at.lists(menusToo = true).filter { it.count >= 5 && it.score >= WEAK }.sortedByDescending { it.score }.take(4).firstOrNull(::likeNews)
        // A page of links to other sites, as some reading lists are.
        val away = if (inMenus == null && best == null) at.lists(awayToo = true).maxByOrNull { it.score }?.takeIf { it.score >= WEAK } else null
        return (inMenus ?: best ?: away)?.stories ?: at.loose().takeIf { it.size > 1 }.orEmpty().take(MOST)
    }

    /** Days, or documents with a name long enough to say what they are: a menu has neither ("Telephone directory" is no notice). */
    private fun likeNews(list: Found): Boolean = list.stories.take(20).let { some ->
        some.count { it.date != null || documentType(it.link) != null } * 2 >= some.size && (some.count { it.date != null } * 2 >= some.size || some.count { it.title.reach() >= 30 } * 2 >= some.size)
    }

    /** What pages with a site's own lists are called, the likeliest first. */
    private val BOARDS = listOf(
        "notice|notification|circular|office order|orders|सूचना|परिपत्र|आदेश", "recruitment|vacanc|career|jobs|भर्ती|रिक्ति", "news|what.?s new|latest|announcement|press|blog|updates|समाचार",
        "result|admission|exam|counsell?ing|परिणाम|प्रवेश", "tender|quotation|event|bulletin|निविदा",
    ).map { Regex("(?i)(?<!\\p{L})(?:$it)") }

    /** Pages with those words in their name that hold no list, or none a reader waits for. */
    private val NO_BOARD = Regex("(?i)copyright|committee|controller|newsletter|news letter|subscri|sign ?(?:up|in)|weather|log ?in|representation|guid(?:e|ance)|policy|\\bhow to\\b|feedback|supply|purchase|bidder|\\brti\\b|archive")
    private val ALL_OF_IT = Regex("(?i)^\\W*(?:(?:view|see|show|read|load)\\s+)?(?:all|more)\\W*$")
    private val AROUND_NAME = Regex("(?i)^(?:view|see|show|for|read)?\\s*(?:all|more)\\s+(?:the\\s+)?|\\s*[-–|:]?\\s*(?:click here|view all|read more|see all)\\W*$")

    /**
     * Pages of this site that sound like lists ("Office orders", "Recruitment"), by name: a front page often has no list
     * itself, only a menu that leads to them.
     */
    fun boards(html: String, page: String, most: Int = 9): List<Pair<String, String>> {
        val at = Page(Jsoup.parse(html, page), page)
        val named = at.doc.select("a[href]").mapNotNull { a ->
            // "View all", under the heading that says of what.
            val own = a.text().plain().let { t -> if (ALL_OF_IT.matches(t)) a.parents().take(3).firstNotNullOfOrNull { p -> p.selectFirst(HEADS)?.text()?.plain() }.orEmpty() else t }
            val said = own.replace(AROUND_NAME, "").trim { !it.isLetterOrDigit() && it != ')' }
            // A name, not a headline: "Results", "Circulars/Public Notices", not "Press release on the launch of…".
            val rank = if (said.length in 4..36 && said.count { it == ' ' } <= 4 && !NO_BOARD.containsMatchIn(said)) BOARDS.indexOfFirst { it.containsMatchIn(said) } else -1
            val link = if (rank >= 0) at.target(a) else null
            if (link == null || at.isThisPage(link) || !sameSite(link, page) || link.contains("login", true) || documentType(link) != null || PICTURE.containsMatchIn(link)) return@mapNotNull null
            Triple(rank, (if (said.any(Char::isLowerCase) || said.length < 5) said else said.lowercase()).replaceFirstChar(Char::uppercase), link)
        }.distinctBy { it.third.trimEnd('/') }.distinctBy { it.second.lowercase() }
        return named.groupBy { it.first }.toSortedMap().flatMap { (rank, kind) -> kind.sortedBy { it.second.length }.take(if (rank == 0) 4 else 2) }.take(most).map { it.second to it.third }
    }

    /** Whether this is little enough to be only what a page shows before its scripts have run. */
    fun isThin(stories: Int, dated: Int) = stories == 0 || (stories < 10 && dated * 2 < stories)

    /** Below this a list is three or four plain links that happen to stand alike. */
    private const val WEAK = 10.0

    /** Every list on the page, the likeliest first, to choose from by hand or by AI. */
    fun lists(doc: Document, page: String): List<Found> {
        val at = Page(doc, page)
        return (at.lists().sortedByDescending { it.score } + at.lists(menusToo = true).sortedByDescending { it.score }).filter { it.selector != null }.distinctBy { it.selector }
    }

    /**
     * The documents a notice's own page offers, by name. Many notices are a line of text and a PDF, and what makes a
     * page readable drops the link that matters.
     */
    fun documents(html: String, page: String, most: Int = 6): List<Pair<String, String>> {
        val at = Page(Jsoup.parse(html, page), page)
        // Shown on the page itself, often by a viewer that is told the file ("viewer.html?file=/notices/12.pdf").
        val shown = at.doc.select("iframe[src], embed[src], object[data]").filterNot(at::inMenu).mapNotNull { f ->
            val whole = f.absUrl(if (f.tagName() == "object") "data" else "src")
            val link = VIEWED.find(whole)?.let { v -> runCatching { URI(tidyAddress(page)).resolve(tidyAddress(URLDecoder.decode(v.groupValues[1], "UTF-8"))).toString() }.getOrNull() } ?: whole
            tidyAddress(link).takeIf { it.startsWith("http") && isPaper(it) }?.let { (f.attr("title").plain().takeUnless { t -> t.length < 12 || isGeneric(t) } ?: "Open the document (PDF)") to it }
        }
        return (at.doc.select("a[href]").filterNot(at::inMenu).mapNotNull { a ->
            val link = at.target(a) ?: return@mapNotNull null
            val said = a.text().plain()
            val names = OPENS_FILE.containsMatchIn(said) && isGeneric(said) && !at.isThisPage(link)
            if (documentType(link) == null && !names) return@mapNotNull null
            (said.takeUnless(::isGeneric) ?: documentType(link)?.let { "Open the document ($it)" } ?: said).shortTo(120) to (if (documentType(link) == null) link + PAPER else link)
        } + shown).distinctBy { it.second }.take(most)
    }

    private val VIEWED = Regex("(?i)[?&#](?:file|url|src|pdf|document)=([^&#]+)")
    private val OPENS_FILE = Regex("(?i)pdf|download|document|attachment|file")

    /** One thing a notice says of itself: "Last date: 5 January". */
    fun factLine(name: String, words: String): String =
        "<p class=\"$FACT_CLASS\">" + (if (name.isNotBlank()) "<b>" + Entities.escape(name) + "</b>: " else "") + Entities.escape(words) + "</p>"

    /** [documents] as lines under a story. */
    fun documentLines(documents: List<Pair<String, String>>): String = documents.joinToString("", "", "") { (name, link) ->
        "<p class=\"$PAPER_CLASS\"><a href=\"" + Entities.escape(link) + "\">" + Entities.escape(name) + "</a></p>"
    }

    fun isSelector(hint: String) = hint.startsWith(".") || hint.startsWith("#") || (hint.contains(" ") && hint.any { it in ".#>[" })

    // ---- Addresses ----

    private val DOCUMENT = Regex("(?i)\\.(pdf|docx?|xlsx?|pptx?|odt|ods|rtf|zip)(?=$|[?#])")
    private val PICTURE = Regex("(?i)\\.(jpe?g|png|gif|webp|svg|bmp)(?=$|[?#])")

    /** "PDF", "DOCX"… when [link] is a document rather than a page, else null. */
    fun documentType(link: String): String? = DOCUMENT.find(link)?.groupValues?.get(1)?.uppercase()

    private val SIGNED = Regex("(?i)[?&](?:X-Amz-Signature|X-Goog-Signature)=|[?&]Expires=.*&Signature=|[?&]Signature=.*&(?:Expires|Key-Pair-Id)=|[?&]se=.*&sig=|[?&]sig=.*&se=")
    private val PASS = Regex("(?i)X-Amz-.*|X-Goog-.*|Expires|Signature|Key-Pair-Id|Policy|AWSAccessKeyId|GoogleAccessId|response-content-.*|sig|se|st|sp|sv|sr|ss|srt|spr|sip|sk[a-z]{1,3}")

    /** Whether [link] carries a pass that lets it be opened for a while, as files kept in private cloud stores do. */
    fun isSigned(link: String): Boolean = SIGNED.containsMatchIn(link)

    /**
     * [link] without its pass. The site writes a new one at every visit, and a story known by the whole address would
     * be a new story at every refresh. [SignedLinks] has the pass when the file is opened.
     */
    fun unsigned(link: String): String {
        if (!isSigned(link)) return link
        val rest = link.substringAfter('?').split('&').filterNot { PASS.matches(it.substringBefore('=')) }
        return link.substringBefore('?') + if (rest.isEmpty()) "" else "?" + rest.joinToString("&")
    }

    /** Characters many sites leave as they are in a file's address ("Notice 12 [final].pdf") and no request accepts. */
    internal fun tidyAddress(raw: String): String {
        val said = raw.trim()
        if (said.none { it <= ' ' || it == '%' || it in REFUSED }) return said
        fun isHex(at: Int) = said.getOrNull(at)?.let { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } == true
        return buildString {
            said.forEachIndexed { i, c ->
                when {
                    c == '%' && !(isHex(i + 1) && isHex(i + 2)) -> append("%25")
                    c <= ' ' || c in REFUSED -> append('%').append(c.code.toString(16).uppercase().padStart(2, '0'))
                    else -> append(c)
                }
            }
        }
    }

    private const val REFUSED = "\"<>[]{}|\\^`"

    private fun hostOf(url: String) = url.substringAfter("://", "").substringBefore('/').substringBefore('?').substringAfter('@').substringBefore(':').lowercase()

    private val SHARED_ENDINGS = setOf("co", "com", "org", "net", "edu", "ac", "gov", "nic", "res", "or", "go", "gob", "mil", "sch", "ernet")

    fun sameSite(a: String, b: String): Boolean = siteOf(hostOf(a)) == siteOf(hostOf(b))

    /** "rec.aiims.edu.in" and "www.aiims.edu.in" are one site: the name before the country and its shared ending. */
    internal fun siteOf(host: String): String {
        val parts = host.removePrefix("www.").split('.')
        if (parts.size <= 2 || parts.all { p -> p.all(Char::isDigit) }) return parts.joinToString(".")
        return parts.takeLast(if (parts.last().length == 2 && parts[parts.size - 2] in SHARED_ENDINGS) 3 else 2).joinToString(".")
    }

    /**
     * An address for an entry that shares its page with others. The same words give the same fingerprint, whatever the
     * spacing, so the entry is recognised at the next refresh.
     */
    private fun entryLink(page: String, title: String, date: Date?, mark: String = ENTRY): String {
        val plain = title.lowercase().filter { it.isLetterOrDigit() } + (date?.let { "@" + it.time / 86_400_000L } ?: "")
        return page.substringBefore('#') + mark + plain.hashCode().toUInt().toString(16)
    }

    private val SOCIAL = Regex("(^|\\.)(twitter|x|facebook|instagram|linkedin|youtube|whatsapp|pinterest|threads|telegram)\\.com$|(^|\\.)(t\\.me|youtu\\.be|wa\\.me)$")

    /** Where offices without a file store of their own keep their notices. */
    private val FILES_ELSEWHERE = Regex("(^|\\.)(drive\\.google|docs\\.google|dropbox|onedrive\\.live|sharepoint|amazonaws|googleapis|googleusercontent)\\.com$|(^|\\.)(1drv\\.ms|windows\\.net|cloudfront\\.net)$")

    /**
     * "recruitment.php" with nothing after it, or a site's front page, is one fixed page whatever the headline that
     * points to it: next week's headline will point there too, so such a story is known by its words.
     */
    private val FIXED_PAGE = Regex("(?i)://([^?\\d]+/[^?/\\d]+\\.(php|aspx?|jsp|cfm)|[^/]+/?)$")

    // ---- Words ----

    /** Pages about the site or lists of its own: "/about", "/category/health". Not "/about/news/a-headline". */
    private val SKIP = Regex("(?i)/(?:(?:login|signin|signup|subscribe|account|search|about|contact|privacy|terms|cookies?)|(?:tags?|categor(?:y|ies)|authors?)(?:/[^/?]*)?)/?(?:\\?.*)?$")

    /** The address in "window.open('notice.pdf')": some sites open their notices by a script on the button. */
    private val PRESSED = Regex("(?i)['\"]((?:https?://|\\.{0,2}/)[^'\"\\s]+|[^'\"\\s]+\\.(?:pdf|docx?|xlsx?|html?|aspx?|php|jsp)(?:\\?[^'\"\\s]*)?)['\"]")
    private const val NAMED = 1.4
    private val PAPER_NAME = Regex("(?i)(?:advertisement|notification)s?")

    private val ICON = Regex("[a-z0-9_ ]{2,40}")

    /** "1. Accessibility committee": the number is the list's, and another tomorrow. */
    /** "New!", an arrow, a PDF's sign: pictures that say nothing of a story, known by the file's name. "new.gif" stood 1,496 times on 339 pages. */
    private val BADGE = Regex(
        "(?i)/(?:[^/?]*(?:new|icon|arrow|blink|animat|calend[ae]r|bullet|spacer|blank|pdf)[^/?]*\\.gif|" +
            "(?:new|pdf|blink|icon)[-_]?(?:icon|image|img|red|gif)?[-_]?\\d*\\.(?:png|jpe?g|svg|webp))(?:$|\\?)"
    )
    private val NUMBERED = Regex("^\\(?\\d{1,3}[.)]\\s+(?=\\S{3})")

    /** "{{notice.title}}", "https://site/page", "openwall.com": what stands on a page whose scripts haven't run, or no headline at all. */
    private val NO_TITLE = Regex("(?i)\\{\\{|^(?:https?|rsync|ftp)://\\S*$|^\\S+(?:@|\\[at])\\S+$|^(?:[a-z0-9-]+\\.)+(?!(?:pdf|docx?|xlsx?|pptx?|zip|rtf|odt)$)[a-z]{2,}$|^(?:category|categories|tags?|topics?|kategorie|thema)\\s*:")

    private fun Element.above(vararg tags: String): Element? = parents().firstOrNull { it.tagName() in tags }

    private fun paragraph(text: String) = "<p>" + Entities.escape(text) + "</p>"

    /** The line that opens [link] when it is a document, else nothing. */
    fun documentLine(link: String): String = (documentType(link) ?: "PDF".takeIf { isPaper(link) })?.let { documentLines(listOf("Open the document ($it)" to link)) }.orEmpty()

    // ---- The page ----

    private class Page(val doc: Document, page: String) {
        val address = page.substringBefore('#')
        val site = siteOf(hostOf(address))

        init {
            // Icons that are written as words ("calendar_today") and drawn by their font.
            doc.select("[class*=material-symbols], [class*=material-icons]").forEach { if (ICON.matches(it.text())) it.remove() }
        }

        val dates = PageDates(doc)
        private val anchors = doc.select("a[href]").toList()

        /** How many links each part of the page holds: asked for again and again, so counted once. */
        private val held = counts(anchors)
        private val titles = PageTitles(doc, anchors, dates, ::target) { held[it] ?: 0 }
        private val menu = IdentityHashMap<Element, Boolean>()

        /** "no-footer" (every table a common script sorts) and "layout-right-sidebar" (a whole page) are not what they name. */
        private val ABOUT_IT = Regex("(?i)(?:^|[_-])(?:no|has|with|without|layout|template)[_-]")
        private val MENU_WORD = Regex("(?i)(?:^|[_-])(?:nav|navbar|navigation|menu|menubar|submenu|megamenu|bread-?crumbs?|footer|sidebar|dropdown|topbar|offcanvas|social|share|cookies?)(?:[_-]|$)")
        private val PAGER = Regex("(?i)(?:^|[_-])(?:pagination|pager)(?:[_-]|$)")
        private val CAMEL = Regex("(?<=[a-z])(?=[A-Z])")
        private val MENU_ROLE = setOf("navigation", "banner", "contentinfo", "menu", "menubar")
        private val marked = doc.selectFirst("main, article, h1") != null
        private val menuNames = HashMap<String, Boolean>()

        private fun isMenuName(name: String) = name.isNotEmpty() && menuNames.getOrPut(name) {
            name.split(' ', '\n', '\t').any { MENU_WORD.containsMatchIn(it.replace(CAMEL, "-")) && !ABOUT_IT.containsMatchIn(it) }
        }

        /** Whether [e] holds the page itself, whatever it is called: its text, most of its links, or a table of notices. */
        private fun holdsThePage(e: Element): Boolean {
            if (e.selectFirst("main, article, h1") != null) return true
            val links = held[e] ?: 0
            // Where the page says which part is its own, a "navigation" that fills that part is its list. Where it doesn't,
            // the part with most links is the page if the site's header or menu is in it, or if it says more than its links do.
            val fills = if (marked) links >= 30 && e.above("main", "article")?.let { links * 10 > (held[it] ?: 0) * 8 } == true
                else links * 10 > anchors.size * 6 && (e.selectFirst("nav, header, footer") != null || e.select("a[href]").sumOf { it.text().length } * 10 < e.text().length * 8)
            return fills || e.select("tr").count { it.childrenSize() >= 2 && it.child(0).tagName() == "td" } >= 5
        }

        /** Whether [e] sits in the site's menus, header or footer. */
        fun inMenu(e: Element): Boolean {
            menu[e]?.let { return it }
            val own = when {
                e.tagName() == "body" || e.tagName() == "html" || e.tagName() == "main" || e.tagName() == "article" -> false
                e.tagName() == "nav" || e.tagName() == "footer" || e.attr("role").lowercase() in MENU_ROLE -> true
                e.tagName() == "header" -> e.above("main", "article") == null
                isMenuName(e.className()) || isMenuName(e.id()) -> !holdsThePage(e)
                // "1 2 3 Next". Some sites give the list with its page numbers that name too.
                PAGER.containsMatchIn(e.className()) || PAGER.containsMatchIn(e.id()) -> e.select("a[href]").count { it.text().length >= 25 } < 3
                e.tagName() == "ul" -> dropsDown(e) || e.children().count { entry -> entry.children().any { it.tagName() == "ul" && dropsDown(it) } } >= 2
                e.tagName() == "div" -> e.children().count(::opensNames) >= 2
                else -> false
            }
            val stop = e.tagName() == "main" || e.tagName() == "article"
            return (own || (!stop && e.parent()?.let(::inMenu) == true)).also { menu[e] = it }
        }

        /**
         * Short names hanging under another list's link: a menu that drops down, whatever it calls itself. Notices filed
         * under their year hang there too, but they have days, documents or more to say.
         */
        private fun dropsDown(list: Element): Boolean {
            val entry = list.parent()?.takeIf { it.tagName() == "li" } ?: return false
            if (entry.children().none { it.tagName() == "a" }) return false
            val names = list.select("li").filter { it.select("li").size == 1 }
            return names.isNotEmpty() && names.count { it.text().length < 40 && documentType(it.selectFirst("a[href]")?.attr("href").orEmpty()) == null } * 10 >= names.size * 7
        }

        /**
         * The same menu made of plain boxes by an older script (PGIMER): a link that leads nowhere, and right after it a box
         * with nothing but short names. A notice that opens on the page to show its papers has more to say in its own name.
         */
        private fun opensNames(a: Element): Boolean {
            val box = a.takeIf { it.tagName() == "a" && it.text().length < 40 && target(it) == null }?.nextElementSibling()?.takeIf { it.tagName() == "div" } ?: return false
            val names = box.select("a[href]").filter { it.text().isNotBlank() }
            return names.size >= 2 && names.sumOf { it.text().length } * 10 >= box.text().length * 8 &&
                names.count { it.text().length < 40 && documentType(it.attr("href")) == null } * 10 >= names.size * 7
        }

        /** Where a link leads, made whole and usable, or null when it leads nowhere a reader could go. */
        fun target(a: Element): String? {
            val href = a.attr("href").trim()
            val script = href.startsWith("javascript:", true)
            if (href.startsWith("mailto:", true) || href.startsWith("tel:", true)) return null
            val raw = if (href.isNotEmpty() && !script && !href.startsWith("#")) href
                else (if (script && href.any { it == '\'' || it == '"' }) href else a.attr("onclick")).takeIf { it.isNotEmpty() }?.let { PRESSED.find(it)?.groupValues?.get(1) } ?: a.attr("data-href").trim().ifEmpty { return null }
            val whole = (if (raw === href) a.absUrl("href") else "").ifBlank { runCatching { URI(a.baseUri().ifBlank { address }).resolve(tidyAddress(raw)).toString() }.getOrDefault("") }
            return tidyAddress(whole).takeIf { it.startsWith("http") && hostOf(it).isNotBlank() }?.substringBefore('#')?.let(::unsigned)
        }

        fun isThisPage(link: String) = link.trimEnd('/') == address.trimEnd('/')

        private fun leadsAway(link: String) = siteOf(hostOf(link)) != site && documentType(link) == null && !FILES_ELSEWHERE.containsMatchIn(hostOf(link))

        /** A link that could be a story: on this site (or a document kept elsewhere), and not this page or a list of tags. */
        private fun usable(a: Element, awayToo: Boolean = false): String? = target(a)?.takeIf { l ->
            (!leadsAway(l) || (awayToo && !SOCIAL.containsMatchIn(hostOf(l)))) && !PICTURE.containsMatchIn(l) && !isThisPage(l) && !SKIP.containsMatchIn(l)
        }

        fun lists(menusToo: Boolean = false, awayToo: Boolean = false): List<Found> = if (awayToo) links(menusToo, true) else links(menusToo) + rows(menusToo) + blocks(menusToo)

        /** The tables read as rows of notices: their links alone would say less than their rows do. */
        private val tables = IdentityHashMap<Element, Found?>()

        private fun tableRows(t: Element): Found? = if (tables.containsKey(t)) tables[t] else readTable(t).also { tables[t] = it }

        private fun inNoticeTable(a: Element): Boolean = a.above("table")?.let(::tableRows) != null

        /** The list a selector names. Links are the usual answer; a table's rows and headings that open are read as such. */
        fun bySelector(selector: String): List<Story> {
            val hits = runCatching { doc.select(selector).toList() }.getOrDefault(emptyList())
            if (hits.isEmpty()) return emptyList()
            if (hits.all { it.tagName() == "tr" }) rowStories(readRows(hits, headers(hits.first().above("table")))).takeIf { it.isNotEmpty() }?.let { return ordered(it, MOST_ROWS) }
            if (hits.none { it.tagName() == "a" }) hits.mapNotNull(::blockStory).takeIf { it.size * 2 > hits.size }?.let { return ordered(it, MOST) }
            val anchors = hits.flatMap { if (it.tagName() == "a") listOf(it) else it.select("a[href]").toList() }
            return linkStories(anchors.filter { it.text().isNotBlank() && target(it) != null }, picked = true)
        }

        // ---- Links ----

        private class Item(val a: Element, val link: String, val title: String) {
            /** Long enough for a headline, whatever stands beside it. */
            val long = title.reach() >= 20
        }

        private fun items(menusToo: Boolean, awayToo: Boolean = false): List<Item> = anchors.mapNotNull { a ->
            if (!menusToo && inMenu(a)) return@mapNotNull null
            val link = usable(a, awayToo) ?: return@mapNotNull null
            val title = titles.of(a)
            // "Advertisement" is a poor name for a notice, but the notice is there.
            val named = !isGeneric(title) || (documentType(link) != null && PAPER_NAME.matches(title))
            if (title.reach() in 8..420 && named && !NO_TITLE.containsMatchIn(title)) Item(a, link, title) else null
        }

        /** Links with no list around them: what is left when nothing on the page repeats. */
        fun loose(): List<Story> = items(false).filter { it.long }.distinctBy { it.link }.distinctBy { it.title }.map { Story(it.title, it.link, null, documentLine(it.link)) }

        private fun links(menusToo: Boolean, awayToo: Boolean = false): List<Found> = items(menusToo, awayToo).groupBy { signature(it.a) }.values.flatMap { all ->
            // One style for everything on some sites: the parts that differ in the rest of their styles are weighed too.
            val parts = all.groupBy { signature(it.a, ::exactly) }.values.filter { it.size in 3..<all.size }
            listsIn(all, whole = true) + parts.flatMap { listsIn(it, whole = false) }
        }

        /** A part wins over the whole only when it is clearly the better list: notices and judgments of one court belong together. */
        private val PART = 0.8

        private fun listsIn(all: List<Item>, whole: Boolean): List<Found> {
            val g = all.distinctBy { it.link + (if (FIXED_PAGE.containsMatchIn(it.link)) it.title else "") }
            // Among headlines a short one ("Winter break") is a headline too; four short ones in a row are a menu's.
            val mixed = g.filterIndexed { i, it -> it.long || (maxOf(0, i - 3)..i).none { from -> from + 3 < g.size && (from..from + 3).none { n -> g[n].long } } }
            val long = g.filter { it.long }
            val (kept, share) = if (long.size * 10 >= mixed.size * 6) mixed to minOf(1.0, 0.3 + long.size.toDouble() / g.size) else long to 0.3 + long.size.toDouble() / g.size
            // "With sources and docs" thirty times over names no story.
            return if (kept.size < 3 || kept.distinctBy { it.title.lowercase() }.size * 3 <= kept.size) emptyList() else listOf(linkList(kept, share = if (whole) share else share * PART)) + (if (whole) namedParts(kept) else emptyList())
        }

        /**
         * Some sites write every list on a page in one style, the menus too. The parts of such a group that stand under
         * a heading like "Latest announcements" are weighed as lists of their own.
         */
        private fun namedParts(g: List<Item>): List<Found> {
            val parts = g.groupBy { i -> i.a.parents().firstOrNull { it.tagName() in setOf("ul", "ol", "table", "dl", "marquee") } }
            if (parts.size < 2) return emptyList()
            val named = parts.entries.filter { (list, items) -> list != null && items.size >= 3 && NEWS.containsMatchIn(nameOf(list)) }.map { it.key!! to it.value }
            val single = named.filter { it.second.size >= 5 }.map { (list, items) -> linkList(items, { partSelector(list, items.size) }) }
            if (named.size < 2 || named.size == parts.size) return single
            // Three boxes side by side ("News", "Circulars", "Tenders") are one notice board: the first of each, in turn.
            val turns = (0 until named.maxOf { it.second.size }).flatMap { n -> named.mapNotNull { it.second.getOrNull(n) } }
            fun selector() = named.map { (list, items) -> partSelector(list, items.size) }.let { all -> if (all.any { it == null }) null else all.joinToString(", ") }
            return single + linkList(turns, ::selector, named = true)
        }

        private fun linkList(g: List<Item>, selector: () -> String? = { selectorFor(g.first().a, g.size) }, named: Boolean = false, share: Double = 1.0): Found {
            val anchors = g.map { it.a }
            val counts = counts(anchors)
            // Forty say what a list is like; a list of eight hundred is not read through to weigh it.
            val days = mutableListOf<Date?>()
            val worth = g.take(40).map { i ->
                val date = dateIn(boxOf(i.a, counts), i.a, i.title)
                days += date ?: dates.inAddress(i.link)
                2.0 + (if (inHeading(i.a)) 3 else 0) + (if (date != null) 3 else 0) +
                    (if (documentType(i.link) != null) 1 else 0) + (if (i.title.reach() >= 35) 1 else 0)
            }
            val whole = generateSequence(g.first().a as Element?) { it.parent() }.firstOrNull { (counts[it] ?: 0) >= g.size }
            val weight = share * freshness(days) * (if (g.all { inNoticeTable(it.a) }) 0.6 else 1.0) * (if (named || (whole != null && NEWS.containsMatchIn(nameOf(whole)))) NAMED else 1.0)
            return Found(Kind.Links, g.size, scoreOf(worth) * weight, g.take(3).map { it.title }, selector) { linkStories(anchors) }
        }

        private fun linkStories(anchors: List<Element>, picked: Boolean = false): List<Story> {
            val counts = counts(anchors)
            // Both ends of a very long list: which end is the newest shows in the dates.
            val ends = if (anchors.size <= 200) anchors else anchors.take(100) + anchors.takeLast(100)
            val over = over(anchors, counts)
            // A picture several stories have is none of theirs: the site's own, or what stands in for a missing one.
            val pictures = ends.associateWith { a -> boxOf(a, counts).flatMap { b -> b.select("img").mapNotNull(::picture) }.distinct() }
            val everywhere = pictures.values.flatten().groupingBy { it }.eachCount().filterValues { it >= 3 }.keys
            val stories = ends.mapNotNull { a ->
                dates.year = over[a]?.year
                val link = target(a) ?: return@mapNotNull null
                val title = titles.of(a)
                if (title.isBlank() || (picked && isGeneric(title))) return@mapNotNull null
                val box = boxOf(a, counts)
                val said = a.text().plain()
                val summary = titles.under(a).ifBlank { box.flatMap { it.select("p").toList() }.map { it.text().plain() }
                    .firstOrNull { it.length > 40 && it != said && it != title && !it.startsWith(title) }.orEmpty() }
                val picture = pictures.getValue(a).firstOrNull { it !in everywhere }
                Story(
                    title, link, dateIn(box, a, title) ?: over[a]?.day,
                    (picture?.let { "<img src=\"" + Entities.escape(it) + "\"/>" } ?: "") + (if (summary.isNotBlank()) paragraph(summary) else "") + documentLine(link),
                    dates.inAddress(link) ?: dates.spokenOf(title) ?: box.firstNotNullOfOrNull(dates::monthIn) ?: over[a]?.year?.let(dates::endOf),
                )
            }
            dates.year = null
            val numbered = stories.size >= 3 && stories.count { NUMBERED.containsMatchIn(it.title) } * 10 >= stories.size * 7
            return ordered(stories.map { s ->
                val title = if (numbered) s.title.replace(NUMBERED, "") else s.title
                s.copy(title = title, link = if (FIXED_PAGE.containsMatchIn(s.link)) entryLink(s.link, title, s.date, PLACE) else s.link)
            }.distinctBy { it.link }.let(::onceEach), MOST)
        }

        private class Over(val day: Date?, val year: Int?)

        /**
         * The day or the year written over a group of stories ("December 25", then that day's press releases; "2021",
         * then that year's posts), for each of [anchors]. There must be two at least, or a proper heading, and one over
         * the first story: a single date is as likely the page's own, and one that comes after a story is that story's.
         * Years one after another with nothing between them are a list of years to choose from.
         */
        private fun over(anchors: List<Element>, counts: Map<Element, Int>): Map<Element, Over> {
            val whole = generateSequence(anchors.firstOrNull()?.parent()) { it.parent() }.firstOrNull { (counts[it] ?: 0) >= anchors.size } ?: return emptyMap()
            val mine = IdentityHashMap<Element, Over>().apply { anchors.forEach { put(it, null) } }
            class Marks<T> {
                private val said = mutableListOf<T>()
                private var bare = 0
                private var headed = false
                var used = true
                val now get() = said.lastOrNull()
                fun mark(it: T, on: Element) { if (!used) bare++; said.add(it); used = false; headed = headed || on.`is`("$HEADS, dt") || on.selectFirst(HEADS) != null }
                fun stand() = (said.size > 1 || headed) && bare * 3 <= said.size && said.size <= anchors.size
            }
            val days = Marks<Date>()
            val years = Marks<Int>()
            fun passed() { days.used = true; years.used = true }
            // [among]: how many of the stories the part around [e] holds. Beside a single one stands its own date.
            fun walk(e: Element, among: Int) {
                val holds = counts[e]
                if (holds != null) {
                    if (mine.containsKey(e)) { mine[e] = Over(days.now, years.now); passed() }
                    else e.children().forEach { walk(it, holds) }
                } else if (among > 1 && e.tagName() != "select") {
                    val said = e.text()
                    dates.yearOver(said)?.let { years.mark(it, e); return }
                    dates.over(said)?.let { days.mark(it, e); return }
                    // Beside a link of another kind it is that link's date.
                    if ((held[e] ?: 0) > 0) passed() else if (said.length in 5..300) e.children().forEach { walk(it, among) }
                }
            }
            walk(whole, 0)
            val first = mine[anchors.first()]
            val byDay = first?.day != null && days.stand()
            val byYear = first?.year != null && years.stand()
            if (!byDay && !byYear) return emptyMap()
            return mine.mapValues { (_, o) -> Over(o?.day?.takeIf { byDay }, o?.year?.takeIf { byYear }) }.let { of -> IdentityHashMap<Element, Over>().apply { putAll(of) } }
        }

        /** A story and its video, one after the other under one headline, are one story: the first. Two documents may well share a name. */
        private fun onceEach(stories: List<Story>) = stories.filterIndexed { i, s ->
            val before = stories.getOrNull(i - 1)
            before == null || before.title != s.title || s.title.reach() < 30 || before.date != s.date || documentType(s.link) != null || s.link.contains(PLACE)
        }

        /** How many of [anchors] each element on the page holds. */
        private fun counts(anchors: List<Element>) = IdentityHashMap<Element, Int>().apply {
            anchors.forEach { a -> put(a, 1); a.parents().forEach { p -> put(p, (get(p) ?: 0) + 1) } }
        }

        /**
         * The part of the page that belongs to one link: up to, but not into, the element that holds the next one.
         * A list may put a story's date and summary after its link with nothing around the two, so those are taken along.
         */
        private fun boxOf(a: Element, counts: Map<Element, Int>): List<Element> {
            var box = a
            while (true) {
                val up = box.parent() ?: break
                if (up.tagName() == "body" || (counts[up] ?: 0) > 1 || (held[up] ?: 0) > 12 || up.text().length > 3000) break
                box = up
            }
            val whole = mutableListOf(box)
            if ((counts[box.parent()] ?: 0) > 1) {
                var next: Element? = box.nextElementSibling()
                while (next != null && whole.size < 3 && (counts[next] ?: 0) == 0 && next.text().length < 800 && !(box.tagName() in REPEATED && next.tagName() == box.tagName() && steady(next) == steady(box))) { whole.add(next); next = next.nextElementSibling() }
            }
            return whole
        }

        /** The next one of these, in the same style, is another entry, whatever it holds. */
        private val REPEATED = setOf("li", "tr", "article")

        private fun dateIn(box: List<Element>, a: Element, title: String): Date? {
            box.forEach { b -> dates.within(b)?.let { return it } }
            dates.atEdge(a.text().plain())?.let { return it }
            a.attr("title").takeIf { it.length <= 30 }?.let(dates::only)?.let { return it }
            // A few words beside the title with a date in them: "Posted by the Dean on 22 December 2026".
            val beside = box.joinToString(" ") { it.text().plain() }.replace(a.text().plain(), " ").replace(title, " ").plain()
            return if (beside.length <= 160) dates.published(beside) else null
        }

        private fun inHeading(a: Element) = a.parents().take(3).any { it.tagName() in setOf("h1", "h2", "h3", "h4") } || a.selectFirst("h1, h2, h3, h4") != null

        private fun picture(img: Element): String? = listOf("data-src", "data-lazy-src", "src")
            .firstNotNullOfOrNull { k -> img.absUrl(k).takeIf { it.startsWith("http") } }
            ?.takeUnless { BADGE.containsMatchIn(it) || listOf("width", "height").any { side -> img.attr(side).removeSuffix("px").toIntOrNull() in 1..32 } }
            ?.let(::tidyAddress)

        // ---- Rows ----

        private fun rows(menusToo: Boolean): List<Found> = doc.select("table").filter { menusToo || !inMenu(it) }.mapNotNull(::tableRows)

        private fun readTable(t: Element): Found? {
            if (t.selectFirst("td table") != null) return null
            val all = t.select("tr").toList()
            val head = headers(t)
            // Both ends of a table of years of notices: which end is the newest shows in the dates.
            val ends = if (all.size <= 400) listOf(all) else listOf(all.take(200), all.takeLast(200))
            val column = subjectColumn(ends.first(), head)
            val read = ends.flatMap { readRows(it, head, column) }
            if (read.size < 2 || !regular(read)) return null
            val worth = read.map { r ->
                2.0 + (if (r.date != null) 3 else 0) + (if (r.papers.isNotEmpty() || documentType(r.link.orEmpty()) != null) 2 else if (r.link != null) 1 else 0) + (if (r.title.reach() >= 35) 1 else 0)
            }
            // A table with neither dates nor links lists something else: fees, staff, timings.
            if (read.none { it.date != null || it.link != null }) return null
            val stories = rowStories(read)
            if (stories.size < 3 && read.none { it.date != null }) return null
            val named = if (NEWS.containsMatchIn(nameOf(t))) NAMED else 1.0
            val size = if (all.size <= 400) read.size else all.size
            return Found(
                Kind.Rows, size, (scoreOf(worth) + 0.5) * named * freshness(read.map { it.date ?: it.guess }), read.take(3).map { it.title },
                { selectorFor(read.first().tr, size, "tr") ?: partSelector(t, size, "tr") },
            ) { ordered(stories, MOST_ROWS) }
        }

        /** The notices in [rows]. A row with only a date in it ("Dec 24, 2026") dates the rows under it. */
        private fun readRows(rows: List<Element>, head: List<String>, column: Int = subjectColumn(rows, head)): List<Row> {
            var day: Date? = null
            return rows.mapNotNull { tr -> rowStory(tr, head, column).also { if (it == null && tr.childrenSize() < 3) dates.only(tr.text().plain())?.let { d -> day = d } }?.dated(day) }
        }

        /** Rows whose notice stands in the same column: a table laid out some other way is not a list of them. */
        private fun regular(read: List<Row>): Boolean = read.groupingBy { it.column }.eachCount().values.max() * 10 >= read.size * 7

        private class Row(val tr: Element, val column: Int, val title: String, val link: String?, val date: Date?, val html: String, val papers: List<Pair<String, String>>, val guess: Date?) {
            fun dated(day: Date?) = if (date != null || day == null) this else Row(tr, column, title, link, day, html, papers, guess)
        }

        private fun headers(table: Element?): List<String> =
            table?.select("tr")?.firstOrNull { it.select("th").size >= 2 || it.above("thead") != null }?.children()?.map { it.text().plain() }.orEmpty()

        private val SUBJECT = Regex("(?i)subject|title|descri|particular|notice|notif|topic|heading|advert|circular|bulletin|news|event|name|\\bposts?\\b")

        /** Columns that say something of a notice without being it. */
        private val ASIDE = Regex("(?i)reason|remark|language|status|department|company|\\btype\\b|category")

        /** The column with most to say, and something else in every row: not the department's name again and again. */
        private fun subjectColumn(rows: List<Element>, head: List<String>): Int {
            val some = rows.filter { it.childrenSize() >= 2 && it.child(0).tagName() == "td" }.take(40).map { tr -> tr.children().map { it.text().plain() } }
            return (0 until (some.maxOfOrNull { it.size } ?: 0)).maxByOrNull { i ->
                val said = some.mapNotNull { it.getOrNull(i) }.filter { it.isNotEmpty() && dates.only(it) == null }
                val name = head.getOrNull(i).orEmpty()
                val aside = ASIDE.containsMatchIn(name)
                if (said.isEmpty()) 0.0
                else (said.sumOf { it.reach().coerceAtMost(200) } / some.size.toDouble() * (if (aside) 0.5 else 1.0) + (if (!aside && SUBJECT.containsMatchIn(name)) 60 else 0)) * (0.3 + 0.7 * said.distinct().size / said.size)
            } ?: 0
        }

        private val NOT_THE_DATE = Regex("(?i)\\b(end|last|clos|expir|valid|upto|up to|due|till|to date)")

        private fun rowStory(tr: Element, headers: List<String>, column: Int): Row? {
            val cells = tr.children().filter { it.tagName() == "td" }
            if (cells.size < 2 || tr.text().length > 6000) return null
            fun head(i: Int) = headers.getOrNull(i).orEmpty()
            fun words(cell: Element): String {
                if (cell.selectFirst("a, script, style, ul, ol, button, .btn") == null) return cell.text().plain()
                val c = cell.clone()
                c.select("script, style, ul, ol, button, .btn").remove()
                c.select("a").forEach { if (isGeneric(it.text().plain())) it.remove() }
                return c.text().plain()
            }
            val said = cells.map(::words)
            // A link may well be short: "May 2026" in a list of monthly bulletins.
            val subject = column.takeIf { said.getOrElse(it) { "" }.reach() >= (if (it < cells.size && !isGeneric(said[it]) && cells[it].selectFirst("a[href]") != null) 6 else 12) && dates.only(said[it]) == null }
                ?: said.indices.filter { said[it].reach() >= 15 && dates.only(said[it]) == null }.maxByOrNull { said[it].reach() } ?: return null
            val title = titleFrom(said[subject])
            val links = tr.select("a[href], [onclick]").mapNotNull { a -> target(a)?.takeIf { !PICTURE.containsMatchIn(it) && it.trimEnd('/') != address.trimEnd('/') }?.let { a to it } }
            val own = links.firstOrNull { (a, _) -> a === tr || cells[subject] in a.parents() } ?: links.firstOrNull { (a, _) -> isGeneric(a.text().plain()) } ?: links.firstOrNull()
            // Named papers beside the notice itself. "Download" or "Hindi" is the same notice again, not another.
            val papers = links.filter { it !== own && it.second != own?.second && documentType(it.second) != null }
                .map { (a, l) -> titleFrom(a.text()) to l }.filter { (t, _) -> t.reach() >= 4 && !isGeneric(t) }.distinctBy { it.second }
            val date = cells.indices.filterNot { NOT_THE_DATE.containsMatchIn(head(it)) }.firstNotNullOfOrNull { dates.within(cells[it]) } ?: dates.atEdge(said[subject])
            val html = buildString {
                said.forEachIndexed { i, text ->
                    if (i != subject && text.isNotBlank() && !(text.length < 5 && text.all(Char::isDigit))) append(factLine(head(i), text))
                }
            }
            val likely = if (date != null) null else own?.second?.let { l -> dates.inAddress(l) ?: said.firstNotNullOfOrNull { dates.monthOf(it, l) } } ?: dates.monthIn(tr)
            return Row(tr, subject, title, own?.second, date, html, papers, likely)
        }

        private fun rowStories(read: List<Row>): List<Story> {
            val shared = read.mapNotNull { it.link }.groupingBy { it }.eachCount()
            return read.flatMap { r ->
                // Rows that all lead to one place ("Apply here") are told apart by their own words.
                val link = when {
                    r.link == null || shared[r.link] != 1 -> entryLink(r.link ?: address, r.title, r.date)
                    FIXED_PAGE.containsMatchIn(r.link) -> entryLink(r.link, r.title, r.date, PLACE)
                    else -> r.link
                }
                val open = r.link?.let { l -> documentLine(l).ifBlank { documentLines(listOf("Open the page" to l)) } }.orEmpty()
                val notice = Story(r.title, link, r.date, r.html + open + documentLines(r.papers.map { (t, l) -> t to l }), r.date ?: r.guess)
                // The papers came after the notice, the newest first in most tables: none is taken for older than those below it.
                var older = r.date ?: r.guess
                r.papers.reversed().map { (t, l) ->
                    older = listOfNotNull(dates.inAddress(l) ?: dates.atEdge(t), older?.let { Date(it.time + 1) }).maxOrNull()
                    Story("$t · " + r.title.shortTo(140), l, null, paragraph(r.title) + r.html + documentLine(l), older)
                }.reversed() + notice
            }.distinctBy { it.link }
        }

        // ---- Blocks ----

        private fun blocks(menusToo: Boolean): List<Found> = doc.select("$HEADS, summary, dt, [aria-expanded]").asSequence()
            .filter { menusToo || !inMenu(it) }
            .flatMap { h -> h.parents().take(3).filter { it.tagName() !in setOf("body", "main", "tr", "td") }.asSequence() }
            .groupBy { it.parent() to it.tagName() + "." + steady(it) }.values.asSequence()
            .map { g -> g.distinctBy { System.identityHashCode(it) } }.filter { it.size >= 3 }
            .mapNotNull { all ->
                val g = if (all.size <= 120) all else all.take(60) + all.takeLast(60)
                val read = g.mapNotNull(::blockStory)
                if (read.size < 3 || read.size * 2 < g.size) return@mapNotNull null
                val dated = read.count { it.date != null }
                // Headings with no dates are as likely to be a site's "what we offer" as its news.
                val worth = read.map { s -> (if (dated * 2 >= read.size) 2.0 else 1.0) + (if (s.date != null) 3 else 0) + (if (s.title.reach() >= 35) 1 else 0) + (if (dated > 0 && s.html.length >= 200) 1 else 0) }
                val named = if (g.first().parent()?.let { NEWS.containsMatchIn(nameOf(it)) } == true) NAMED else 1.0
                Found(Kind.Blocks, read.size, scoreOf(worth) * named * freshness(read.map { it.date }), read.take(3).map { it.title }, { selectorFor(g.first(), all.size, g.first().tagName()) }) { ordered(read.distinctBy { it.link }, MOST) }
            }.toList()

        /** The documents linked to on the page, by the words of their links. */
        private val papersByName: Map<String, String> by lazy {
            anchors.mapNotNull { a -> target(a)?.takeIf { documentType(it) != null }?.let { titleFrom(a.text()).lowercase() to it } }.filter { it.first.length >= 15 }.toMap()
        }

        /** A heading with its text and pictures, all on this page. Null when the heading is itself a link to a story. */
        private fun blockStory(block: Element): Story? {
            val head = block.selectFirst("$HEADS, summary, dt, [aria-expanded]") ?: return null
            if ((held[block] ?: 0) > 40) return null // a section of the site, not a story
            if (head.select("a[href]").any { usable(it) != null } || head.above("a")?.let(::usable) != null) return null
            val said = head.text().plain()
            val title = titleFrom(said)
            if (title.reach() !in 15..420 || isGeneric(title) || dates.only(title) != null) return null
            val body = block.clone()
            body.selectFirst("$HEADS, summary, dt, [aria-expanded]")?.remove()
            body.select("script, style, noscript, form, input, button, iframe").remove()
            body.select("a[href]").forEach { a ->
                val to = target(a)
                if (to == null || PICTURE.containsMatchIn(to)) a.unwrap() else a.attr("href", to)
            }
            body.select("img").forEach { img -> picture(img)?.let { p -> img.clearAttributes(); img.attr("src", p) } ?: img.remove() }
            val links = body.select("a[href]").map { it.attr("href") }.distinct()
            if (links.size > 6) return null // a section of the site, not a story
            val date = dates.within(block) ?: dates.atEdge(said)
            // A few words are no story, unless they are its day: many a notice is a line and a date.
            if (date == null && body.text().plain().length < 40 && body.selectFirst("img") == null) return null
            // Its day and "NEW" stand in the list and under the headline already.
            body.allElements.filter { it !== body && it.selectFirst("a[href], img") == null }.forEach { e ->
                e.text().plain().let { if (isBadge(it) || (date != null && dates.only(it) == date)) e.remove() }
            }
            val more = body.select("a[href]").filter { a -> a.text().plain().let { isGeneric(it) || it.equals(said, true) } }.map { it.attr("href") }.distinct().singleOrNull()?.takeIf { !leadsAway(it) }
            // A card that opens by a script alone, whose paper has a link of its own elsewhere on the page (a ticker of the newest).
            val paper = if (links.isEmpty()) papersByName[title.lowercase()]?.let(::documentLine).orEmpty() else ""
            val says = body.text().isNotBlank() || body.selectFirst("a[href], img") != null || paper.isNotEmpty()
            val html = if (says) Jsoup.clean(body.html(), address, Safelist.relaxed().addTags("figure", "figcaption", "hr")) + paper
                else documentLines(listOf("Open the page" to address))
            val link = if (more == null || FIXED_PAGE.containsMatchIn(more)) entryLink(more ?: address, title, date, if (more == null) ENTRY else PLACE) else more
            return Story(title, link, date, html, date ?: more?.let(dates::inAddress))
        }

        // ---- What all three share ----

        /** The words over a list: the nearest heading or short line before it. */
        private fun nameOf(list: Element): String {
            var at: Element = list
            repeat(6) {
                var before = at.previousElementSibling()
                repeat(2) {
                    val e = before ?: return@repeat
                    val said = (if (e.`is`(HEADS)) e else e.selectFirst(HEADS))?.text() ?: e.text()
                    if (said.length in 3..60) return said
                    before = e.previousElementSibling()
                }
                at = at.parent()?.takeIf { it.tagName() != "body" } ?: return ""
            }
            return ""
        }

        /** The first ten count in full; a list of two hundred colleges is not twenty times the news of a list of ten. */
        private fun scoreOf(worth: List<Double>): Double {
            if (worth.isEmpty()) return 0.0
            val n = worth.size
            return worth.average() * (minOf(n, 10) + (minOf(n, 40) - 10).coerceAtLeast(0) * 0.25)
        }

        /** A list with news of this month over one whose last word is years old. */
        private fun freshness(days: List<Date?>): Double {
            val newest = days.filterNotNull().maxOrNull() ?: return 1.0
            val age = (System.currentTimeMillis() - newest.time) / 86_400_000L
            return if (age <= 45) 1.15 else if (age <= 200) 1.0 else if (age <= 400) 0.9 else 0.75
        }

        /** Newest first: a list written oldest first is turned round, so its newest is not what gets cut. */
        private fun ordered(stories: List<Story>, most: Int): List<Story> {
            val dated = stories.mapNotNull { it.date?.time }
            val steps = dated.zipWithNext()
            val oldestFirst = dated.size >= 3 && dated.size * 10 >= stories.size * 6 && steps.count { (a, b) -> a < b } > steps.count { (a, b) -> a > b } * 3
            // A story whose day nobody says stood under one of a known day: likely that day, or just before that hour.
            var above: Date? = null
            val kept = (if (oldestFirst) stories.reversed() else stories).take(most).map { s ->
                val day = s.date ?: s.guess ?: above?.let { if (dates.isWholeDay(it)) it else Date(it.time - 60_000L) }
                above = day
                if (s.date == null && s.guess == null && day != null) s.copy(guess = day) else s
            }
            // Several notices of one day keep the page's order, each a moment after the one below it: too short to turn
            // the day into an hour of its own.
            var below: Date? = null
            return kept.reversed().map { s ->
                val day = s.date ?: s.guess
                val moved = below?.takeIf { day != null && dates.isWholeDay(day) && dates.sameDay(day, it) && day <= it }?.let { Date(it.time + 1) }
                (if (moved == null) s else if (s.date != null) s.copy(date = moved) else s.copy(guess = moved)).also { below = it.date ?: it.guess ?: below }
            }.reversed()
        }

        private val PASSING = Regex("(?i)^(odd|even|first|last|active|alt|current|collapsed|show|open|new|unread|.*\\d.*)$")

        private val steadies = HashMap<String, String>()
        private val exacts = HashMap<String, String>()

        /** An element's classes without those that change from one row to the next ("odd", "item-12"). */
        private fun steady(e: Element) = steadies.getOrPut(e.className()) { e.classNames().filterNot { PASSING.matches(it) }.sorted().take(2).joinToString(".") }

        /** All of them, those with a letter-and-digit ending of a site's own tools too ("card_title__4xY2z"). */
        private fun exactly(e: Element) = exacts.getOrPut(e.className()) { e.classNames().filterNot { PASSING.matches(it) && !MADE.containsMatchIn(it) }.sorted().joinToString(".") }

        private val MADE = Regex("[A-Za-z]__[\\w-]{5,}$|^(?:css|sc)-[a-z0-9]{5,}$")

        private fun signature(a: Element, names: (Element) -> String = ::steady): String = a.parents().take(4).joinToString(">") { p -> p.tagName() + "." + names(p) }

        private val PLAIN_CLASS = Regex("^[A-Za-z_][A-Za-z0-9_-]{0,40}$")

        /** A selector for one list among many of its kind: its links under the nearest element with a name of its own. */
        private fun partSelector(list: Element, size: Int, last: String = "li > a"): String? = (listOf(list) + list.parents()).take(7).firstNotNullOfOrNull { e ->
            val names = listOfNotNull(e.id().takeIf { PLAIN_CLASS.matches(it) }?.let { "#$it" }) + e.classNames().filter { PLAIN_CLASS.matches(it) }.map { "." + it }
            names.firstOrNull { doc.select(it).size == 1 }?.let { "$it $last" }?.takeIf { doc.select(it).size in size..(size * 3 + 2) }
        }

        /** "div.list > h2 > a": the element with up to three of its parents and their plain class names, when that finds the list again. */
        private fun selectorFor(e: Element, size: Int, last: String = "a"): String? {
            fun part(x: Element) = x.tagName() + x.classNames().filter { PLAIN_CLASS.matches(it) && !PASSING.matches(it) }.sorted().take(2).joinToString("") { ".$it" }
            val chain = e.parents().take(3).reversed().map(::part) + (if (last == "a") "a" else part(e))
            val selector = chain.joinToString(" > ")
            val again = runCatching { doc.select(selector).size }.getOrDefault(0)
            return selector.takeIf { isSelector(it) && again >= size && again <= size * 3 + 2 }
        }
    }
}
