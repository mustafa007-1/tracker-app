package com.tracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MilkPlansTest {

    private val oct1 = LocalDate.of(2026, 10, 1)
    private fun oct(day: Int) = oct1.withDayOfMonth(day)
    private val start = listOf(MilkPlan(oct1.toEpochDay(), oct1.toEpochDay(), 200.0, 2.0))

    private fun bill(plans: List<MilkPlan>, today: LocalDate, paidThrough: LocalDate = oct1.minusDays(1)) =
        MilkCalculator.summarize(today, plans, paidThrough, emptySet()).totalUnpaidAmount

    @Test
    fun aNewPriceDoesNotTouchMilkAlreadyTaken() {
        // Oct 1, 3, 5, 7, 9 at 200; Oct 11, 13 at 250
        val plans = MilkPlans.withRate(start, oct(10), pricePerLiter = 250.0)
        assertEquals(5 * 400.0 + 2 * 500.0, bill(plans, oct(13)), 0.0)
    }

    @Test
    fun aNewPriceCanAlsoChangeTheUnpaidMilk() =
        assertEquals(7 * 500.0, bill(MilkPlans.withRate(start, oct1, pricePerLiter = 250.0), oct(13)), 0.0)

    @Test
    fun aNewPriceReplacesALaterOne() {
        val planned = MilkPlans.withRate(start, oct(20), pricePerLiter = 300.0)
        val plans = MilkPlans.withRate(planned, oct(10), pricePerLiter = 250.0)
        assertEquals(listOf(200.0, 250.0, 250.0), plans.map { it.pricePerLiter })
        assertEquals(listOf(2.0, 2.0, 2.0), plans.map { it.litersPerVisit })
    }

    @Test
    fun movingTheStartDayKeepsTheEarlierBill() {
        // The bill of the old version became 0 here. Oct 1, 3, 5, 7, 9 stay, then Oct 10, 12.
        val plans = MilkPlans.withSchedule(start, oct(10))
        assertEquals(5 * 400.0, bill(plans, oct(9)), 0.0)
        assertEquals(7 * 400.0, bill(plans, oct(12)), 0.0)
        assertTrue(MilkCalculator.isMilkDay(oct(12), plans))
        assertFalse(MilkCalculator.isMilkDay(oct(11), plans))
    }

    @Test
    fun theStartDayCanMoveBack() {
        val plans = MilkPlans.withSchedule(start, LocalDate.of(2026, 9, 28))
        assertTrue(MilkCalculator.isMilkDay(LocalDate.of(2026, 9, 28), plans))
        assertTrue(MilkCalculator.isMilkDay(oct(2), plans))
        assertFalse(MilkCalculator.isMilkDay(oct1, plans))
    }

    @Test
    fun nextMilkDayAcrossAChange() {
        val plans = MilkPlans.withSchedule(start, oct(10))
        assertEquals(oct(10), MilkCalculator.nextMilkDayAfter(oct(9), plans))
        assertEquals(oct(20), MilkCalculator.nextMilkDayAfter(oct(5), listOf(start[0].copy(fromEpochDay = oct(20).toEpochDay(), anchorEpochDay = oct(20).toEpochDay()))))
    }
}
