package com.chikabell.app.geofence

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.chikabell.app.ChikaBellApplication
import com.chikabell.app.domain.model.NotificationPeriod
import com.chikabell.app.domain.model.SavedLocation
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

internal fun periodBoundaries(locations: List<SavedLocation>): Set<Long> =
    locations.filter { it.enabled }.mapNotNull { NotificationPeriod.parse(it.periodSpec) }
        .flatMap { listOf(it.start, it.endExclusive) }.toSet()

internal fun enqueuePeriodBoundary(context: Context, at: Long, now: Long) {
    if (at <= now) return
    val work = OneTimeWorkRequestBuilder<NotificationPeriodWorker>()
        .setInitialDelay(at - now, TimeUnit.MILLISECONDS)
        .setInputData(workDataOf("boundary" to at))
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("notification-period-$at", ExistingWorkPolicy.KEEP, work)
}

class NotificationPeriodWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val at = inputData.getLong("boundary", 0L)
        if (at == 0L) return Result.failure()
        val container = (applicationContext as ChikaBellApplication).container
        if (at !in periodBoundaries(container.locationRepository.observeLocations().first())) return Result.success()
        if (at > System.currentTimeMillis()) return Result.retry()
        return when (container.reconcileGeofencesUseCase.execute("NOTIFICATION_PERIOD")) {
            is ReconcileResult.Failed -> if (runAttemptCount < 3) Result.retry() else Result.failure()
            else -> Result.success() // Existing startup/permission and health recovery still apply.
        }
    }
}
