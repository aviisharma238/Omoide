package com.omoide.app.data.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.omoide.app.OmoideApplication
import java.util.concurrent.TimeUnit

class GallerySyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? OmoideApplication ?: return Result.failure()
    return runCatching {
      app.container.repository.syncDeviceGallery()
      Result.success()
    }.getOrElse { Result.retry() }
  }

  companion object {
    private const val WORK_NAME = "omoide_gallery_periodic_sync"

    fun schedule(context: Context) {
      val request = PeriodicWorkRequestBuilder<GallerySyncWorker>(6, TimeUnit.HOURS).build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
