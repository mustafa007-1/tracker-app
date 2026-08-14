package com.tracker.app

import android.app.Application
import com.tracker.app.data.TrackerRepository
import com.tracker.app.notification.NotificationHelper

class TrackerApplication : Application() {

    lateinit var repository: TrackerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = TrackerRepository(this)
        NotificationHelper.createChannel(this)
    }
}
