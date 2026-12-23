package me.ash.reader.brief.tour

import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.layout.fillMaxHeight // Lede (adaptive UI)
import androidx.compose.foundation.verticalScroll // Lede (adaptive UI)
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.launch

/**
 * Lede: the what's-new tour (roadmap item 20; owner's pick, 28 Nov). Full-screen pages: story-style
 * bars at the top, "What's new in Lede" and Skip, a big picture of the feature (moving where it
 * helps), a kicker, a serif headline and one short paragraph; "Show me" jumps to the feature and
 * Next / Done move on. Shown once after an update per [WHATS_NEW_ID]; Settings → About → "What's new
 * in Lede" shows it again. The first-run tour is BriefTour.
 */
object LedeTour {

    enum class Art { ForYou, Briefing, Summary, Voices, Accounts, Topics, Looks, Backup, Triage, Hold }
    /** Where "Show me" goes (the Feeds page picks it up). */
    enum class Target { ForYou, Briefing, AddAccount, ColorAndStyle, HelpAndInfo } // Lede (9 Dec): What's new's Try it opens settings pages too

    data class Card(val art: Art, val kicker: String, val title: String, val text: String, val target: Target? = null)

    // Lede (owner, 8 Dec): brought up to date with what the December builds added. Change WHATS_NEW_ID with it,
    // so people who saw the last set see this one once.
    val whatsNew = listOf(
        Card(Art.Accounts, "Sync", "Your feeds, wherever they live", "Keep them on this phone, or sign in to your own server (FreshRSS, Miniflux and others) or a reader service. Settings → Refresh & accounts → Add an account."),
        Card(Art.Topics, "Add feeds", "Topics, countries, interests", "Add feeds has topic pages and feeds by country. Take the tour again in Help & info to pick from fifty interests, each a folder of feeds you can untick."),
        Card(Art.Briefing, "Front page", "Trending across your sites", "Swipe up at the end of your feeds: today’s stories, who covers them, what is trending today and this week, and Ask AI.", Target.Briefing),
        Card(Art.ForYou, "Discover", "A quieter Discover", "One line for your topics and an options sheet for edition, order and following a search as a feed. Swipe past All to open it.", Target.ForYou),
        Card(Art.Looks, "Look", "Expressive, Classic, E-ink", "Each look now carries through shapes, motion, menus and fonts. Pick one in Settings → Colour & style; ten more reading fonts are there too."),
        Card(Art.Backup, "Backup", "An online copy, and your stars", "Turn on Online copy and your phone’s Google backup keeps the newest Lede backup. Starred articles export as Markdown, CSV or JSON."),
    )

    /**
     * Lede (owner, 9 Dec): "What Lede can do": after the first-run tour (instead of What's new), and from
     * Settings → Help & info. One card per feature, each with a one-line example.
     */
    val whatLedeCanDo = listOf(
        Card(Art.Briefing, "Front page", "Today across your sites", "Swipe up at the end of your feeds: the day’s stories, who covers them and what is trending.", Target.Briefing),
        Card(Art.ForYou, "Discover", "Stories beyond your feeds", "Swipe past All: one line of topics, an edition, and any search kept as a feed.", Target.ForYou),
        Card(Art.Summary, "AI summaries and Ask AI", "Sum it up, on this phone", "Tap the sparkle on a story for a summary; hold it to pick the style. Ask AI answers from your feeds."),
        Card(Art.Triage, "Triage", "Clear a backlog, one card at a time", "Swipe right to mark a story read, left to star it, up to open it and down to skip."),
        Card(Art.Voices, "Read aloud", "Listen while you walk", "Press play on any story; pick a voice, a speed and a sleep timer."),
        Card(Art.Backup, "Offline copies and backup", "Your reading, kept safe", "Stories are saved to read offline; Back up everything moves feeds, stars and settings to a new phone."),
        Card(Art.Looks, "Looks", "Expressive, Classic, E-ink", "Change the whole app’s shapes, motion and colours in Settings → Color & style."),
        Card(Art.Hold, "Hold for more", "Most things do more when held", "Hold a story for save, share and mark read; hold a dotted word in Settings for its hidden options."),
    )

    var cards by mutableStateOf<List<Card>>(emptyList())
        private set

    /** The heading over the cards: What's new, or What Lede can do. */
    var heading by mutableStateOf("What’s new in Lede")
        private set

