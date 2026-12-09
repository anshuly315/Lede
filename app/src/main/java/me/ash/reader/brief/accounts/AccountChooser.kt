package me.ash.reader.brief.accounts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/**
 * Lede (owner, 8 Dec): where the feeds are kept, as three tabs: Local (on this phone), Self host (your
 * own server) and Service (a reader service). Shown once on first run, and in Settings → Feeds & sync
 * when adding an account. Sync was taken out in November and is back with this page: the servers and
 * services listed here speak the Fever or Google Reader API, which Read You's code handles. Those
 * marked "Later" need code of their own. Mock-up: "Accounts v2" on the 8 Dec canvas.
 */
enum class AccountApi { FreshRss, GoogleReader, Fever, Later }

class AccountChoice(
    val name: String,
    val how: String,
    val api: AccountApi,
    /** The address filled in for you (services), or empty. */
    val server: String = "",
    /** What to type as the address, shown under the box. */
    val hint: String = "",
    /** The site whose own icon is fetched when the app packs none (BazQux, The Old Reader), or null. */
    val site: String? = null,
    /** A one-colour mark packed with the app, drawn white on [brand]. */
    val drawable: Int? = null,
    val brand: Long = 0,
    /** The project's own app icon, packed with the app (res/drawable-nodpi/logo_*.webp; sources in assets/licenses/ServiceLogos.txt). */
    val logo: Int? = null,
    val icon: ImageVector = Icons.Outlined.Dns,
    /** Lede (9 Dec): the grey example in the empty address box, this row's own instead of FreshRSS's demo server. */
    val example: String = "",
)

/** What the add-account dialogs start with, set by the row that opened them. */
object AccountPreset {
    var name by mutableStateOf("")
    var server by mutableStateOf("")
    var hint by mutableStateOf("")
    var example by mutableStateOf("")

    fun set(c: AccountChoice?) { name = c?.name.orEmpty(); server = c?.server.orEmpty(); hint = c?.hint.orEmpty(); example = c?.example.orEmpty() }

    /** The grey example in the empty address box: the service's own address, the row's example, or [fallback]. */
    fun placeholder(fallback: String): String = server.ifBlank { example.ifBlank { fallback } }
}

internal val selfHosted = listOf(
    AccountChoice("FreshRSS", "Google Reader API", AccountApi.FreshRss, hint = "Your FreshRSS address ending in /api/greader.php, and its API password", drawable = R.drawable.ic_freshrss, brand = 0xFF0062BE),
    AccountChoice("Miniflux", "Google Reader API", AccountApi.GoogleReader, hint = "Your Miniflux address (turn on Google Reader in its Settings → Integrations)", logo = R.drawable.logo_miniflux, example = "https://miniflux.example.com/"),
    AccountChoice("Tiny Tiny RSS", "With its Fever plugin", AccountApi.Fever, hint = "Your address ending in /plugins.local/fever/ (or /plugins/fever/)", logo = R.drawable.logo_ttrss, example = "https://example.com/tt-rss/plugins.local/fever/"),
    AccountChoice("CommaFeed", "Google Reader API", AccountApi.GoogleReader, hint = "The Google Reader address shown in CommaFeed's settings", logo = R.drawable.logo_commafeed, example = "https://commafeed.example.com/"),
    AccountChoice("FeedFerret", "Google Reader API", AccountApi.GoogleReader, hint = "The Google Reader address shown in FeedFerret's settings", logo = R.drawable.logo_feedferret, example = "https://feedferret.example.com/"),
    AccountChoice("Fusion", "Fever", AccountApi.Fever, hint = "Your Fusion address with its Fever path, and the Fever user name and password set on the server", logo = R.drawable.logo_fusion, example = "https://fusion.example.com/fever/"),
    AccountChoice("Other server: Fever", "Yarr and anything else that speaks Fever", AccountApi.Fever, drawable = R.drawable.ic_fever, brand = 0xFFD9363E, icon = Icons.Outlined.Thermostat, example = "https://example.com/fever/"),
    AccountChoice("Other server: Google Reader", "Any compatible server", AccountApi.GoogleReader, icon = Icons.Outlined.Key, example = "https://example.com/greader/"),
)

