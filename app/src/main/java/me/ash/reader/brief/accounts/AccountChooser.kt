package me.ash.reader.brief.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.Check
import me.ash.reader.brief.ui.selectedLook
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import coil3.compose.AsyncImagePainter
import me.ash.reader.brief.brand.LedeOrange
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.SelectedLook
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.ui.page.settings.accounts.addition.AddFeverAccountDialog
import me.ash.reader.ui.page.settings.accounts.addition.AddFreshRSSAccountDialog
import me.ash.reader.ui.page.settings.accounts.addition.AddGoogleReaderAccountDialog
import me.ash.reader.ui.page.settings.accounts.addition.AdditionViewModel
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import me.ash.reader.brief.ui.LocalSettingsSelected

/**
 * Lede (owner, 8 Dec): where the feeds are kept, as three tabs: Local (on this phone), Self host (your
 * own server) and Service (a reader service). Shown once on first run, and in Settings → Feeds & sync
 * when adding an account. Sync was taken out in November and is back with this page: the servers and
 * services listed here speak the Fever or Google Reader API, which Read You's code handles. Services
 * that need code of their own (Inoreader, Feedbin, Feedly, NewsBlur) were removed (owner, 9 Dec).
 * Mock-up: "Accounts v2" on the 8 Dec canvas.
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
)

@Composable
fun AccountChooser(
    firstRun: Boolean,
    onLocal: () -> Unit,
    onPick: (AccountChoice) -> Unit,
    onBack: (() -> Unit)? = null,
    banner: ChooserBanner? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    var bannerPx by remember { mutableIntStateOf(0) }
    Surface(color = scheme.surface, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).navigationBarsPadding()) {
            // The banner: the app's colour running into a brighter corner, with the accent line along its lower edge.
            Box(Modifier.fillMaxWidth().onSizeChanged { bannerPx = it.height }) {
                val dark = scheme.surface.luminance() < 0.5f
                val from = if (paper) (if (dark) Color(0xFF2B2B2B) else scheme.onSurface) else androidx.compose.ui.graphics.lerp(scheme.primary, Color.Black, if (dark) 0.72f else 0.62f)
                val to = if (paper) from else androidx.compose.ui.graphics.lerp(scheme.primary, Color.Black, if (dark) 0.35f else 0.08f)
                val line = if (paper) Color(0xFFF25200) else scheme.tertiary
                val title = banner?.title ?: if (paper && !dark) scheme.surface else Color.White
                // Lede (audit, 24 Dec): the clock and icons at the top stayed dark on the dark banner (seen on a first start in
                // Classic). While the banner is under them they take the heading's lightness; with the banner scrolled away,
                // and on leaving the page, the app's own setting is back. Not beside a settings list (two panes).
                if (LocalSettingsSelected.current == null) BannerStatusIcons(lightIcons = title.luminance() > 0.5f) { bannerPx == 0 || scroll.value < bannerPx / 2 }
                if (banner != null) Canvas(Modifier.matchParentSize()) { banner.draw(this) }
                else Canvas(Modifier.matchParentSize()) {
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
                // Lede (owner, 24 Dec, pick 2): outside E-ink the heading is in Lede's own font and on one line, set a line
                // lower so it sits under the sun, with the subtitle close below it and clear of the clouds. The banner
                // keeps its height (40 + 32 + 4 + 54 is the old 12 + 64 + 8 + 46), so the approved sky and wave do not move.
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = if (paper) 46.dp else 54.dp)) {
                    if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp).size(44.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = title)
                    } else Spacer(Modifier.height(12.dp))
                    Text(
                        "Where do your feeds live?",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp).let { if (paper) it.copy(fontFamily = FontFamily.Serif) else it }, // one line on most phones, so the lists below need little or no scrolling
                        color = title, modifier = Modifier.padding(top = if (paper) 12.dp else 40.dp),
                    )
                    // Lede (owner, 8 Dec 21:56): the banner is the same on all three tabs; it used to shrink on Self host and Service.
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.feeds_live_subtitle), style = MaterialTheme.typography.bodyMedium, color = title.copy(alpha = 0.88f), modifier = Modifier.padding(top = if (paper) 8.dp else 4.dp))
                }
            }
            // Lede (owner, 9 Dec, option B): no tabs. Three cards: "On this phone" first and open, then "My server"
            // and "A service", which grow in place to show their rows. Only one is open at a time.
            ChooserCards(firstRun, onLocal, onPick, opened = tab, onOpen = { tab = it })
        }
    }
}

/**
 * Lede (startup v2): a banner drawn for the first start's style instead of the app's own: its title colour and
 * its drawing. Null everywhere else, so Settings → Accounts keeps today's banner.
 */