    /** Set by "Show me"; the Feeds page opens it and clears this. */
    var showMe by mutableStateOf<Target?>(null)

    /** Called once per launch, after the opening animation. */
    fun checkOnLaunch(context: Context) {
        val p = prefs(context)
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val fresh = info != null && info.firstInstallTime == info.lastUpdateTime
        // Lede (owner, 9 Dec): What's new is now its own page (WhatsNew.kt): every release since the last one
        // seen, five highlights with Try it, the rest behind See all. A fresh install gets the first-run tour.
        WhatsNew.checkOnLaunch(context, fresh)
    }

    /** Settings → About → What's new. */
    fun showWhatsNew() = WhatsNew.open()

    /** After the first-run tour, and Settings → Help & info → What Lede can do. */
    fun showFeatures() { heading = "What Lede can do"; cards = whatLedeCanDo }

    fun dismiss() {
        cards = emptyList()
        if (firstRunTour) {
            firstRunTour = false
            // The notification request was held back for this tour; it comes a moment after the tour has gone.
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ me.ash.reader.brief.looks.NotificationAsk.ask() }, 1500L)
        }
    }

    /**
     * Lede (owner, 24 Dec: "yes play it once after the first-run pages"): until now nothing opened Everything Lede
     * does by itself, so a new install only saw it by going to Help & info. A first start that was not a restored
     * backup now leaves a note here; once its ending has played out over Feeds the tour opens, once, with Skip on
     * every page. The note is kept on the phone, so an app closed before the tour showed still shows it next time.
     * Updates are not touched: they keep showing What's new.
     */
    var afterFirstStart by mutableStateOf(false)
        private set
    private var firstRunTour = false
    private const val DUE = "tour_after_first_start"

    /** The first start has just finished (FirstStart.finishFirstStart). */
    fun planAfterFirstStart(context: Context) {
        prefs(context).edit().putBoolean(DUE, true).apply()
        afterFirstStart = true
    }

    /** Once per launch: a tour still owed from a first start that was cut short. */
    fun loadPlan(context: Context) { if (prefs(context).getBoolean(DUE, false)) afterFirstStart = true }

    /** Feeds is showing and the first start's ending is over: the tour, this once. */
    fun playAfterFirstStart(context: Context) {
        prefs(context).edit().remove(DUE).apply()
        afterFirstStart = false
        firstRunTour = true
        showFeatures()
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("lede_tour", Context.MODE_PRIVATE)
}

private val Navy = Color(0xFF0E244D)
private val Orange = Color(0xFFF25200)
private val Amber = Color(0xFFFF931E)
private val Blue = Color(0xFF2D7FF9)

/** Draws the tour over the app while it has pages. */
@Composable
fun LedeTourHost() {
    // Lede (8 Dec, seen on the phone): not over the first-run pages (an install whose data was cleared counted as an update).
    val cards = if (me.ash.reader.brief.brand.LogoAnchor.away) emptyList() else LedeTour.cards
    AnimatedVisibility(
        visible = cards.isNotEmpty(),
        enter = fadeIn() + slideInVertically { it / 12 },
        exit = fadeOut() + slideOutVertically { it / 12 },
    ) {
        val shown = remember(cards.isNotEmpty()) { cards }
        if (shown.isEmpty()) return@AnimatedVisibility
        // Lede (owner, 23 Dec: "build the tour"): Everything Lede does is the nine-page tour now (LedeTourPages.kt).
        // The cards below are kept as they were until he has lived with the new one.
        if (shown === LedeTour.whatLedeCanDo) LedeTourPages(onShowMe = { LedeTour.showMe = it; LedeTour.dismiss() }) { LedeTour.dismiss() }
        else LedeTourCards(shown, LedeTour.heading, onShowMe = { LedeTour.showMe = it; LedeTour.dismiss() }) { LedeTour.dismiss() }
    }
}

/**
 * The cards themselves: What Lede can do (after the first-run tour, and from Help & info). Lede (owner, 9 Dec):
 * Back and Next at the bottom as in the tour, swipes both ways, tappable bars, and the system Back going to
 * the card before (closing only from the first).
 */