internal val services = listOf(
    AccountChoice("BazQux", "Your \"Mobile login\" name and password", AccountApi.GoogleReader, server = "https://www.bazqux.com/", site = "bazqux.com", icon = Icons.Outlined.Cloud),
    AccountChoice("The Old Reader", "E-mail and password", AccountApi.GoogleReader, server = "https://theoldreader.com/", site = "theoldreader.com", icon = Icons.Outlined.Cloud),
    AccountChoice("CommaFeed", "commafeed.com account", AccountApi.GoogleReader, hint = "The Google Reader address shown in CommaFeed's settings", logo = R.drawable.logo_commafeed, site = "commafeed.com", icon = Icons.Outlined.Cloud, example = "https://www.commafeed.com/"),
    AccountChoice("Inoreader", "Needs its own code", AccountApi.Later, drawable = R.drawable.ic_inoreader, brand = 0xFF1875F3, site = "inoreader.com", icon = Icons.Outlined.Cloud),
    AccountChoice("Feedbin", "Needs its own code", AccountApi.Later, logo = R.drawable.logo_feedbin, site = "feedbin.com", icon = Icons.Outlined.Cloud),
    AccountChoice("Feedly", "Needs its own code", AccountApi.Later, drawable = R.drawable.ic_feedly, brand = 0xFF2BB24C, site = "feedly.com", icon = Icons.Outlined.Cloud),
    AccountChoice("NewsBlur", "Needs its own code", AccountApi.Later, logo = R.drawable.logo_newsblur, site = "newsblur.com", icon = Icons.Outlined.Cloud),
)

