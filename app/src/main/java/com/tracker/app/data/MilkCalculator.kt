package com.tracker.app.data

import java.time.LocalDate
import java.time.YearMonth

data class MilkSummary(
    val thisMonthLiters: Double,
    val thisMonthAmount: Double,
    val thisMonthSkippedDays: List<LocalDate>,
    val totalUnpaidAmount: Double,
    val unpaidLiters: Double,
    val unpaidSince: LocalDate,
    val unpaidSkippedDays: List<LocalDate>,
    val todayIsMilkDay: Boolean,
    val todayIsSkipped: Boolean,
    val nextMilkDay: LocalDate
)

/**
 * Pure math for the milk schedule:
 *  - Milk is taken every other day starting from [anchorDay] (anchor, anchor+2, anchor+4, ...).
 *  - Each visit is [litersPerVisit] liters.
 *  - Any milk-day present in [skippedDays] does NOT count towards liters/amount.
 *  - "Total unpaid" = value of all milk days from (paidThrough + 1) to today, minus skipped days,
 *    which automatically carries forward across months until "Mark as Paid" is pressed.
 */
object MilkCalculator {

    fun isMilkDay(day: LocalDate, anchorDay: LocalDate): Boolean {
        val diff = day.toEpochDay() - anchorDay.toEpochDay()
        return diff >= 0 && diff % 2 == 0L
    }

    /** The first milk day strictly after [day]. */
    fun nextMilkDayAfter(day: LocalDate, anchorDay: LocalDate): LocalDate {
        if (day.isBefore(anchorDay)) return anchorDay
        val diff = day.toEpochDay() - anchorDay.toEpochDay()
        return day.plusDays(if (diff % 2 == 0L) 2 else 1)
    }

    private fun milkDaysBetween(start: LocalDate, endInclusive: LocalDate, anchorDay: LocalDate): List<LocalDate> {
        if (start.isAfter(endInclusive)) return emptyList()
        val result = mutableListOf<LocalDate>()
        var day = if (start.isBefore(anchorDay)) anchorDay else start
        while (!day.isAfter(endInclusive)) {
            if (isMilkDay(day, anchorDay)) result.add(day)
            day = day.plusDays(1)
        }
        return result
    }

    fun summarize(
        today: LocalDate,
        anchorDay: LocalDate,
        paidThroughDay: LocalDate,
        skippedDays: Set<LocalDate>,
        pricePerLiter: Double,
        litersPerVisit: Double
    ): MilkSummary {
        val monthStart = YearMonth.from(today).atDay(1)

        val thisMonthMilkDays = milkDaysBetween(monthStart, today, anchorDay)
        val thisMonthSkipped = thisMonthMilkDays.filter { it in skippedDays }
        val thisMonthTakenCount = thisMonthMilkDays.size - thisMonthSkipped.size
        val thisMonthLiters = thisMonthTakenCount * litersPerVisit
        val thisMonthAmount = thisMonthLiters * pricePerLiter

        val unpaidRangeStart = paidThroughDay.plusDays(1)
        val unpaidMilkDays = milkDaysBetween(unpaidRangeStart, today, anchorDay)
        val unpaidSkipped = unpaidMilkDays.filter { it in skippedDays }
        val unpaidLiters = (unpaidMilkDays.size - unpaidSkipped.size) * litersPerVisit

        return MilkSummary(
            thisMonthLiters = thisMonthLiters,
            thisMonthAmount = thisMonthAmount,
            thisMonthSkippedDays = thisMonthSkipped.sortedDescending(),
            totalUnpaidAmount = unpaidLiters * pricePerLiter,
            unpaidLiters = unpaidLiters,
            unpaidSince = unpaidRangeStart,
            unpaidSkippedDays = unpaidSkipped.sortedDescending(),
            todayIsMilkDay = isMilkDay(today, anchorDay),
            todayIsSkipped = today in skippedDays,
            nextMilkDay = nextMilkDayAfter(today, anchorDay)
        )
    }
}
