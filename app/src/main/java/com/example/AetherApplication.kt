package com.example

import android.app.Application
import com.example.background.AlertNotificationHelper
import com.example.background.WorkScheduler
import com.example.di.AppContainer
import com.example.domain.model.PowerMode

class AetherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlertNotificationHelper.ensureChannel(this)
        WorkScheduler.schedulePeriodicSync(this, PowerMode.BALANCED)
    }
}
