package me.ash.reader.brief.stats

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 25 Dec): the month recap card shows only in a month's first week, so it could not be seen on the
 * owner's phone without moving its clock. The rule takes "today" as an argument, so it is checked here instead:
 * when the card shows, when it stays away, and what it counts. Not covered: how the card is drawn.
 */
class MonthRecapRuleTest {
    private fun day(date: String, articles: Int, seconds: Long = 0, feed: String? = null) =
        date to StatsDay(seconds = seconds, articles = articles, feeds = feed?.let { mapOf(it to articles) } ?: emptyMap())

    // November 2026: three days in a row, then one more. December 2026: two days.
    private val data = ReadingStatsData(
        days = mapOf(
            day("2026-11-03", 4, 600, "The Hindu"),
            day("2026-11-04", 9, 1800, "The Verge"),
            day("2026-11-05", 2, 300, "The Hindu"),
            day("2026-11-20", 5, 900, "The Verge"),
            day("2026-12-01", 6, 600, "The Hindu"),
            day("2026-12-15", 1, 60, "The Hindu"),
        ),
    )

    @Test
    fun theCardShowsInTheFirstSevenDaysOfAMonth_andNotOnTheEighth() {
        for (d in 1..7) assertNotNull("Dec $d", currentRecap(data, hidden = "", today = LocalDate.of(2026, 12, d)))
        for (d in listOf(8, 15, 25, 31)) assertNull("Dec $d", currentRecap(data, hidden = "", today = LocalDate.of(2026, 12, d)))
    }

    @Test
    fun itIsLastMonthsRecap_withThatMonthsCounts() {
        val recap = currentRecap(data, hidden = "", today = LocalDate.of(2026, 12, 2))!!
        assertEquals(YearMonth.of(2026, 11), recap.month)
        assertEquals(20, recap.articles)
        assertEquals(60L, recap.minutes)
        assertEquals(LocalDate.of(2026, 11, 4), recap.busiest)
        assertEquals(3, recap.longestStreak)
        assertEquals("The Verge" to 14, recap.topFeed)
        assertEquals(30, recap.perDay.size)
        assertEquals(9, recap.perDay[3])
    }

    @Test
    fun onceHiddenItStaysAway_butOnlyForThatMonth() {
        assertNull(currentRecap(data, hidden = "2026-11", today = LocalDate.of(2026, 12, 2)))
        assertNotNull(currentRecap(data, hidden = "2026-10", today = LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun aMonthWithNothingReadHasNoCard() {
        // Nothing was read in October 2026.
        assertNull(currentRecap(data, hidden = "", today = LocalDate.of(2026, 11, 3)))
        assertNull(monthRecap(data, YearMonth.of(2026, 10)))
    }

    @Test
    fun januarysFirstWeekBelongsToTheYearInReview() {
        val today = LocalDate.of(2027, 1, 3)
        assertTrue(yearRecapWeek(data, today))
        assertNull(currentRecap(data, hidden = "", today = today))
        assertEquals(2026, currentYearRecap(data, hidden = "", today = today)!!.year)
        // December is not lost: it is under Past months.
        assertEquals(YearMonth.of(2026, 12), pastRecaps(data, today).first().month)
        // With no reading at all last year there is no year in review, and no month card either.
        assertFalse(yearRecapWeek(ReadingStatsData(), today))
        assertNull(currentRecap(ReadingStatsData(), hidden = "", today = today))
    }

    @Test
    fun theComparisonWithTheMonthBeforeNeedsTwoWholeMonths() {
        // Stats kept from before November: December is compared with November.
        val dec = monthRecap(data, YearMonth.of(2026, 12))!!
        assertEquals(7 - 20, dec.vsLast)
        assertNull(dec.since)
        // Stats that started on 10 November: November is a part month, so neither it nor December is compared.
        val started = LocalDate.of(2026, 11, 10).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val late = data.copy(since = started)
        val nov = monthRecap(late, YearMonth.of(2026, 11))!!
        assertEquals(LocalDate.of(2026, 11, 10), nov.since)
        assertNull(nov.vsLast)
        assertTrue(nov.untracked(0))
        assertTrue(nov.untracked(8))
        assertFalse(nov.untracked(9))
        assertNull(monthRecap(late, YearMonth.of(2026, 12))!!.vsLast)
    }
}
