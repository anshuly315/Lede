package me.ash.reader.brief.ui

import me.ash.reader.ui.theme.palette.dynamicDarkColorScheme
import me.ash.reader.ui.theme.palette.dynamicLightColorScheme
import me.ash.reader.ui.theme.palette.safeHexToColor

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import android.app.WallpaperManager
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import me.ash.reader.infrastructure.preference.LocalCustomPrimaryColor
import me.ash.reader.ui.theme.palette.dynamic.PresetColor

/*
 * Brief You: the app's colors, the way Material You makes them today.
 *
 * - With your wallpaper's colors on Android 12 and newer, the scheme is the system's own: every
 *   color role comes straight from the phone, so the app matches the rest of the system exactly
 *   (on Android 14 and newer that includes the newer surface roles).
 * - With a preset color, your own color, or a wallpaper color on older Android, the scheme is
 *   generated from that color with Google's Material Color Utilities (the Tonal Spot style that
 *   Android itself uses, on the 2025 color spec).
 *
 * The choices are in the same order as the color picker in Settings (see
 * extractTonalPalettesFromUserWallpaper), so the same theme index picks the same option.
 */

/** Where a theme's colors come from. */
sealed interface ThemeColorSource {
    /** The phone's own Material You colors (Android 12 and newer). */
    data object System : ThemeColorSource

    /** A scheme generated from one color. */
    data class Seed(val color: Color) : ThemeColorSource

    /**
     * Lede: the brand's own colours together: Lede blue as the main colour, the logo's orange as
     * the accent (tertiary), and navy-tinted surfaces in dark mode. The first and default colour.
     */
    data object Lede : ThemeColorSource

    /** Lede (12 Dec): one of the ready-made looks (Paper and ink, Night ink and the rest): a whole scheme, not a seed. */
    data class Look(val look: ColourLook) : ThemeColorSource
}

/**
 * Lede (owner, 12 Dec): three ready-made colour looks, picked in Color & style next to Lede and the
 * colours. Each is a whole scheme in one mode (five light, five dark), so picking
 * one also sets the app's light or dark for as long as it is chosen. Kept like the Lede colour: theme
 * index 4 with [key] as the custom colour value. E-ink ignores them.
 */
enum class ColourLook(
    val key: String,
    val label: String,
    val dark: Boolean,
    /** Page, container and accent, for the picker's swatch. */
    val swatch: List<Color>,
    /** Laid over the glass bars' frost, so the glass takes the look's warmth or coolness. */
    val glassWash: Color,
) {
    // Lede (owner, 14 Dec): ten looks, a day row and under each its night twin. Swatch = page, ink, accent.
    PaperInk("paper_ink", "Paper and ink", false, listOf(Color(0xFFF4EFE6), Color(0xFF1A1A1A), Color(0xFFF25200)), Color.White.copy(alpha = 0.55f)),
    Broadsheet("broadsheet", "Broadsheet", false, listOf(Color(0xFFEFE4CF), Color(0xFF2B2118), Color(0xFFA3261C)), Color(255, 246, 226).copy(alpha = 0.5f)),
    Sage("sage", "Sage", false, listOf(Color(0xFFE7ECE4), Color(0xFF1E2A22), Color(0xFFC27A12)), Color(244, 250, 242).copy(alpha = 0.5f)),
    Terracotta("terracotta", "Terracotta", false, listOf(Color(0xFFF3E7DD), Color(0xFF2A2420), Color(0xFFC2552D)), Color(255, 245, 236).copy(alpha = 0.5f)),
    Linen("linen", "Linen", false, listOf(Color(0xFFF5F5F1), Color(0xFF0E244D), Color(0xFF2D7FF9)), Color.White.copy(alpha = 0.55f)),
    NightInk("night_ink", "Night ink", true, listOf(Color(0xFF000000), Color(0xFFEDE8DD), Color(0xFFF25200)), Color(255, 240, 225).copy(alpha = 0.05f)),
    Midnight("midnight", "Midnight", true, listOf(Color(0xFF0B0E14), Color(0xFFEFE9DA), Color(0xFFD9A441)), Color(210, 222, 255).copy(alpha = 0.07f)),
    Forest("forest", "Forest", true, listOf(Color(0xFF0F1712), Color(0xFFE4EADF), Color(0xFFD49A3A)), Color(214, 240, 220).copy(alpha = 0.07f)),
    Graphite("graphite", "Graphite", true, listOf(Color(0xFF161616), Color(0xFFE6E6E6), Color(0xFFFF7A2E)), Color.White.copy(alpha = 0.06f)),
    Slate("slate", "Slate", true, listOf(Color(0xFF1B2128), Color(0xFFE3E8EE), Color(0xFF3FB3B0)), Color(205, 228, 240).copy(alpha = 0.07f)),
    ;

    val page: Color get() = swatch[0]
    val ink: Color get() = swatch[1]
    val accent: Color get() = swatch[2]

    companion object {
        /** The five day looks, and under each (same position) its night twin. */
        val dayRow: List<ColourLook> get() = entries.filter { !it.dark }
        val nightRow: List<ColourLook> get() = entries.filter { it.dark }
    }

    /** Lede (owner, 15 Dec): looks come in day/night pairs, the day look and the night look under it. */
    val twin: ColourLook get() = if (dark) dayRow[nightRow.indexOf(this)] else nightRow[dayRow.indexOf(this)]

    /** The half of this look's pair that Theme mode (Day / Night / Follow phone) shows. */
    fun forDark(isDark: Boolean): ColourLook = if (dark == isDark) this else twin
}

