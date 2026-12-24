package me.ash.reader.infrastructure.preference

import me.ash.reader.brief.ui.emphasizeHeadings // Brief You
import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.basicFonts
import me.ash.reader.ui.ext.ExternalFonts
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.restart
import me.ash.reader.brief.ui.GoogleSansFontFamily // Brief You
import me.ash.reader.brief.ui.SystemTypography // Brief You
import me.ash.reader.brief.ui.applyFontFamily // Brief You
import me.ash.reader.brief.ui.AtkinsonFontFamily
import me.ash.reader.brief.ui.InterFontFamily
import me.ash.reader.brief.ui.JostFontFamily
import me.ash.reader.brief.ui.LatoFontFamily
import me.ash.reader.brief.ui.ManropeFontFamily
import me.ash.reader.brief.ui.NotoSansFontFamily
import me.ash.reader.brief.ui.NunitoSansFontFamily
import me.ash.reader.brief.ui.PlexSansFontFamily
import me.ash.reader.brief.ui.PoppinsFontFamily
import me.ash.reader.brief.ui.RobotoFontFamily
import me.ash.reader.brief.ui.UbuntuFontFamily
import me.ash.reader.brief.ui.VollkornFontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
val LocalBasicFonts = compositionLocalOf<BasicFontsPreference> { BasicFontsPreference.default }

sealed class BasicFontsPreference(val value: Int) : Preference() {
    object System : BasicFontsPreference(0)

    object GoogleSans : BasicFontsPreference(1)

    object External : BasicFontsPreference(5)

    // Brief You: the same extra fonts as for reading, for the whole app.
    object Atkinson : BasicFontsPreference(8)
    object Inter : BasicFontsPreference(9)
    object Jost : BasicFontsPreference(10)
    object Poppins : BasicFontsPreference(11)
    object Vollkorn : BasicFontsPreference(12)
    object Manrope : BasicFontsPreference(13)
    object NunitoSans : BasicFontsPreference(14)

    // Lede (owner, 8 Dec): from Inoreader's and NewsBlur's lists (open licences).
    object Roboto : BasicFontsPreference(15)
    object NotoSans : BasicFontsPreference(16)
    object Ubuntu : BasicFontsPreference(17)
    object PlexSans : BasicFontsPreference(18)
    object Lato : BasicFontsPreference(19)

    /** Lede (owner, 8 Dec): the look's own font, until one is chosen: Expressive Google Sans, Classic Roboto, E-ink Noto Sans. */
    object ByLook : BasicFontsPreference(20)

    fun resolved(): BasicFontsPreference =
        if (this != ByLook) this else BriefStyle.let {
            when {
                it.paper -> NotoSans
                it.design == DesignStyle.Classic -> Roboto
                else -> GoogleSans
            }
        }

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.basicFonts, value)
            if (this@BasicFontsPreference == External) {
                context.restart()
            }
        }
    }

    fun toDesc(context: Context): String =
        when (this) {
            System -> context.getString(R.string.system_default)
            GoogleSans -> context.getString(R.string.google_sans)
            External -> context.getString(R.string.external_fonts)
            Atkinson -> "Atkinson Hyperlegible" // Brief You
            Inter -> "Inter" // Brief You
            Jost -> "Jost" // Brief You
            Poppins -> "Poppins" // Brief You
            Vollkorn -> "Vollkorn" // Brief You
            Manrope -> "Manrope" // Brief You
            NunitoSans -> "Nunito Sans" // Brief You
            Roboto -> "Roboto"
            NotoSans -> "Noto Sans"
            Ubuntu -> "Ubuntu"
            PlexSans -> "IBM Plex Sans"
            Lato -> "Lato"
            ByLook -> "Matches the look (" + resolved().toDesc(context) + ")"
        }

    // Brief You: a few words about each font, shown under its name in the font list.
    fun tagline(): String? =
        when (this) {
            GoogleSans -> "Round and friendly, the app's own look"
            Manrope -> "Modern and neat"
            NunitoSans -> "Soft and rounded"
            Roboto -> "Android's classic font"
            NotoSans -> "Plain and even"
            Ubuntu -> "Friendly, with a little character"
            PlexSans -> "Technical and tidy"
            Lato -> "Warm and open"
            ByLook -> "Expressive: Google Sans · Classic: Roboto · E-ink: Noto Sans"
            Atkinson -> "Very clear letters, good for low vision"
            Inter -> "Neutral and crisp"
            Jost -> "Geometric and elegant"
            Poppins -> "Round, bold and geometric"
            Vollkorn -> "A sturdy, bookish serif"
            System -> "Your phone's own font"
            External -> "A font file you choose"
        }

    fun asFontFamily(context: Context): FontFamily =
        when (this) {
            System -> FontFamily.Default
            GoogleSans -> GoogleSansFontFamily
            External ->
                ExternalFonts.loadBasicTypography(context).displayLarge.fontFamily
                    ?: FontFamily.Default
            Atkinson -> AtkinsonFontFamily // Brief You
            Inter -> InterFontFamily // Brief You
            Jost -> JostFontFamily // Brief You
            Poppins -> PoppinsFontFamily // Brief You
            Vollkorn -> VollkornFontFamily // Brief You
            Manrope -> ManropeFontFamily // Brief You
            NunitoSans -> NunitoSansFontFamily // Brief You
            Roboto -> RobotoFontFamily
            NotoSans -> NotoSansFontFamily
            Ubuntu -> UbuntuFontFamily
            PlexSans -> PlexSansFontFamily
            Lato -> LatoFontFamily
            ByLook -> resolved().asFontFamily(context)
        }

    // Brief You: titles and headings a step heavier, as in Material 3 Expressive.
    fun asTypography(context: Context): Typography =
        when (this) {
            System -> SystemTypography
            GoogleSans -> SystemTypography.applyFontFamily(GoogleSansFontFamily)
            External -> ExternalFonts.loadBasicTypography(context)
            ByLook -> return resolved().asTypography(context)
            else -> SystemTypography.applyFontFamily(asFontFamily(context)) // Brief You: the extra fonts
        }.emphasizeHeadings() // Brief You

    companion object {

        val default: BasicFontsPreference = ByLook // Lede (8 Dec): was Google Sans in every look
        val values = listOf(ByLook, GoogleSans, Manrope, NunitoSans, Roboto, NotoSans, PlexSans, Lato, Ubuntu, Atkinson, Inter, Jost, Poppins, Vollkorn, System, External) // Brief You

        fun fromPreferences(preferences: Preferences): BasicFontsPreference =
            when (preferences[DataStoreKey.keys[basicFonts]?.key as Preferences.Key<Int>]) {
                0 -> System
                1 -> GoogleSans
                5 -> External
                8 -> Atkinson // Brief You
                9 -> Inter // Brief You
                10 -> Jost // Brief You
                11 -> Poppins // Brief You
                12 -> Vollkorn // Brief You
                13 -> Manrope // Brief You
                14 -> NunitoSans // Brief You
                15 -> Roboto
                16 -> NotoSans
                17 -> Ubuntu
                18 -> PlexSans
                19 -> Lato
                20 -> ByLook
                else -> default
            }
    }
}
