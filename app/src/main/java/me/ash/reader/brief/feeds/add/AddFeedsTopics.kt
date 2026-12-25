package me.ash.reader.brief.feeds.add

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import me.ash.reader.brief.motion.popIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.ash.reader.R
import me.ash.reader.brief.feeds.add.FeedCatalogue.Category
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import me.ash.reader.brief.ui.LedeText
import me.ash.reader.brief.ui.adaptive.LedeColumns

/*
 * Lede (owner's picks, 5 Dec: "AF11" and button style "1a"): the source buttons under the search box,
 * the topic boxes with Fluent 3D icons (owner, 6 Dec),
 * and All topics, where the tiles of the start page are chosen.
 */

/** One icon per topic. */
internal fun topicIconName(c: Category): String = when (c) {
    Category.World -> "earth"
    Category.Local -> "location"
    Category.Politics -> "gavel"
    Category.Opinion -> "comment"
    Category.Money -> "savings"
    Category.Startups -> "rocket"
    Category.Crypto -> "currency_dollar_rupee"
    Category.Marketing -> "megaphone"
    Category.Tech -> "laptop"
    Category.Ai -> "bot"
    Category.Programming -> "code"
    Category.Security -> "shield"
    Category.Medicine -> "stethoscope"
    Category.Health -> "heart_pulse"
    Category.Science -> "beaker"
    Category.Space -> "weather_moon"
    Category.Planet -> "earth_leaf"
    Category.Focus -> "brain"
    Category.Books -> "book_open"
    Category.Arts -> "color"
    Category.Museums -> "building_bank"
    Category.Photography -> "camera"
    Category.Music -> "music_note_2"
    Category.Movies -> "movies_and_tv"
    Category.Gaming -> "games"
    Category.Comics -> "image_multiple"
    Category.Humor -> "emoji_laugh"
    Category.Food -> "food"
    Category.Travel -> "airplane"
    Category.Outdoors -> "tree_deciduous"
    Category.Fitness -> "dumbbell"
    Category.Fashion -> "clothes_hanger"
    Category.Home -> "home"
    Category.Sport -> "sport_soccer"
    Category.LongReads -> "library"
    Category.Uplifting -> "weather_sunny"
    Category.Languages -> "translate"
}

/** The shorter name where a tile has little room. */
@Composable
internal fun tileName(c: Category): String = stringResource(
    when (c) {
        Category.Focus -> R.string.cat_pill_focus
        Category.Arts -> R.string.cat_pill_arts
        Category.Languages -> R.string.cat_pill_languages
        else -> c.title
    }
)

/** The start page's tiles when none are chosen and the order is "Popular". */
internal val DEFAULT_TILES = listOf(
    Category.Health, Category.Money, Category.Tech, Category.Focus, Category.Science, Category.Planet,
    Category.Books, Category.Arts, Category.Sport, Category.Food, Category.Museums, Category.LongReads,
)

internal const val TILE_COUNT = 10 // Lede (owner, 8 Dec): five rows of two (was twelve)


/**
 * Lede (owner, 8 Dec): More topics: ten tiles, two across and five down, each just its icon and name
 * (no feed counts or "following"; the owner asked for them off). Drawn by the look in use (see [AddLook]).
 */