/** Lede: the look this custom colour value names, if any. */
fun String.colourLook(): ColourLook? = when (lowercase()) {
    "ember" -> ColourLook.NightInk // Lede (14 Dec): Ember and Dusk were replaced; their users land on the nearest look
    "dusk" -> ColourLook.Midnight
    else -> ColourLook.entries.firstOrNull { it.key.equals(this, ignoreCase = true) }
}

/** Lede: the colour look in use now (none in E-ink). */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
fun currentColourLook(): ColourLook? {
    if (me.ash.reader.brief.ui.style.BriefStyle.paper) return null
    if (me.ash.reader.infrastructure.preference.LocalThemeIndex.current != 4) return null
    // Lede (owner, 15 Dec): the half of the chosen pair that Theme mode shows now.
    return LocalCustomPrimaryColor.current.colourLook()?.forDark(me.ash.reader.infrastructure.preference.LocalDarkTheme.current.isDarkTheme())
}

/** Lede: the value of the custom colour setting that means the Lede colour (blank means it too). */
const val LEDE_COLOUR = "lede"

fun String.isLedeColour(): Boolean = isBlank() || equals(LEDE_COLOUR, ignoreCase = true)

private val LedeBlue = LedeBrand.Blue // Lede: brand colours live in LedeTokens.kt
private val LedeOrange = LedeBrand.Orange
private val LedeNavy = LedeBrand.Navy

/** The color picker's options, in its order: 4 presets, your color, then the wallpaper's. */
@Composable
fun themeColorSources(): List<ThemeColorSource> {
    val context = LocalContext.current
    val custom = LocalCustomPrimaryColor.current
    val inEditMode = LocalView.current.isInEditMode
    return remember(custom, inEditMode) {
        buildList {
            add(ThemeColorSource.Seed(PresetColor.blue))
            add(ThemeColorSource.Seed(PresetColor.pink))
            add(ThemeColorSource.Seed(PresetColor.purple))
            add(ThemeColorSource.Seed(PresetColor.yellow))
            add(custom.colourLook()?.let { ThemeColorSource.Look(it) } // Lede: a colour look
                ?: if (custom.isLedeColour()) ThemeColorSource.Lede else ThemeColorSource.Seed(custom.safeHexToColor()))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && !inEditMode) {
                val colors =
                    WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                val primary = colors?.primaryColor?.toArgb()
                if (primary != null) {
                    add(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ThemeColorSource.System
                        else ThemeColorSource.Seed(Color(primary))
                    )
                }
                colors?.secondaryColor?.toArgb()?.let { add(ThemeColorSource.Seed(Color(it))) }
                colors?.tertiaryColor?.toArgb()?.let { add(ThemeColorSource.Seed(Color(it))) }
            }
        }
    }
}

/** The color scheme for [source], light or dark, with AMOLED black surfaces if asked. */
@Composable
fun materialYouColorScheme(
    source: ThemeColorSource,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val context = LocalContext.current
    // Lede: the e-ink look replaces the whole scheme, whatever the colour source.
    if (me.ash.reader.brief.ui.style.BriefStyle.paper) return einkScheme(isDark, isAmoled) // (its flat white cards and outlines are by design: no separation step)
    // Lede: no colour choice leaves text unreadable; Warm or Gray laid on in light mode (View menu / Color & style).
    // Lede (12 Dec): a colour look is its own whole scheme (Warm / Gray paper does not apply).
    if (source is ThemeColorSource.Look) return lookScheme(source.look.forDark(isDark)).readable() // Lede (15 Dec): day/night pairs
    me.ash.reader.brief.list.ListLook.init(context)
    @Suppress("UNUSED_VARIABLE") val paperVersion = me.ash.reader.brief.list.ListLook.version
    return me.ash.reader.brief.list.LedePaper.forApp(materialYouColorSchemeRaw(context, source, isDark, isAmoled).readable())
}

/**
 * Lede (9 Dec): the colour source picked in Color & style, so a preview (scheme style, contrast) is
 * built from what you chose, not from the colours the current style already made of it.
 */
@Composable
fun currentThemeColorSource(): ThemeColorSource {
    val sources = themeColorSources()
    val themeIndex = me.ash.reader.infrastructure.preference.LocalThemeIndex.current
    return sources.getOrNull(themeIndex)
        ?: sources.getOrNull(if (sources.size > 5) 5 else 0)
        ?: ThemeColorSource.Seed(PresetColor.blue)
}

