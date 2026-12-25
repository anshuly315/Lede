package me.ash.reader.brief.feeds

import android.content.Context
import java.io.File
import org.jsoup.parser.Parser

/**
 * Lede (owner, 25 Dec: "i want it to work properly"): some sites (AIIMS Exams) keep their notices in a private cloud
 * store and write a new pass into each file's address at every visit, good for some days. A story is known by the
 * address without the pass ([PageStories.unsigned]), or every refresh would bring all of them again; the pass last seen
 * is kept here for the day its file is opened, with the page to ask when it has run out. Kept in the cache: it is
 * written again at every refresh.
 */
object SignedLinks {
    private const val MOST = 400
    private val LINK = Regex("https?://[^\"'\\s<>\\\\]{10,3000}")

    /** [signed]: the address with its pass. [page]: where it stood, as [WebPages.html] takes it. */
    class Pass(val signed: String, val page: String)

    private var passes: LinkedHashMap<String, Pass>? = null

    private fun file(context: Context) = File(context.cacheDir, "signed-links.tsv")

    private fun read(context: Context): LinkedHashMap<String, Pass> = passes ?: LinkedHashMap<String, Pass>().also { all ->
        runCatching { file(context).takeIf { it.exists() }?.forEachLine { line -> line.split('\t').takeIf { it.size == 3 }?.let { (link, signed, page) -> all[link] = Pass(signed, page) } } }
        passes = all
    }

    /** The signed addresses in [html], by what they are without their pass. */
    internal fun inPage(html: String): Map<String, String> =
        if ("ignature=" !in html && "sig=" !in html) emptyMap()
        else LINK.findAll(html).map { Parser.unescapeEntities(it.value, true) }.filter(PageStories::isSigned).associateBy(PageStories::unsigned)

    /** Remembers the passes in [html], the page at [page]. */
    @Synchronized
    fun keep(context: Context, page: String, html: String) {
        val found = inPage(html).ifEmpty { return }
        val all = read(context)
        found.forEach { (link, signed) -> all.remove(link); all[link] = Pass(signed, page) }
        while (all.size > MOST) all.remove(all.keys.first())
        runCatching { file(context).writeText(all.entries.joinToString("\n") { (link, p) -> link + "\t" + p.signed + "\t" + p.page }) }
    }

    /** The address that opens [link] outside Lede: with its pass where it needs one, without Lede's own marks. */
    fun address(context: Context, link: String): String = of(context, link)?.signed ?: PageStories.plainAddress(link)

    @Synchronized
    fun of(context: Context, link: String): Pass? = read(context)[PageStories.plainAddress(link)]
}
