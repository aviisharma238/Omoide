package com.omoide.app

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.omoide.app.ui.capture.CameraCaptureDialog
import com.omoide.app.ui.components.FloatingBottomDock
import com.omoide.app.ui.components.OmoideTopTab
import com.omoide.app.ui.gallery.GalleryScreen
import com.omoide.app.ui.home.HomeScreen
import com.omoide.app.ui.home.TriageBucket
import com.omoide.app.ui.museum.MuseumScreen
import com.omoide.app.ui.museum.MuseumViewModel
import com.omoide.app.ui.profile.ProfileScreen
import com.omoide.app.ui.search.SearchScreen
import com.omoide.app.ui.settings.SettingsScreen
import com.omoide.app.ui.triage.SwipeTriageScreen
import com.omoide.app.ui.viewer.MediaViewerScreen

@Composable
fun MainNavigation() {
  val context = LocalContext.current
  val app = context.applicationContext as OmoideApplication
  val container = app.container
  val backStack = rememberNavBackStack(MainShellRoute)

  val museumViewModel: MuseumViewModel = viewModel(
    factory = MuseumViewModel.Factory(
      repository = container.repository,
      audioRecorder = container.audioRecorder,
      playerController = container.playerController,
    ),
  )

  var activeTab by rememberSaveable { mutableStateOf(OmoideTopTab.HOME) }
  var showHomeCamera by remember { mutableStateOf(false) }

  val galleryPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    museumViewModel.onPermissionUpdated()
  }

  val homePickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickMultipleVisualMedia(10),
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      museumViewModel.addPickedMedia(uris)
    }
  }

  fun requestGalleryPermission() {
    val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
      )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
      )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
      )
    } else {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    galleryPermLauncher.launch(perms)
  }

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider = entryProvider {
      entry<MainShellRoute> {
        val homeDash by museumViewModel.homeDashboard.collectAsStateWithLifecycle()
        val profileStats by museumViewModel.profileStats.collectAsStateWithLifecycle()
        val museumState by museumViewModel.uiState.collectAsStateWithLifecycle()

        Box(modifier = Modifier.fillMaxSize()) {
          when (activeTab) {
            OmoideTopTab.HOME -> {
              HomeScreen(
                dashboard = homeDash,
                hasGalleryPermission = museumState.hasGalleryPermission,
                isPartialGalleryAccess = museumState.isPartialGalleryAccess,
                onRequestGalleryAccess = ::requestGalleryPermission,
                onOpenSearch = { backStack.add(SearchRoute) },
                onOpenQuickAdd = {
                  homePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                  )
                },
                onOpenCamera = { showHomeCamera = true },
                onOpenFullGallery = { backStack.add(FullGalleryRoute) },
                onOpenTriage = { bucket -> backStack.add(TriageRoute(bucket.name)) },
                onOpenDayInCalendar = { date ->
                  museumViewModel.selectDate(date)
                  museumViewModel.setMultiMonthMode(false)
                  activeTab = OmoideTopTab.CALENDAR
                },
              )
            }
            OmoideTopTab.CALENDAR -> {
              MuseumScreen(
                viewModel = museumViewModel,
                streakDays = homeDash.streakDays,
                onOpenSearch = { backStack.add(SearchRoute) },
                onOpenSettings = { backStack.add(SettingsRoute) },
                onOpenFullGallery = { backStack.add(FullGalleryRoute) },
                onOpenViewer = { date, mediaId ->
                  backStack.add(ViewerRoute(date.toString(), mediaId, libraryMode = false))
                },
              )
            }
            OmoideTopTab.PROFILE -> {
              ProfileScreen(
                stats = profileStats,
                onOpenSettings = { backStack.add(SettingsRoute) },
                onRestoreTrashItem = { item -> museumViewModel.restoreFromTrashQueue(item) },
                onCommitTrashDelete = { items -> museumViewModel.commitTrashDeletion(items) },
              )
            }
          }

          FloatingBottomDock(
            activeTab = activeTab,
            hasPendingTrashBadge = profileStats.trashQueueCount > 0,
            onSelectTab = { activeTab = it },
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(bottom = 14.dp),
          )
        }

        if (showHomeCamera) {
          CameraCaptureDialog(
            onDismiss = { showHomeCamera = false },
            onPhotoCaptured = { uri -> museumViewModel.addPickedMedia(listOf(uri)) },
          )
        }
      }

      entry<TriageRoute> { route ->
        val bucket = runCatching { TriageBucket.valueOf(route.bucketName) }
          .getOrDefault(TriageBucket.EVERYTHING)
        SwipeTriageScreen(
          repository = container.repository,
          bucket = bucket,
          onBack = { backStack.removeLastOrNull() },
          onOpenViewer = { date, mediaId ->
            backStack.add(ViewerRoute(date.toString(), mediaId, libraryMode = false))
          },
        )
      }

      entry<SearchRoute> {
        SearchScreen(
          repository = container.repository,
          onBack = { backStack.removeLastOrNull() },
          onSelectDate = { date ->
            museumViewModel.selectDate(date)
            museumViewModel.setMultiMonthMode(false)
            activeTab = OmoideTopTab.CALENDAR
            backStack.removeLastOrNull()
          },
          onSelectMedia = { date, mediaId ->
            museumViewModel.selectDate(date)
            backStack.add(ViewerRoute(date.toString(), mediaId, libraryMode = false))
          },
        )
      }

      entry<FullGalleryRoute> {
        GalleryScreen(
          repository = container.repository,
          onBack = { backStack.removeLastOrNull() },
          onOpenViewer = { date, mediaId, libraryMode ->
            backStack.add(ViewerRoute(date.toString(), mediaId, libraryMode = libraryMode))
          },
        )
      }

      entry<SettingsRoute> {
        SettingsScreen(
          repository = container.repository,
          onBack = { backStack.removeLastOrNull() },
        )
      }

      entry<ViewerRoute> { route ->
        MediaViewerScreen(
          repository = container.repository,
          dateIso = route.dateIso,
          initialMediaId = route.mediaId,
          libraryMode = route.libraryMode,
          onBack = { backStack.removeLastOrNull() },
        )
      }
    },
  )
}
