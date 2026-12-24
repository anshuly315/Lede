package me.ash.reader.brief.feeds.add

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import android.net.Uri
import android.telephony.TelephonyManager
import java.util.Locale
import java.util.TimeZone
import me.ash.reader.brief.ui.BriefDropdownMenu

/**
 * Lede (owner, 8 Dec): news sources by country (25 countries; India has English, Hindi, Gujarati and
 * Marathi papers), from plenaryapp/awesome-rss-feeds (CC0), packed in assets/country_feeds.json by a
 * script (see HANDOVER). Add feeds → Countries.
 */
object CountryFeeds {
    class Country(val name: String, val feeds: List<FeedCatalogue.Entry>)

    @Volatile private var cache: List<Country>? = null

    suspend fun all(context: Context): List<Country> = cache ?: withContext(Dispatchers.IO) {
        cache ?: runCatching {
            val arr = JSONObject(context.applicationContext.assets.open("country_feeds.json").bufferedReader().use { it.readText() }).getJSONArray("countries")
            List(arr.length()) { i ->
                val c = arr.getJSONObject(i)
                val f = c.getJSONArray("feeds")
                Country(c.getString("name"), List(f.length()) { k ->
                    val e = f.getJSONArray(k)
                    val host = runCatching { Uri.parse(e.getString(1)).host.orEmpty().removePrefix("www.") }.getOrDefault("")
                    FeedCatalogue.Entry(title = e.getString(0), url = e.getString(1), desc = e.optString(2).ifBlank { host }, category = FeedCatalogue.Category.World, region = c.getString("name"), language = e.optString(3)) // Lede (19 Dec): each paper's language
                })
            }.sortedBy { it.name }
        }.getOrDefault(emptyList()).also { cache = it }
    }

    /** The phone's own country, if the list has it. */
    fun mine(context: Context, list: List<Country>): String? {
        // The SIM's or network's country first (a phone set to English (United States) is often not in the US), then the time zone, then the language setting.
        val phone = runCatching { context.getSystemService(TelephonyManager::class.java) }.getOrNull()
        val zone = TimeZone.getDefault().id
        val code = phone?.simCountryIso?.takeIf { it.isNotBlank() }?.uppercase() ?: phone?.networkCountryIso?.takeIf { it.isNotBlank() }?.uppercase()
            ?: (if (zone == "Asia/Kolkata" || zone == "Asia/Calcutta") "IN" else null) ?: Locale.getDefault().country
        val name = mapOf("IN" to "India", "US" to "United States", "GB" to "United Kingdom", "AU" to "Australia", "CA" to "Canada", "DE" to "Germany",
            "FR" to "France", "ES" to "Spain", "IT" to "Italy", "JP" to "Japan", "BR" to "Brazil", "MX" to "Mexico", "IE" to "Ireland", "PK" to "Pakistan",
            "BD" to "Bangladesh", "ID" to "Indonesia", "PH" to "Philippines", "NG" to "Nigeria", "ZA" to "South Africa", "PL" to "Poland", "UA" to "Ukraine",
            "RU" to "Russia", "IR" to "Iran", "HK" to "Hong Kong", "MM" to "Myanmar")[code]
        return name?.takeIf { n -> list.any { it.name == n } }
    }
}

/** Add feeds → Countries: a country menu (the phone's own first) and its news sources. */
@Composable
fun CountriesPane(a: AddFeedsActions) {
    val context = LocalContext.current
    val all by produceState<List<CountryFeeds.Country>?>(null) { value = CountryFeeds.all(context) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf(false) }
    val list = all ?: return
    val name = chosen ?: CountryFeeds.mine(context, list) ?: list.firstOrNull { it.name == "India" }?.name ?: list.firstOrNull()?.name ?: return
    val country = list.firstOrNull { it.name == name } ?: return
    Column(Modifier.padding(top = 12.dp)) {
        Box {
            Row(
                Modifier.addTile(AddLook.r(12)).clickable { open = true }.padding(start = 14.dp, end = 8.dp).height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(country.name, style = MaterialTheme.typography.labelLarge)
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Choose a country", modifier = Modifier.size(20.dp))
            }
            BriefDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                list.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { chosen = c.name; open = false }) }
            }
        }
        Text("${country.feeds.size} news sources", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        country.feeds.forEach { e -> SourceItem(e, a, card = false) }
        Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_from_the_plenary_app_s_open), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    }
}
