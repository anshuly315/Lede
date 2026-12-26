package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.ui.plainMessage
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import me.ash.reader.brief.app.goesOn
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.brief.foryou.GoogleNews
import me.ash.reader.brief.foryou.TopicFolder
import me.ash.reader.brief.foryou.TopicFolders
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import me.ash.reader.brief.backup.ledePrefs
import android.telephony.TelephonyManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import java.text.SimpleDateFormat
import java.util.TimeZone
import me.ash.reader.brief.discover.OwnServices
import me.ash.reader.brief.discover.YouTubeSearch
import me.ash.reader.brief.net.LedeHttp
import me.ash.reader.brief.ui.InWindowAlertDialog
import me.ash.reader.brief.ui.LedeFilterChip
import me.ash.reader.domain.service.RssService
import me.ash.reader.infrastructure.rss.RssHelper

/**
 * Lede (owner, 19 Dec): Add feeds → Places & languages, one tab in place of Countries.
 *
 * Pick one or more places and one or more languages; below them:
 *  - Google News for each place + language pair Google really has (checked 19 Dec by each feed's own
 *    `<language>` tag; Google quietly answers other pairs with another edition, so those are not offered),
 *  - papers from the country list (awesome-rss-feeds, CC0), each labelled with its language,
 *  - sites in Lede's catalogue in the non-English languages picked,
 *  - "News about…": a topic searched in Google News for every pair, followed as feeds or made a topic folder,
 *  - shortcuts to the YouTube and Podcasts tabs set to the place.
 * No database change: every feed is an ordinary feed address; the picks live in prefs "lede_places".
 */
object Places {
    enum class Region(val label: String) {
        SouthAsia("South Asia"), EastAsia("East Asia"), SoutheastAsia("Southeast Asia"), MiddleEast("Middle East"),
        Europe("Europe"), NorthAmerica("North America"), SouthAmerica("South America"), Africa("Africa"), Oceania("Oceania"),
    }

    /** A Google News edition: [lang] is the plain language code; [ceidLang] and [hl] are what Google wants. */
    data class Edition(val place: String, val lang: String, val ceidLang: String, val hl: String) {
        private val q get() = "hl=$hl&gl=$place&ceid=$place:$ceidLang"
        fun top() = "https://news.google.com/rss?$q"
        fun section(s: GoogleNews.Section) = if (s.id.isEmpty()) top() else "https://news.google.com/rss/headlines/section/topic/${s.id}?$q"
        fun search(query: String) = "https://news.google.com/rss/search?q=" + URLEncoder.encode(query, "UTF-8") + "&$q"
    }

    /** Pairs Google really has (19 Dec 2026: the feed's own language tag and headlines checked; Kannada, Urdu, Sri Lanka, Nepal and others fall back to another edition, so they are left out). "place:ceidLang:hl". */
    private val EDITIONS = """
        IN:en:en-IN IN:hi:hi IN:bn:bn IN:mr:mr IN:ta:ta IN:te:te IN:ml:ml IN:gu:gu IN:pa:pa
        US:en:en-US US:es-419:es-419 GB:en:en-GB AU:en:en-AU CA:en:en-CA CA:fr:fr-CA IE:en:en-IE NZ:en:en-NZ
        JP:ja:ja KR:ko:ko CN:zh-Hans:zh-CN TW:zh-Hant:zh-TW HK:zh-Hant:zh-HK SG:en:en-SG MY:en:en-MY MY:ms:ms
        ID:id:id ID:en:en-ID PH:en:en-PH TH:th:th VN:vi:vi PK:en:en-PK BD:bn:bn
        AE:ar:ar SA:ar:ar EG:ar:ar LB:ar:ar IL:he:he IL:en:en-IL TR:tr:tr
        FR:fr:fr DE:de:de ES:es:es IT:it:it PT:pt-150:pt-PT NL:nl:nl BE:fr:fr BE:nl:nl AT:de:de CH:de:de CH:fr:fr-CH
        SE:sv:sv NO:no:no PL:pl:pl UA:uk:uk UA:ru:ru RU:ru:ru CZ:cs:cs GR:el:el RO:ro:ro HU:hu:hu
        BR:pt-419:pt-BR MX:es-419:es-419 AR:es-419:es-419 CO:es-419:es-419 CL:es-419:es-419 PE:es-419:es-419
        NG:en:en-NG ZA:en:en-ZA KE:en:en-KE GH:en:en-GH ET:en:en-ET TZ:en:en-TZ UG:en:en-UG ZW:en:en-ZW MA:fr:fr SN:fr:fr
    """.trim().split(Regex("\\s+")).map { it.split(':') }.map { (p, c, h) -> Edition(p, base(c), c, h) }

