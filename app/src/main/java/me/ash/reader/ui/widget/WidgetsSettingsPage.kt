package me.ash.reader.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border // Lede (12 Dec)
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.ui.Group
import me.ash.reader.brief.ui.JoinedChoices
import me.ash.reader.brief.ui.JoinedLabel
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.Subtitle
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Lede (10 Dec, owner): Settings → Widgets. One look for all of Lede's widgets (day, night or the
 * phone's; the wallpaper's Material colours, the app's colour or Lede blue; solid or see-through;
 * headline font; pictures in Headlines), and a button to add each widget to the home screen.
 *
 * Lede (12 Dec, owner: "widgets page can be improved"): a live preview at the top that follows every
 * choice below it; the widgets already on the home screen next, each with its feed or folder; Day and
 * night and Colours as slim joined rows (the Color & style page's) with the picked one explained under
 * them; each widget to add with its own icon, its size and an Add button. Same options as before.
 */
@Composable
fun WidgetsSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style by remember { LedeWidgetStyle.flow(context) }.collectAsState(initial = WidgetStyle())
    val appSource = me.ash.reader.brief.ui.currentThemeColorSource()
    val appColour = LedeWidgetStyle.appColourValue(appSource)
    fun save(new: WidgetStyle) = scope.launch { LedeWidgetStyle.save(context, new) }

    // Lede (11 Dec, owner): the widgets already on the home screen, each with its feed or folder;
    // read again whenever this page comes back (after a widget is added or its source changed).
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    val placed by produceState(emptyList<PlacedWidget>(), refresh) { value = placedWidgets(context) }

    // The widgets follow the app's colour as it is when this page is open.
    LaunchedEffect(appColour, style.colours) {
        if (style.colours == WidgetColours.App && style.appColour != appColour) save(style.copy(appColour = appColour))
    }

    val modes = listOf(
        Choice("Phone", "Light by day, dark at night, as the phone is set", Icons.Outlined.PhoneAndroid, WidgetMode.FollowPhone),
        Choice("Day", "Always light", Icons.Outlined.LightMode, WidgetMode.Day),
        Choice("Night", "Always dark", Icons.Outlined.DarkMode, WidgetMode.Night),
    )
    val colours = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            add(Choice("Wallpaper", "The phone's own Material colours (Material You)", Icons.Outlined.Wallpaper, WidgetColours.Wallpaper))
        add(Choice("Lede", "The colour picked in Color & style", Icons.Outlined.Palette, WidgetColours.App))
        add(Choice("Lede blue", "Lede's blue with the orange accent", Icons.Outlined.WaterDrop, WidgetColours.Lede))
    }

    @Suppress("DEPRECATION")
    RYScaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = onBack,
            )
        },
        content = {
            me.ash.reader.brief.ui.LedeSettingsPage(gap = 6.dp) {
                item { DisplayText(text = "Widgets", desc = "") }
                // The preview stays at the top while the choices below scroll.
                stickyHeader { WidgetPreview(style) }
                if (placed.isNotEmpty()) {
                    item {
                        // Lede (13 Dec): Android still lists widgets the vivo launcher removed (it keeps their ids
                        // bound), and nothing tells a removed one from a placed one, so this is "Widgets you added",
                        // each with Forget to take one you removed off the list.
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Widgets you added")
                        SettingGroup {
                            placed.forEach { w ->
                                SettingItem(
                                    title = w.title,
                                    desc = w.source,
                                    icon = w.kind.icon(),
                                    onClick = { reconfigure(context, w.appWidgetId) },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        androidx.compose.material3.TextButton(
                                            onClick = { scope.launch { forget(context, w.appWidgetId); refresh++ } },
                                        ) { Text("Forget", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        androidx.compose.material3.TextButton(
                                            onClick = { reconfigure(context, w.appWidgetId) },
                                        ) { Text("Change") }
                                    }
                                }
                            }
                        }
                        Text(
                            "Removed one from the home screen? Forget takes it off this list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }
                item { Joined("Day and night", modes, style.mode) { save(style.copy(mode = it)) } }
                item { Joined("Colours", colours, style.colours) { save(style.copy(colours = it, appColour = appColour)) } }
                item {
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Look")
                    SettingGroup {
                        SettingItem(
                            title = "See-through background",
                            desc = "A little of the wallpaper shows behind the widget",
                            onClick = { save(style.copy(seeThrough = !style.seeThrough)) },
                        ) { RYSwitch(activated = style.seeThrough) { save(style.copy(seeThrough = !style.seeThrough)) } }
                        SettingItem(
                            title = "Serif headlines",
                            desc = "Headlines in a newspaper font",
                            onClick = { save(style.copy(serif = !style.serif)) },
                        ) { RYSwitch(activated = style.serif) { save(style.copy(serif = !style.serif)) } }
                        SettingItem(
                            title = "Pictures in Headlines",
                            desc = "Feed icons and small pictures in the Headlines widget, in place of dots",
                            onClick = { save(style.copy(pictures = !style.pictures)) },
                        ) { RYSwitch(activated = style.pictures) { save(style.copy(pictures = !style.pictures)) } }
                    }
                }
                item {
                    Spacer(Modifier.height(18.dp))
                    Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "Add to the home screen")
                    SettingGroup {
                        widgetList.forEach { w ->
                            SettingItem(
                                title = w.name,
                                desc = "${w.size} · ${w.desc}",
                                icon = w.icon,
                                onClick = { pin(context, w.receiver) },
                            ) {
                                FilledTonalButton(onClick = { pin(context, w.receiver) }, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Add") } // Lede (12 Dec): square in E-ink
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingGroup {
                        SettingItem(
                            title = "Refresh the widgets now",
                            desc = "Draws every Lede widget again with the latest articles",
                            icon = Icons.Outlined.Refresh,
                            onClick = { scope.launch { LedeWidgetStyle.updateAllWidgets(context) } },
                        ) {}
                    }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        },
    )
}

/** One option of a joined row: its short name, the line shown under the row when picked, an icon. */
private class Choice<T>(val name: String, val explain: String, val icon: ImageVector, val value: T)

/** Lede (12 Dec): a slim joined row of choices (as Light / Dark / AMOLED in Color & style), the picked one explained under it. */
@Composable
private fun <T> Joined(title: String, options: List<Choice<T>>, selected: T, onPick: (T) -> Unit) {
    Column {
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = title)
        val index = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
        JoinedChoices(
            count = options.size,
            selected = index,
            onPick = { onPick(options[it].value) },
            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 2.dp).height(40.dp),
        ) { i, on ->
            Icon(options[i].icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            JoinedLabel(options[i].name, on)
        }
        Text(
            options.getOrNull(index)?.explain.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(6.dp))
    }
}

/**
 * Lede (12 Dec): a Briefing-style widget drawn with the widgets' own colours ([LedeWidgetStyle.schemes]),
 * day or night, solid or see-through and the headline font, on a soft backdrop that stands in for the
 * wallpaper, so each choice shows at once.
 */
@Composable
private fun WidgetPreview(style: WidgetStyle) {
    val context = LocalContext.current
    val (light, dark) = remember(style.colours, style.appColour) { LedeWidgetStyle.schemes(context, style) }
    val night = when (style.mode) {
        WidgetMode.Day -> false
        WidgetMode.Night -> true
        WidgetMode.FollowPhone -> isSystemInDarkTheme()
    }
    val scheme = if (night) dark else light
    val surface by animateColorAsState(scheme.surface.copy(alpha = if (style.seeThrough) 0.82f else 1f), label = "previewSurface")
    val app = MaterialTheme.colorScheme
    val font = if (style.serif) FontFamily.Serif else FontFamily.SansSerif
    // Lede (owner, 12 Dec): in E-ink the stand-in wallpaper is plain paper in a 1 dp ink frame and the widget is
    // drawn nearly square (E-ink's card corner); its colours stay the widget's own, as on the home screen.
    val paper = me.ash.reader.brief.ui.style.BriefStyle.paper
    val frame = if (paper) RoundedCornerShape(me.ash.reader.brief.ui.Corner.Card) else RoundedCornerShape(Group.Outer)
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .fillMaxWidth()
            .clip(frame)
            .then(
                if (paper) Modifier.background(app.surfaceContainerHigh).border(1.dp, app.onSurface, frame)
                else Modifier.background(Brush.linearGradient(listOf(app.primaryContainer, app.tertiaryContainer, app.secondary)))
            )
            .padding(horizontal = 22.dp, vertical = 18.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (paper) me.ash.reader.brief.ui.Corner.Card else 20.dp))
                .background(surface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.ic_launcher_pure),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)),
                )
                Text(
                    "Briefing",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.tertiary),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
                Text("today", style = TextStyle(fontSize = 11.sp, color = scheme.onSurfaceVariant))
            }
            PreviewStory("Leaders agree on a holiday ceasefire after late-night talks", "World news · 1 h", 3, scheme, font)
            PreviewStory("New study finds city trees cut summer heat by a third", "Science · 3 h", 0, scheme, font)
        }
    }
}

