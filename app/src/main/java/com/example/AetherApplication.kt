package com.example

import android.app.Application
import com.example.background.AlertNotificationHelper
import com.example.background.WorkScheduler
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AetherApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Keep cold start minimal: AppContainer initializes every dependency lazily on first use.
        container = AppContainer(this)

        // Defer non-critical platform setup off the main thread & honor saved PowerMode.
        appScope.launch {
            AlertNotificationHelper.ensureChannel(this@AetherApplication)
            val savedMode = runCatching {
                container.settingsDataStore.settingsFlow.first().powerMode
            }.getOrNull()
            if (savedMode != null) {
                WorkScheduler.schedulePeriodicSync(
                    context = this@AetherApplication,
                    powerMode = savedMode,
                    forceUpdate = false
                )
            }
        }
    }
}
