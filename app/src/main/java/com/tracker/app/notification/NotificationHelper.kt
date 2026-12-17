package com.tracker.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tracker.app.MainActivity
import com.tracker.app.R
import com.tracker.app.assistant.clockText
import com.tracker.app.assistant.dayName
import com.tracker.app.data.MilkSummary
import com.tracker.app.data.Reminder
import java.time.LocalDate

object NotificationHelper {

    const val CHANNEL_ID = "milk_reminder_channel"
    const val NOTIFICATION_ID = 1001
    const val REMINDER_CHANNEL_ID = "reminder_channel"

    /** Each reminder has its own notification. Milk uses 1001. */
    fun reminderNotificationId(reminderId: Long): Int = 10_000 + (reminderId % 1_000_000).toInt()

    const val MESSAGE = "mene doodh leke ana ha aj ya ni"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Milk Reminder",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily reminder to bring milk"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(
                NotificationChannel(REMINDER_CHANNEL_ID, "Reminders", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Your own reminders and events" }
            )
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showMilkReminder(context: Context, summary: MilkSummary) {
        if (!canPostNotifications(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val needsAnswer = summary.todayIsMilkDay && !summary.todayIsSkipped
        val detail = when {
            needsAnswer -> "Aaj milk day hai."
            summary.todayIsMilkDay -> "Aaj ka doodh skip hai."
            else -> "Aaj milk day nahi hai."
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_milk)
            .setContentTitle("Tracker")
            .setContentText(MESSAGE)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$MESSAGE\n$detail"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (needsAnswer) {
            builder.addAction(0, "Haan, laya", actionIntent(context, MilkActionReceiver.ACTION_TAKEN, summary.today, 1))
            builder.addAction(0, "Nahi", actionIntent(context, MilkActionReceiver.ACTION_SKIPPED, summary.today, 2))
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }

    fun showReminder(context: Context, reminder: Reminder, day: LocalDate) {
        if (!canPostNotifications(context)) return
        val time = reminder.minuteOfDay?.let(::clockText) ?: "All day"
        val id = reminderNotificationId(reminder.id)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun button(action: String) = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, ReminderReceiver::class.java)
                .setAction(action)
                .putExtra(ReminderReceiver.EXTRA_ID, reminder.id)
                .putExtra(ReminderReceiver.EXTRA_EPOCH_DAY, day.toEpochDay()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(reminder.title)
            .setContentText("${dayName(day, LocalDate.now()).replaceFirstChar(Char::uppercase)}, $time")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, "Done", button(ReminderReceiver.ACTION_DONE))
            .addAction(0, "In 10 minutes", button(ReminderReceiver.ACTION_SNOOZE))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }

    /** The button carries [day], so an answer given after midnight still counts for the right day. */
    private fun actionIntent(context: Context, action: String, day: LocalDate, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, MilkActionReceiver::class.java)
                .setAction(action)
                .putExtra(MilkActionReceiver.EXTRA_EPOCH_DAY, day.toEpochDay()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
