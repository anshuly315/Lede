package me.ash.reader.brief.feeds.add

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import me.ash.reader.R
import me.ash.reader.brief.feeds.add.FeedCatalogue.Category

/*
 * Lede (owner's picks, 5 Dec: "AF11" and button style "1a"): the source buttons under the search box,
 * the mosaic of topic tiles (a flat icon in a darker shade of the tile's colour, a photo faded in),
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
    Category.Books, Category.Arts, Category.Museums, Category.Sport, Category.Food, Category.LongReads,
)

internal const val TILE_COUNT = 12

@Composable
private fun isDark() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** A tile's soft colour (peach, beige, blue in turn) and the darker shade its icon wears. */
@Composable
private fun tileColours(position: Int): Pair<Color, Color> {
    val dark = isDark()
    val i = position % 3
    return if (dark) {
        val base = listOf(Color(0xFFE0853A), Color(0xFFB9A77A), Color(0xFF4D7FE0))[i]
        lerp(MaterialTheme.colorScheme.surfaceContainerHigh, base, 0.22f) to listOf(Color(0xFFFFC59A), Color(0xFFE6D9B4), Color(0xFFB7CCFF))[i]
    } else {
        listOf(Color(0xFFF7E0D0), Color(0xFFECE6DA), Color(0xFFD9E4F6))[i] to listOf(Color(0xFF7A4320), Color(0xFF5E5231), Color(0xFF21417A))[i]
    }
}

/** A photo that fades into its tile towards the start (or the top). */
@Composable
private fun FadedPhoto(res: Int, modifier: Modifier, sideways: Boolean, strength: Float, fullBy: Float) {
    Image(
        painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .alpha(strength)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val stops = arrayOf(0f to Color.Transparent, fullBy to Color.Black)
                drawRect(
                    if (sideways) Brush.horizontalGradient(*stops) else Brush.verticalGradient(*stops),
                    blendMode = BlendMode.DstIn,
                )
            },
    )
}

private enum class Shape { Tall, Wide, Small }

@Composable
private fun TopicTile(c: Category, position: Int, shape: Shape, followed: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val (fill, ink) = tileColours(position)
    val photo = TopicPhotos.of(c)
    val name = tileName(c) + if (followed) " ✓" else ""
    val text = MaterialTheme.colorScheme.onSurface
    Box(modifier.clip(RoundedCornerShape(18.dp)).background(fill).clickable(onClick = onClick)) {
        if (photo != null) {
            when (shape) {
                Shape.Tall -> FadedPhoto(photo, Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.78f), false, 0.8f, 0.75f)
                Shape.Wide -> FadedPhoto(photo, Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.7f).fillMaxHeight(), true, 0.8f, 0.7f)
                Shape.Small -> FadedPhoto(photo, Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.8f).fillMaxHeight(), true, 0.55f, 1f)
            }
        }
        val icon = addIcon(topicIconName(c))
        when (shape) {
            Shape.Tall -> Column(Modifier.padding(10.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = text, maxLines = 2)
                Icon(icon, null, Modifier.padding(top = 4.dp).size(30.dp), tint = ink)
            }
            Shape.Wide -> Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, Modifier.size(28.dp), tint = ink)
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
            Shape.Small -> Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Icon(icon, null, Modifier.size(22.dp), tint = ink)
                Text(name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Blocks of four: a wide and two small beside a tall tile, the sides swapping block by block. */
@Composable
internal fun TopicMosaic(topics: List<Category>, followed: (Category) -> Boolean, onOpen: (Category) -> Unit) {
    val gap = 6.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        topics.chunked(4).forEachIndexed { block, four ->
            val tallFirst = block % 2 == 1
            fun at(i: Int) = block * 4 + i
            val tallIndex = if (tallFirst) 0 else 3
            val wideIndex = if (tallFirst) 1 else 0
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                val tall: @Composable () -> Unit = {
                    four.getOrNull(tallIndex)?.let { c -> TopicTile(c, at(tallIndex), Shape.Tall, followed(c), { onOpen(c) }, Modifier.width(100.dp).height(118.dp)) }
                }
                if (tallFirst) tall()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                    four.getOrNull(wideIndex)?.let { c -> TopicTile(c, at(wideIndex), Shape.Wide, followed(c), { onOpen(c) }, Modifier.fillMaxWidth().height(56.dp)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        listOf(wideIndex + 1, wideIndex + 2).forEach { i ->
                            val c = four.getOrNull(i)
                            if (c != null) TopicTile(c, at(i), Shape.Small, followed(c), { onOpen(c) }, Modifier.weight(1f).height(56.dp))
                            else Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (!tallFirst) tall()
            }
        }
    }
}

/** A photo tile of Explore topics: no icon, the name over a dark foot. */
@Composable
internal fun ExploreTile(c: Category, title: String, sub: String, onClick: () -> Unit) {
    val photo = TopicPhotos.of(c)
    Box(Modifier.width(132.dp).height(106.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2E3A4E)).clickable(onClick = onClick)) {
        if (photo != null) Image(painterResource(photo), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f))))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 8.dp, bottom = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private class SourceButton(val label: String, val icon: String, val colour: Color)

