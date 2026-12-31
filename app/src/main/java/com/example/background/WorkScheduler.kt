package com.example.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.domain.model.PowerMode
import java.util.concurrent.TimeUnit

object WorkScheduler {

    fun schedulePeriodicSync(
        context: Context,
        powerMode: PowerMode,
        forceUpdate: Boolean = false
    ) {
        val intervalMinutes = powerMode.refreshIntervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(powerMode != PowerMode.PERFORMANCE)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
            intervalMinutes, TimeUnit.MINUTES,
            15L, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                15L,
                TimeUnit.MINUTES
            )
            .build()

        val policy = if (forceUpdate) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WeatherSyncWorker.UNIQUE_WORK_NAME,
                policy,
                request
            )
        }
    }

    fun cancelPeriodicSync(context: Context) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(WeatherSyncWorker.UNIQUE_WORK_NAME)
        }
    }
}