/** Lede (9 Dec): the scheme the app would use for [source] with [style] and [contrast] (for previews). */
fun previewColorScheme(context: android.content.Context, source: ThemeColorSource, isDark: Boolean, style: PaletteStyle, contrast: Double): ColorScheme =
    if (source is ThemeColorSource.Look) lookScheme(source.look.forDark(isDark)).readable() else me.ash.reader.brief.list.LedePaper.forApp(
        materialYouColorSchemeRaw(context, source, isDark, isAmoled = false, style = style, contrast = contrast).readable()
    )

/** Lede (9 Dec): the Lede colour keeps its own look whatever the scheme style. */
fun ThemeColorSource.ignoresSchemeStyle(): Boolean = this is ThemeColorSource.Lede || this is ThemeColorSource.Look

private fun materialYouColorSchemeRaw(
    context: android.content.Context,
    source: ThemeColorSource,
    isDark: Boolean,
    isAmoled: Boolean,
    style: PaletteStyle = me.ash.reader.brief.ui.style.BriefStyle.scheme.style,
    contrast: Double = me.ash.reader.brief.ui.style.BriefStyle.contrast.value,
): ColorScheme {
    return when (source) {
        ThemeColorSource.System ->
            // Brief You: with a non-default scheme style or contrast, build the scheme from the
            // wallpaper's main colour ourselves, so those choices change something here too.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 &&
                (style != PaletteStyle.TonalSpot || contrast != 0.0) &&
                WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    ?.primaryColor != null
            ) {
                val primary =
                    WallpaperManager.getInstance(context)
                        .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)!!
                        .primaryColor!!
                seededScheme(Color(primary.toArgb()), isDark, isAmoled, style, contrast)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) {
                    androidx.compose.material3.dynamicDarkColorScheme(context).let {
                        if (isAmoled) it.amoled() else it
                    }
                } else {
                    androidx.compose.material3.dynamicLightColorScheme(context)
                }
            } else {
                seededScheme(PresetColor.blue, isDark, isAmoled, style, contrast)
            }
        is ThemeColorSource.Seed -> seededScheme(source.color, isDark, isAmoled, style, contrast)
        ThemeColorSource.Lede -> ledeScheme(isDark, isAmoled, contrast)
        is ThemeColorSource.Look -> lookScheme(source.look.forDark(isDark))
    }.let { if (!isDark && source !is ThemeColorSource.Look) it.lighterCards() else it }
}

/**
 * Lede (owner, 22 Dec, mock-up lighter-cards, pick A): in light mode Material's card colours sat a heavy grey step below
 * the page with every theme colour. The cards and folder headers move halfway back to the page; the page, text, and
 * the coloured roles stay. Dark mode and the hand-made colour looks are not touched.
 */
private fun ColorScheme.lighterCards(): ColorScheme = copy(
    surfaceContainerLow = androidx.compose.ui.graphics.lerp(surface, surfaceContainerLow, 0.5f),
    surfaceContainer = androidx.compose.ui.graphics.lerp(surface, surfaceContainer, 0.5f),
    surfaceContainerHigh = androidx.compose.ui.graphics.lerp(surface, surfaceContainerHigh, 0.5f),
    surfaceContainerHighest = androidx.compose.ui.graphics.lerp(surface, surfaceContainerHighest, 0.6f),
)

/** Lede (12 Dec): the whole scheme of a colour look, every role set (light or dark is the look's own). */
fun lookScheme(look: ColourLook): ColorScheme = when (look) {
    ColourLook.PaperInk -> PaperInkScheme
    else -> builtLooks.getOrPut(look) { if (look.dark) darkLook(look.page, look.ink, look.accent) else lightLook(look.page, look.ink, look.accent) }
}

private val builtLooks = java.util.concurrent.ConcurrentHashMap<ColourLook, ColorScheme>()

private fun mixed(a: Color, b: Color, t: Float): Color = androidx.compose.ui.graphics.lerp(a, b, t)

/** Lede (14 Dec): a light look from its page, ink and accent, on Paper and ink's plan: ink for text and filled buttons, the accent only for small marks. */
private fun lightLook(page: Color, ink: Color, accent: Color): ColorScheme =
    androidx.compose.material3.lightColorScheme(
        primary = ink, onPrimary = page,
        primaryContainer = mixed(page, ink, 0.12f), onPrimaryContainer = ink,
        inversePrimary = mixed(ink, page, 0.6f),
        secondary = mixed(ink, page, 0.25f), onSecondary = page,
        secondaryContainer = mixed(page, ink, 0.08f), onSecondaryContainer = ink,
        tertiary = accent, onTertiary = Color.White,
        tertiaryContainer = accent, onTertiaryContainer = Color.White,
        background = page, onBackground = ink,
        surface = page, onSurface = ink,
        surfaceVariant = mixed(page, ink, 0.08f), onSurfaceVariant = mixed(ink, page, 0.32f),
        surfaceTint = page,
        inverseSurface = ink, inverseOnSurface = page,
        error = Color(0xFFB3261E), onError = Color.White,
        errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
        outline = mixed(ink, page, 0.45f), outlineVariant = mixed(page, ink, 0.16f),
        scrim = Color.Black,
        surfaceBright = mixed(page, Color.White, 0.5f), surfaceDim = mixed(page, ink, 0.09f),
        surfaceContainerLowest = mixed(page, Color.White, 0.5f), surfaceContainerLow = mixed(page, ink, 0.03f),
        surfaceContainer = mixed(page, ink, 0.05f), surfaceContainerHigh = mixed(page, ink, 0.08f),
        surfaceContainerHighest = mixed(page, ink, 0.12f),
    ).lookFixed(mixed(page, ink, 0.08f), mixed(page, ink, 0.12f), ink, mixed(ink, page, 0.32f))

