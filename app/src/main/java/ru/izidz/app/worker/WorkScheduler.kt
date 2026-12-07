package ru.izidz.app.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WorkScheduler {
    fun scheduleCacheCleanup(context: Context) {
        val request = PeriodicWorkRequestBuilder<ShareCacheCleanupWorker>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "izi_dz_cache_cleanup", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }
}
