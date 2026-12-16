package com.dersspor.app

import android.app.Application
import com.dersspor.app.data.Repository
import com.dersspor.app.notify.Notifications
import com.dersspor.app.notify.Reminders

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        Reminders.schedule(this, Repository.get(this).data.value)
    }
}