/** Lede (14 Dec): a dark look from its page, type and accent: the accent only for the one main action and small marks. */
private fun darkLook(page: Color, ink: Color, accent: Color): ColorScheme =
    androidx.compose.material3.darkColorScheme(
        primary = accent, onPrimary = mixed(accent, Color.Black, 0.82f),
        primaryContainer = mixed(page, accent, 0.28f), onPrimaryContainer = mixed(accent, Color.White, 0.7f),
        inversePrimary = mixed(accent, Color.Black, 0.4f),
        secondary = mixed(ink, accent, 0.2f), onSecondary = mixed(page, Color.Black, 0.2f),
        secondaryContainer = mixed(page, ink, 0.16f), onSecondaryContainer = ink,
        tertiary = mixed(accent, ink, 0.35f), onTertiary = mixed(accent, Color.Black, 0.85f),
        tertiaryContainer = mixed(page, accent, 0.4f), onTertiaryContainer = mixed(accent, Color.White, 0.8f),
        background = page, onBackground = ink,
        surface = page, onSurface = ink,
        surfaceVariant = mixed(page, ink, 0.14f), onSurfaceVariant = mixed(ink, page, 0.3f),
        surfaceTint = page, // no tinted elevation
        inverseSurface = ink, inverseOnSurface = mixed(page, ink, 0.1f),
        error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
        outline = mixed(ink, page, 0.5f), outlineVariant = mixed(page, ink, 0.2f),
        scrim = Color.Black,
        surfaceBright = mixed(page, ink, 0.2f), surfaceDim = mixed(page, Color.Black, 0.3f),
        surfaceContainerLowest = mixed(page, Color.Black, 0.35f), surfaceContainerLow = mixed(page, ink, 0.04f),
        surfaceContainer = mixed(page, ink, 0.07f), surfaceContainerHigh = mixed(page, ink, 0.10f),
        surfaceContainerHighest = mixed(page, ink, 0.14f),
    ).lookFixed(mixed(page, ink, 0.16f), mixed(page, ink, 0.10f), ink, mixed(ink, page, 0.3f))

/** Lede: the "fixed" roles of a look, from its own container and text colours. */
private fun ColorScheme.lookFixed(container: Color, containerDim: Color, ink: Color, inkVariant: Color): ColorScheme = copy(
    primaryFixed = container, primaryFixedDim = containerDim, onPrimaryFixed = ink, onPrimaryFixedVariant = inkVariant,
    secondaryFixed = container, secondaryFixedDim = containerDim, onSecondaryFixed = ink, onSecondaryFixedVariant = inkVariant,
    tertiaryFixed = container, tertiaryFixedDim = containerDim, onTertiaryFixed = ink, onTertiaryFixedVariant = inkVariant,
)

/** Lede: Paper and ink: light and editorial; ink for text and filled buttons, Lede orange only for small marks. */
private val PaperInkScheme: ColorScheme by lazy {
    androidx.compose.material3.lightColorScheme(
        primary = LedeBrand.Ink, onPrimary = LedeBrand.Paper,
        primaryContainer = Color(0xFFDDD4C3), onPrimaryContainer = LedeBrand.Ink,
        inversePrimary = LedeBrand.InkLight,
        secondary = Color(0xFF4A443D), onSecondary = LedeBrand.Paper,
        secondaryContainer = Color(0xFFE4DCCD), onSecondaryContainer = LedeBrand.Ink,
        tertiary = LedeBrand.Orange, onTertiary = Color.White, // badges, new counts, section labels
        tertiaryContainer = LedeBrand.Orange, onTertiaryContainer = Color.White,
        background = LedeBrand.Paper, onBackground = LedeBrand.Ink,
        surface = LedeBrand.Paper, onSurface = LedeBrand.Ink,
        surfaceVariant = Color(0xFFE4DCCD), onSurfaceVariant = Color(0xFF5E554B),
        surfaceTint = LedeBrand.Paper,
        inverseSurface = LedeBrand.Ink, inverseOnSurface = LedeBrand.Paper,
        error = Color(0xFFB3261E), onError = Color.White,
        errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFF7A7064), outlineVariant = Color(0xFFCFC6B5),
        scrim = Color.Black,
        surfaceBright = Color(0xFFFAF7F1), surfaceDim = Color(0xFFE2DACB),
        surfaceContainerLowest = Color(0xFFFAF7F1), surfaceContainerLow = Color(0xFFEFE9DE),
        surfaceContainer = Color(0xFFEAE3D6), surfaceContainerHigh = Color(0xFFE4DCCD),
        surfaceContainerHighest = Color(0xFFDDD4C3),
    ).lookFixed(Color(0xFFE4DCCD), Color(0xFFDDD4C3), LedeBrand.Ink, Color(0xFF5E554B))
}

