package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * The milk arrangement from [fromEpochDay] until the next plan starts.
 *
 * A new price or schedule adds a new plan instead of changing the old one, so milk that was
 * already taken keeps the price and the days it had. [anchorEpochDay] is a day milk was taken;
 * milk days repeat every 2 days from it. It is never later than [fromEpochDay].
 */
@Entity(tableName = "milk_plans")
data class MilkPlan(
    @PrimaryKey
    val fromEpochDay: Long,
    val anchorEpochDay: Long,
    val pricePerLiter: Double,
    val litersPerVisit: Double
) {
    val costPerVisit: Double
        get() = pricePerLiter * litersPerVisit
}

/** Pure functions that read or change a list of plans. The result is always sorted by start day. */
object MilkPlans {

    fun planFor(day: LocalDate, plans: List<MilkPlan>): MilkPlan? =
        plans.filter { it.fromEpochDay <= day.toEpochDay() }.maxByOrNull { it.fromEpochDay }

    /** The plan for [day], or the first one if none has started yet. */
    fun currentPlan(day: LocalDate, plans: List<MilkPlan>): MilkPlan? =
        planFor(day, plans) ?: plans.minByOrNull { it.fromEpochDay }

    /** New price and/or liters from [day] on. Earlier days keep their old rate. */
    fun withRate(
        plans: List<MilkPlan>,
        day: LocalDate,
        pricePerLiter: Double? = null,
        litersPerVisit: Double? = null
    ): List<MilkPlan> {
        val from = day.toEpochDay()
        return splitAt(plans, day).map {
            if (it.fromEpochDay < from) it else it.copy(
                pricePerLiter = pricePerLiter ?: it.pricePerLiter,
                litersPerVisit = litersPerVisit ?: it.litersPerVisit
            )
        }
    }

    /** Milk days are [day], day+2, day+4, ... from now on. Earlier days keep their old schedule. */
    fun withSchedule(plans: List<MilkPlan>, day: LocalDate): List<MilkPlan> {
        val from = day.toEpochDay()
        val first = plans.minByOrNull { it.fromEpochDay } ?: return emptyList()
        val covered = if (from < first.fromEpochDay) plans + first.copy(fromEpochDay = from) else splitAt(plans, day)
        return covered
            .map { if (it.fromEpochDay < from) it else it.copy(anchorEpochDay = from) }
            .sortedBy { it.fromEpochDay }
    }

    /** Makes sure that a plan starts exactly on [day], unless the first plan starts later. */
    private fun splitAt(plans: List<MilkPlan>, day: LocalDate): List<MilkPlan> {
        val active = planFor(day, plans)
        val split = if (active == null || active.fromEpochDay == day.toEpochDay()) plans
        else plans + active.copy(fromEpochDay = day.toEpochDay())
        return split.sortedBy { it.fromEpochDay }
    }
}
