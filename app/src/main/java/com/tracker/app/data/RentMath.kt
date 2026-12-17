package com.tracker.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object RentMath {

    /**
     * New "pending previous" after moving from [lastMonth] to [nowMonth].
     *
     * The last tracked month adds its rent only if it wasn't paid. Every month in between that
     * was never seen (app not opened) adds a full month's rent, since nobody marked it paid.
     */
    fun rolloverPending(
        lastMonth: YearMonth,
        nowMonth: YearMonth,
        monthlyRent: Double,
        lastMonthPaid: Boolean,
        pendingPrevious: Double
    ): Double {
        if (!nowMonth.isAfter(lastMonth)) return pendingPrevious
        val monthsPassed = ChronoUnit.MONTHS.between(lastMonth, nowMonth)
        val lastMonthDue = if (lastMonthPaid) 0.0 else monthlyRent
        return pendingPrevious + lastMonthDue + (monthsPassed - 1) * monthlyRent
    }

    /** Sum of the [payments] received in [month], whichever month they were for. */
    fun collectedIn(month: YearMonth, payments: List<Payment>): Double =
        payments.filter { YearMonth.from(LocalDate.ofEpochDay(it.paidOnEpochDay)) == month }.sumOf { it.amount }

    fun parseYearMonth(value: String): YearMonth? =
        try {
            YearMonth.parse(value)
        } catch (e: Exception) {
            null
        }
}
