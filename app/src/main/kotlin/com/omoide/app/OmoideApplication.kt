package com.omoide.app

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.size.Precision
import coil3.video.VideoFrameDecoder
import com.omoide.app.core.media.OmoideAudioRecorder
import com.omoide.app.core.media.OmoidePlayerController
import com.omoide.app.data.local.OmoideDatabase
import com.omoide.app.data.media.DeviceGalleryScanner
import com.omoide.app.data.prefs.MuseumPreferencesStore
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.data.work.GallerySyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

class OmoideAppContainer(context: Context) {
  private val appContext = context.applicationContext
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val database by lazy { OmoideDatabase.build(appContext) }
  val prefsStore by lazy { MuseumPreferencesStore(appContext) }
  val galleryScanner by lazy { DeviceGalleryScanner(appContext) }
  val repository by lazy {
    OmoideRepository(
      context = appContext,
      dao = database.omoideDao(),
      scanner = galleryScanner,
      prefsStore = prefsStore,
    )
  }
  val audioRecorder by lazy { OmoideAudioRecorder(appContext) }
  val playerController by lazy { OmoidePlayerController(appContext, appScope) }

  fun startBackgroundServices() {
    appScope.launch(Dispatchers.IO) {
      repository.ensureInitialized()
      GallerySyncWorker.schedule(appContext)
    }
    @Suppress("OPT_IN_USAGE")
    appScope.launch(Dispatchers.IO) {
      galleryScanner.observeMediaStoreChanges()
        .debounce(1500L)
        .collect {
          if (galleryScanner.hasAnyMediaReadPermission()) {
            repository.syncDeviceGallery()
          }
        }
    }
  }
}

class OmoideApplication : Application(), SingletonImageLoader.Factory {
  lateinit var container: OmoideAppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = OmoideAppContainer(this)
    container.startBackgroundServices()
  }

  override fun newImageLoader(context: Context): ImageLoader {
    return ImageLoader.Builder(context)
      .memoryCache {
        MemoryCache.Builder()
          .maxSizePercent(context, 0.25)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(context.cacheDir.resolve("image_cache"))
          .maxSizeBytes(128L * 1024L * 1024L)
          .build()
      }
      .components {
        add(VideoFrameDecoder.Factory())
      }
      .precision(Precision.INEXACT)
      .allowHardware(true)
      .allowRgb565(true)
      .bitmapConfig(Bitmap.Config.RGB_565)
      .crossfade(0)
      .build()
  }
}