/** In the order of the pages behind them (1 Describe, then one per kind of source). */
private val sourceButtons = listOf(
    SourceButton("Describe", "sparkle", Color(0xFF7A4DD8)),
    SourceButton("YouTube", "brand_youtube", Color(0xFFE62117)),
    SourceButton("Reddit", "brand_reddit", Color(0xFFFF4500)),
    SourceButton("Podcasts", "mic", Color(0xFF8E3CC8)),
    SourceButton("Letters", "news", Color(0xFFE8730C)),
    SourceButton("Bluesky", "brand_bluesky", Color(0xFF0A7AFF)),
)

/** One-colour buttons; the one pressed takes its own colour. Pressing it again goes back to the topics. */
@Composable
fun SourceButtons(selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        sourceButtons.forEachIndexed { i, b ->
            val on = selected == i + 1
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) b.colour.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onPick(if (on) 0 else i + 1) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(addIcon(b.icon), contentDescription = null, tint = if (on) b.colour else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
                Text(b.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.padding(top = 5.dp))
            }
        }
    }
}

/** The colour of a section's icons in All topics. */
@Composable
private fun sectionInk(s: FeedCatalogue.Section): Color {
    val dark = isDark()
    return when (s) {
        FeedCatalogue.Section.News -> if (dark) Color(0xFF9DB8FF) else Color(0xFF21417A)
        FeedCatalogue.Section.Money -> if (dark) Color(0xFFE5C07B) else Color(0xFF6E4E0C)
        FeedCatalogue.Section.Tech -> if (dark) Color(0xFF7FD1C0) else Color(0xFF12594C)
        FeedCatalogue.Section.Science -> if (dark) Color(0xFF9FD68A) else Color(0xFF2F5A1E)
        FeedCatalogue.Section.Culture -> if (dark) Color(0xFFCDB0F5) else Color(0xFF523584)
        FeedCatalogue.Section.Living -> if (dark) Color(0xFFF5A9B8) else Color(0xFF862B45)
        FeedCatalogue.Section.More -> if (dark) Color(0xFFFFC59A) else Color(0xFF7A4320)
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
            Text("All topics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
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
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { AddFeedsPrefs.setTiles(context, null); choosing = null }.padding(vertical = 8.dp),
        )
    }
    FeedCatalogue.Section.entries.forEach { s ->
        val cats = Category.entries.filter { it.section == s }
        Text(s.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp, start = 4.dp))
        Column(Modifier.clip(RoundedCornerShape(18.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            cats.forEach { c ->
                val n = FeedCatalogue.count(context, c)
                val f = entries.count { it.category == c && FollowKey.isFollowed(it.url, followed) }
                val ticked = picked != null && c in picked
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).clickable {
                        val now = choosing
                        if (now == null) a.open(AddPage.Topic(c.id))
                        else if (c in now) choosing = now - c
                        else if (now.size < TILE_COUNT) choosing = now + c
                    }.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(addIcon(topicIconName(c)), null, Modifier.size(22.dp), tint = sectionInk(s))
                    Text(stringResource(c.title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    if (picked == null) {
                        Text(if (f > 0) "$f of $n ✓" else "$n", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.padding(start = 6.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
    }
    Text(
        "From Lede's catalogue, ZetFeed's topics and its full-article list, RSS Aggregator's topics and ResearchBuzz's museum, library and archive feeds. Checked every month.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
    )
}
