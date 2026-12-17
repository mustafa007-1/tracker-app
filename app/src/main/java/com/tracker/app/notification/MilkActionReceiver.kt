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

/** Handles the "Haan" / "Nahi" buttons on the daily reminder notification. */
class MilkActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repository = (context.applicationContext as TrackerApplication).repository

        val day = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, LocalDate.now().toEpochDay()))

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_TAKEN -> repository.unmarkSkipped(day)
                    ACTION_SKIPPED -> repository.markSkipped(day)
                }
                NotificationManagerCompat.from(context).cancel(NotificationHelper.NOTIFICATION_ID)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_EPOCH_DAY = "epoch_day"
        const val ACTION_TAKEN = "com.tracker.app.action.MILK_TAKEN"
        const val ACTION_SKIPPED = "com.tracker.app.action.MILK_SKIPPED"
    }
}