/**
 * Lede: blue from the logo for the main roles, its orange for the tertiary (accent) roles, and in
 * dark mode the surfaces of a navy scheme, so the app is one family with the logo. The chosen
 * colour-scheme style and contrast still apply to each part.
 */
private fun ledeScheme(isDark: Boolean, isAmoled: Boolean, contrast: Double = me.ash.reader.brief.ui.style.BriefStyle.contrast.value): ColorScheme {
    // Lede: the brand colours keep their colour: Monochrome (and the other styles) would grey or
    // shift them, so the Lede colour has its own style; contrast still applies.
    // Fidelity keeps the logo's own blue and orange vivid; the navy surfaces use Tonal spot.
    fun brand(seed: Color, dark: Boolean, style: PaletteStyle = PaletteStyle.Fidelity) = dynamicColorScheme(
        seedColor = seed,
        isDark = dark,
        isAmoled = false,
        style = style,
        contrastLevel = contrast,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )
    val blue = brand(LedeBlue, isDark)
    val orange = brand(LedeOrange, isDark)
    var s = blue.copy(
        tertiary = orange.primary,
        onTertiary = orange.onPrimary,
        tertiaryContainer = orange.primaryContainer,
        onTertiaryContainer = orange.onPrimaryContainer,
    )
    // Lede: the logo's exact blue and orange carry the filled parts (the Unread card, buttons, the
    // counts), so the brand reads as itself rather than a tone Material picked near it (dark mode
    // had turned the blue lavender). The text and outline roles stay Material's, with contrast.
    s = s.copy(
        primaryContainer = LedeBlue,
        onPrimaryContainer = Color.White,
        tertiaryContainer = LedeOrange,
        onTertiaryContainer = Color.White,
        secondaryContainer = if (isDark) Color(0xFF1B3A6B) else Color(0xFFDCE8FF),
        onSecondaryContainer = if (isDark) Color(0xFFD6E4FF) else Color(0xFF0A2A5C),
    )
    s = if (isDark) s.copy(tertiary = Color(0xFFFF8A4C), onTertiary = Color(0xFF3A1200))
        else s.copy(primary = LedeBlue, onPrimary = Color.White, tertiary = LedeOrange, onTertiary = Color.White)
    if (isDark) {
        val navy = brand(LedeNavy, true, PaletteStyle.TonalSpot)
        s = s.copy(
            background = navy.background,
            surface = navy.surface,
            surfaceDim = navy.surfaceDim,
            surfaceBright = navy.surfaceBright,
            surfaceContainerLowest = navy.surfaceContainerLowest,
            surfaceContainerLow = navy.surfaceContainerLow,
            surfaceContainer = navy.surfaceContainer,
            surfaceContainerHigh = navy.surfaceContainerHigh,
            surfaceContainerHighest = navy.surfaceContainerHighest,
            surfaceVariant = navy.surfaceVariant,
        )
    }
    return if (isDark && isAmoled) s.amoled() else s
}

private fun seededScheme(
    seed: Color,
    isDark: Boolean,
    isAmoled: Boolean,
    style: PaletteStyle = me.ash.reader.brief.ui.style.BriefStyle.scheme.style,
    contrast: Double = me.ash.reader.brief.ui.style.BriefStyle.contrast.value,
): ColorScheme =
    dynamicColorScheme(
        seedColor = seed,
        isDark = isDark,
        isAmoled = false,
        style = style, // Brief You: the chosen colour-scheme style
        contrastLevel = contrast, // Brief You: the chosen contrast
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    ).let { if (isDark && isAmoled) it.amoled() else it } // Lede: one AMOLED look for every colour source

/**
 * A scheme from an article's picture, for the reading page: Material's Content style, which keeps
 * the picture's own colour (like music apps do with album art), with the same contrast rules.
 */
fun pictureColorScheme(seed: Color, isDark: Boolean, isAmoled: Boolean): ColorScheme =
    dynamicColorScheme(
        seedColor = seed,
        isDark = isDark,
        isAmoled = isAmoled,
        style = PaletteStyle.Content,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    ).readable().let { me.ash.reader.brief.list.LedePaper.forReading(it) } // Lede (Warm / Gray)

/** Black surfaces for AMOLED screens, keeping the containers just above black so cards show. */
/**
 * Lede: AMOLED black. The page is pure black, and the raised surfaces (top bar when scrolled, the
 * bottom bar, feed counts, cards) keep a little of their own tinted colour, pulled most of the way
 * towards black, so they still read as layers instead of flat grey slabs.
 */
private fun ColorScheme.amoled(): ColorScheme {
    fun dim(c: Color, keep: Float) = androidx.compose.ui.graphics.lerp(Color.Black, c, keep)
    return copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = dim(surfaceContainerLow, 0.45f),
        surfaceContainer = dim(surfaceContainer, 0.55f),
        surfaceContainerHigh = dim(surfaceContainerHigh, 0.62f),
        surfaceContainerHighest = dim(surfaceContainerHighest, 0.7f),
        surfaceVariant = dim(surfaceVariant, 0.7f),
        secondaryContainer = dim(secondaryContainer, 0.75f),
    )
}

