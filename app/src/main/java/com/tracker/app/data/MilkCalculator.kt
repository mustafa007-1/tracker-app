package com.tracker.app.data

import java.time.LocalDate
import java.time.YearMonth

data class MilkSummary(
    val today: LocalDate,
    val thisMonthLiters: Double,
    val thisMonthAmount: Double,
    val thisMonthSkippedDays: List<LocalDate>,
    val totalUnpaidAmount: Double,
    val unpaidLiters: Double,
    val unpaidSince: LocalDate,
    val unpaidSkippedDays: List<LocalDate>,
    val todayIsMilkDay: Boolean,
    val todayIsSkipped: Boolean,
    val nextMilkDay: LocalDate?
)

/** What a group of milk days adds up to. */
data class MilkTotal(val visits: Int, val liters: Double, val amount: Double)

/**
 * Pure math for the milk bill:
 *  - Milk is taken every other day. The [MilkPlan] of a day says which days, how much and at what price.
 *  - A milk day in `skippedDays` does not count towards liters or amount.
 *  - "Total unpaid" = all milk days from (paidThrough + 1) to today, minus skipped days. It carries
 *    forward across months until "Mark as Paid" is pressed.
 */
object MilkCalculator {

    fun isMilkDay(day: LocalDate, plans: List<MilkPlan>): Boolean {
        val plan = MilkPlans.planFor(day, plans) ?: return false
        val diff = day.toEpochDay() - plan.anchorEpochDay
        return diff >= 0 && diff % 2 == 0L
    }

    /** The first milk day strictly after [day], or null if there is no plan. */
    fun nextMilkDayAfter(day: LocalDate, plans: List<MilkPlan>): LocalDate? {
        val first = plans.minOfOrNull { it.fromEpochDay } ?: return null
        val start = maxOf(day.toEpochDay() + 1, first)
        // Every plan has a milk day at least every 2 days, so a change of plan leaves a gap of a few days at most.
        return (start..start + 2L * plans.size + 2)
            .map(LocalDate::ofEpochDay)
            .firstOrNull { isMilkDay(it, plans) }
    }

    fun milkDaysBetween(start: LocalDate, endInclusive: LocalDate, plans: List<MilkPlan>): List<LocalDate> {
        val first = plans.minOfOrNull { it.fromEpochDay } ?: return emptyList()
        return (maxOf(start.toEpochDay(), first)..endInclusive.toEpochDay())
            .map(LocalDate::ofEpochDay)
            .filter { isMilkDay(it, plans) }
    }

    /** Adds up the days that were taken. Each day counts with the price and liters it had. */
    fun total(takenDays: List<LocalDate>, plans: List<MilkPlan>): MilkTotal {
        val used = takenDays.mapNotNull { MilkPlans.planFor(it, plans) }
        return MilkTotal(used.size, used.sumOf { it.litersPerVisit }, used.sumOf { it.costPerVisit })
    }

    fun summarize(
        today: LocalDate,
        plans: List<MilkPlan>,
        paidThroughDay: LocalDate,
        skippedDays: Set<LocalDate>
    ): MilkSummary {
        val monthStart = YearMonth.from(today).atDay(1)
        val (monthSkipped, monthTaken) = milkDaysBetween(monthStart, today, plans).partition { it in skippedDays }
        val month = total(monthTaken, plans)

        val unpaidStart = paidThroughDay.plusDays(1)
        val (unpaidSkipped, unpaidTaken) = milkDaysBetween(unpaidStart, today, plans).partition { it in skippedDays }
        val unpaid = total(unpaidTaken, plans)

        return MilkSummary(
            today = today,
            thisMonthLiters = month.liters,
            thisMonthAmount = month.amount,
            thisMonthSkippedDays = monthSkipped.sortedDescending(),
            totalUnpaidAmount = unpaid.amount,
            unpaidLiters = unpaid.liters,
            unpaidSince = unpaidStart,
            unpaidSkippedDays = unpaidSkipped.sortedDescending(),
            todayIsMilkDay = isMilkDay(today, plans),
            todayIsSkipped = today in skippedDays,
            nextMilkDay = nextMilkDayAfter(today, plans)
        )
    }
}
