package me.ash.reader.brief.list

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import me.ash.reader.brief.ui.readable

/**
 * Lede: Warm and Gray, the day looks (View menu → Style → Theme, and Color & style → Theme mode).
 * They change only the backgrounds and the text: the colour picked in Color & style keeps the
 * buttons, switches, chips, links and icons. Light mode only; E-ink has its own papers.
 */
object LedePaper {
    /** The app's scheme before Warm or Gray was laid on, so one list can go back to Normal. */
    @Volatile var untinted: ColorScheme? = null

    /** The theme of the article on screen (its feed's own, else the app's); set by the reading page. */
    @Volatile var reading: LedeTheme? = null

    fun ColorScheme.isLight() = surface.luminance() > 0.5f

    /** [this] scheme with [theme]'s backgrounds and text (Normal: unchanged). */
    fun ColorScheme.tinted(theme: LedeTheme): ColorScheme = when (theme) {
        LedeTheme.Normal -> this
        LedeTheme.Warm -> paper(
            page = 0xFFF4EAD8, lowest = 0xFFFBF4E8, low = 0xFFF7EEDF, mid = 0xFFF1E6D2, high = 0xFFECDFC8, highest = 0xFFE6D8BE,
            variant = 0xFFE9DCC5, dim = 0xFFE3D6BF, text = 0xFF3B2F22, muted = 0xFF6B5A45, outline = 0xFF8C7B64, outlineVariant = 0xFFD4C5AA,
        )
        LedeTheme.Gray -> paper(
            page = 0xFFE3E5E8, lowest = 0xFFF0F1F3, low = 0xFFEAEBEE, mid = 0xFFDEE0E3, high = 0xFFD7D9DD, highest = 0xFFD0D3D7,
            variant = 0xFFD5D8DC, dim = 0xFFCDD0D4, text = 0xFF202327, muted = 0xFF474C53, outline = 0xFF747A82, outlineVariant = 0xFFBCC0C6,
        )
    }.readable()

    private fun ColorScheme.paper(
        page: Long, lowest: Long, low: Long, mid: Long, high: Long, highest: Long,
        variant: Long, dim: Long, text: Long, muted: Long, outline: Long, outlineVariant: Long,
    ) = copy(
        background = Color(page), surface = Color(page),
        surfaceContainerLowest = Color(lowest), surfaceContainerLow = Color(low), surfaceContainer = Color(mid),
        surfaceContainerHigh = Color(high), surfaceContainerHighest = Color(highest),
        surfaceVariant = Color(variant), surfaceDim = Color(dim), surfaceBright = Color(lowest),
        onBackground = Color(text), onSurface = Color(text), onSurfaceVariant = Color(muted),
        outline = Color(outline), outlineVariant = Color(outlineVariant), inverseOnSurface = Color(page),
    )

    /** The app's scheme with the app-wide theme laid on (light mode only, never in E-ink). */
    fun forApp(raw: ColorScheme): ColorScheme {
        untinted = raw
        if (me.ash.reader.brief.ui.style.BriefStyle.paper || !raw.isLight()) return raw
        return raw.tinted(ListLook.theme(null))
    }

    /** The reading page's picture scheme with the article's theme laid on. */
    fun forReading(raw: ColorScheme): ColorScheme {
        if (me.ash.reader.brief.ui.style.BriefStyle.paper || !raw.isLight()) return raw
        return raw.tinted(reading ?: ListLook.theme(null))
    }
}

/**
 * Lede: one list's own theme (View menu with "<feed> only"): that list is drawn in it, fading over
 * from the app's colours. Also hands the list's key down, for the rows and the pinch.
 */
@Composable
fun ListThemed(key: String?, content: @Composable () -> Unit) {
    ListLook.init(LocalContext.current)
    @Suppress("UNUSED_VARIABLE") val v = ListLook.version
    val own = key?.let { ListLook.style(it).theme }
    val base = LedePaper.untinted
    val light = with(LedePaper) { MaterialTheme.colorScheme.isLight() }
    CompositionLocalProvider(LocalListKey provides key) {
        if (own == null || base == null || me.ash.reader.brief.ui.style.BriefStyle.paper || !light) {
            content()
        } else {
            // Made once per theme: a new scheme on every recomposition would redraw the whole list.
            val scheme = androidx.compose.runtime.remember(base, own) { with(LedePaper) { base.tinted(own) } }
            MaterialTheme(colorScheme = scheme, content = content)
        }
    }
}
