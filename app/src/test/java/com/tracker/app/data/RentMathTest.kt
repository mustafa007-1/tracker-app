package com.tracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class RentMathTest {

    private val oct = YearMonth.of(2026, 10)

    @Test
    fun sameMonthChangesNothing() {
        assertEquals(500.0, RentMath.rolloverPending(oct, oct, 1000.0, false, 500.0), 0.0)
    }

    @Test
    fun unpaidMonthRollsIntoPending() {
        assertEquals(1500.0, RentMath.rolloverPending(oct, oct.plusMonths(1), 1000.0, false, 500.0), 0.0)
    }

    @Test
    fun paidMonthAddsNothing() {
        assertEquals(500.0, RentMath.rolloverPending(oct, oct.plusMonths(1), 1000.0, true, 500.0), 0.0)
    }

    @Test
    fun skippedMonthsAreAllCounted() {
        // App not opened in Nov and Dec: Oct paid, Nov + Dec owed when opened in Jan.
        assertEquals(2000.0, RentMath.rolloverPending(oct, oct.plusMonths(3), 1000.0, true, 0.0), 0.0)
        assertEquals(3000.0, RentMath.rolloverPending(oct, oct.plusMonths(3), 1000.0, false, 0.0), 0.0)
    }

    @Test
    fun badMonthStringIsNull() {
        assertNull(RentMath.parseYearMonth(""))
        assertEquals(oct, RentMath.parseYearMonth("2026-10"))
    }
}