class ChooserBanner(val title: Color, val draw: DrawScope.() -> Unit)

@Composable
private fun BannerStatusIcons(lightIcons: Boolean, overBanner: () -> Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    val over by remember { derivedStateOf(overBanner) }
    DisposableEffect(lightIcons, over) {
        var c = context
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val controller = (c as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        if (over) controller?.isAppearanceLightStatusBars = !lightIcons
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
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
    val grey = if (paper) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    // Lede (owner, 9 Dec): a service's icon comes from the service's own site (as other readers show it), not
    // DuckDuckGo; the packed logo or mark shows until it arrives and stays when the site gives none.
    val fetch = c.site
    val painter = coil3.compose.rememberAsyncImagePainter(model = me.ash.reader.brief.feeds.rememberDirectSiteIcon(fetch))
    val got = fetch != null && painter.state.collectAsState().value is AsyncImagePainter.State.Success
    val fill = when {
        got -> Color.White
        c.logo != null -> Color.Transparent
        c.drawable != null -> if (paper) scheme.onSurface else Color(c.brand)
        else -> scheme.secondaryContainer
    }
    Box(Modifier.size(44.dp).clip(shape).background(fill), contentAlignment = Alignment.Center) {
        if (fetch != null && !got) Image(painter, contentDescription = null, modifier = Modifier.size(1.dp)) // keeps the fetch going until it arrives
        when {
            got -> Image(painter, contentDescription = null, modifier = Modifier.size(32.dp), contentScale = ContentScale.Fit, colorFilter = grey)
            c.logo != null -> Image(painterResource(c.logo), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = grey)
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
    banner: ChooserBanner? = null,
    addition: AdditionViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(),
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
        banner = banner,
    )
    AddFeverAccountDialog({}, onAdded)
    AddGoogleReaderAccountDialog({}, onAdded)
    AddFreshRSSAccountDialog({}, onAdded)
}


/** How a card opens and folds: a spring in Expressive, a plain ease in Classic, at once in E-ink or with motion off. */
@Composable
private fun <T> chooserSpec(): FiniteAnimationSpec<T> {
    val f = LedeMotion.factor
    return when {
        BriefStyle.paper || LedeMotion.still || f <= 0f -> androidx.compose.animation.core.snap()
        BriefStyle.design == DesignStyle.Classic -> androidx.compose.animation.core.tween((300 * f).toInt(), easing = FastOutSlowInEasing)
        else -> androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 380f / f.coerceAtLeast(0.25f))
    }
}

/** A card that rises 16 dp and fades in, [index] × 60 ms after the page opens (once). */
@Composable
private fun Modifier.arrive(index: Int): Modifier {
    val f = LedeMotion.factor
    val instant = BriefStyle.paper || LedeMotion.still || f <= 0f
    val shown = rememberSaveable { mutableStateOf(instant) }
    val p = androidx.compose.runtime.remember { Animatable(if (shown.value) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown.value) {
            kotlinx.coroutines.delay((index * 60 * f).toLong())
            p.animateTo(1f, androidx.compose.animation.core.tween((320 * f).toInt(), easing = FastOutSlowInEasing))
            shown.value = true
        }
    }
    return this.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 16.dp.toPx() }
}

@Composable
private fun ChooserCards(firstRun: Boolean, onLocal: () -> Unit, onPick: (AccountChoice) -> Unit, opened: Int, onOpen: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val classic = !paper && BriefStyle.design == DesignStyle.Classic
    val big = RoundedCornerShape(if (paper) 4.dp else if (classic) 14.dp else 26.dp)
    val small = RoundedCornerShape(if (paper) 4.dp else if (classic) 12.dp else 22.dp)
    fun open(i: Int) { if (opened != i) { LedeHaptics.tick(); onOpen(i) } }
    BoxWithConstraints(Modifier.padding(horizontal = 20.dp)) {
        val wide = maxWidth >= 720.dp
        // 1. On this phone (recommended).
        val phoneOpen = opened == 0 || wide // on a wide window it stays open beside the other two
        val phoneCard: @Composable (Modifier) -> Unit = { outer ->
        Column(
            outer.arrive(0).fillMaxWidth()
                .then(if (phoneOpen && !paper) Modifier.shadow(10.dp, big, ambientColor = scheme.primary.copy(alpha = 0.25f), spotColor = scheme.primary.copy(alpha = 0.25f)) else Modifier)
                .clip(big)
                .then(
                    if (paper) Modifier.background(scheme.surface)
                    else Modifier.background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(scheme.primaryContainer, scheme.surface, 0.35f), scheme.secondaryContainer)))
                )
                .then(if (phoneOpen) Modifier.border(SelectedLook.Ring, if (paper) scheme.onSurface else scheme.primary, big) else Modifier.border(1.dp, if (paper) scheme.onSurface else scheme.outlineVariant.copy(alpha = 0.6f), big))
                .drawBehind {
                    if (!paper) drawCircle(Color.White.copy(alpha = 0.18f), radius = size.width * 0.32f, center = Offset(size.width * 0.98f, size.height * 0.02f))
                }
                .clickable { open(0) }
                .animateContentSize(chooserSpec())
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "RECOMMENDED",
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                        color = if (paper) scheme.surface else scheme.onTertiaryContainer,
                        modifier = Modifier.clip(RoundedCornerShape(if (paper) 2.dp else 8.dp))
                            .background(if (paper) scheme.onSurface else scheme.tertiaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                    Text(
                        "On this phone",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (phoneOpen) 24.sp else 20.sp).let { if (paper) it.copy(fontFamily = FontFamily.Serif) else it }, // pick 2: Lede's own font outside E-ink
                        color = if (paper) scheme.onSurface else scheme.onSecondaryContainer,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    if (phoneOpen) Text(
                        "Private and ready now. Add a server or a service later if you want.",
                        style = MaterialTheme.typography.bodyMedium, color = (if (paper) scheme.onSurface else if (classicNight()) scheme.onSurfaceVariant else scheme.onSecondaryContainer).copy(alpha = if (classicNight()) 1f else 0.8f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                PhoneArt(Modifier.padding(start = 12.dp).size(width = if (phoneOpen) 72.dp else 44.dp, height = if (phoneOpen) 96.dp else 58.dp))
            }
            if (phoneOpen) {
                Spacer(Modifier.height(12.dp))
                Tick("No sign-in, nothing leaves your phone")
                Tick("Discover, Saved, Add feeds and AI all work")
                Tick("A backup file moves it to a new phone")
                Button(shape = me.ash.reader.brief.ui.ledeButtonShape(), onClick = onLocal, modifier = Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp)) { Text(if (firstRun) "Continue" else "Add a local account") } // pick 2: reading starts two pages later, so "Continue"
            }
        }

        }
        val label: @Composable () -> Unit = {
        Text(
            "ALREADY USE A READER?",
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = scheme.onSurfaceVariant,
            modifier = Modifier.arrive(1).padding(start = 6.dp, top = 22.dp, bottom = 10.dp),
        )
        }
        val readers = listOf(
            Triple(1, "My server", "FreshRSS, Miniflux, Tiny Tiny RSS, CommaFeed, FeedFerret, Fusion"), // pick 2: every name, on two lines
            Triple(2, "A service", "BazQux, The Old Reader, CommaFeed"),
        )
        val reader: @Composable (Triple<Int, String, String>, Modifier) -> Unit = { (i, title, line), outer ->
            val on = opened == i
            Column(
                outer.arrive(i + 1).padding(bottom = 10.dp).fillMaxWidth().clip(small)
                    .background(if (paper) scheme.surface else scheme.surfaceContainer)
                    .selectedLook(on, small, hairline = true)
                    .animateContentSize(chooserSpec()),
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable { open(if (on) 0 else i) }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(if (paper) 4.dp else 12.dp)).background(if (paper) scheme.surfaceContainerHighest else if (on) scheme.primary else scheme.secondaryContainer), contentAlignment = Alignment.Center) { // Lede (seen on the emulator): primary when open, or the tile vanishes into the selected fill
                        Icon(if (i == 1) Icons.Outlined.Dns else Icons.Outlined.Cloud, contentDescription = null, tint = if (paper) scheme.onSurface else if (on) scheme.onPrimary else scheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = SelectedLook.weight(on), color = SelectedLook.content(on))
                        Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    val turn by androidx.compose.animation.core.animateFloatAsState(if (on) 90f else 0f, chooserSpec(), label = "chevron")
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = turn })
                }
                if (on) {
                    Column(
                        Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(if (paper) 2.dp else 16.dp))
                            .background(scheme.surface)
                            .then(if (paper) Modifier.border(1.dp, scheme.onSurface.copy(alpha = 0.5f), RoundedCornerShape(2.dp)) else Modifier)
                            .padding(vertical = 4.dp),
                    ) {
                        val list = if (i == 1) selfHosted else services
                        list.forEachIndexed { k, c ->
                            if (k > 0) HorizontalDivider(Modifier.padding(start = 70.dp, end = 12.dp), color = scheme.outlineVariant.copy(alpha = 0.6f))
                            val later = c.api == AccountApi.Later
                            Row(
                                Modifier.fillMaxWidth().then(if (later) Modifier else Modifier.clickable { onPick(c) }).padding(horizontal = 12.dp, vertical = 6.dp).heightIn(min = 44.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChoiceIcon(c)
                                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = if (later) scheme.onSurfaceVariant else scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(c.how, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (later) Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_later), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
                                    modifier = Modifier.clip(RoundedCornerShape(9.dp)).border(1.dp, scheme.outlineVariant, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
                                else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_lede_checks_your_login_before_it), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }
        }
        // Lede (owner, 9 Dec, wide screens): from 720 dp the three cards sit side by side, the recommended phone
        // card wider; My server and A service grow downwards in their own columns. Phones as before.
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            phoneCard(Modifier.weight(1.25f))
            Column(Modifier.weight(2f)) {
                label()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    readers.forEach { reader(it, Modifier.weight(1f)) }
                }
            }
        } else Column {
            phoneCard(Modifier)
            label()
            readers.forEach { reader(it, Modifier) }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Tick(text: String) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(if (paper) scheme.onSurface else scheme.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = if (paper) scheme.surface else scheme.onPrimary, modifier = Modifier.size(15.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (paper) scheme.onSurface else if (classicNight()) scheme.onSurface else scheme.onSecondaryContainer, modifier = Modifier.padding(start = 10.dp))
    }
}

