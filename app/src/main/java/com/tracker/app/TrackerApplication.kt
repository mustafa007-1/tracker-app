package com.tracker.app

import android.app.Application
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.NotificationHelper
import com.tracker.app.notification.ReminderAlarms

class TrackerApplication : Application() {

    lateinit var repository: TrackerRepository
        private set

    lateinit var alarms: ReminderAlarms
        private set

    override fun onCreate() {
        super.onCreate()
        repository = TrackerRepository(this)
        alarms = ReminderAlarms(this, repository)
        NotificationHelper.createChannel(this)
    }
}