    /** The plain language of a code ("es-419" → "es", "zh-Hant" → "zh", "pt-150" → "pt"). */
    fun base(code: String) = code.substringBefore('-').lowercase(Locale.ROOT)

    private val REGION: Map<String, Region> = buildMap {
        "IN PK BD".split(' ').forEach { put(it, Region.SouthAsia) }
        "JP KR CN TW HK".split(' ').forEach { put(it, Region.EastAsia) }
        "SG MY ID PH TH VN MM".split(' ').forEach { put(it, Region.SoutheastAsia) }
        "AE SA EG LB IL TR IR".split(' ').forEach { put(it, Region.MiddleEast) }
        "GB IE FR DE ES IT PT NL BE AT CH SE NO PL CZ GR RO HU UA RU".split(' ').forEach { put(it, Region.Europe) }
        "US CA MX".split(' ').forEach { put(it, Region.NorthAmerica) }
        "BR AR CO CL PE".split(' ').forEach { put(it, Region.SouthAmerica) }
        "NG ZA KE GH ET TZ UG ZW MA SN".split(' ').forEach { put(it, Region.Africa) }
        "AU NZ".split(' ').forEach { put(it, Region.Oceania) }
    }

    /** Country codes of the papers list (its names are in English). */
    val PAPERS = mapOf(
        "Australia" to "AU", "Bangladesh" to "BD", "Brazil" to "BR", "Canada" to "CA", "Germany" to "DE", "Spain" to "ES", "France" to "FR",
        "United Kingdom" to "GB", "Hong Kong" to "HK", "Indonesia" to "ID", "Ireland" to "IE", "India" to "IN", "Iran" to "IR", "Italy" to "IT",
        "Japan" to "JP", "Myanmar" to "MM", "Mexico" to "MX", "Nigeria" to "NG", "Philippines" to "PH", "Pakistan" to "PK", "Poland" to "PL",
        "Russia" to "RU", "Ukraine" to "UA", "United States" to "US", "South Africa" to "ZA",
    )

    val places: List<String> = REGION.keys.sortedBy { name(it) }

