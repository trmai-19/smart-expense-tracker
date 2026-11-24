package com.smartexpense.android

import android.app.Application
import com.smartexpense.android.data.remote.RetrofitClient
import com.smartexpense.android.presentation.notification.LocalNotificationHelper
import com.smartexpense.android.presentation.notification.NotificationManager

class SmartExpenseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
        LocalNotificationHelper.createNotificationChannel(this)
        NotificationManager.scheduleDailyReminder(this)
    }
}