@Composable
fun LedeTourCards(shown: List<LedeTour.Card>, heading: String, onShowMe: (LedeTour.Target) -> Unit, onClose: () -> Unit) {
        val pager = rememberPagerState { shown.size }
        val scope = rememberCoroutineScope()
        // Back goes to the card before; from the first card it closes them.
        androidx.activity.compose.BackHandler { if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onClose() }
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val bg = if (dark) Color(0xFF0F1420) else Color.White
        val onBg = if (dark) Color(0xFFE8ECF4) else Color(0xFF1B1F27)
        val sub = if (dark) Color(0xFFAAB3C4) else Color(0xFF5B6474)
        Box(
            Modifier
                .fillMaxSize()
                .background(bg)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // Story-style bars.
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(shown.size) { i ->
                        // Lede (8 Dec motion batch): the bars fill as the card moves, following the finger
                        // (the rubber feel of TKRubberIndicator, as the tour's dots).
                        Box(
                            Modifier
                                .weight(1f)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { scope.launch { pager.animateScrollToPage(i) } } // tap a bar to go to that card
                                .padding(vertical = 10.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(onBg.copy(alpha = 0.15f))
                                .drawBehind {
                                    val p = pager.currentPage + pager.currentPageOffsetFraction
                                    val fill = if (me.ash.reader.brief.ui.style.LedeMotion.factor == 0f) (if (i <= pager.currentPage) 1f else 0f) else (p + 1f - i).coerceIn(0f, 1f)
                                    if (fill > 0f) drawRect(Orange, size = size.copy(width = size.width * fill))
                                },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(heading, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (dark) Color.White else Navy, modifier = Modifier.weight(1f))
                    if (pager.currentPage < shown.lastIndex) TextButton(onClick = onClose) { Text("Skip", color = sub) }
                    else Spacer(Modifier.height(48.dp))
                }
                HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { i ->
                    val c = shown[i]
                    // Lede (adaptive UI, phase 3): in a short window (a phone on its side, split screen) the
                    // picture sits on the left and the words scroll on the right; tall windows as before.
                    if (me.ash.reader.brief.ui.adaptive.LocalLedeWindow.current.isShort) Row(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.padding(start = 18.dp, top = 10.dp, bottom = 10.dp).weight(0.42f).fillMaxHeight().clip(RoundedCornerShape(26.dp)),
                        ) { TourArt(c.art, dark) }
                        Column(Modifier.weight(0.58f).fillMaxHeight().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 10.dp)) {
                            Text(c.kicker.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold), color = Orange)
                            Text(c.title, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), color = onBg, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                            Text(c.text, style = MaterialTheme.typography.bodyLarge, color = sub)
                        }
                    } else
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .padding(start = 18.dp, end = 18.dp, top = 10.dp)
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(26.dp)),
                        ) { TourArt(c.art, dark) }
                        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp)) {
                            Text(c.kicker.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold), color = Orange)
                            Text(c.title, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), color = onBg, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                            Text(c.text, style = MaterialTheme.typography.bodyLarge, color = sub)
                        }
                    }
                }
                // Back (tonal, left; not on the first card) and Next (right; Done on the last), as in the tour;
                // Show me between them when the card has a place to open.
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    val current = shown.getOrNull(pager.currentPage)
                    val first = pager.currentPage == 0
                    val last = pager.currentPage == shown.lastIndex
                    androidx.compose.animation.AnimatedVisibility(visible = !first, enter = fadeIn(), exit = fadeOut()) {
                        Button(
                            shape = me.ash.reader.brief.ui.ledeButtonShape(),
                            onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                            colors = ButtonDefaults.buttonColors(containerColor = onBg.copy(alpha = 0.12f), contentColor = onBg),
                        ) { Text("Back") }
                    }
                    Spacer(Modifier.weight(1f))
                    if (current?.target != null) {
                        TextButton(onClick = { onShowMe(current.target) }) {
                            Text("Show me", color = Blue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        shape = me.ash.reader.brief.ui.ledeButtonShape(),
                        onClick = { if (last) onClose() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        colors = ButtonDefaults.buttonColors(containerColor = if (dark) Color.White else Navy, contentColor = if (dark) Navy else Color.White),
                    ) { Text(if (last) "Done" else "Next") }
                }
            }
        }
}

