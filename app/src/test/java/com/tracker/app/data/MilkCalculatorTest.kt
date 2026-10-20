package com.tracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MilkCalculatorTest {

    private val anchor = LocalDate.of(2026, 10, 1)

    private fun summarize(
        today: LocalDate,
        paidThrough: LocalDate = anchor.minusDays(1),
        skipped: Set<LocalDate> = emptySet()
    ) = MilkCalculator.summarize(
        today = today,
        anchorDay = anchor,
        paidThroughDay = paidThrough,
        skippedDays = skipped,
        pricePerLiter = 60.0,
        litersPerVisit = 2.0
    )

    @Test
    fun milkDaysAreEveryOtherDayFromAnchor() {
        assertTrue(MilkCalculator.isMilkDay(anchor, anchor))
        assertFalse(MilkCalculator.isMilkDay(anchor.plusDays(1), anchor))
        assertTrue(MilkCalculator.isMilkDay(anchor.plusDays(2), anchor))
        assertFalse(MilkCalculator.isMilkDay(anchor.minusDays(2), anchor))
    }

    @Test
    fun nextMilkDay() {
        assertEquals(anchor.plusDays(2), MilkCalculator.nextMilkDayAfter(anchor, anchor))
        assertEquals(anchor.plusDays(2), MilkCalculator.nextMilkDayAfter(anchor.plusDays(1), anchor))
        assertEquals(anchor, MilkCalculator.nextMilkDayAfter(anchor.minusDays(5), anchor))
    }

    @Test
    fun unpaidCountsMilkDaysUpToToday() {
        // Oct 1, 3, 5, 7, 9 = 5 visits * 2 L * 60
        val s = summarize(today = LocalDate.of(2026, 10, 10))
        assertEquals(10.0, s.unpaidLiters, 0.0)
        assertEquals(600.0, s.totalUnpaidAmount, 0.0)
        assertEquals(LocalDate.of(2026, 10, 11), s.nextMilkDay)
    }

    @Test
    fun skippedDaysAreNotCharged() {
        val skip = setOf(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 4)) // 4th isn't a milk day
        val s = summarize(today = LocalDate.of(2026, 10, 10), skipped = skip)
        assertEquals(480.0, s.totalUnpaidAmount, 0.0)
        assertEquals(listOf(LocalDate.of(2026, 10, 3)), s.unpaidSkippedDays)
    }

    @Test
    fun paymentResetsUnpaidButNotThisMonth() {
        val s = summarize(today = LocalDate.of(2026, 10, 10), paidThrough = LocalDate.of(2026, 10, 5))
        // Unpaid: Oct 7, 9. This month: Oct 1..9.
        assertEquals(240.0, s.totalUnpaidAmount, 0.0)
        assertEquals(600.0, s.thisMonthAmount, 0.0)
    }

    @Test
    fun unpaidCarriesAcrossMonths() {
        // Oct 1..31 = 16 visits, Nov 2 = 1 visit (Nov 1 is not a milk day)
        val s = summarize(today = LocalDate.of(2026, 11, 2))
        assertEquals(17 * 2 * 60.0, s.totalUnpaidAmount, 0.0)
        assertEquals(120.0, s.thisMonthAmount, 0.0)
    }

    @Test
    fun beforeAnchorNothingIsOwed() {
        val s = summarize(today = anchor.minusDays(3), paidThrough = anchor.minusDays(10))
        assertEquals(0.0, s.totalUnpaidAmount, 0.0)
        assertFalse(s.todayIsMilkDay)
    }
}
