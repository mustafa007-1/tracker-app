package com.tracker.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.tracker.app.TrackerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The alarm for the next reminder, and the Done and Snooze buttons of its notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as TrackerApplication
        val id = intent.getLongExtra(EXTRA_ID, 0)
        val day = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay()))

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_RING -> app.alarms.update()
                    ACTION_DONE -> app.alarms.change { app.repository.setReminderDone(id, day, true) }
                    ACTION_SNOOZE -> app.alarms.change {
                        app.repository.snoozeReminder(id, System.currentTimeMillis() + ReminderAlarms.SNOOZE_MILLIS)
                    }
                }
                if (intent.action != ACTION_RING) {
                    NotificationManagerCompat.from(context).cancel(NotificationHelper.reminderNotificationId(id))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_RING = "com.tracker.app.action.REMINDER_RING"
        const val ACTION_DONE = "com.tracker.app.action.REMINDER_DONE"
        const val ACTION_SNOOZE = "com.tracker.app.action.REMINDER_SNOOZE"
        const val EXTRA_ID = "reminder_id"
        const val EXTRA_EPOCH_DAY = "epoch_day"
    }
}
