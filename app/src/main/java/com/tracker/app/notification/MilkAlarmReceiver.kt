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
                // Tomorrow's reminder first, so a problem with today's can't end the chain.
                AlarmScheduler.reschedule(context, repository.prefs)
                val reminder = repository.prefs.reminderSettings.first()
                val summary = repository.milkSummary.first()
                val milkToday = summary.todayIsMilkDay && !summary.todayIsSkipped
                if (reminder.enabled && (milkToday || !reminder.milkDaysOnly)) {
                    NotificationHelper.createChannel(context)
                    NotificationHelper.showMilkReminder(context, summary)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