/**
 * Lede (owner, 14 Dec: "make it plainer"): Classic at night drew the card's lines in orange on dark blue.
 * There the description and the ticked lines are off-white; the title keeps its colour. Day is unchanged.
 */
@Composable
private fun classicNight(): Boolean {
    val s = MaterialTheme.colorScheme.surface
    return !BriefStyle.paper && BriefStyle.design == DesignStyle.Classic && s.red + s.green + s.blue < 1.5f
}

/** A small drawn phone: a rounded outline tilted -6°, three feed rows (a coloured line and a grey bar), a soft shadow. */
@Composable
private fun PhoneArt(modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val paper = BriefStyle.paper
    val ink = if (paper) scheme.onSurface else androidx.compose.ui.graphics.lerp(scheme.onSecondaryContainer, Color(0xFF14213D), 0.4f)
    val lines = if (paper) listOf(scheme.onSurface, scheme.onSurface.copy(alpha = 0.6f), scheme.onSurface.copy(alpha = 0.35f))
        else listOf(scheme.primary, LedeOrange, scheme.tertiary)
    val bar = (if (paper) scheme.onSurface else scheme.onSurfaceVariant).copy(alpha = 0.35f)
    Canvas(modifier.graphicsLayer { rotationZ = -6f }) {
        val w = size.width; val h = size.height
        val r = CornerRadius(w * 0.18f)
        if (!paper) drawRoundRect(Color.Black.copy(alpha = 0.12f), topLeft = Offset(w * 0.06f, h * 0.05f), size = size, cornerRadius = r)
        drawRoundRect(if (paper) scheme.surface else Color.White, cornerRadius = r)
        drawRoundRect(ink, cornerRadius = r, style = Stroke(w * 0.05f))
        val left = w * 0.18f; val right = w * 0.82f
        for (k in 0 until 3) {
            val y = h * (0.24f + k * 0.22f)
            drawLine(lines[k], Offset(left, y - h * 0.04f), Offset(left, y + h * 0.06f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
            drawLine(bar, Offset(left + w * 0.12f, y - h * 0.01f), Offset(right, y - h * 0.01f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            drawLine(bar.copy(alpha = bar.alpha * 0.6f), Offset(left + w * 0.12f, y + h * 0.05f), Offset(right - w * 0.18f, y + h * 0.05f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        }
        drawLine(ink.copy(alpha = 0.5f), Offset(w * 0.4f, h * 0.92f), Offset(w * 0.6f, h * 0.92f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
    }
}
