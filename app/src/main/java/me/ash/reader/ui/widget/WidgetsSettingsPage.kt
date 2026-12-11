package me.ash.reader.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.brief.ui.ChoiceRow
import me.ash.reader.brief.ui.SettingGroup
import me.ash.reader.brief.ui.groupShape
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
                item {
                    Choices(
                        title = "Day and night",
                        options = listOf(
                            Triple("Follow the phone", "Light by day, dark at night, as the phone is set", WidgetMode.FollowPhone),
                            Triple("Day", "Always light", WidgetMode.Day),
                            Triple("Night", "Always dark", WidgetMode.Night),
                        ),
                        selected = style.mode,
                        onPick = { save(style.copy(mode = it)) },
                    )
                }
                item {
                    Choices(
                        title = "Colours",
                        options = buildList {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                                add(Triple("Wallpaper (Material You)", "The phone's own Material colours", WidgetColours.Wallpaper))
                            add(Triple("Same as Lede", "The colour picked in Color & style", WidgetColours.App))
                            add(Triple("Lede blue", "Lede's blue with the orange accent", WidgetColours.Lede))
                        },
                        selected = style.colours,
                        onPick = { save(style.copy(colours = it, appColour = appColour)) },
                    )
                }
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
                                desc = w.desc,
                                onClick = { pin(context, w.receiver) },
                            ) {}
                        }
                    }
                    if (placed.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = "On your home screen")
                        SettingGroup {
                            placed.forEach { w ->
                                SettingItem(
                                    title = w.title,
                                    desc = "Shows ${w.source}. Tap to pick a feed or folder",
                                    onClick = {
                                        context.startActivity(
                                            Intent(context, WidgetConfigActivity::class.java)
                                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.appWidgetId)
                                        )
                                    },
                                ) {}
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingGroup {
                        SettingItem(
                            title = "Refresh the widgets now",
                            desc = "Draws every Lede widget again with the latest articles",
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

@Composable
private fun <T> Choices(title: String, options: List<Triple<String, String, T>>, selected: T, onPick: (T) -> Unit) {
    Column {
        Subtitle(modifier = Modifier.padding(horizontal = 24.dp), text = title)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { i, (name, sub, value) ->
                ChoiceRow(
                    title = name,
                    subtitle = sub,
                    selected = value == selected,
                    shape = groupShape(i, options.size),
                    onClick = { onPick(value) },
                )
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

/** Lede (11 Dec): a widget on the home screen whose feed or folder can be picked. */
private class PlacedWidget(val appWidgetId: Int, val title: String, val source: String)

private suspend fun placedWidgets(context: android.content.Context): List<PlacedWidget> =
    withContext(Dispatchers.IO) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val repo = WidgetRepository.get(context)
            LedeWidgetKind.receivers.flatMap { receiver ->
                val ids = manager.getAppWidgetIds(ComponentName(context, receiver))
                val kind = LedeWidgetKind.of(receiver.name)
                ids.mapIndexed { i, id ->
                    val name = repo.sourceName(repo.getConfig(id).dataSource)
                    PlacedWidget(
                        appWidgetId = id,
                        title = kind.title + if (ids.size > 1) " ${i + 1}" else "",
                        source = if (name == null) "all feeds" else "“$name”",
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

private class WidgetInfo(val name: String, val desc: String, val receiver: Class<*>)

private val widgetList = listOf(
    WidgetInfo("Headlines", "Your unread articles, from all feeds, a folder or a feed", ArticleListWidgetReceiver::class.java),
    WidgetInfo("Article card", "One article with its picture; Next and Mark read", ArticleCardWidgetReceiver::class.java),
    WidgetInfo("Briefing", "Today's biggest stories across your feeds", BriefingWidgetReceiver::class.java),
    WidgetInfo("Worth reading", "The AI's picks from today", WorthReadingWidgetReceiver::class.java),
    WidgetInfo("Read later", "Your saved articles, next one first", ReadLaterWidgetReceiver::class.java),
    WidgetInfo("Listen", "Your last podcast or video, with play", ListenWidgetReceiver::class.java),
    WidgetInfo("Reading week", "Your streak and the last seven days", ReadingWeekWidgetReceiver::class.java),
)

/** Asks the launcher to place the widget (Android 8+ launchers that allow it); otherwise says how. */
private fun pin(context: android.content.Context, receiver: Class<*>) {
    val manager = AppWidgetManager.getInstance(context)
    val ok = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported &&
        runCatching { manager.requestPinAppWidget(ComponentName(context, receiver), null, null) }.getOrDefault(false)
    if (!ok) Toast.makeText(context, "Hold an empty spot on the home screen, then Widgets → Lede", Toast.LENGTH_LONG).show()
}