/**
 * The web view's colours on the reading page: the picture's scheme straight away (not the fading
 * one), so the article is drawn once in its final colours instead of again on every frame.
 */
val LocalWebViewColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/** [target], with every colour fading to its new value over [durationMillis]. */
@Composable
fun animateColorScheme(target: ColorScheme, durationMillis: Int = 400): ColorScheme {
    val spec = tween<Color>(durationMillis)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        inversePrimary = animateColorAsState(target.inversePrimary, spec, label = "inversePrimary").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        onSecondary = animateColorAsState(target.onSecondary, spec, label = "onSecondary").value,
        secondaryContainer = animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer").value,
        onSecondaryContainer = animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer").value,
        tertiary = animateColorAsState(target.tertiary, spec, label = "tertiary").value,
        onTertiary = animateColorAsState(target.onTertiary, spec, label = "onTertiary").value,
        tertiaryContainer = animateColorAsState(target.tertiaryContainer, spec, label = "tertiaryContainer").value,
        onTertiaryContainer = animateColorAsState(target.onTertiaryContainer, spec, label = "onTertiaryContainer").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant").value,
        surfaceTint = animateColorAsState(target.surfaceTint, spec, label = "surfaceTint").value,
        inverseSurface = animateColorAsState(target.inverseSurface, spec, label = "inverseSurface").value,
        inverseOnSurface = animateColorAsState(target.inverseOnSurface, spec, label = "inverseOnSurface").value,
        error = animateColorAsState(target.error, spec, label = "error").value,
        onError = animateColorAsState(target.onError, spec, label = "onError").value,
        errorContainer = animateColorAsState(target.errorContainer, spec, label = "errorContainer").value,
        onErrorContainer = animateColorAsState(target.onErrorContainer, spec, label = "onErrorContainer").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value,
        outlineVariant = animateColorAsState(target.outlineVariant, spec, label = "outlineVariant").value,
        scrim = animateColorAsState(target.scrim, spec, label = "scrim").value,
        surfaceBright = animateColorAsState(target.surfaceBright, spec, label = "surfaceBright").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "surfaceContainer").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "surfaceContainerHigh").value,
        surfaceContainerHighest = animateColorAsState(target.surfaceContainerHighest, spec, label = "surfaceContainerHighest").value,
        surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "surfaceContainerLow").value,
        surfaceContainerLowest = animateColorAsState(target.surfaceContainerLowest, spec, label = "surfaceContainerLowest").value,
        surfaceDim = animateColorAsState(target.surfaceDim, spec, label = "surfaceDim").value,
    )
}



/** Lede: the E-ink scheme, for previews. */
fun einkColorScheme(dark: Boolean): ColorScheme = if (dark) EinkInkScheme else EinkPaperScheme

/** Lede: E-ink's four papers: sepia or white by day, dark grey or black at night. */
fun einkScheme(dark: Boolean, black: Boolean): ColorScheme = when {
    dark && black -> EinkBlackScheme
    dark -> EinkInkScheme
    me.ash.reader.brief.ui.style.BriefStyle.paperWhite -> EinkWhiteScheme
    else -> EinkPaperScheme
}

/** Lede: E-ink on white paper. */
private val EinkWhiteScheme: ColorScheme by lazy {
    EinkPaperScheme.copy(
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE6E6E6), secondaryContainer = Color(0xFFF0F0F0), tertiaryContainer = Color(0xFFF0F0F0),
        onTertiary = Color.White,
        background = Color.White, surface = Color.White,
        surfaceVariant = Color(0xFFF0F0F0), surfaceDim = Color(0xFFE6E6E6), surfaceBright = Color.White,
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF0F0F0), surfaceContainerHighest = Color(0xFFE6E6E6),
        outlineVariant = Color(0xFFBDBDBD), inverseOnSurface = Color.White, surfaceTint = Color.White,
        primaryFixed = Color(0xFFE6E6E6), primaryFixedDim = Color(0xFFD9D9D9),
        secondaryFixed = Color(0xFFE6E6E6), secondaryFixedDim = Color(0xFFD9D9D9),
        tertiaryFixed = Color(0xFFE6E6E6), tertiaryFixedDim = Color(0xFFD9D9D9),
    )
}

