package com.tracker.app.data

import java.time.LocalDate

/** One line in the calendar. [reminder] is null for milk days. */
data class AgendaItem(
    val day: LocalDate,
    val title: String,
    val minuteOfDay: Int? = null,
    val durationMinutes: Int = 0,
    val done: Boolean = false,
    val reminder: Reminder? = null
)

/** A free part of the day, in minutes after midnight. */
data class FreeSlot(val from: Int, val to: Int)

/** Puts reminders, events and milk days into one calendar. */
object Agenda {

    fun forDay(
        day: LocalDate,
        reminders: List<Reminder>,
        milkPlans: List<MilkPlan> = emptyList(),
        skippedDays: Set<LocalDate> = emptySet()
    ): List<AgendaItem> {
        val own = reminders.filter { ReminderMath.occursOn(it, day) }.map {
            AgendaItem(day, it.title, it.minuteOfDay, it.durationMinutes, ReminderMath.isDone(it, day), it)
        }
        val milk = if (MilkCalculator.isMilkDay(day, milkPlans) && day !in skippedDays) listOf(AgendaItem(day, "Milk day")) else emptyList()
        return (milk + own).sortedWith(compareBy({ it.minuteOfDay ?: -1 }, { it.title }))
    }

    /**
     * The next [limit] open reminders in the week after [today], each one once. Daily ones are left out
     * after their first day: they are in every day's plan and would hide everything else.
     */
    fun upcoming(today: LocalDate, reminders: List<Reminder>, limit: Int = 3): List<AgendaItem> =
        (1L..7L).flatMap { forDay(today.plusDays(it), reminders) }
            .filter { !it.done && (it.reminder?.repeat != Repeat.DAILY || it.reminder?.startDay == it.day) }
            .distinctBy { it.reminder?.id }
            .take(limit)

    /** Pairs of open items that overlap. Reminders without a duration clash only at the same minute. */
    fun conflicts(items: List<AgendaItem>): List<Pair<AgendaItem, AgendaItem>> {
        val timed = items.filter { it.minuteOfDay != null && !it.done }.sortedBy { it.minuteOfDay }
        return timed.flatMapIndexed { i, a ->
            timed.drop(i + 1).filter { b -> b.minuteOfDay!! < a.minuteOfDay!! + maxOf(1, a.durationMinutes) }.map { a to it }
        }
    }

    /** Gaps of at least [minimum] minutes between events, from 9:00 to 21:00 or from [notBefore] on. */
    fun freeSlots(items: List<AgendaItem>, notBefore: Int = 0, minimum: Int = 60): List<FreeSlot> {
        val end = 21 * 60
        var from = maxOf(9 * 60, notBefore)
        val slots = mutableListOf<FreeSlot>()
        items.filter { it.minuteOfDay != null && it.durationMinutes > 0 && !it.done }.sortedBy { it.minuteOfDay }.forEach {
            val start = it.minuteOfDay!!
            if (minOf(start, end) - from >= minimum) slots += FreeSlot(from, minOf(start, end))
            from = maxOf(from, start + it.durationMinutes)
        }
        if (end - from >= minimum) slots += FreeSlot(from, end)
        return slots
    }
}