@Composable
private fun TourArt(art: LedeTour.Art, dark: Boolean) {
    when (art) {
        LedeTour.Art.ForYou -> ForYouArt()
        LedeTour.Art.Briefing -> BriefingArt()
        LedeTour.Art.Summary -> SummaryArt()
        LedeTour.Art.Voices -> VoicesArt(dark)
        LedeTour.Art.Accounts -> AccountsArt()
        LedeTour.Art.Topics -> TopicsArt(dark)
        LedeTour.Art.Looks -> LooksArt()
        LedeTour.Art.Backup -> BackupArt(dark)
        // Lede (owner, 9 Dec): each tile its own action's icon, all from the outlined set.
        LedeTour.Art.Triage -> IconArt(androidx.compose.material.icons.Icons.Outlined.Swipe, androidx.compose.material.icons.Icons.Outlined.StarOutline to "Star", androidx.compose.material.icons.Icons.Outlined.DoneAll to "Read")
        LedeTour.Art.Hold -> IconArt(androidx.compose.material.icons.Icons.Outlined.TouchApp, androidx.compose.material.icons.Icons.Outlined.BookmarkBorder to "Save", androidx.compose.material.icons.Icons.Outlined.Share to "Share")
    }
}

/** A picture of the day: sunrise over mountains, with the For you title and credit on it. */
@Composable
private fun ForYouArt() {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8FB3E8), Color(0xFFE9B48F), Color(0xFFF0A46C))))
            val sc = Offset(w * 0.78f, h * 0.24f)
            drawCircle(Color(0xFFFFE2A8).copy(alpha = 0.45f), radius = w * 0.17f, center = sc)
            drawCircle(Color(0xFFFFE2A8), radius = w * 0.11f, center = sc)
            val far = Path().apply { moveTo(0f, h); lineTo(0f, h * 0.55f); lineTo(w * 0.27f, h * 0.30f); lineTo(w * 0.46f, h * 0.52f); lineTo(w * 0.65f, h * 0.24f); lineTo(w, h * 0.58f); lineTo(w, h); close() }
            drawPath(far, Color(0xFF2C3E60))
            val near = Path().apply { moveTo(0f, h); lineTo(0f, h * 0.76f); lineTo(w * 0.35f, h * 0.55f); lineTo(w * 0.58f, h * 0.74f); lineTo(w * 0.81f, h * 0.60f); lineTo(w, h * 0.76f); lineTo(w, h); close() }
            drawPath(near, Color(0xFF1B2A45))
            drawRect(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f)))
        }
        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(14.dp)) {
            Text("Picture of the day", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF7A2C00), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text("Discover", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), color = Color.White)
            Text("Saturday, 28 November", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
            Text("Wikimedia Commons · Photo credit · CC BY-SA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** The gesture, looping: the list reaches its end, a finger pulls up, the pill rises, Briefing slides up. */
@Composable
private fun BriefingArt() {
    val t by rememberInfiniteTransition(label = "brief").animateFloat(0f, 1f, infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart), label = "t")
    fun seg(a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
    fun ease(x: Float) = x * x * (3f - 2f * x)
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFFF6EFE6))
        // The list, scrolling to its end.
        val scroll = ease(seg(0.10f, 0.40f)) * h * 0.25f
        for (i in 0 until 9) {
            drawRoundRect(Color.White, topLeft = Offset(w * 0.06f, h * 0.05f + i * h * 0.13f - scroll), size = Size(w * 0.88f, h * 0.10f), cornerRadius = CornerRadius(14f))
        }
        // The finger.
        val fy = h * (0.85f - 0.35f * ease(seg(0.10f, 0.55f)))
        val fa = if (t < 0.10f || t > 0.62f) 0f else 1f
        drawCircle(Orange.copy(alpha = 0.3f * fa), radius = 18.dp.toPx(), center = Offset(w / 2f, fy))
        drawCircle(Orange.copy(alpha = fa), radius = 18.dp.toPx(), center = Offset(w / 2f, fy), style = Stroke(2.dp.toPx()))
        // The pill.
        val pa = ease(seg(0.38f, 0.45f)) * (1f - seg(0.58f, 0.62f))
        if (pa > 0f) {
            val pw = w * 0.50f; val ph = 30.dp.toPx()
            drawRoundRect(Navy.copy(alpha = pa), topLeft = Offset((w - pw) / 2f, h * 0.86f - ph / 2f + (1f - pa) * 30f), size = Size(pw, ph), cornerRadius = CornerRadius(ph / 2f))
        }
        // Briefing slides up.
        val up = ease(seg(0.58f, 0.72f)) * (1f - ease(seg(0.92f, 1f)))
        if (up > 0f) {
            val top = h * (1f - up)
            drawRect(Color(0xFFFBF6EF), topLeft = Offset(0f, top), size = Size(w, h))
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFD9B0), Color(0xFFFBEBD8)), startY = top, endY = top + h * 0.42f), topLeft = Offset(0f, top), size = Size(w, h * 0.42f))
            drawCircle(Color(0xFFFFB347).copy(alpha = 0.25f), radius = w * 0.14f, center = Offset(w * 0.80f, top + h * 0.14f))
            drawCircle(Color(0xFFFFB347), radius = w * 0.10f, center = Offset(w * 0.80f, top + h * 0.14f))
            drawRoundRect(Color(0xFF2B1D12), topLeft = Offset(w * 0.07f, top + h * 0.17f), size = Size(w * 0.38f, h * 0.06f), cornerRadius = CornerRadius(10f))
            drawRoundRect(Color(0xFF6B4A32).copy(alpha = 0.6f), topLeft = Offset(w * 0.07f, top + h * 0.10f), size = Size(w * 0.30f, h * 0.025f), cornerRadius = CornerRadius(8f))
            for (i in 0 until 3) drawRoundRect(Color(0xFFC9A98A), topLeft = Offset(w * (0.07f + i * 0.17f), top + h * 0.30f), size = Size(w * 0.14f, h * 0.05f), cornerRadius = CornerRadius(40f), style = Stroke(1.5f))
            for (i in 0 until 3) drawRoundRect(Color(0xFFEFE6DC), topLeft = Offset(w * 0.06f, top + h * (0.47f + i * 0.17f)), size = Size(w * 0.88f, h * 0.14f), cornerRadius = CornerRadius(16f))
        }
    }
}