@Composable
fun AccountChooser(
    firstRun: Boolean,
    onLocal: () -> Unit,
    onPick: (AccountChoice) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val corner = if (paper) 4.dp else if (classic) 10.dp else 22.dp
    val boxFill = if (paper || classic) Color.Transparent else scheme.surfaceContainer
    val boxEdge = if (paper) scheme.onSurface.copy(alpha = 0.55f) else if (classic) scheme.outlineVariant else Color.Transparent
    Surface(color = scheme.surface, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            // The banner: the app's colour running into a brighter corner, with the accent line along its lower edge.
            Box(Modifier.fillMaxWidth()) {
                val dark = scheme.surface.luminance() < 0.5f
                val from = if (paper) (if (dark) Color(0xFF2B2B2B) else scheme.onSurface) else androidx.compose.ui.graphics.lerp(scheme.primary, Color.Black, if (dark) 0.72f else 0.62f)
                val to = if (paper) from else androidx.compose.ui.graphics.lerp(scheme.primary, Color.Black, if (dark) 0.35f else 0.08f)
                val line = if (paper) Color(0xFFF25200) else scheme.tertiary
                val title = if (paper && !dark) scheme.surface else Color.White
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width; val h = size.height
                    val y0 = h * 0.95f; val y1 = h * 0.76f
                    val edge = Path().apply { moveTo(0f, y0); cubicTo(w * 0.30f, y0 - (y0 - y1) * 0.10f, w * 0.55f, y0 - (y0 - y1) * 0.75f, w, y1) }
                    val above = Path().apply { addPath(edge); lineTo(w, 0f); lineTo(0f, 0f); close() }
                    clipPath(above) {
                        drawRect(Brush.linearGradient(listOf(from, to), start = Offset(0f, 0f), end = Offset(w, h)))
                        if (!paper) for (r in listOf(0.42f, 0.62f, 0.84f)) {
                            drawCircle(Color.White.copy(alpha = 0.035f), radius = w * r, center = Offset(w * 1.02f, -h * 0.05f))
                            drawCircle(Color.White.copy(alpha = 0.10f), radius = w * r, center = Offset(w * 1.02f, -h * 0.05f), style = Stroke(1.2.dp.toPx()))
                        }
                    }
                    if (!paper && !dark) drawPath(edge, Color.White.copy(alpha = 0.85f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(edge, line, style = Stroke((if (paper) 3 else 5).dp.toPx(), cap = StrokeCap.Round))
                }
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 46.dp)) {
                    if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp).size(44.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = title)
                    } else Spacer(Modifier.height(12.dp))
                    Text(
                        "Where do your feeds live?",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp), // one line on most phones, so the lists below need little or no scrolling
                        color = title, modifier = Modifier.padding(top = 12.dp),
                    )
                    // Lede (owner, 8 Dec 21:56): the banner is the same on all three tabs; it used to shrink on Self host and Service.
                    Text("Lede reads your feeds wherever they are kept.", style = MaterialTheme.typography.bodyMedium, color = title.copy(alpha = 0.88f), modifier = Modifier.padding(top = 8.dp))
                }
            }
            // The three tabs.
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(if (paper) 4.dp else if (classic) 8.dp else 18.dp))
                    .background(boxFill).border(1.dp, if (paper || classic) boxEdge else scheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(if (paper) 4.dp else if (classic) 8.dp else 18.dp)).padding(4.dp),
            ) {
                listOf(Triple("Local", Icons.Outlined.PhoneAndroid, 0), Triple("Self host", Icons.Outlined.Dns, 1), Triple("Service", Icons.Outlined.Cloud, 2)).forEach { (label, icon, i) ->
                    val on = tab == i
                    Column(
                        Modifier.weight(1f).heightIn(min = 60.dp).clip(RoundedCornerShape(if (paper) 2.dp else if (classic) 6.dp else 14.dp))
                            .background(if (on) scheme.primary else Color.Transparent).clickable { tab = i }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(icon, contentDescription = null, tint = if (on) scheme.onPrimary else scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = if (on) scheme.onPrimary else scheme.onSurface, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
            val box = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(corner)).background(boxFill)
                .then(if (boxEdge != Color.Transparent) Modifier.border(1.dp, boxEdge, RoundedCornerShape(corner)) else Modifier)
            when (tab) {
                0 -> Column(box.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tile(Icons.Outlined.PhoneAndroid, scheme.primary, scheme.onPrimary)
                        Text("Keep it on this phone", style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f).padding(start = 12.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Benefit(Icons.Outlined.Lock, "No sign-in. Nothing leaves your phone.")
                    Benefit(Icons.Outlined.AutoAwesome, "Everything works: Discover, Saved, Add feeds, the AI.")
                    Benefit(Icons.Outlined.Backup, "Move to another phone with a backup file.")
                    Button(onClick = onLocal, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(52.dp)) { Text(if (firstRun) "Start reading" else "Add a local account") }
                }
                else -> Column(box.padding(vertical = 6.dp)) {
                    val list = if (tab == 1) selfHosted else services
                    // The same heading the Local card has, so the three tabs read as one page.
                    Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tile(if (tab == 1) Icons.Outlined.Dns else Icons.Outlined.Cloud, scheme.primary, scheme.onPrimary)
                        Text(if (tab == 1) "Use your own server" else "Use a reader service", style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f).padding(start = 12.dp))
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = scheme.outlineVariant.copy(alpha = 0.6f))
                    list.forEachIndexed { i, c ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 72.dp, end = 14.dp), color = scheme.outlineVariant.copy(alpha = 0.6f))
                        val later = c.api == AccountApi.Later
                        Row(
                            Modifier.fillMaxWidth().then(if (later) Modifier else Modifier.clickable { onPick(c) }).padding(horizontal = 14.dp, vertical = 6.dp).heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChoiceIcon(c)
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium, color = if (later) scheme.onSurfaceVariant else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(c.how, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (later) Text("Later", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
                                modifier = Modifier.clip(RoundedCornerShape(9.dp)).border(1.dp, scheme.outlineVariant, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
                            else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Text(
                when (tab) {
                    0 -> "You can add a server or a service later in Settings → Feeds & sync."
                    1 -> "Lede asks for the server's address and your login, and checks them before it starts."
                    else -> "The services marked Later each need code of their own; they are not available yet."
                },
                style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, bg: Color, fg: Color) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(if (BriefStyle.paper) 4.dp else 14.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Benefit(icon: ImageVector, text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(if (BriefStyle.paper) 4.dp else 10.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
    }
}

/**
 * A row's icon: for a service, its own site's icon fetched when the tab opens (Lede, 9 Dec); otherwise, and
 * until it arrives, the project's own app icon packed with the app, a packed one-colour mark in white on the
 * service's colour, or a plain server or cloud mark. Grey in E-ink.
 */
@Composable
private fun ChoiceIcon(c: AccountChoice) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val shape = RoundedCornerShape(if (paper) 4.dp else 12.dp)
    val grey = if (paper) androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }) else null
    // Lede (owner, 9 Dec): a service's icon comes from the service's own site (as other readers show it), not
    // DuckDuckGo; the packed logo or mark shows until it arrives and stays when the site gives none.
    val fetch = c.site
    val painter = coil3.compose.rememberAsyncImagePainter(model = me.ash.reader.brief.feeds.rememberDirectSiteIcon(fetch))
    val got = fetch != null && painter.state.collectAsState().value is coil3.compose.AsyncImagePainter.State.Success
    val fill = when {
        got -> Color.White
        c.logo != null -> Color.Transparent
        c.drawable != null -> if (paper) scheme.onSurface else Color(c.brand)
        else -> scheme.secondaryContainer
    }
    Box(Modifier.size(44.dp).clip(shape).background(fill), contentAlignment = Alignment.Center) {
        if (fetch != null && !got) androidx.compose.foundation.Image(painter, contentDescription = null, modifier = Modifier.size(1.dp)) // keeps the fetch going until it arrives
        when {
            got -> androidx.compose.foundation.Image(painter, contentDescription = null, modifier = Modifier.size(32.dp), contentScale = ContentScale.Fit, colorFilter = grey)
            c.logo != null -> androidx.compose.foundation.Image(painterResource(c.logo), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = grey)
            c.drawable != null -> Icon(painterResource(c.drawable), contentDescription = null, tint = if (paper) scheme.surface else Color.White, modifier = Modifier.size(24.dp))
            else -> Icon(c.icon, contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * The chooser together with the sign-in boxes it opens. [onAdded] gets the new account's number once
 * the server has accepted the login and the first sync is done.
 */
@Composable
fun AccountChooserHost(
    firstRun: Boolean,
    onLocal: () -> Unit,
    onAdded: (Int) -> Unit,
    onBack: (() -> Unit)? = null,
    addition: me.ash.reader.ui.page.settings.accounts.addition.AdditionViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(),
) {
    AccountChooser(
        firstRun = firstRun,
        onLocal = onLocal,
        onPick = { c ->
            AccountPreset.set(c)
            when (c.api) {
                AccountApi.FreshRss -> addition.showAddFreshRSSAccountDialog()
                AccountApi.GoogleReader -> addition.showAddGoogleReaderAccountDialog()
                AccountApi.Fever -> addition.showAddFeverAccountDialog()
                AccountApi.Later -> Unit
            }
        },
        onBack = onBack,
    )
    me.ash.reader.ui.page.settings.accounts.addition.AddFeverAccountDialog({}, onAdded)
    me.ash.reader.ui.page.settings.accounts.addition.AddGoogleReaderAccountDialog({}, onAdded)
    me.ash.reader.ui.page.settings.accounts.addition.AddFreshRSSAccountDialog({}, onAdded)
}
