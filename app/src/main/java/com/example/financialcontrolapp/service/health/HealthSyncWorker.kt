package com.example.financialcontrolapp.service.health

import android.content.Context
import androidx.health.connect.client.permission.HealthPermission
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.financialcontrolapp.data.local.AppDatabase
import java.util.concurrent.TimeUnit

class HealthSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val manager = HealthConnectManager(applicationContext, db.healthSnapshotDao())
        if (manager.checkAvailability() != HealthConnectAvailability.AVAILABLE) {
            return Result.success()
        }
        val granted = manager.getGrantedPermissions()
        if (HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND !in granted) {
            return Result.success()
        }
        val result = manager.syncRecentDays(days = 14)
        return when {
            result.isSuccess -> Result.success()
            runAttemptCount >= 3 -> Result.failure()
            else -> Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "pulse_command_health_connect_sync"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(4, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