/** An article with the AI box under its headline. */
@Composable
private fun SummaryArt() {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Navy, Color(0xFF2350C0))))) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(Amber.copy(alpha = 0.55f), Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.5f), radius = size.width * 0.5f, center = Offset(size.width, 0f))
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxSize().padding(18.dp)) {
            Column(Modifier.padding(16.dp)) {
                Box(Modifier.fillMaxWidth(0.8f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2B2F3A)))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.55f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF2B2F3A)))
                Spacer(Modifier.height(14.dp))
                Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFEEF2FB), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFDDE6FA)) {
                            Text("✦ AI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Navy, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                        for (f in listOf(1f, 0.9f, 0.6f)) { Spacer(Modifier.height(8.dp)); Box(Modifier.fillMaxWidth(f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFC7D3EE))) }
                        Spacer(Modifier.height(10.dp))
                        Text("Key takeaways", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Navy)
                        for (f in listOf(0.85f, 0.7f)) { Spacer(Modifier.height(6.dp)); Box(Modifier.fillMaxWidth(f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFD5DDEF))) }
                    }
                }
            }
        }
    }
}

/** The signal curves and the voices' names. */
@Composable
private fun VoicesArt(dark: Boolean) {
    val pulse by rememberInfiniteTransition(label = "v").animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "p")
    Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF2A1A10) else Color(0xFFFFF3EA))) {
        Canvas(Modifier.fillMaxSize()) {
            val o = Offset(size.width * 0.25f, size.height * 0.72f)
            drawCircle(Orange, radius = 12.dp.toPx(), center = o)
            val st = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
            arc(o, 45.dp.toPx(), Amber.copy(alpha = 0.5f + 0.5f * pulse), st)
            arc(o, 80.dp.toPx(), Orange.copy(alpha = 1f - 0.5f * pulse), st)
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 26.dp)) {
            for (n in listOf("Amy · Ryan", "Jenny · Alan", "+5 more")) {
                Text(n, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif), color = if (dark) Color(0xFFFFD2B0) else Color(0xFF7A2C00), modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }
}

private fun DrawScope.arc(o: Offset, r: Float, c: Color, st: Stroke) {
    drawArc(c, -90f, 90f, false, topLeft = Offset(o.x - r, o.y - r), size = Size(r * 2, r * 2), style = st)
}

// ---- Pictures for the December cards (8 Dec) ----

