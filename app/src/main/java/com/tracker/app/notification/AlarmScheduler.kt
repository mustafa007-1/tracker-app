package com.tracker.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.tracker.app.data.PreferencesManager
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object AlarmScheduler {

    private const val REQUEST_CODE = 2001

    /** Schedules (or cancels) the daily reminder according to the saved settings. */
    suspend fun reschedule(context: Context, prefs: PreferencesManager) {
        val reminder = prefs.reminderSettings.first()
        if (reminder.enabled) {
            schedule(context, reminder.hour, reminder.minute)
        } else {
            cancel(context)
        }
    }

    fun schedule(context: Context, hour: Int, minute: Int) {
        var triggerTime = LocalDateTime.of(LocalDate.now(), LocalTime.of(hour, minute))
        if (!triggerTime.isAfter(LocalDateTime.now())) {
            triggerTime = triggerTime.plusDays(1)
        }
        setAlarm(context, triggerTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), alarmIntent(context))
    }

    /** Rings at the exact minute if the phone allows it, otherwise a little later. */
    fun setAlarm(context: Context, millis: Long, intent: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
            }
        } catch (e: SecurityException) {
            // Fall back to an inexact alarm if exact-alarm permission was revoked.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(alarmIntent(context))
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, MilkAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
