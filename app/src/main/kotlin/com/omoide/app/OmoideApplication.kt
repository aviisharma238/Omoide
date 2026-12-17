package com.omoide.app

import android.app.Application
import android.content.Context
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
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val database = OmoideDatabase.build(context)
  val prefsStore = MuseumPreferencesStore(context)
  val galleryScanner = DeviceGalleryScanner(context)
  val repository = OmoideRepository(
    context = context.applicationContext,
    dao = database.omoideDao(),
    scanner = galleryScanner,
    prefsStore = prefsStore,
  )
  val audioRecorder = OmoideAudioRecorder(context.applicationContext)
  val playerController = OmoidePlayerController(context.applicationContext, appScope)

  init {
    appScope.launch {
      repository.ensureInitialized()
    }
    @Suppress("OPT_IN_USAGE")
    appScope.launch {
      galleryScanner.observeMediaStoreChanges()
        .debounce(1500L)
        .collect {
          if (galleryScanner.hasAnyMediaReadPermission()) {
            repository.syncDeviceGallery()
          }
        }
    }
    GallerySyncWorker.schedule(context.applicationContext)
  }
}

class OmoideApplication : Application() {
  lateinit var container: OmoideAppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = OmoideAppContainer(this)
  }
}
