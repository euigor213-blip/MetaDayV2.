package com.metaday.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.metaday.app.notify.Scheduler

class MetaDayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(Scheduler.CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_DEFAULT)
        )
        Scheduler.rescheduleAll(this)
    }
}