@Composable
private fun ArtTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(if (on) Color.White else Color.White.copy(alpha = 0.14f)).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = if (on) Navy else Color.White, modifier = Modifier.size(30.dp))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (on) Navy else Color.White, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Local, Self host, Service: the three places feeds can live. */
@Composable
private fun AccountsArt() {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Navy, Color(0xFF2350C0))))) {
        Canvas(Modifier.fillMaxSize()) {
            val o = Offset(size.width * 1.02f, -size.height * 0.05f)
            for (r in listOf(0.42f, 0.62f, 0.84f)) drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * r, center = o, style = Stroke(1.2.dp.toPx()))
        }
        Column(Modifier.align(Alignment.Center).padding(horizontal = 18.dp)) {
            Text("Where do your feeds live?", style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold), color = Color.White)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                ArtTile(androidx.compose.material.icons.Icons.Outlined.PhoneAndroid, "Local", true, Modifier.weight(1f))
                ArtTile(androidx.compose.material.icons.Icons.Outlined.Dns, "Self host", false, Modifier.weight(1f))
                ArtTile(androidx.compose.material.icons.Icons.Outlined.Cloud, "Service", false, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ArtPill(label: String, colour: Color, on: Boolean) {
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) Blue else Color.White).padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (on) Color.White.copy(alpha = 0.25f) else colour))
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (on) Color.White else Navy, modifier = Modifier.padding(start = 7.dp))
    }
}

/** A handful of interest pills, two of them picked. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TopicsArt(dark: Boolean) {
    Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF12203F) else Color(0xFFE8F0FF)), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.FlowRow(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            ArtPill("Technology", Blue, true); ArtPill("Science", Color(0xFF1F8A4C), false); ArtPill("Psychology", Color(0xFFD9363E), true)
            ArtPill("Finance", Color(0xFFB7791F), false); ArtPill("Food", Color(0xFFD9662B), false); ArtPill("Travel", Color(0xFF0E8FA8), false)
            ArtPill("India", Color(0xFF6D4BD8), false); ArtPill("Books", Color(0xFF5D4037), false); ArtPill("Space", Color(0xFF283593), false)
        }
    }
}

/** Three small pages side by side: round and coloured, squarer and outlined, black on white. */
@Composable
private fun LooksArt() {
    Row(Modifier.fillMaxSize().background(Color(0xFFF1F3F8)).padding(18.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        @Composable
        fun page(name: String, bg: Color, ink: Color, corner: Int, fill: Color?, edge: Color?) {
            Column(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(bg).padding(12.dp)) {
                // Lede (owner, 9 Dec): on a narrow phone (360 dp) "Expressive" was cut off: one line, a little smaller only when it has to be.
                Text(
                    name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ink, maxLines = 1, softWrap = false,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
                )
                Spacer(Modifier.height(10.dp))
                for (w in listOf(1f, 0.8f, 0.9f)) {
                    Box(
                        Modifier.fillMaxWidth(w).height(34.dp).clip(RoundedCornerShape(corner.dp)).background(fill ?: Color.Transparent)
                            .then(if (edge != null) Modifier.border(1.5.dp, edge, RoundedCornerShape(corner.dp)) else Modifier),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape((corner * 1.4f).dp)).background(ink))
            }
        }
        page("Expressive", Color(0xFFE3ECFF), Blue, 17, Color.White, null)
        page("Classic", Color.White, Navy, 8, null, Color(0xFFC3CBDB))
        page("E-ink", Color(0xFFFAFAF7), Color(0xFF111111), 2, null, Color(0xFF111111))
    }
}

/** A cloud with the backup going up, and the three formats for starred articles. */
@Composable
private fun BackupArt(dark: Boolean) {
    Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF10261A) else Color(0xFFE9F7EE)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.CloudUpload, contentDescription = null, tint = Color(0xFF1F8A4C), modifier = Modifier.size(96.dp))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                for (f in listOf("Markdown", "CSV", "JSON")) {
                    Surface(shape = RoundedCornerShape(50), color = if (dark) Color(0xFF1D3B2A) else Color.White) {
                        Text(f, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (dark) Color(0xFFBFE8CD) else Color(0xFF17663A), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }
    }
}

/** Lede (9 Dec): a plain picture for a feature card: a big icon on the brand blue, with two tiles. */
@Composable
private fun IconArt(icon: androidx.compose.ui.graphics.vector.ImageVector, left: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>, right: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>) {
    Column(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Blue, Navy))).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
        }
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ArtTile(left.first, left.second, on = true, modifier = Modifier.width(110.dp))
            ArtTile(right.first, right.second, on = false, modifier = Modifier.width(110.dp))
        }
    }
}