@Composable
internal fun TopicGrid(topics: List<Category>, followed: (Category) -> Boolean, columns: Int? = null, onOpen: (Category) -> Unit) {
    LedeColumns(phone = 2, minTile = 200.dp, max = 4) { fit -> // Lede (adaptive UI, phase 3): two across on a phone, more on wider windows
    val cols = columns ?: fit // Lede (adaptive UI): the two-column start page asks for three
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        topics.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    Row(
                        Modifier.weight(1f).height(52.dp).topicTint(c).clickable { onOpen(c) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(painterResource(TopicEmoji.of(c)), null, Modifier.size(26.dp), colorFilter = if (AddLook.paper) GreyPhoto else null)
                        Text(tileName(c), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = if (topicColoured) topicInk(c) else Color.Unspecified, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    } // Lede (adaptive UI): LedeColumns
}

/** E-ink shows pictures and icons in greys, like the rest of that look. */
internal val GreyPhoto = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * Lede (owner, 19 Dec, after Folo's coloured Discover categories; picked the colour fade over a soft tint):
 * each More topics tile is filled with its topic's own colour, fading from lighter on the left to full on the
 * right, with the name in white; Lede's 3D symbols stay as they are. Slightly darker at night. Classic gets
 * flat colour (no fade); E-ink stays ink on paper with no colour.
 */
internal fun topicColour(c: Category): Color = when (c) {
    Category.World, Category.Local -> Color(0xFF42A5F5)
    Category.Politics, Category.Opinion -> Color(0xFF78909C)
    Category.Money, Category.Startups, Category.Crypto, Category.Marketing -> Color(0xFF43A047)
    Category.Tech, Category.Programming, Category.Security -> Color(0xFF42A5F5)
    Category.Ai -> Color(0xFF5C6BC0)
    Category.Medicine, Category.Health, Category.Fitness -> Color(0xFFEC407A)
    Category.Science -> Color(0xFF26A69A)
    Category.Space -> Color(0xFF5C6BC0)
    Category.Planet, Category.Outdoors -> Color(0xFF66BB6A)
    Category.Focus -> Color(0xFF7E57C2)
    Category.Books, Category.LongReads, Category.Languages -> Color(0xFF3F8BB7)
    Category.Arts, Category.Museums, Category.Photography, Category.Comics -> Color(0xFFFF7043)
    Category.Music, Category.Movies, Category.Gaming, Category.Humor -> Color(0xFFAB47BC)
    Category.Food -> Color(0xFFEF5350)
    Category.Travel -> Color(0xFF29B6F6)
    Category.Fashion, Category.Home -> Color(0xFFA1887F)
    Category.Sport -> Color(0xFFFFA726)
    Category.Uplifting -> Color(0xFFFFCA28)
}

/** Whether More topics tiles are drawn in colour (not in E-ink). Their text is then white. */
internal val topicColoured get() = !AddLook.paper

@Composable
internal fun Modifier.topicTint(c: Category): Modifier {
    if (AddLook.paper) return addTile(AddLook.r(14))
    // Lede (owner, 21 Dec, design round 4): soft tints. A faint wash of the topic's colour over the page colour, with
    // the name in a readable shade of it; on AMOLED the tile stays black with a thin line in the colour.
    val s = MaterialTheme.colorScheme.surface
    val base = topicColour(c)
    val shape = AddLook.r(14)
    if (s == Color.Black) return clip(shape).border(1.dp, androidx.compose.ui.graphics.lerp(base, Color.Black, 0.45f), shape)
    val night = s.red + s.green + s.blue < 1.5f
    val wash = androidx.compose.ui.graphics.lerp(base, s, if (night) 0.76f else 0.82f)
    return clip(shape).then(
        if (AddLook.classic) Modifier.background(wash)
        else Modifier.background(Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.lerp(wash, s, 0.35f), wash)))
    )
}

/** The name's colour on a soft-tint tile: a deep shade of the topic's colour by day, a light one at night. */
@Composable
internal fun topicInk(c: Category): Color {
    val s = MaterialTheme.colorScheme.surface
    val night = s.red + s.green + s.blue < 1.5f
    return if (night) androidx.compose.ui.graphics.lerp(topicColour(c), Color.White, 0.62f) else androidx.compose.ui.graphics.lerp(topicColour(c), Color.Black, 0.55f)
}

/** A photo tile of Explore topics: no icon, the name over a dark foot. */
@Composable
internal fun ExploreTile(c: Category, title: String, sub: String, modifier: Modifier = Modifier.width(124.dp), onClick: () -> Unit) { // Lede (adaptive UI): width from the caller in a grid
    val photo = TopicPhotos.of(c)
    Box(modifier.height(152.dp).clip(AddLook.r(12)).background(Color(0xFF2E3A4E)).clickable(onClick = onClick)) {
        if (photo != null) Image(painterResource(photo), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), colorFilter = if (AddLook.paper) GreyPhoto else null)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private class SourceButton(val label: String, val icon: String, val colour: Color)

/** In the order of the pages behind them (1 Describe, then one per kind of source). */
private val sourceButtons = listOf(
    SourceButton("Describe", "sparkle", Color(0xFF7A4DD8)),
    SourceButton("YouTube", "brand_youtube", Color(0xFFE62117)),
    // Lede (owner, 24 Dec): the Reddit tab is Communities (Lemmy, Hacker News, Mastodon tags, Stack Exchange; Reddit
    // itself opens in a browser tab from there). The icon is Fluent's "people community", like its neighbours.
    SourceButton("Communities", "people_community", Color(0xFF5B6CFF)),
    SourceButton("Podcasts", "mic", Color(0xFF8E3CC8)),
    SourceButton("Letters", "news", Color(0xFFE8730C)),
    // Lede (owner, 8 Dec): Bluesky, Medium and Mastodon buttons are gone (a pasted link still works);
    // Telegram is new, after NewsBlur's Add site sheet.
    SourceButton("Telegram", "comment", Color(0xFF229ED9)),
    SourceButton("Web page", "earth", Color(0xFF1E8E6E)),
    SourceButton("Places", "location", Color(0xFF2E7D32)), // Lede (owner, 8 Dec): news sources by country; 19 Dec: Places & languages
    // Lede (owner, 8 Dec, later): Popular, Trending and Google News moved to Discover → Follow.
)

/**
 * One-colour buttons; the one pressed takes its own colour. Pressing it again goes back to the topics.
 * Lede (owner, 8 Dec 22:45): two rows of four, so all eight show without sliding the row; only the icon
 * shows, and the name appears under it on the chosen one. Every tile keeps the same height, so nothing
 * below moves when one is chosen.
 */
@Composable
fun SourceButtons(selected: Int, onPick: (Int) -> Unit) {
    // Lede (owner, 9 Dec): each button on its own tile, like the topic tiles (same fill, corners and 8 dp gaps).
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sourceButtons.chunked(4).forEachIndexed { rowAt, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { at, b ->
                    val i = rowAt * 4 + at
                    val on = selected == i + 1
                    Column(
                        // The chosen button by look: a soft tint of its colour in Expressive, an outline in Classic, an ink outline (no colour) in E-ink.
                        Modifier.weight(1f).popIn(i).height(44.dp) // owner, 8 Dec 23:18: a little smaller. Lede (9 Dec): tiles pop up one by one (PopMenu)
                            .then(when {
                                !on -> Modifier.addTile(AddLook.r(14))
                                AddLook.paper -> Modifier.addTile(AddLook.r(14)).border(2.dp, MaterialTheme.colorScheme.onSurface, AddLook.r(14))
                                AddLook.classic -> Modifier.addTile(AddLook.r(14)).border(1.5.dp, b.colour, AddLook.r(14))
                                else -> Modifier.clip(AddLook.r(14)).background(b.colour.copy(alpha = 0.16f))
                            })
                            .selectable(on, role = Role.Tab) { onPick(if (on) 0 else i + 1) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(addIcon(b.icon), contentDescription = b.label.takeUnless { on }, tint = if (AddLook.paper) MaterialTheme.colorScheme.onSurface else if (on) b.colour else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(if (on) 17.dp else 20.dp))
                        // Lede (owner, 26 Dec, mock-up): "Communities" touched the tile's edges on a narrow phone.
                        if (on) Text(
                            b.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = LedeText.Floor, lineHeight = 13.sp), color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 4.dp),
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = LedeText.Floor, stepSize = 0.25.sp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** All topics, grouped by section; "Choose tiles" picks the twelve shown on the start page. */
@Composable
fun AllTopicsPage(a: AddFeedsActions) {
    val context = LocalContext.current
    val followed = LocalFollowed.current
    val entries = remember { FeedCatalogue.all(context) }
    var choosing by remember { mutableStateOf<List<Category>?>(null) }
    val picked = choosing
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_more_topics), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("${entries.size} sources", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.clip(CircleShape).clickable {
                if (picked == null) {
                    choosing = startTiles(context, followed)
                } else {
                    AddFeedsPrefs.setTiles(context, picked)
                    choosing = null
                }
            },
        ) {
            Text(if (picked == null) "Choose tiles" else "Done", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
        }
    }
    if (picked != null) {
        Text(
            "${picked.size} of $TILE_COUNT chosen for Add feeds. " + if (picked.size >= TILE_COUNT) "Untick one to pick another." else "Tick ${TILE_COUNT - picked.size} more.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
        if (AddFeedsPrefs.tiles != null) Text(
            "Back to automatic",
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(AddLook.r(8)).clickable { AddFeedsPrefs.setTiles(context, null); choosing = null }.padding(vertical = 8.dp),
        )
    }
    // Lede (6 Dec, after Inoreader's More topics): one list, each topic its own rounded row.
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Category.entries.forEach { c ->
            val n = FeedCatalogue.count(context, c)
            val f = entries.count { it.category == c && FollowKey.isFollowed(it.url, followed) }
            val ticked = picked != null && c in picked
            Row(
                Modifier.fillMaxWidth().addTile(AddLook.r(12)).clickable {
                    val now = choosing
                    if (now == null) a.open(AddPage.Topic(c.id))
                    else if (c in now) choosing = now - c
                    else if (now.size < TILE_COUNT) choosing = now + c
                }.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(TopicEmoji.of(c)), null, Modifier.size(26.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(stringResource(c.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(if (f > 0) "$n feeds · $f followed" else "$n feeds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (picked == null) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).then(
                            if (ticked) Modifier.background(MaterialTheme.colorScheme.primary) else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ticked) Icon(addIcon("checkmark"), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp)) // Lede (owner, 8 Dec): the note about where the list comes from is off this page (it is in the README's credits)
}
