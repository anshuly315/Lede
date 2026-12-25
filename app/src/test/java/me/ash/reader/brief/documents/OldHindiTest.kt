package me.ash.reader.brief.documents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 25 Dec, notices from government sites): Hindi typed in Kruti Dev or DevLys, as many state
 * offices still do, read as Hindi; and nothing else touched. The words are as their papers have them.
 */
class OldHindiTest {
    private fun same(text: String) = assertEquals(text, OldHindi.mended(text))

    @Test fun words() {
        mapOf(
            "jktLFkku" to "राजस्थान", "yksd" to "लोक", "vk;ksx" to "आयोग", "foKfIr" to "विज्ञप्ति", "vH;fFkZ;ksa" to "अभ्यर्थियों",
            "dk;kZy;" to "कार्यालय", "funsZ'k" to "निर्देश", "dÙkZO;" to "कर्त्तव्य", "fo|kFkhZ" to "विद्यार्थी", "ekxZn'kZu" to "मार्गदर्शन",
            "o\"kZ" to "वर्ष", "d\"V" to "कष्ट", "?kksf\"kr" to "घोषित", "foLr`r" to "विस्तृत", "fo#)" to "विरुद्ध", "fu;qfä" to "नियुक्ति",
            "Øekad" to "क्रमांक", "izfØ;k" to "प्रक्रिया", "çfØ;k" to "प्रक्रिया", "vk'kk" to "आशा", "i’pkr" to "पश्चात", "{ks=" to "क्षेत्र",
            "tk¡p" to "जाँच", "lM+d" to "सड़क", "i<+uk" to "पढ़ना", "Q+hl" to "फ़ीस", "vkWI’ku" to "ऑप्शन", "xzke" to "ग्राम", "bZ" to "ई",
            "fy," to "लिए", ",oa" to "एवं", "vkSj" to "और", "gS" to "है", "gSa" to "हैं", "esa" to "में", "MkW-" to "डॉ.", "vkj-,-,l-" to "आर.ए.एस.",
            "xqzi" to "ग्रुप", "vr%" to "अतः", "fnukad%" to "दिनांक:", "11%59½" to "11:59)", "2025&26" to "2025-26",
        ).forEach { (typed, hindi) -> assertEquals(typed, hindi, OldHindi.word(typed)) }
    }

    @Test fun aLetterhead_betweenEnglishLines() {
        assertEquals(
            "Phone: 0291-2740532 Website : www.aiimsjodhpur.edu.in अखिल भारतीय आयुर्विज्ञान संस्थान, जोधपुर\nALL INDIA INSTITUTE OF MEDICAL SCIENCES, JODHPUR\n" +
                "(स्वास्थ्य एवं परिवार कल्याण मंत्रालय, भारत सरकार द्वारा स्थापित एक स्वायत्त निकाय)\n(An autonomous organization under the Ministry of Health & Family Welfare, Govt. of India)",
            OldHindi.mended(
                "Phone: 0291-2740532 Website : www.aiimsjodhpur.edu.in vf[ky Hkkjrh; vk;qfoZKku laLFkku] tks/kiqj\nALL INDIA INSTITUTE OF MEDICAL SCIENCES, JODHPUR\n" +
                    "¼LokLF; ,oa ifjokj dY;k.k ea=ky;] Hkkjr ljdkj }kjk LFkkfir ,d Lok;Ùk fudk;½\n(An autonomous organization under the Ministry of Health & Family Welfare, Govt. of India)"
            ),
        )
    }

    /** As the phone's PDF reader hands it over: gaps inside words, English and numbers in between. */
    @Test fun aNotice_withStrayGapsAndEnglishInIt() {
        assertEquals(
            "कॉलेज शिक्षा विभाग हेतु आयोग द्वारा आयोजित सहायक आचार्य-Sociology \nप्रतियोगी परीक्षा-2025 की लिखित (Objective Type) परीक्षा के जारी किये गये परिणाम \n" +
                "दिनांक 06.08.2026 के अन्तर्गत साक्षात्कार हेतु अस्थाई रुप से सफल घोषित किया जाता है।",
            OldHindi.mended(
                "dkWy st f'k{kk foHkkx g srq vk;ksx }kjk vk;ksftr lgk;d vkpk;Z&Sociology \nizfr;k sxh ijh{kk&2025 dh fyf[kr ¼Objective Type½ ijh{kk ds tkjh fd;s x;s ifj.kke \n" +
                    "fnuk ad 06-08-2026 ds vUrxZr lk{kkRdkj gsrq vLFkkbZ #i ls lQy ?k ksf\"kr fd;k tkrk g SA"
            ),
        )
    }

