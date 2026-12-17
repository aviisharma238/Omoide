package com.omoide.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.omoide.app.ui.gallery.GalleryScreen
import com.omoide.app.ui.museum.MuseumScreen
import com.omoide.app.ui.museum.MuseumViewModel
import com.omoide.app.ui.search.SearchScreen
import com.omoide.app.ui.settings.SettingsScreen
import com.omoide.app.ui.viewer.MediaViewerScreen

@Composable
fun MainNavigation() {
  val context = LocalContext.current
  val app = context.applicationContext as OmoideApplication
  val container = app.container
  val backStack = rememberNavBackStack(MuseumRoute)

  val museumViewModel: MuseumViewModel = viewModel(
    factory = MuseumViewModel.Factory(
      repository = container.repository,
      audioRecorder = container.audioRecorder,
      playerController = container.playerController,
    ),
  )

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider = entryProvider {
      entry<MuseumRoute> {
        MuseumScreen(
          viewModel = museumViewModel,
          onOpenSearch = { backStack.add(SearchRoute) },
          onOpenSettings = { backStack.add(SettingsRoute) },
          onOpenFullGallery = { backStack.add(FullGalleryRoute) },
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
