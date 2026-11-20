package com.cs407.studytrace.data.Sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object SyncScheduler {

    private const val SYNC_NOW = "studytrace_sync_now"
    private const val SYNC_PERIODIC = "studytrace_sync_periodic"

    private val onlineOnly = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    private const val CANVAS_PERIODIC = "studytrace_canvas_periodic"
    fun syncNOW(context: Context) {
    val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(onlineOnly).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(SYNC_NOW, ExistingWorkPolicy.REPLACE, req)
    }

    fun syncPeriodic(context: Context) {
        val req = PeriodicWorkRequestBuilder<SyncWorker>(2,TimeUnit.HOURS).setConstraints(onlineOnly).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(SYNC_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    // Schedules the Canvas sync every 6 hours while online, keeping any schedule that already exists.
    fun canvasPeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<CanvasSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(onlineOnly)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(CANVAS_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}