/** Lede: E-ink on black (AMOLED). */
private val EinkBlackScheme: ColorScheme by lazy {
    EinkInkScheme.copy(
        onPrimary = Color.Black, onTertiary = Color.Black,
        primaryContainer = Color(0xFF1E1E1E), secondaryContainer = Color(0xFF1E1E1E), tertiaryContainer = Color(0xFF1E1E1E),
        background = Color.Black, surface = Color.Black,
        surfaceVariant = Color(0xFF141414), surfaceDim = Color.Black, surfaceBright = Color(0xFF1E1E1E),
        surfaceContainerLowest = Color.Black, surfaceContainerLow = Color.Black, surfaceContainer = Color.Black,
        surfaceContainerHigh = Color(0xFF121212), surfaceContainerHighest = Color(0xFF1A1A1A),
        outlineVariant = Color(0xFF3A3A3A), inverseOnSurface = Color.Black, surfaceTint = Color.Black,
        primaryFixed = Color(0xFF1E1E1E), primaryFixedDim = Color(0xFF141414),
        secondaryFixed = Color(0xFF1E1E1E), secondaryFixedDim = Color(0xFF141414),
        tertiaryFixed = Color(0xFF1E1E1E), tertiaryFixedDim = Color(0xFF141414),
    )
}

/**
 * Lede: the "fixed" roles (banners, some chips) were left at Material's default purple in E-ink;
 * they take the same paper greys and ink as the rest.
 */
private fun ColorScheme.einkFixed(dark: Boolean): ColorScheme {
    val paper = if (dark) Color(0xFF2B2B2B) else Color(0xFFE4DED1)
    val paperDim = if (dark) Color(0xFF232323) else Color(0xFFD8D1C2)
    val ink = if (dark) Color(0xFFEDE8DD) else Color(0xFF1A1A1A)
    return copy(
        primaryFixed = paper, primaryFixedDim = paperDim, onPrimaryFixed = ink, onPrimaryFixedVariant = ink,
        secondaryFixed = paper, secondaryFixedDim = paperDim, onSecondaryFixed = ink, onSecondaryFixedVariant = ink,
        tertiaryFixed = paper, tertiaryFixedDim = paperDim, onTertiaryFixed = ink, onTertiaryFixedVariant = ink,
    )
}

/** Lede: the e-ink look, paper-toned. Only the orange of the logo is a colour; the rest is grey and ink. */
private val EinkPaperScheme: ColorScheme = androidx.compose.material3.lightColorScheme(
    // Lede: ink for everything that was a colour (buttons, switches, sliders, the tab pill), grey paper for containers.
    primary = Color(0xFF1A1A1A), onPrimary = Color(0xFFF4EFE6),
    primaryContainer = Color(0xFFE4DED1), onPrimaryContainer = Color(0xFF1A1A1A),
    secondary = Color(0xFF4A4A4A), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECE7DC), onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF1A1A1A), onTertiary = Color(0xFFF4EFE6), // Lede: ink (it coloured feed names orange)
    tertiaryContainer = Color(0xFFECE7DC), onTertiaryContainer = Color(0xFF1A1A1A),
    background = Color(0xFFF4EFE6), onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFF4EFE6), onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFECE7DC), onSurfaceVariant = Color(0xFF555555),
    surfaceDim = Color(0xFFE4DED1), surfaceBright = Color(0xFFF4EFE6),
    surfaceContainerLowest = Color(0xFFF4EFE6), surfaceContainerLow = Color(0xFFF4EFE6),
    surfaceContainer = Color(0xFFF4EFE6), surfaceContainerHigh = Color(0xFFECE7DC),
    surfaceContainerHighest = Color(0xFFE4DED1),
    outline = Color(0xFF5A5A5A), outlineVariant = Color(0xFFB9B1A2), // Lede: hairlines that show on paper
    inverseSurface = Color(0xFF1A1A1A), inverseOnSurface = Color(0xFFF4EFE6), inversePrimary = Color(0xFFEDE8DD),
    surfaceTint = Color(0xFFF4EFE6), // no tinted elevation
    error = Color(0xFFB3261E), onError = Color(0xFFFFFFFF),
).einkFixed(dark = false)

/** Lede: the e-ink look in the dark: ink with paper-coloured text. */
private val EinkInkScheme: ColorScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFFEDE8DD), onPrimary = Color(0xFF161616),
    primaryContainer = Color(0xFF2B2B2B), onPrimaryContainer = Color(0xFFEDE8DD),
    secondary = Color(0xFFB8B2A6), onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF2B2B2B), onSecondaryContainer = Color(0xFFEDE8DD),
    tertiary = Color(0xFFEDE8DD), onTertiary = Color(0xFF161616),
    tertiaryContainer = Color(0xFF2B2B2B), onTertiaryContainer = Color(0xFFEDE8DD),
    background = Color(0xFF161616), onBackground = Color(0xFFEDE8DD),
    surface = Color(0xFF161616), onSurface = Color(0xFFEDE8DD),
    surfaceVariant = Color(0xFF232323), onSurfaceVariant = Color(0xFFB8B2A6),
    surfaceDim = Color(0xFF121212), surfaceBright = Color(0xFF2A2A2A),
    surfaceContainerLowest = Color(0xFF161616), surfaceContainerLow = Color(0xFF161616),
    surfaceContainer = Color(0xFF161616), surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF242424),
    outline = Color(0xFF9A958B), outlineVariant = Color(0xFF4A473F),
    inverseSurface = Color(0xFFEDE8DD), inverseOnSurface = Color(0xFF161616), inversePrimary = Color(0xFF1A1A1A),
    surfaceTint = Color(0xFF161616),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
).einkFixed(dark = true)


