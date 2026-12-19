package com.imsuvajit.tael.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.imsuvajit.tael.widget.QuickAddWidgetProvider
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val MAX_RETRY_ATTEMPTS = 3

private fun isPermanentSyncError(err: Throwable?): Boolean {
    val msg = err?.message?.lowercase(Locale.ROOT).orEmpty()
    return msg.contains("wrong encryption passphrase") ||
        msg.contains("cloud data is encrypted") ||
        msg.contains("not encrypted") ||
        msg.contains("encryption passphrase cannot be blank") ||
        msg.contains("unsupported encryption parameters") ||
        msg.contains("incomplete or corrupted") ||
        msg.contains("configure s3/r2 or webdav") ||
        msg.contains("cloud sync is not configured") ||
        msg.contains("invalid s3/r2 endpoint") ||
        msg.contains("invalid webdav url") ||
        msg.contains("bucket name is required") ||
        msg.contains("exceeds safety limit") ||
        msg.contains("keystore") ||
        msg.contains("unable to decrypt") ||
        msg.contains("re-enter") ||
        msg.contains("http 400") ||
        msg.contains("http 401") ||
        msg.contains("http 403") ||
        msg.contains("http 404") ||
        msg.contains("http 405") ||
        msg.contains("http 413")
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val config = SyncConfigStore(applicationContext).loadConfig()
        if (config.credentialReadError == null &&
            (config.provider == SyncProviderType.NONE || !config.autoSyncEnabled)
        ) {
            return Result.success()
        }

        val result = SyncManager.syncNow(applicationContext)
        if (result.isSuccess) {
            runCatching { QuickAddWidgetProvider.requestRefresh(applicationContext) }
            return Result.success()
        }
        if (isPermanentSyncError(result.exceptionOrNull()) || runAttemptCount >= MAX_RETRY_ATTEMPTS) {
            return Result.failure()
        }
        return Result.retry()
    }
}

class CloudBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val config = SyncConfigStore(applicationContext).loadConfig()
        if (config.credentialReadError == null &&
            (config.provider == SyncProviderType.NONE || config.cloudBackupSchedule == CloudBackupSchedule.OFF)
        ) {
            return Result.success()
        }

        val result = CloudBackupManager.createCloudBackup(applicationContext)
        if (result.isSuccess) return Result.success()
        if (isPermanentSyncError(result.exceptionOrNull()) || runAttemptCount >= MAX_RETRY_ATTEMPTS) {
            return Result.failure()
        }
        return Result.retry()
    }
}

object SyncScheduler {
    private const val UNIQUE_SYNC_WORK = "tael_periodic_sync"
    private const val UNIQUE_BACKUP_WORK = "tael_periodic_cloud_backup"

    fun applySchedule(context: Context, config: SyncConfig) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val connectedConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val hasValidTarget = SyncManager.buildClient(config) != null

        if (!hasValidTarget || !config.autoSyncEnabled) {
            wm.cancelUniqueWork(UNIQUE_SYNC_WORK)
        } else {
            val syncReq = PeriodicWorkRequestBuilder<SyncWorker>(
                config.syncIntervalHours.coerceIn(1L, 24L),
                TimeUnit.HOURS
            )
                .setConstraints(connectedConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5L, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_SYNC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                syncReq
            )
        }

        if (!hasValidTarget || config.cloudBackupSchedule == CloudBackupSchedule.OFF) {
            wm.cancelUniqueWork(UNIQUE_BACKUP_WORK)
        } else {
            val backupReq = when (config.cloudBackupSchedule) {
                CloudBackupSchedule.DAILY -> PeriodicWorkRequestBuilder<CloudBackupWorker>(24, TimeUnit.HOURS)
                CloudBackupSchedule.WEEKLY -> PeriodicWorkRequestBuilder<CloudBackupWorker>(7, TimeUnit.DAYS)
                CloudBackupSchedule.OFF -> return
            }
                .setConstraints(connectedConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5L, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_BACKUP_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                backupReq
            )
        }
    }
}