    @Test fun aLineThatBeginsWithScraps_isReadFromItsStart() {
        assertEquals(
            "(Disclaimer)\n प्रायः पूछे जाने वाले प्रश्नों (FAQ) का यह संकलन सामान्य मार्गदर्शन के लिए है।",
            OldHindi.mended("(Disclaimer)\n izk;% i wN s tkus okys iz'uksa (FAQ) dk ;g ladyu lkekU; ekxZn'kZu ds fy, gSA"),
        )
        assertEquals("This is a राजस्थान लोक सेवा आयोग notice of the state.", OldHindi.mended("This is a jktLFkku yksd lsok vk;ksx notice of the state."))
    }

    /** "us", "in" and "can" are Hindi words in such typing ("ने", "पद", "बंद"); "is", "on" and "at" are not. */
    @Test fun shortWords_ofEitherLanguage() = assertEquals(
        "साहब ने पद के लिए बंद किया या नहीं\nThe post of कनिष्ठ सहायक is on 10/01/2027 at 11:59 pm तक",
        OldHindi.mended("lkgc us in ds fy, can fd;k ;k ugha\nThe post of dfu\"B lgk;d is on 10/01/2027 at 11:59 pm rd"),
    )

    @Test fun mailAndWebAddresses_stayWhole() {
        val mended = OldHindi.mended("vf/kd tkudkjh ds fy, vk;ksx dh osclkbV https://www.example.gov.in ij tkosa rFkk leL;k gksus ij help@example.gov.in¼yksd lsok½ ij fy[ksaA SSO ID vko';d gSA")
        assertTrue(mended, "https://www.example.gov.in पर जावें" in mended)
        assertTrue(mended, "help@example.gov.in(लोक सेवा)" in mended)
        assertTrue(mended, mended.endsWith("SSO ID आवश्यक है।"))
    }

    @Test fun otherLanguages_stayAsTheyAre() {
        same("The Commission will hold the interview on 12/01/2027 at 10:30 a.m.; bring the original papers [see page 4] & two photographs.")
        same("ESA (esa.int) and its partners: press j/k to move, 5 ml twice a day, on the 3rd of May. Dr. S. K. Khan, M.D. (Hons.), U.K.")
        same("Façon de parler : l’été dernier, le Conseil d’État a jugé qu’il n’y avait pas lieu à renvoi ; où êtes-vous ?")
        same("Die Prüfung findet am 3. März statt; Bewerber müssen sich über das Portal anmelden (größere Änderungen möglich).")
        same("El señor Núñez pidió ¿cuándo?: ¡mañana!, 2½ años después. Ø, Þ and ß are letters too.")
        same("राजस्थान लोक सेवा आयोग, अजमेर द्वारा दिनांक 10.12.2026 को परीक्षा का परिणाम जारी किया गया है, अभ्यर्थी वेबसाइट देखें।")
        same("Table 4: F1 Hk L2 ; 0.5 ¼ ½ ¾")
        same("")
    }

    @Test fun aStory_isInHindi_andItsRowsStandApart() {
        val story = DocumentText.story(listOf("jktLFkku yksd lsok vk;ksx] vtesj\nvk;ksx }kjk vk;ksftr ijh{kk dk ifj.kke tkjh fd;k x;k gSA"))
        assertEquals("<p>राजस्थान लोक सेवा आयोग, अजमेर</p><p>आयोग द्वारा आयोजित परीक्षा का परिणाम जारी किया गया है।</p>", story)
        assertFalse("vk;ksx" in story)
    }
}
