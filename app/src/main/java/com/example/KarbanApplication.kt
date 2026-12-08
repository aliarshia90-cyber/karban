package com.example

import android.app.Application
import com.example.notifications.KarbanAlarmScheduler

class KarbanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        KarbanAlarmScheduler.ensureChannels(this)
    }
}
