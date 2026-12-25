package me.ash.reader.brief.readaloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lede (25 Dec): which words of an article say what language, and so what voice, it is read in. */
class LanguageSampleTest {
    private fun hindi(text: String) = text.any { it in '\u0900'..'\u097F' }

    @Test fun anEnglishNotice_underAHindiLetterhead_isEnglish() {
        val sample = languageSample(listOf(
            "अखिल भारतीय आयुर्विज्ञान संस्थान, जोधपुर (स्वास्थ्य एवं परिवार कल्याण मंत्रालय, भारत सरकार द्वारा स्थापित एक स्वायत्त निकाय)",
            "ALL INDIA INSTITUTE OF MEDICAL SCIENCES, JODHPUR",
            "All candidates are informed that the interview for the post of senior resident will be held in the main hall of the hospital on the date given below, and that the original papers have to be shown.",
        ))
        assertTrue(sample, sample.startsWith("ALL INDIA INSTITUTE"))
        assertFalse(sample, hindi(sample))
    }

    @Test fun aHindiNotice_withEnglishNamesInIt_isHindi() {
        val sample = languageSample(listOf("Senior Teacher Exam", "राजस्थान लोक सेवा आयोग, अजमेर द्वारा वरिष्ठ अध्यापक (Senior Teacher) प्रतियोगी परीक्षा का परिणाम जारी किया गया है, अभ्यर्थी वेबसाइट देखें।"))
        assertTrue(sample, sample.startsWith("राजस्थान लोक सेवा आयोग"))
        assertFalse(sample, "Teacher" in sample)
    }

    @Test fun onlyTheBeginning_isAsked() {
        assertEquals(500, languageSample(listOf("words ".repeat(2000))).length)
        assertEquals("", languageSample(listOf("", "12 / 2026 —")))
    }
}
