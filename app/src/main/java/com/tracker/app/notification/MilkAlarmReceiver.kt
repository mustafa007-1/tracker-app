package com.tracker.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tracker.app.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MilkAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannel(context)
        NotificationHelper.showMilkReminder(context)

        // Reschedule for tomorrow at the saved time so this keeps repeating.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context)
                val hour = prefs.notifHour.first()
                val minute = prefs.notifMinute.first()
                AlarmScheduler.schedule(context, hour, minute)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
