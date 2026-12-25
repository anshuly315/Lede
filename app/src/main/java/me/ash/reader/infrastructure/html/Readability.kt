package me.ash.reader.infrastructure.html

import android.util.Log
import net.dankito.readability4j.extended.Readability4JExtended
import net.dankito.readability4j.extended.processor.PostprocessorExtended
import net.dankito.readability4j.extended.util.RegExUtilExtended
import net.dankito.readability4j.model.ReadabilityOptions
import net.dankito.readability4j.processor.MetadataParser
import net.dankito.readability4j.processor.Preprocessor
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object Readability {
    // Lede (25 Dec): a site built of parts of its own (<app-footer>) says only in the part's name that it is no story.
    private val PART = Regex("(?:app|site|global|layout|master|portal|shared|common)-(?:footer|header|nav|navbar|navigation|menu|sidebar|sidenav|topbar|breadcrumbs?)")
    private const val PATH = "[class*=breadcrumb], [id*=breadcrumb], [aria-label*=breadcrumb]"

    /** [page] without what every page of its site has, and without the way to it ("Home / Orders / This order"). */
    internal fun withoutParts(page: Document): Document = page.apply {
        getAllElements().filter { PART.matches(it.normalName()) }.forEach(Element::remove)
        body().select(PATH).filter { way ->
            way !== body() && way.text().length <= 200 && way.selectFirst("a[href]") != null && way.select("p, table, img, article").all { it === way }
        }.forEach(Element::remove)
    }

    fun parseToText(htmlContent: String?, uri: String?): String {
        htmlContent ?: return ""
        return try {
            Readability4JExtended(uri, htmlContent).parse().textContent?.trim() ?: ""
        } catch (e: Exception) {
            Log.e("RLog", "Readability.parseToText '$uri' is error: ", e)
            ""
        }
    }

    fun parseToElement(htmlContent: String?, uri: String?): Element? {
        htmlContent ?: return null
        return Readability4JExtended(uri, htmlContent).parse().articleContent
    }

    private fun Readability4JExtended(uri: String?, html: String): Readability4JExtended {
        val options = ReadabilityOptions()
        val regExUtil = RegExUtilExtended()
        return Readability4JExtended(
            uri = uri ?: "",
            document = withoutParts(Jsoup.parse(html, uri ?: "")),
            options = options,
            regExUtil = regExUtil,
            preprocessor = Preprocessor(regExUtil),
            metadataParser = MetadataParser(regExUtil),
            articleGrabber = RYArticleGrabberExtended(options, regExUtil),
            postprocessor = PostprocessorExtended(),
        )
    }
}
