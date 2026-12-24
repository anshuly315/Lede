package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.readingFonts
import me.ash.reader.ui.ext.ExternalFonts
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.restart
import me.ash.reader.brief.ui.GoogleSansReadingFontFamily // Brief You
import me.ash.reader.brief.ui.LiterataFontFamily // Brief You
import me.ash.reader.brief.ui.AlegreyaFontFamily
import me.ash.reader.brief.ui.AtkinsonFontFamily
import me.ash.reader.brief.ui.InterFontFamily
import me.ash.reader.brief.ui.JostFontFamily
import me.ash.reader.brief.ui.LatoFontFamily
import me.ash.reader.brief.ui.LexendFontFamily
import me.ash.reader.brief.ui.LoraFontFamily
import me.ash.reader.brief.ui.MerriweatherFontFamily
import me.ash.reader.brief.ui.NewsreaderFontFamily
import me.ash.reader.brief.ui.NotoSansFontFamily
import me.ash.reader.brief.ui.NotoSerifFontFamily
import me.ash.reader.brief.ui.PlexSansFontFamily
import me.ash.reader.brief.ui.PoppinsFontFamily
import me.ash.reader.brief.ui.PtSerifFontFamily
import me.ash.reader.brief.ui.RobotoFontFamily
import me.ash.reader.brief.ui.RobotoSlabFontFamily
import me.ash.reader.brief.ui.SourceSerifFontFamily
import me.ash.reader.brief.ui.UbuntuFontFamily
import me.ash.reader.brief.ui.VollkornFontFamily
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

val LocalReadingFonts =
    compositionLocalOf<ReadingFontsPreference> { ReadingFontsPreference.default }

sealed class ReadingFontsPreference(val value: Int) : Preference() {
    object GoogleSans : ReadingFontsPreference(6)

    object System : ReadingFontsPreference(0)

    object Serif : ReadingFontsPreference(1)

    object SansSerif : ReadingFontsPreference(2)

    object Monospace : ReadingFontsPreference(3)

    object Cursive : ReadingFontsPreference(4)

    object External : ReadingFontsPreference(5)

    // Brief You: Google's serif for long reading.
    object Literata : ReadingFontsPreference(7)

    // Brief You: more reading fonts, from Capy Reader (all SIL Open Font License).
    object Atkinson : ReadingFontsPreference(8)
    object Inter : ReadingFontsPreference(9)
    object Jost : ReadingFontsPreference(10)
    object Poppins : ReadingFontsPreference(11)
    object Vollkorn : ReadingFontsPreference(12)
    object Lora : ReadingFontsPreference(13)
    object SourceSerif : ReadingFontsPreference(14)
    object Newsreader : ReadingFontsPreference(15)
    object Lexend : ReadingFontsPreference(16)

    // Lede (owner, 8 Dec): from Inoreader's and NewsBlur's lists (open licences).
    object Merriweather : ReadingFontsPreference(17)
    object NotoSerif : ReadingFontsPreference(18)
    object NotoSans : ReadingFontsPreference(19)
    object Roboto : ReadingFontsPreference(20)
    object Ubuntu : ReadingFontsPreference(21)
    // From FeedMe's list.
    object Alegreya : ReadingFontsPreference(23)
    object PtSerif : ReadingFontsPreference(24)
    object RobotoSlab : ReadingFontsPreference(25)
    object PlexSans : ReadingFontsPreference(26)
    object Lato : ReadingFontsPreference(27)

    /** Lede (owner, 8 Dec): the look's own font, until one is chosen: Expressive Google Sans, Classic Merriweather, E-ink Literata. */
    object ByLook : ReadingFontsPreference(22)