    fun region(code: String) = REGION[code]
    fun name(code: String): String = when (code) {
        "GB" -> "United Kingdom"; "US" -> "United States"; "HK" -> "Hong Kong"
        else -> Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }
    }
    /** The flag emoji of a country code. */
    fun flag(code: String): String = code.uppercase(Locale.ROOT).map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")

    fun editions(place: String): List<Edition> = EDITIONS.filter { it.place == place }
    fun edition(place: String, lang: String): Edition? = EDITIONS.firstOrNull { it.place == place && it.lang == lang }

    /** A language's own name ("हिन्दी", "Español"); its English name is [english]. */
    fun native(code: String): String {
        val l = Locale.forLanguageTag(code)
        return l.getDisplayLanguage(l).replaceFirstChar { it.titlecase(l) }.ifBlank { code }
    }
    fun english(code: String): String = Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH).ifBlank { code }
    fun label(code: String): String = if (code == "en") "English" else native(code)

    val POPULAR = listOf("en", "hi", "bn", "mr", "ta", "te", "ml", "gu", "pa", "kn", "ur", "es", "fr", "de", "ja", "zh", "ar", "pt")

    /** Every language Lede can find something in: Google News, the papers and the catalogue. */
    fun languages(papers: List<CountryFeeds.Country>, catalogue: List<FeedCatalogue.Entry>): List<String> =
        (POPULAR + EDITIONS.map { it.lang } + papers.flatMap { c -> c.feeds.map { it.language } } + catalogue.map { base(it.language) })
            .filter { it.length in 2..3 }.distinct()

    // ---- picks ----
    private fun prefs(c: Context) = c.applicationContext.ledePrefs("lede_places")
    private fun list(c: Context, key: String) = prefs(c).getString(key, null)?.split(',')?.filter { it.isNotBlank() }

    fun pickedPlaces(c: Context): List<String> = list(c, "places") ?: listOf(phonePlace(c))
    fun pickedLangs(c: Context): List<String> = list(c, "langs") ?: pickedPlaces(c).first().let { p ->
        if (p == "IN") listOf("en", "hi") else (listOf("en") + editions(p).map { it.lang }).distinct().take(2)
    }
    /** The languages picked in Places & languages, or null if none were ever picked (step 7: podcasts' default). */
    fun savedLangs(c: Context): List<String>? = list(c, "langs")
    fun recentPlaces(c: Context) = list(c, "recent_places").orEmpty()
    fun recentLangs(c: Context) = list(c, "recent_langs").orEmpty()

    fun save(c: Context, places: List<String>, langs: List<String>) {
        val rp = (places + recentPlaces(c)).distinct().take(6)
        val rl = (langs + recentLangs(c)).distinct().take(6)
        prefs(c).edit().putString("places", places.joinToString(",")).putString("langs", langs.joinToString(","))
            .putString("recent_places", rp.joinToString(",")).putString("recent_langs", rl.joinToString(",")).apply()
    }

    private fun phonePlace(c: Context): String {
        val phone = runCatching { c.getSystemService(TelephonyManager::class.java) }.getOrNull()
        val zone = TimeZone.getDefault().id
        val code = phone?.simCountryIso?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT)
            ?: phone?.networkCountryIso?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT)
            ?: (if (zone == "Asia/Kolkata" || zone == "Asia/Calcutta") "IN" else null) ?: Locale.getDefault().country
        return code.takeIf { it in REGION } ?: "IN"
    }

    // ---- feeds ----
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Deps {
        fun rssService(): RssService
        fun rssHelper(): RssHelper
    }
    private fun deps(c: Context) = EntryPointAccessors.fromApplication(c.applicationContext, Deps::class.java)

    /**
     * Follows each of [feeds] (address to name) under its own name, into [groupId] or, with [newFolder], a
     * new folder of that name (a topic folder when [topic] is given). Returns a short message for a toast.
     */
    suspend fun follow(c: Context, feeds: List<Pair<String, String>>, groupId: String?, newFolder: String? = null, topic: Pair<List<String>, List<String>>? = null): String =
        withContext(Dispatchers.IO) {
            val service = deps(c).rssService().get()
            val helper = deps(c).rssHelper()
            var group = groupId
            var done = 0
            var problem: String? = null
            feeds.forEach { (url, name) ->
                runCatching {
                    if (service.isFeedExist(url)) return@runCatching
                    val found = helper.searchFeed(url)
                    if (service.isFeedExist(found.feedLink)) return@runCatching
                    if (group == null && newFolder != null) group = service.addGroup(null, newFolder).also { id ->
                        if (topic != null) TopicFolders.add(c, TopicFolder(id, newFolder, topic.first, topic.second))
                    }
                    service.subscribe(
                        searchedFeed = found.feed.apply { title = name },
                        feedLink = found.feedLink,
                        groupId = group ?: error("Make a folder first"),
                        isNotification = false,
                        isFullContent = false,
                        isBrowser = false,
                    )
                    done++
                }.onFailure { problem = it.plainMessage("No answer") }
            }
            when {
                done == 0 && problem != null -> "Couldn't follow: $problem"
                done == 0 -> "Already following"
                newFolder != null -> "Made the folder \"$newFolder\" with $done feed" + (if (done == 1) "" else "s")
                else -> "Followed $done feed" + if (done == 1) "" else "s"
            }
        }

    data class Story(val title: String, val source: String, val time: Long)

    /** The newest stories of a Google News feed, read on the phone, for the preview. */
    suspend fun stories(url: String): List<Story> = withContext(Dispatchers.IO) {
        val con = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 20_000
            setRequestProperty("User-Agent", LedeHttp.PAGE)
        }
        val body = con.inputStream.bufferedReader().use { it.readText() }
        fun clean(s: String) = s.replace("<![CDATA[", "").replace("]]>", "").replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">").trim()
        Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL).findAll(body).mapNotNull { m ->
            val it = m.groupValues[1]
            val source = Regex("<source[^>]*>(.*?)</source>", RegexOption.DOT_MATCHES_ALL).find(it)?.groupValues?.get(1)?.let(::clean).orEmpty()
            val title = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL).find(it)?.groupValues?.get(1)?.let(::clean)
                ?.removeSuffix(" - $source")?.takeIf { t -> t.isNotBlank() } ?: return@mapNotNull null
            val time = Regex("<pubDate>(.*?)</pubDate>").find(it)?.groupValues?.get(1)?.let { d ->
                runCatching { SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.ENGLISH).parse(d)?.time }.getOrNull()
            } ?: 0L
            Story(title, source, time)
        }.toList()
    }

    fun ago(time: Long): String {
        if (time <= 0) return ""
        val m = (System.currentTimeMillis() - time) / 60_000
        return when { m < 60 -> "${m.coerceAtLeast(1)}m"; m < 48 * 60 -> "${m / 60}h"; else -> "${m / 1440}d" }
    }
}

private val sections = listOf(
    GoogleNews.Section.Top, GoogleNews.Section.Nation, GoogleNews.Section.World, GoogleNews.Section.Business, GoogleNews.Section.Technology,
    GoogleNews.Section.Science, GoogleNews.Section.Health, GoogleNews.Section.Entertainment, GoogleNews.Section.Sports,
)