@Composable
private fun PreviewStory(title: String, meta: String, sources: Int, scheme: androidx.compose.material3.ColorScheme, font: FontFamily) {
    Column {
        Text(
            title,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, fontFamily = font),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(meta, style = TextStyle(fontSize = 11.sp, color = scheme.onSurfaceVariant), maxLines = 1)
            if (sources >= 2) {
                Spacer(Modifier.width(6.dp))
                Text(
                    "$sources sources",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = scheme.onSecondaryContainer),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** Lede (12 Dec): each widget's own icon, here and in the list to add. */
private fun LedeWidgetKind.icon(): ImageVector =
    when (this) {
        LedeWidgetKind.Headlines -> Icons.AutoMirrored.Outlined.ViewList
        LedeWidgetKind.Card -> Icons.AutoMirrored.Outlined.Article
        LedeWidgetKind.Briefing -> Icons.Outlined.Newspaper
        LedeWidgetKind.Worth -> Icons.Outlined.AutoAwesome
        LedeWidgetKind.ReadLater -> Icons.Outlined.BookmarkBorder
    }

/** Lede (11 Dec): a widget on the home screen whose feed or folder can be picked. */
private class PlacedWidget(val appWidgetId: Int, val kind: LedeWidgetKind, val title: String, val source: String)

private suspend fun placedWidgets(context: android.content.Context): List<PlacedWidget> =
    withContext(Dispatchers.IO) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val repo = WidgetRepository.get(context)
            val forgotten = forgottenIds(context)
            LedeWidgetKind.receivers.flatMap { receiver ->
                // Lede (13 Dec): not the ones forgotten here, nor ids a launcher never gave a size (an add
                // that was cancelled); widgets removed on the vivo launcher still look placed (see above).
                val ids = manager.getAppWidgetIds(ComponentName(context, receiver)).filter { id ->
                    id !in forgotten &&
                        manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) > 0
                }
                val kind = LedeWidgetKind.of(receiver.name)
                ids.mapIndexed { i, id ->
                    val name = repo.sourceName(repo.getConfig(id).dataSource)
                    PlacedWidget(
                        appWidgetId = id,
                        kind = kind,
                        title = kind.title + if (ids.size > 1) " ${i + 1}" else "",
                        source = name ?: "All feeds",
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

private val FORGOTTEN = androidx.datastore.preferences.core.stringSetPreferencesKey("lede_forgotten_widgets")

private suspend fun forgottenIds(context: android.content.Context): Set<Int> =
    context.widgetDataStore.data.first()[FORGOTTEN].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

/** Lede (13 Dec): takes a widget off "Widgets you added" and drops its feed-or-folder choice. */
private suspend fun forget(context: android.content.Context, appWidgetId: Int) {
    context.widgetDataStore.edit { it[FORGOTTEN] = it[FORGOTTEN].orEmpty() + appWidgetId.toString() }
    WidgetRepository.get(context).clearConfig(intArrayOf(appWidgetId))
}

/** Opens the feed-or-folder picker for a widget already on the home screen. */
private fun reconfigure(context: android.content.Context, appWidgetId: Int) {
    context.startActivity(
        Intent(context, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    )
}

/** A widget to add: its name, its usual size on the home screen (from its widget info), what it shows. */
private class WidgetInfo(val name: String, val size: String, val desc: String, val icon: ImageVector, val receiver: Class<*>)

private val widgetList = listOf(
    WidgetInfo("Headlines", "4×3", "Your unread articles, from all feeds, a folder or a feed", Icons.AutoMirrored.Outlined.ViewList, ArticleListWidgetReceiver::class.java),
    WidgetInfo("Article card", "4×3", "One article with its picture; Next and Mark read", Icons.AutoMirrored.Outlined.Article, ArticleCardWidgetReceiver::class.java),
    WidgetInfo("Briefing", "4×2", "Today's biggest stories across your feeds", Icons.Outlined.Newspaper, BriefingWidgetReceiver::class.java),
    WidgetInfo("Worth reading", "4×1", "The AI's picks from today", Icons.Outlined.AutoAwesome, WorthReadingWidgetReceiver::class.java),
    WidgetInfo("Read later", "2×2", "Your saved articles, next one first", Icons.Outlined.BookmarkBorder, ReadLaterWidgetReceiver::class.java),
    WidgetInfo("Listen", "2×2", "Your last podcast or video, with play", Icons.Outlined.Headphones, ListenWidgetReceiver::class.java),
    WidgetInfo("Reading week", "4×1", "Your streak and the last seven days", Icons.Outlined.Insights, ReadingWeekWidgetReceiver::class.java),
)

/** Asks the launcher to place the widget (Android 8+ launchers that allow it); otherwise says how. */
private fun pin(context: android.content.Context, receiver: Class<*>) {
    val manager = AppWidgetManager.getInstance(context)
    val ok = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported &&
        runCatching { manager.requestPinAppWidget(ComponentName(context, receiver), null, null) }.getOrDefault(false)
    if (!ok) me.ash.reader.brief.motion.ledeToast(context, "Hold an empty spot on the home screen, then Widgets → Lede", long = true)
}