    /** The font actually used ([ByLook] worked out from the look in use). */
    fun resolved(): ReadingFontsPreference =
        if (this != ByLook) this else BriefStyle.let {
            when {
                it.paper -> Literata
                it.design == DesignStyle.Classic -> Merriweather
                else -> GoogleSans
            }
        }

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.readingFonts, value)
            if (this@ReadingFontsPreference == External) {
                context.restart()
            }
        }
    }

    fun toDesc(context: Context): String =
        when (this) {
            GoogleSans -> context.getString(R.string.google_sans)
            System -> context.getString(R.string.system_default)
            Serif -> "Serif"
            SansSerif -> "Sans-Serif"
            Monospace -> "Monospace"
            Cursive -> "Cursive"
            External -> context.getString(R.string.external_fonts)
            Literata -> "Literata" // Brief You
            Atkinson -> "Atkinson Hyperlegible" // Brief You
            Inter -> "Inter" // Brief You
            Jost -> "Jost" // Brief You
            Poppins -> "Poppins" // Brief You
            Vollkorn -> "Vollkorn" // Brief You
            Lora -> "Lora" // Brief You
            SourceSerif -> "Source Serif 4" // Brief You
            Newsreader -> "Newsreader" // Brief You
            Lexend -> "Lexend" // Brief You
            Merriweather -> "Merriweather"
            NotoSerif -> "Noto Serif"
            NotoSans -> "Noto Sans"
            Roboto -> "Roboto"
            Ubuntu -> "Ubuntu"
            Alegreya -> "Alegreya"
            PtSerif -> "PT Serif"
            RobotoSlab -> "Roboto Slab"
            PlexSans -> "IBM Plex Sans"
            Lato -> "Lato"
            ByLook -> "Matches the look (" + resolved().toDesc(context) + ")"
        }

    // Brief You: a few words about each font, shown under its name in the font list.
    fun tagline(): String? =
        when (this) {
            GoogleSans -> "Round and friendly, the app's own look"
            Literata -> "Made for long reading, easy on the eyes"
            Lora -> "A warm serif for long reads"
            SourceSerif -> "A clean serif, sharp at small sizes"
            Newsreader -> "A serif made for reading news"
            Vollkorn -> "A sturdy, bookish serif"
            Lexend -> "Designed to make reading easier"
            Merriweather -> "A sturdy serif, pleasant on screens"
            NotoSerif -> "A plain, even serif"
            NotoSans -> "Plain and even"
            Roboto -> "Android's classic font"
            Ubuntu -> "Friendly, with a little character"
            Alegreya -> "A lively, bookish serif"
            PtSerif -> "A calm newspaper serif"
            RobotoSlab -> "Roboto with slab serifs"
            PlexSans -> "Technical and tidy"
            Lato -> "Warm and open"
            ByLook -> "Expressive: Google Sans · Classic: Merriweather · E-ink: Literata"
            Atkinson -> "Very clear letters, good for low vision"
            Inter -> "Neutral and crisp"
            Jost -> "Geometric and elegant"
            Poppins -> "Round, bold and geometric"
            System -> "Your phone's own font"
            External -> "A font file you choose"
            else -> null
        }

    fun asFontFamily(context: Context): FontFamily =
        when (this) {
            GoogleSans -> GoogleSansReadingFontFamily // Brief You: the half-rounded reading cut
            Literata -> LiterataFontFamily // Brief You
            Atkinson -> AtkinsonFontFamily // Brief You
            Inter -> InterFontFamily // Brief You
            Jost -> JostFontFamily // Brief You
            Poppins -> PoppinsFontFamily // Brief You
            Vollkorn -> VollkornFontFamily // Brief You
            Lora -> LoraFontFamily // Brief You
            SourceSerif -> SourceSerifFontFamily // Brief You
            Newsreader -> NewsreaderFontFamily // Brief You
            Lexend -> LexendFontFamily // Brief You
            Merriweather -> MerriweatherFontFamily
            NotoSerif -> NotoSerifFontFamily
            NotoSans -> NotoSansFontFamily
            Roboto -> RobotoFontFamily
            Ubuntu -> UbuntuFontFamily
            Alegreya -> AlegreyaFontFamily
            PtSerif -> PtSerifFontFamily
            RobotoSlab -> RobotoSlabFontFamily
            PlexSans -> PlexSansFontFamily
            Lato -> LatoFontFamily
            ByLook -> resolved().asFontFamily(context)
            System -> FontFamily.Default
            Serif -> FontFamily.Serif
            SansSerif -> FontFamily.SansSerif
            Monospace -> FontFamily.Monospace
            Cursive -> FontFamily.Cursive
            External ->
                ExternalFonts.loadReadingTypography(context).displayLarge.fontFamily
                    ?: FontFamily.Default
        }

    companion object {

        val default: ReadingFontsPreference = ByLook // Lede (8 Dec): was Google Sans in every look
        // Brief You: offers Google Sans Flex, Literata, Capy Reader's fonts, the system font and your own font.
        val values = listOf(ByLook, GoogleSans, Literata, Merriweather, Lora, SourceSerif, Newsreader, NotoSerif, Alegreya, PtSerif, Vollkorn, RobotoSlab, Lexend, Atkinson, Inter, Roboto, NotoSans, PlexSans, Lato, Ubuntu, Jost, Poppins, System, External)

        fun fromPreferences(preferences: Preferences): ReadingFontsPreference =
            when (preferences[DataStoreKey.keys[readingFonts]?.key as Preferences.Key<Int>]) {
                0 -> System
                1 -> Serif
                2 -> SansSerif
                3 -> Monospace
                4 -> Cursive
                5 -> External
                6 -> GoogleSans
                7 -> Literata // Brief You
                8 -> Atkinson // Brief You
                9 -> Inter // Brief You
                10 -> Jost // Brief You
                11 -> Poppins // Brief You
                12 -> Vollkorn // Brief You
                13 -> Lora // Brief You
                14 -> SourceSerif // Brief You
                15 -> Newsreader // Brief You
                16 -> Lexend // Brief You
                17 -> Merriweather
                18 -> NotoSerif
                19 -> NotoSans
                20 -> Roboto
                21 -> Ubuntu
                22 -> ByLook
                23 -> Alegreya
                24 -> PtSerif
                25 -> RobotoSlab
                26 -> PlexSans
                27 -> Lato
                else -> default
            }
    }
}