/** Add feeds → Places & languages. [openTab] opens another tab of Add feeds (4: Podcasts, 2: YouTube). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacesPane(a: AddFeedsActions, openTab: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val followed = LocalFollowed.current
    val papers by produceState<List<CountryFeeds.Country>?>(null) { value = CountryFeeds.all(context) }
    val catalogue = remember { FeedCatalogue.all(context) }
    val places = remember { mutableStateListOf<String>().apply { addAll(Places.pickedPlaces(context)) } }
    val langs = remember { mutableStateListOf<String>().apply { addAll(Places.pickedLangs(context)) } }
    fun keep() = Places.save(context, places.toList(), langs.toList())
    var sheet by remember { mutableStateOf<Int?>(null) } // 0 places, 1 languages
    var section by remember { mutableStateOf(GoogleNews.Section.Top) }
    val picked = remember { mutableStateListOf<Pair<String, String>>() } // url to name, for "Add selected"
    var folderFor by remember { mutableStateOf<Pair<List<Pair<String, String>>, Pair<List<String>, List<String>>?>?>(null) }
    var showAllPapers by remember { mutableStateOf(false) }
    val many = places.size > 1 // one place: an Add button on each; several places: tick boxes and "Add selected"
    fun toast(s: String) = me.ash.reader.brief.motion.ledeToast(context, s)
    // Lede (audit, 26 Dec, F93): following goes on when Add feeds is left at once; in the page's scope some of the
    // papers picked were followed and the rest were not, without a word.
    val app = context.applicationContext
    fun followNow(feeds: List<Pair<String, String>>) = context.goesOn { Places.follow(app, feeds, a.groupId ?: a.groups.firstOrNull()?.id) }
    fun isFollowed(url: String) = FollowKey.isFollowed(url, followed)
    fun toggle(url: String, name: String) { val p = url to name; if (p in picked) picked.remove(p) else picked.add(p) }

    Column(Modifier.padding(top = 12.dp)) {
        // ---- the two rows of picks ----
        Label("Places")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            places.forEach { p ->
                PickChip(Places.flag(p) + "  " + Places.name(p), canRemove = places.size > 1) { places.remove(p); keep() }
            }
            AddChip("Place") { sheet = 0 }
        }
        Label("Languages")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            langs.forEach { l ->
                PickChip(if (l == "en") "English" else Places.native(l) + " · " + Places.english(l), canRemove = langs.size > 1) { langs.remove(l); keep() }
            }
            AddChip("Language") { sheet = 1 }
        }

        // ---- Google News ----
        val pairs = places.flatMap { p -> langs.mapNotNull { l -> Places.edition(p, l) } }
        Heading("News · Google News", if (pairs.isEmpty()) "" else "${pairs.size} edition" + if (pairs.size == 1) "" else "s")
        if (pairs.isEmpty()) {
            Note(
                "Google News has no " + langs.joinToString(" or ") { Places.english(it) } + " edition for " + places.joinToString(" or ") { Places.name(it) } + ". " +
                    "Papers and sites in these languages are below, and \"News about…\" can still search." ,
            )
            val other = places.flatMap { Places.editions(it) }.map { it.lang }.distinct().filter { it !in langs }
            if (other.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                other.take(3).forEach { l -> OutlinedButton(onClick = { langs.add(l); keep() }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_show) + Places.label(l)) } }
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sections.forEach { s ->
                    LedeFilterChip(selected = section == s, onClick = { section = s }, label = { Text(if (s == GoogleNews.Section.Nation) "National" else s.label) })
                }
            }
            fun nameOf(e: Places.Edition) = (if (section == GoogleNews.Section.Nation) "National" else section.label) + " · " + Places.name(e.place) + " · " + Places.label(e.lang)
            if (!many) {
                pairs.forEach { e ->
                    val url = e.section(section)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp).addTile(AddLook.r(12)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(nameOf(e), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_google_news_about_30_newest_stories), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FollowButton(isFollowed(url)) { followNow(listOf(url to nameOf(e))) }
                    }
                }
                val missing = langs.filter { l -> Places.edition(places.first(), l) == null }
                if (missing.isNotEmpty()) Text(
                    "Google has no " + missing.joinToString(" or ") { Places.english(it) } + " edition for " + Places.name(places.first()) + ".",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                // A small table: which place + language pairs Google has; tick the ones to add.
                Column(Modifier.padding(top = 8.dp).fillMaxWidth().addTile(AddLook.r(12)).padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(92.dp))
                        langs.forEach { l -> Text(Places.label(l), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
                    }
                    places.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Places.flag(p) + " " + Places.name(p), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(92.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            langs.forEach { l ->
                                val e = Places.edition(p, l)
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    if (e == null) Text("—", color = MaterialTheme.colorScheme.outline)
                                    else {
                                        val url = e.section(section)
                                        if (isFollowed(url)) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                                        else Checkbox(checked = picked.any { it.first == url }, onCheckedChange = { toggle(url, nameOf(e)) })
                                    }
                                }
                            }
                        }
                    }
                }
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_means_google_has_no_such_edition), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }

        // ---- papers ----
        val list = papers
        if (list != null) {
            val mine = list.filter { Places.PAPERS[it.name] in places }
            val all = mine.flatMap { c -> c.feeds.map { c.name to it } }
            val shown = if (showAllPapers) all else all.filter { it.second.language in langs }
            if (all.isNotEmpty()) {
                Heading("Papers", all.groupingBy { it.second.language }.eachCount().entries.joinToString(" · ") { Places.label(it.key) + " " + it.value })
                shown.forEach { (country, e0) ->
                    val e = e0.copy(desc = listOfNotNull(Places.label(e0.language), country.takeIf { mine.size > 1 }, e0.desc.takeIf { it.isNotBlank() }).joinToString(" · "))
                    if (!many) SourceItem(e, a, card = false) else PickRow(e.title, e.desc, isFollowed(e.url), picked.any { it.first == e.url }) { toggle(e.url, e.title) }
                }
                val hidden = all.size - shown.size
                if (hidden > 0 || showAllPapers) TextButton(onClick = { showAllPapers = !showAllPapers }) {
                    Text(if (showAllPapers) "Only " + langs.joinToString(" and ") { Places.label(it) } else "$hidden more in other languages")
                }
            } else if (places.isNotEmpty()) {
                Heading("Papers", "")
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede_s_list_has_no_papers) + places.joinToString(" or ") { Places.name(it) } + " yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ---- sites in the catalogue, in the languages picked (English would be the whole list) ----
        val sites = remember(langs.toList()) { catalogue.filter { e -> e.language.isNotBlank() && Places.base(e.language) != "en" && Places.base(e.language) in langs }.take(20) }
        if (sites.isNotEmpty()) {
            Heading("Sites in Lede's list", sites.size.toString())
            sites.forEach { e ->
                if (!many) SourceItem(e, a, card = false) else PickRow(e.title, Places.label(Places.base(e.language)) + " · " + e.shortUrl, isFollowed(e.url), picked.any { it.first == e.url }) { toggle(e.url, e.title) }
            }
        }

        // ---- languages Google News lacks here: the web, through the owner's SearXNG (step 2) ----
        val lacking = langs.filter { l -> places.none { p -> Places.edition(p, l) != null } }
        if (lacking.isNotEmpty() && OwnServices.searchReady) {
            lacking.forEach { l -> WebSitesFor(l, places.toList(), a) }
        }

        // ---- picked several: add them, or make a folder of them ----
        if (picked.isNotEmpty()) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { val todo = picked.toList(); picked.clear(); followNow(todo) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Add ${picked.size} selected") }
                OutlinedButton(onClick = { folderFor = picked.toList() to null }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_folder)) }
            }
        }

        // ---- News about… ----
        NewsAbout(pairs, langs.toList(), onFollow = { feeds -> followNow(feeds) }, onFolder = { feeds, words -> folderFor = feeds to words })

        // ---- the other tabs, set to this place ----
        if (places.size == 1) {
            val p = places.first()
            Heading("Also for " + Places.name(p), "")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LedeFilterChip(selected = false, onClick = { YouTubeSearch.setCountry(p); openTab(2) }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_youtube_in) + Places.name(p)) })
                LedeFilterChip(selected = false, onClick = { PodcastDirectory.countryOverride = p; openTab(4) }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_podcasts_in) + Places.name(p)) })
            }
        }
        Text(
            "Papers from the Plenary app's open list. Google News pairs were checked on 19 Dec; Google has no edition for the others.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp),
        )
    }

    sheet?.let { which ->
        PickSheet(
            which = which,
            places = places.toList(), langs = langs.toList(),
            allLangs = Places.languages(papers.orEmpty(), catalogue),
            papers = papers.orEmpty(), catalogue = catalogue,
            onDone = { pl, la -> places.clear(); places.addAll(pl); langs.clear(); langs.addAll(la); keep(); picked.clear(); sheet = null },
            onDismiss = { sheet = null },
        )
    }

    folderFor?.let { (feeds, words) ->
        var name by remember(feeds) { mutableStateOf(words?.first?.joinToString(", ")?.take(40) ?: places.joinToString(" & ") { Places.name(it) } + " news") }
        InWindowAlertDialog(
            onDismissRequest = { folderFor = null },
            title = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_folder)) },
            text = {
                Column {
                    Text("${feeds.size} feed" + (if (feeds.size == 1) "" else "s") + " go into a new folder on the Feeds page.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_folder_name)) }, singleLine = true, modifier = Modifier.padding(top = 10.dp))
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val n = name.trim(); folderFor = null; picked.clear()
                    context.goesOn { Places.follow(app, feeds, null, newFolder = n, topic = words) }
                }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_folder)) }
            },
            dismissButton = { TextButton(onClick = { folderFor = null }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) } },
        )
    }
}

/** "News about…": a topic searched in Google News for each pair; AI only suggests words in the other languages. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewsAbout(
    pairs: List<Places.Edition>,
    langs: List<String>,
    onFollow: (List<Pair<String, String>>) -> Unit,
    onFolder: (List<Pair<String, String>>, Pair<List<String>, List<String>>) -> Unit,
) {
    val context = LocalContext.current
    var text by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") } // Lede (audit, 24 Dec, LIFE-02): kept when Android closes the app in the background
    val leaveOut = remember { mutableStateListOf<String>() }
    var outText by remember { mutableStateOf("") }
    var addingOut by remember { mutableStateOf(false) }
    val words = text.split(',').map { it.trim() }.filter { it.isNotBlank() }
    val query = TopicFolders.query(words, leaveOut.toList())
    var stories by remember { mutableStateOf<List<Places.Story>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    val suggestions = remember { mutableStateListOf<Pair<String, String>>() } // language to word

    Heading("News about…", if (stories != null && words.isNotEmpty()) "${stories!!.size} stories" else "")
    OutlinedTextField(
        value = text, onValueChange = { text = it },
        placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_a_place_topic_or_name_e)) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = if (text.isNotEmpty()) ({ IconButton(onClick = { text = "" }) { Icon(Icons.Outlined.Close, "Clear") } }) else null,
        singleLine = true, shape = AddLook.r(14), modifier = Modifier.fillMaxWidth(),
    )
    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_commas_between_words_stories_with_any), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))

    // The local AI suggests the words in the other languages picked; they're added only when tapped.
    val others = langs.filter { it != "en" }
    LaunchedEffect(words, others) {
        suggestions.clear()
        if (words.isEmpty() || others.isEmpty()) return@LaunchedEffect
        delay(900)
        val ai = me.ash.reader.brief.ai.summarizerOf(context)
        if (!ai.canGenerate()) return@LaunchedEffect
        others.take(2).forEach { l ->
            val answer = withTimeoutOrNull<String?>(25_000) {
                ai.answer(
                    "You translate news search words. Reply with only the translated words, separated by commas, nothing else.",
                    "Translate into ${Places.english(l)}: " + words.joinToString(", "),
                ).lastOrNull()
            }
            answer?.lineSequence()?.firstOrNull { it.isNotBlank() }?.split(',', '،', '、')?.map { it.trim().trim('"', '.') }
                ?.filter { it.isNotBlank() && it.length < 40 && words.none { w -> w.equals(it, ignoreCase = true) } }
                ?.take(3)?.forEach { suggestions.add(l to it) }
        }
    }
    if (suggestions.isNotEmpty()) {
        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_also_in) + suggestions.map { Places.label(it.first) }.distinct().joinToString(", ") + ":", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterVertically))
            suggestions.toList().forEach { (l, w) ->
                AddChip(w) { text = (words + w).joinToString(", "); suggestions.remove(l to w) }
            }
        }
    }

    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        leaveOut.toList().forEach { w -> PickChip("Leave out: $w", canRemove = true) { leaveOut.remove(w) } }
        if (addingOut) {
            OutlinedTextField(
                value = outText, onValueChange = { outText = it }, singleLine = true, placeholder = { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_a_word_to_leave_out)) },
                trailingIcon = { TextButton(onClick = { outText.trim().takeIf { it.isNotBlank() }?.let { leaveOut.add(it) }; outText = ""; addingOut = false }) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add)) } },
                modifier = Modifier.fillMaxWidth(),
            )
        } else AddChip("Leave out") { addingOut = true }
    }

    if (words.isEmpty()) return
    if (pairs.isEmpty()) {
        Note("Pick a language Google News has for this place to search it.")
        return
    }
    val urls = pairs.take(4).map { it to it.search(query) }
    LaunchedEffect(query, pairs, retry) {
        loading = true; failed = false; stories = null
        delay(600)
        val got = urls.map { (_, u) -> runCatching { Places.stories(u) }.getOrNull() }
        failed = got.all { it == null }
        stories = got.filterNotNull().flatten().distinctBy { it.title }.sortedByDescending { it.time }
        loading = false
    }
    when {
        loading -> repeat(3) {
            Column(Modifier.padding(top = 6.dp).fillMaxWidth().addTile(AddLook.r(12)).padding(12.dp)) {
                Box(Modifier.fillMaxWidth(0.8f).height(10.dp).clip(AddLook.r(4)).background(MaterialTheme.colorScheme.surfaceVariant))
                Box(Modifier.padding(top = 6.dp).fillMaxWidth(0.45f).height(8.dp).clip(AddLook.r(4)).background(MaterialTheme.colorScheme.surfaceVariant))
            }
        }
        failed -> Row(Modifier.padding(top = 6.dp).fillMaxWidth().addTile(AddLook.r(12)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_google_news_didn_t_answer), style = MaterialTheme.typography.bodyMedium)
                Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_check_the_connection_and_try_again), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { retry++ }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_retry)) }
        }
        stories.isNullOrEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_stories_yet_for_these_words), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        else -> stories!!.take(6).forEach { s ->
            Column(Modifier.padding(top = 6.dp).fillMaxWidth().addTile(AddLook.r(12)).padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(s.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOf(s.source, Places.ago(s.time)).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    val title = words.joinToString(", ")
    val feeds = urls.map { (e, u) -> u to (title + if (urls.size > 1) " · " + Places.name(e.place) + " · " + Places.label(e.lang) else "") }
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onFollow(feeds) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(if (feeds.size == 1) "Follow as a feed" else "Follow as ${feeds.size} feeds") }
        OutlinedButton(onClick = { onFolder(feeds, words to leaveOut.toList()) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_folder)) }
    }
}

/** The ＋ Place / ＋ Language sheet: search, recent, popular, regions; tick several. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PickSheet(
    which: Int,
    places: List<String>, langs: List<String>, allLangs: List<String>,
    papers: List<CountryFeeds.Country>, catalogue: List<FeedCatalogue.Entry>,
    onDone: (List<String>, List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf(which) }
    var query by remember(tab) { mutableStateOf("") }
    var region by remember { mutableStateOf<Places.Region?>(null) }
    val pl = remember { mutableStateListOf<String>().apply { addAll(places) } }
    val la = remember { mutableStateListOf<String>().apply { addAll(langs) } }
    val paperCount = remember(papers) { papers.associate { (Places.PAPERS[it.name] ?: "") to it.feeds.size } }
    val siteCount = remember(catalogue) { catalogue.groupingBy { Places.base(it.language) }.eachCount() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().clip(AddLook.r(12)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(3.dp)) {
                listOf("Places", "Languages").forEachIndexed { i, t ->
                    Box(
                        Modifier.weight(1f).clip(AddLook.r(10)).background(if (tab == i) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { tab = i }.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(t, style = MaterialTheme.typography.labelLarge, color = if (tab == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true, shape = AddLook.r(12),
                placeholder = { Text(if (tab == 0) "Search a country" else "Search a language, in any script") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
            val q = query.trim().lowercase(Locale.ROOT)
            LazyColumn(Modifier.heightIn(max = 460.dp).padding(top = 6.dp)) {
                if (tab == 0) {
                    if (q.isEmpty()) {
                        val recent = Places.recentPlaces(context)
                        if (recent.isNotEmpty()) item { Label("Recent"); ChipLine(recent.map { Places.flag(it) + " " + Places.name(it) }, recent.map { it in pl }) { i -> recent[i].let { if (it in pl) pl.remove(it) else pl.add(it) } } }
                        item {
                            Label("Regions")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Places.Region.entries.forEach { r -> LedeFilterChip(selected = region == r, onClick = { region = if (region == r) null else r }, label = { Text(r.label) }) }
                            }
                        }
                    }
                    val shown = Places.places.filter { p ->
                        (q.isEmpty() || Places.name(p).lowercase(Locale.ROOT).contains(q) || p.lowercase(Locale.ROOT) == q) && (region == null || q.isNotEmpty() || Places.region(p) == region)
                    }
                    Places.Region.entries.forEach { r ->
                        val inR = shown.filter { Places.region(it) == r }
                        if (inR.isNotEmpty()) {
                            item { Label(r.label) }
                            items(inR) { p ->
                                val eds = Places.editions(p).map { Places.label(it.lang) }.distinct()
                                val papersLine = paperCount[p]?.let { "$it papers" } ?: "No papers yet"
                                val newsLine = if (eds.isEmpty()) "no Google News" else "News in " + if (eds.size > 3) "${eds.size} languages" else eds.joinToString(", ")
                                SheetRow(Places.flag(p), Places.name(p), "$papersLine · $newsLine", p in pl) { if (p in pl) pl.remove(p) else pl.add(p) }
                            }
                        }
                    }
                } else {
                    fun matches(l: String) = q.isEmpty() || Places.native(l).lowercase().contains(q) || Places.english(l).lowercase(Locale.ROOT).contains(q) || l == q
                    fun line(l: String): String {
                        val where = Places.places.filter { p -> Places.edition(p, l) != null }
                        val news = when { where.isEmpty() -> "No Google News"; where.size > 3 -> "Google News in ${where.size} places"; else -> "Google News in " + where.joinToString(", ") { Places.name(it) } }
                        val sites = siteCount[l]?.let { " · $it site" + if (it == 1) "" else "s" }.orEmpty()
                        return "$l · $news$sites"
                    }
                    fun row(l: String) = SheetRowData(Places.native(l).take(2), if (l == "en") "English" else Places.native(l) + " · " + Places.english(l), line(l))
                    val recent = Places.recentLangs(context).filter { matches(it) }
                    val popular = Places.POPULAR.filter { matches(it) && it !in recent }
                    val rest = allLangs.filter { matches(it) && it !in recent && it !in popular }.sortedBy { Places.english(it) }
                    listOf("Recent" to recent, "Popular" to popular, "More" to rest).forEach { (title, ls) ->
                        if (ls.isNotEmpty()) {
                            item { Label(title) }
                            items(ls, key = { "$title$it" }) { l -> val d = row(l); SheetRow(d.mark, d.name, d.line, l in la) { if (l in la) la.remove(l) else la.add(l) } }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_cancel)) }
                Button(
                    enabled = pl.isNotEmpty() && la.isNotEmpty(),
                    onClick = { onDone(pl.toList(), la.toList()) }, shape = me.ash.reader.brief.ui.ledeButtonShape(),
                ) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_done_2) + if (tab == 0) "${pl.size} place" + (if (pl.size == 1) "" else "s") else "${la.size} language" + if (la.size == 1) "" else "s") }
            }
        }
    }
}

private data class SheetRowData(val mark: String, val name: String, val line: String)

@Composable
private fun SheetRow(mark: String, name: String, line: String, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(mark, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(36.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Checkbox(checked = on, onCheckedChange = { onClick() })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipLine(labels: List<String>, on: List<Boolean>, onClick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { i, t -> LedeFilterChip(selected = on[i], onClick = { onClick(i) }, label = { Text(t) }) }
    }
}

@Composable
private fun PickRow(title: String, desc: String, followed: Boolean, on: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = !followed, onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (followed) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp).padding(start = 16.dp))
        else Checkbox(checked = on, onCheckedChange = { onClick() })
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (followed) "Following · $desc" else desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FollowButton(followed: Boolean, onFollow: () -> Unit) {
    if (followed) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_following), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    else OutlinedButton(onClick = onFollow, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_add)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickChip(text: String, canRemove: Boolean, onRemove: () -> Unit) {
    InputChip(
        selected = true, onClick = { if (canRemove) onRemove() },
        label = { Text(text, maxLines = 1) },
        trailingIcon = if (canRemove) ({ Icon(Icons.Outlined.Close, "Remove", Modifier.size(16.dp)) }) else null,
    )
}

@Composable
private fun AddChip(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(AddLook.r(8)).clickable(onClick = onClick).addTile(AddLook.r(8)).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun Label(text: String) =
    Text(text.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))

@Composable
private fun Heading(text: String, side: String) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        if (side.isNotBlank()) Text(side, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Note(text: String) =
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth().clip(AddLook.r(12)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
    )


/** Lede (owner, 19 Dec, step 2): news sites in [lang] found on the web by the owner's SearXNG, each checked for a feed. */
@Composable
private fun WebSitesFor(lang: String, places: List<String>, a: AddFeedsActions) {
    val context = LocalContext.current
    var asked by remember(lang) { mutableStateOf(false) }
    var found by remember(lang) { mutableStateOf<List<FeedCatalogue.Entry>?>(null) }
    var problem by remember(lang) { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    Heading("Web · " + Places.label(lang), "your SearXNG")
    if (!asked) {
        OutlinedButton(onClick = { asked = true }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_search_the_web_for) + Places.english(lang) + " news sites") }
        return
    }
    LaunchedEffect(lang, retry) {
        found = null; problem = null
        runCatching {
            val q = Places.english(lang) + " news " + places.joinToString(" ") { Places.name(it) }
            feedsOnSites(context, OwnServices.search(q, language = lang))
        }.onSuccess { found = it }.onFailure { problem = it.plainMessage("No answer"); found = emptyList() }
    }
    val list = found
    val why = problem
    when {
        list == null -> LoadingRows()
        why != null -> SourceProblem("Your SearXNG", why) { retry++ }
        list.isEmpty() -> Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_no_sites_with_feeds_found), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> list.forEach { SourceItem(it, a, card = false) }
    }
}
