package io.github.fralaltro_ai.appieno.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.fralaltro_ai.appieno.ApPienoApp
import io.github.fralaltro_ai.appieno.data.remote.SyncOutcome
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ApPienoApp ?: return Result.failure()
        return when (app.container.syncRepository.sync(force = false)) {
            is SyncOutcome.Updated, is SyncOutcome.NotModified -> Result.success()
            is SyncOutcome.Error -> Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "appieno_daily_wifi_sync"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .build()

            val initialDelayMinutes = computeDelayUntilNext0835()
            val request = PeriodicWorkRequestBuilder<DailySyncWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun computeDelayUntilNext0835(): Long {
            val now = ZonedDateTime.now()
            var target = now.withHour(8).withMinute(35).withSecond(0).withNano(0)
            if (!target.isAfter(now)) {
                target = target.plusDays(1)
            }
            return Duration.between(now, target).toMinutes().coerceAtLeast(15L)
        }
    }
}
