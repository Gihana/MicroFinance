package com.focustimer.app

import android.app.Application
import com.focustimer.app.data.preferences.UserPreferencesRepository
import com.focustimer.app.notification.NotificationHelper

class FocusTimerApplication : Application() {

    val prefsRepository by lazy { UserPreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }
}
