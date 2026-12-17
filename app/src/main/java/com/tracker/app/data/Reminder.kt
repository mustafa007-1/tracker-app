package com.tracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class Repeat(val label: String) {
    NONE("Does not repeat"),
    DAILY("Every day"),
    WEEKLY("Every week"),
    MONTHLY("Every month"),
    YEARLY("Every year")
}

/** A reminder or a calendar event. An event is a reminder with a [durationMinutes]. */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val startEpochDay: Long,
    /** Minutes after midnight. Null means all day. */
    val minuteOfDay: Int? = null,
    val durationMinutes: Int = 0,
    val repeat: Repeat = Repeat.NONE,
    /** Every occurrence up to and including this day is done. */
    val doneThroughEpochDay: Long? = null,
    val snoozedUntilMillis: Long? = null
) {
    val startDay: LocalDate
        get() = LocalDate.ofEpochDay(startEpochDay)
}

/** Pure date math for reminders. */
object ReminderMath {

    /** All-day reminders ring at this time: 9:00. */
    const val ALL_DAY_MINUTE = 9 * 60

    /** The first occurrence on or after [from]. Null if there is none. */
    fun nextOn(r: Reminder, from: LocalDate): LocalDate? {
        val start = r.startDay
        if (!from.isAfter(start)) return start
        return when (r.repeat) {
            Repeat.NONE -> null
            Repeat.DAILY -> from
            Repeat.WEEKLY -> {
                val late = ChronoUnit.DAYS.between(start, from) % 7
                if (late == 0L) from else from.plusDays(7 - late)
            }
            // Counting from the start keeps "the 31st": Jan 31, Feb 28, Mar 31.
            Repeat.MONTHLY -> {
                val n = ChronoUnit.MONTHS.between(start.withDayOfMonth(1), from.withDayOfMonth(1))
                generateSequence(n) { it + 1 }.map(start::plusMonths).first { !it.isBefore(from) }
            }
            Repeat.YEARLY -> {
                val n = (from.year - start.year).toLong()
                generateSequence(n) { it + 1 }.map(start::plusYears).first { !it.isBefore(from) }
            }
        }
    }

    fun occursOn(r: Reminder, day: LocalDate): Boolean = nextOn(r, day) == day

    fun isDone(r: Reminder, day: LocalDate): Boolean =
        r.doneThroughEpochDay != null && day.toEpochDay() <= r.doneThroughEpochDay

    fun isOverdue(r: Reminder, today: LocalDate): Boolean =
        r.repeat == Repeat.NONE && r.startDay.isBefore(today) && !isDone(r, r.startDay)

    /** The next open occurrence that rings after [after], with the day it belongs to. Ignores snoozing. */
    fun nextRing(r: Reminder, after: LocalDateTime): Pair<LocalDate, LocalDateTime>? {
        val firstOpen = r.doneThroughEpochDay?.let { LocalDate.ofEpochDay(it + 1) }
        var from = if (firstOpen != null && firstOpen.isAfter(after.toLocalDate())) firstOpen else after.toLocalDate()
        while (true) {
            val day = nextOn(r, from) ?: return null
            val ring = day.atStartOfDay().plusMinutes((r.minuteOfDay ?: ALL_DAY_MINUTE).toLong())
            if (ring.isAfter(after)) return day to ring
            from = day.plusDays(1)
        }
    }
}
