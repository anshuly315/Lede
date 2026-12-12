package me.ash.reader.ui.widget

import me.ash.reader.brief.ui.colourLook // Lede (12 Dec)
import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.updateAll
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontFamily
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Lede (10 Dec, owner): one look for all of Lede's widgets, set in Settings → Widgets: day, night or
 * the phone's choice; the wallpaper's Material colours, the app's own colour or Lede blue; a solid or
 * see-through background; the headline font; pictures in Headlines.
 */
@Serializable
data class WidgetStyle(
    val mode: WidgetMode = WidgetMode.FollowPhone,
    val colours: WidgetColours = WidgetColours.Wallpaper,
    val seeThrough: Boolean = false,
    val serif: Boolean = false,
    val pictures: Boolean = false,
    /** The app's colour when [colours] is [WidgetColours.App]: "lede", "system" or an ARGB seed. */
    val appColour: String = "lede",
)

@Serializable enum class WidgetMode { FollowPhone, Day, Night }

@Serializable enum class WidgetColours { Wallpaper, App, Lede }

object LedeWidgetStyle {
    private val KEY = stringPreferencesKey("lede_widget_style")
    private val json = Json { ignoreUnknownKeys = true }

    fun flow(context: Context): Flow<WidgetStyle> =
        context.widgetDataStore.data.map { p ->
            p[KEY]?.let { runCatching { json.decodeFromString<WidgetStyle>(it) }.getOrNull() } ?: WidgetStyle()
        }

    suspend fun get(context: Context): WidgetStyle = flow(context).first()

    /** Saves the look and redraws every Lede widget with it. */
    suspend fun save(context: Context, style: WidgetStyle) {
        context.widgetDataStore.edit { it[KEY] = json.encodeToString(WidgetStyle.serializer(), style) }
        updateAllWidgets(context)
    }

    suspend fun updateAllWidgets(context: Context) {
        runCatching { ArticleListWidget().updateAll(context) }
        runCatching { ArticleCardWidget().updateAll(context) }
        runCatching { BriefingWidget().updateAll(context) }
        runCatching { WorthReadingWidget().updateAll(context) }
        runCatching { ReadLaterWidget().updateAll(context) }
        runCatching { ListenWidget().updateAll(context) }
        runCatching { ReadingWeekWidget().updateAll(context) }
    }

    /** The light and dark schemes for [style] (before day/night is applied). */
    fun schemes(context: Context, style: WidgetStyle): Pair<ColorScheme, ColorScheme> {
        val source: me.ash.reader.brief.ui.ThemeColorSource =
            when (style.colours) {
                WidgetColours.Wallpaper ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) me.ash.reader.brief.ui.ThemeColorSource.System
                    else me.ash.reader.brief.ui.ThemeColorSource.Lede
                WidgetColours.Lede -> me.ash.reader.brief.ui.ThemeColorSource.Lede
                WidgetColours.App -> appSource(style.appColour)
            }
        if (source == me.ash.reader.brief.ui.ThemeColorSource.System && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return dynamicLightColorScheme(context) to dynamicDarkColorScheme(context)
        }
        val st = me.ash.reader.brief.ui.style.BriefStyle.scheme.style
        val contrast = me.ash.reader.brief.ui.style.BriefStyle.contrast.value
        return runCatching {
            me.ash.reader.brief.ui.previewColorScheme(context, source, false, st, contrast) to
                me.ash.reader.brief.ui.previewColorScheme(context, source, true, st, contrast)
        }.getOrElse { androidx.compose.material3.lightColorScheme() to androidx.compose.material3.darkColorScheme() }
    }

    private fun appSource(value: String): me.ash.reader.brief.ui.ThemeColorSource =
        when (value) {
            "system" -> me.ash.reader.brief.ui.ThemeColorSource.System
            "lede", "" -> me.ash.reader.brief.ui.ThemeColorSource.Lede
            else -> value.colourLook()
                ?.let { me.ash.reader.brief.ui.ThemeColorSource.Look(it) } // Lede (12 Dec): a colour look
                ?: value.toLongOrNull()?.let { me.ash.reader.brief.ui.ThemeColorSource.Seed(Color(it.toInt())) }
                ?: me.ash.reader.brief.ui.ThemeColorSource.Lede
        }

    /** How the app's colour choice is kept for the widgets. */
    fun appColourValue(source: me.ash.reader.brief.ui.ThemeColorSource): String =
        when (source) {
            is me.ash.reader.brief.ui.ThemeColorSource.Seed -> source.color.toArgb().toString()
            me.ash.reader.brief.ui.ThemeColorSource.System -> "system"
            me.ash.reader.brief.ui.ThemeColorSource.Lede -> "lede"
            is me.ash.reader.brief.ui.ThemeColorSource.Look -> source.look.key // Lede (12 Dec)
        }
}

/**
 * Lede (12 Dec fixes): keeps widgets set to "the app's colour" in step with it from anywhere in the app,
 * not only while Settings → Widgets is open: when the colour or colour look (Ember, Paper and ink, Dusk)
 * changes, the saved widget colour follows and every Lede widget is redrawn. Nothing happens for widgets
 * set to the wallpaper or Lede blue.
 */
@Composable
fun WidgetColourSync() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appColour = LedeWidgetStyle.appColourValue(me.ash.reader.brief.ui.currentThemeColorSource())
    androidx.compose.runtime.LaunchedEffect(appColour) {
        runCatching {
            val style = LedeWidgetStyle.get(context)
            if (style.colours == WidgetColours.App && style.appColour != appColour) {
                LedeWidgetStyle.save(context, style.copy(appColour = appColour))
            }
        }
    }
}

/** What a widget draws with: the two schemes after day/night, and the style. */
class WidgetLook(val day: ColorScheme, val night: ColorScheme, val style: WidgetStyle) {
    val headlineFont: FontFamily get() = if (style.serif) FontFamily.Serif else FontFamily.SansSerif

    fun of(pick: (ColorScheme) -> Color): ColorProvider = androidx.glance.color.ColorProvider(day = pick(day), night = pick(night))

    /** The widget's background: solid, or see-through at 82 %. */
    val background: ColorProvider
        get() {
            val a = if (style.seeThrough) 0.82f else 1f
            return of { it.surface.copy(alpha = a) }
        }
}

val LocalWidgetLook = staticCompositionLocalOf<WidgetLook?> { null }

/** Lede: the widget theme from [style]. Glance's colours follow it, and [LocalWidgetLook] gives the rest. */
@Composable
fun LedeWidgetTheme(context: Context, style: WidgetStyle, content: @Composable () -> Unit) {
    val (light, dark) = LedeWidgetStyle.schemes(context, style)
    val day = if (style.mode == WidgetMode.Night) dark else light
    val night = if (style.mode == WidgetMode.Day) light else dark
    val look = WidgetLook(day, night, style)
    CompositionLocalProvider(LocalWidgetLook provides look) {
        GlanceTheme(colors = ColorProviders(light = day, dark = night)) { content() }
    }
}

/** The background for a Lede widget, following Settings → Widgets. */
@Composable
fun widgetBackground(): ColorProvider = LocalWidgetLook.current?.background ?: GlanceTheme.colors.surface
