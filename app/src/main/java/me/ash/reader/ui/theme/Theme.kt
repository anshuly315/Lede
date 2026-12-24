package me.ash.reader.ui.theme

import me.ash.reader.brief.ui.applyTextDirection // Brief You

import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import me.ash.reader.infrastructure.preference.LocalBasicFonts
import me.ash.reader.infrastructure.preference.LocalThemeIndex
import me.ash.reader.ui.theme.palette.LocalTonalPalettes
import me.ash.reader.ui.theme.palette.TonalPalettes
import me.ash.reader.ui.theme.palette.core.ProvideZcamViewingConditions
import me.ash.reader.ui.theme.palette.dynamic.extractTonalPalettesFromUserWallpaper
import me.ash.reader.brief.ui.ThemeColorSource // Brief You
import me.ash.reader.brief.ui.materialYouColorScheme
import me.ash.reader.brief.ui.themeColorSources
import me.ash.reader.brief.ui.colourLook // Lede (15 Dec)
import me.ash.reader.ui.theme.palette.dynamic.PresetColor
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.brief.backup.ledePrefs
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(
    useDarkTheme: Boolean,
    wallpaperPalettes: List<TonalPalettes> = extractTonalPalettesFromUserWallpaper(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current

    LaunchedEffect(useDarkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (useDarkTheme) {
                view.windowInsetsController?.setSystemBarsAppearance(
                    0,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            } else {
                view.windowInsetsController?.setSystemBarsAppearance(
                    APPEARANCE_LIGHT_STATUS_BARS,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            }
        }
    }

    val themeIndex = LocalThemeIndex.current

    // Lede (owner, 15 Dec): colour looks became day/night pairs that follow Theme mode. Once, set Theme mode
    // to the half already chosen, so nobody's look flips to its twin on the update.
    run {
        val context = LocalContext.current
        val custom = LocalCustomPrimaryColor.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        // Keyed on the values, and only acting once a look is really in use, so the defaults shown before the
        // settings have loaded never count as "done".
        LaunchedEffect(themeIndex, custom) {
            val look = if (themeIndex == 4) custom.colourLook() else null
            val flags = context.ledePrefs("lede_look_pairs")
            if (look != null && !flags.getBoolean("done", false)) {
                (if (look.dark) DarkThemePreference.ON
                 else DarkThemePreference.OFF).put(context, scope)
                flags.edit().putBoolean("done", true).apply()
            }
        }
    }

    val tonalPalettes =
        wallpaperPalettes[
            if (themeIndex >= wallpaperPalettes.size) {
                when {
                    wallpaperPalettes.size == 5 -> 0
                    wallpaperPalettes.size > 5 -> 5
                    else -> 0
                }
            } else {
                themeIndex
            }]

    ProvideZcamViewingConditions {
        CompositionLocalProvider(
            LocalTonalPalettes provides tonalPalettes.apply { Preparing() },
            LocalTextStyle provides LocalTextStyle.current.applyTextDirection(),
        ) {
            // Brief You: Material You colors, from the system or from Google's color utilities
            // (see MaterialYouScheme.kt). The tonal palettes above still color the illustrations.
            val sources = themeColorSources()
            val source =
                sources.getOrNull(themeIndex)
                    ?: sources.getOrNull(if (sources.size > 5) 5 else 0)
                    ?: ThemeColorSource.Seed(PresetColor.blue)
            val colorScheme =
                materialYouColorScheme(
                    source = source,
                    isDark = useDarkTheme,
                    isAmoled = useDarkTheme && LocalAmoledDarkTheme.current.value,
                )
            MaterialTheme(
                // Lede (owner, 8 Dec): Expressive's springy motion only in Expressive; Classic and E-ink use Material's standard motion.
                motionScheme = if (LedeMotion.bouncy) MotionScheme.expressive() else MotionScheme.standard(),
                colorScheme = colorScheme,
                typography =
                    LocalBasicFonts.current
                        .asTypography(LocalContext.current)
                        .applyTextDirection(),
                // Brief You: Classic Material 3 uses smaller shapes (Color & Style > Design style).
                shapes = if (BriefStyle.paper) PaperShapes else if (BriefStyle.design == DesignStyle.Classic) ClassicShapes else Shapes,
                content = content,
            )
        }
    }
}
