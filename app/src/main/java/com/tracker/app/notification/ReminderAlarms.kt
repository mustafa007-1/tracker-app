package com.tracker.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tracker.app.data.Reminder
import com.tracker.app.data.ReminderMath
import com.tracker.app.data.TrackerRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Rings the user's reminders. Only one alarm is set at a time: for the next reminder. When it
 * goes off, everything that became due since the last check rings, so nothing is lost while the
 * phone is switched off.
 */
class ReminderAlarms(private val context: Context, private val repository: TrackerRepository) {

    private val oneAtATime = Mutex()

    /** Makes a change to the reminders, then sets the alarm again. */
    suspend fun change(block: suspend () -> Unit) = oneAtATime.withLock {
        ringDue() // first, so a new reminder for a time that is already over doesn't ring at once
        block()
        setNextAlarm()
    }

    /** Rings what is due and sets the next alarm. Safe to call at any time. */
    suspend fun update() = change { }

    private suspend fun ringDue() {
        val now = System.currentTimeMillis()
        // If the clock was set back, "since the last check" must not lie in the future.
        val since = minOf(repository.prefs.rangUntil() ?: now, now)
        repository.allReminders().forEach { reminder ->
            val due = dueDay(reminder, since, now) ?: return@forEach
            if (reminder.snoozedUntilMillis != null) repository.snoozeReminder(reminder.id, null)
            NotificationHelper.showReminder(context, reminder, due)
        }
        repository.prefs.setRangUntil(now)
    }

    private suspend fun setNextAlarm() {
        val now = System.currentTimeMillis()
        val next = repository.allReminders().mapNotNull { reminder ->
            listOfNotNull(
                reminder.snoozedUntilMillis,
                ReminderMath.nextRing(reminder, local(now))?.second?.let(::millis)
            ).minOrNull()
        }.minOrNull()
        val intent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_RING),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (next == null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(intent)
        } else {
            AlarmScheduler.setAlarm(context, maxOf(next, now + 500), intent)
        }
    }

    companion object {
        private const val REQUEST_CODE = 2002
        const val SNOOZE_MILLIS = 10 * 60_000L

        private fun local(millis: Long): LocalDateTime =
            LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())

        private fun millis(time: LocalDateTime): Long = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        /** The latest open day of [reminder] that became due after [since] and up to [now], or null. */
        fun dueDay(reminder: Reminder, since: Long, now: Long): LocalDate? {
            var due: LocalDate? = null
            var ring = ReminderMath.nextRing(reminder, local(since))
            while (ring != null && millis(ring.second) <= now) {
                due = ring.first
                ring = ReminderMath.nextRing(reminder, ring.second)
            }
            val snoozed = reminder.snoozedUntilMillis
            if (due == null && snoozed != null && snoozed <= now) {
                // The day that was snoozed: the last one that has started.
                val today = local(now).toLocalDate()
                due = generateSequence(today) { it.minusDays(1) }.take(400).firstOrNull { ReminderMath.occursOn(reminder, it) }
            }
            return due
        }
    }
}
