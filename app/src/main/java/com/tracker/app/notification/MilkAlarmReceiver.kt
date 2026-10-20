package com.tracker.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tracker.app.TrackerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MilkAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repository = (context.applicationContext as TrackerApplication).repository

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminder = repository.prefs.reminderSettings.first()
                val summary = repository.milkSummary.first()
                if (reminder.enabled && (summary.todayIsMilkDay || !reminder.milkDaysOnly)) {
                    NotificationHelper.createChannel(context)
                    NotificationHelper.showMilkReminder(context, summary.todayIsMilkDay)
                }
                // Reschedule for tomorrow at the saved time so this keeps repeating.
                AlarmScheduler.reschedule(context, repository.prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
