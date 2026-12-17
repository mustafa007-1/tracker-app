package com.tracker.app.notification

import com.tracker.app.data.Reminder
import com.tracker.app.data.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderAlarmsTest {

    private val day = LocalDate.of(2026, 12, 17)
    private fun at(d: LocalDate, hour: Int, minute: Int = 0) =
        LocalDateTime.of(d.year, d.month, d.dayOfMonth, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val once = Reminder(title = "x", startEpochDay = day.toEpochDay(), minuteOfDay = 600)

    @Test
    fun ringsExactlyOnce() {
        assertEquals(day, ReminderAlarms.dueDay(once, since = at(day, 9), now = at(day, 10)))
        assertNull(ReminderAlarms.dueDay(once, since = at(day, 10), now = at(day, 11)))
        assertNull(ReminderAlarms.dueDay(once, since = at(day, 8), now = at(day, 9, 59)))
    }

    @Test
    fun whatWasMissedWhileThePhoneWasOffRingsOnce() {
        val daily = once.copy(repeat = Repeat.DAILY)
        assertEquals(day.plusDays(3), ReminderAlarms.dueDay(daily, since = at(day, 9), now = at(day.plusDays(3), 12)))
    }

    @Test
    fun whatIsDoneStaysQuiet() =
        assertNull(ReminderAlarms.dueDay(once.copy(doneThroughEpochDay = day.toEpochDay()), since = at(day, 9), now = at(day, 12)))

    @Test
    fun snoozed() {
        val snoozed = once.copy(snoozedUntilMillis = at(day, 10, 10))
        assertNull(ReminderAlarms.dueDay(snoozed, since = at(day, 10), now = at(day, 10, 9)))
        assertEquals(day, ReminderAlarms.dueDay(snoozed, since = at(day, 10), now = at(day, 10, 10)))
    }
}