/** Lede: WCAG contrast between two colours (1 … 21). */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/**
 * Lede: [fg] moved towards white or black (whichever reads better on [bg]) just far enough to reach
 * [min] contrast; unchanged if it already does. Keeps its hue as long as it can.
 */
fun readableOn(fg: Color, bg: Color, min: Float): Color {
    if (contrastRatio(fg, bg) >= min) return fg
    val toward = if (contrastRatio(Color.White, bg) >= contrastRatio(Color.Black, bg)) Color.White else Color.Black
    var lo = 0f
    var hi = 1f
    repeat(12) {
        val mid = (lo + hi) / 2
        if (contrastRatio(androidx.compose.ui.graphics.lerp(fg, toward, mid), bg) >= min) hi = mid else lo = mid
    }
    return androidx.compose.ui.graphics.lerp(fg, toward, hi).copy(alpha = fg.alpha)
}

/**
 * Lede: makes sure every text colour can be read on the surface it is meant for. Some colour, style
 * and contrast combinations (and AMOLED's darkened containers) left words faint or invisible: text
 * gets at least 4.5 : 1 on the page and 3 : 1 on filled parts (buttons, chips, cards), outlines 2 : 1.
 * Colours that already pass are left exactly as they are.
 */
fun ColorScheme.readable(): ColorScheme = separated().readableText()

/**
 * Lede (owner, 19 Dec): cards, boxes and selected chips keep a visible step from what is behind them.
 * Measured in every colour, Light, Dark and AMOLED: cards were only ~1.1 : 1 from the page (least in
 * AMOLED) and a selected chip by day was nearly the card's colour. Each moves (lighter at night,
 * darker by day) just far enough: cards 1.2 : 1, raised boxes 1.3 / 1.4 : 1, selected chips 1.5 : 1
 * on the page and on a card, divider lines 1.6 : 1 on a card. Already-clear colours stay as they are;
 * AMOLED's page stays black. Text is checked afterwards against these final fills.
 */
private fun ColorScheme.separated(): ColorScheme {
    val page = background
    // Lede (owner, 22 Dec, mock-up lighter-cards, pick A): by day the 19 Dec steps read as heavy grey cards, so in light
    // mode they are about a third (cards 1.07 : 1, raised boxes 1.11 / 1.15 : 1; owner: "something between a and b"). Dark and AMOLED keep the 19 Dec steps.
    val day = page.luminance() > 0.5f
    val card = readableOn(surfaceContainer, page, if (day) 1.07f else 1.2f)
    return copy(
        surfaceContainer = card,
        surfaceContainerHigh = readableOn(surfaceContainerHigh, page, if (day) 1.11f else 1.3f),
        surfaceContainerHighest = readableOn(surfaceContainerHighest, page, if (day) 1.15f else 1.4f),
        secondaryContainer = readableOn(readableOn(secondaryContainer, page, 1.5f), card, 1.5f),
        outlineVariant = readableOn(outlineVariant, card, 1.6f),
    )
}

private fun ColorScheme.readableText(): ColorScheme = copy(
    // First the accent colours used as text on the page …
    // Lede (owner, 8 Dec): 4.5 : 1, since these colour small words too (section names, links, counts).
    primary = readableOn(primary, surface, 4.5f),
    secondary = readableOn(secondary, surface, 4.5f),
    tertiary = readableOn(tertiary, surface, 4.5f),
    error = readableOn(error, surface, 4.5f),
    outline = readableOn(outline, surface, 2f),
).run {
    // … then the text on every filled part, against the final fills.
    copy(
        onPrimary = readableOn(onPrimary, primary, 3f),
        onPrimaryContainer = readableOn(onPrimaryContainer, primaryContainer, 3f),
        onSecondary = readableOn(onSecondary, secondary, 3f),
        onSecondaryContainer = readableOn(onSecondaryContainer, secondaryContainer, 3f),
        onTertiary = readableOn(onTertiary, tertiary, 3f),
        onTertiaryContainer = readableOn(onTertiaryContainer, tertiaryContainer, 3f),
        onError = readableOn(onError, error, 3f),
        onErrorContainer = readableOn(onErrorContainer, errorContainer, 3f),
        onBackground = readableOn(onBackground, background, 4.5f),
        onSurface = readableOn(onSurface, surface, 4.5f),
        onSurfaceVariant = readableOn(onSurfaceVariant, surfaceContainerHighest, 4.5f), // Lede (8 Dec): small grey lines on the darkest card
        // Lede (owner, 8 Dec): many settings pages use this role as their page colour by day. Material's
        // 2025 colours made it a mid grey-brown with Tonal spot, Neutral, Vibrant and Expressive (the muddy
        // Settings page with a colour other than Lede's); by day it is a light page colour again.
        inverseOnSurface = if (surface.luminance() > 0.5f && inverseOnSurface.luminance() < 0.75f) readableOn(surfaceContainerLow, inverseSurface, 4.5f)
            else readableOn(inverseOnSurface, inverseSurface, 4.5f),
        inversePrimary = readableOn(inversePrimary, inverseSurface, 3f),
    )
}
