package com.omoide.app.ui.gallery

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.ui.theme.OmoideAccentOrange
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class GalleryTab { ALL_PHOTOS, ALBUMS }

@Composable
fun GalleryScreen(
  repository: OmoideRepository,
  onBack: () -> Unit,
  onOpenViewer: (date: LocalDate, mediaId: String, libraryMode: Boolean) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val allMedia by repository.observeAllGalleryMedia().collectAsStateWithLifecycle(initialValue = emptyList())
  val albums by repository.observeAlbums().collectAsStateWithLifecycle(initialValue = emptyList())

  var selectedTab by remember { mutableStateOf(GalleryTab.ALL_PHOTOS) }
  var selectedAlbum by remember { mutableStateOf<String?>(null) }

  val filteredMedia = remember(allMedia, selectedAlbum) {
    if (selectedAlbum == null) allMedia else allMedia.filter { (it.albumName ?: "Omoide Museum") == selectedAlbum }
  }
  val groupedByMonth = remember(filteredMedia) {
    filteredMedia.groupBy { YearMonth.from(it.date) }
      .toSortedMap(compareByDescending { it })
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = {
          if (selectedAlbum != null) selectedAlbum = null else onBack()
        }) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = OmoideTextPrimary)
        }
        Text(
          text = selectedAlbum ?: "GALLERY ARCHIVE",
          color = OmoideTextPrimary,
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
      IconButton(onClick = { scope.launch { repository.syncDeviceGallery() } }) {
        Icon(Icons.Outlined.Refresh, contentDescription = "Sync gallery", tint = OmoideTextSecondary)
      }
    }

    if (selectedAlbum == null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedTab == GalleryTab.ALL_PHOTOS,
          onClick = { selectedTab = GalleryTab.ALL_PHOTOS },
          label = { Text("Timeline (${allMedia.size})") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = OmoideAccentOrange,
            selectedLabelColor = Color.White,
            containerColor = OmoideTileEmpty,
            labelColor = OmoideTextSecondary,
          ),
        )
        FilterChip(
          selected = selectedTab == GalleryTab.ALBUMS,
          onClick = { selectedTab = GalleryTab.ALBUMS },
          label = { Text("Albums (${albums.size})") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = OmoideAccentOrange,
            selectedLabelColor = Color.White,
            containerColor = OmoideTileEmpty,
            labelColor = OmoideTextSecondary,
          ),
        )
      }
    }

    if (selectedTab == GalleryTab.ALBUMS && selectedAlbum == null) {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(albums, key = { it.name }) { album ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .background(OmoideTileEmpty)
              .clickable {
                selectedAlbum = album.name
                selectedTab = GalleryTab.ALL_PHOTOS
              },
          ) {
            AsyncImage(
              model = ImageRequest.Builder(context).data(Uri.parse(album.coverUri)).size(400).build(),
              contentDescription = album.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f),
            )
            Column(modifier = Modifier.padding(10.dp)) {
              Text(album.name, color = OmoideTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
              Text("${album.count} items", color = OmoideTextSecondary, fontSize = 12.sp)
            }
          }
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        groupedByMonth.forEach { (ym, itemsInMonth) ->
          item(span = { GridItemSpan(3) }) {
            Text(
              text = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
              color = OmoideTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(top = 10.dp, bottom = 6.dp, start = 4.dp),
            )
          }
          items(itemsInMonth, key = { it.id }) { item ->
            GalleryGridCell(
              item = item,
              onClick = { onOpenViewer(item.date, item.id, selectedAlbum == null) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GalleryGridCell(
  item: MediaItem,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  Box(
    modifier = Modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(6.dp))
      .background(OmoideSurfaceElevated)
      .clickable(onClick = onClick),
  ) {
    AsyncImage(
      model = ImageRequest.Builder(context).data(Uri.parse(item.uri)).size(320).build(),
      contentDescription = item.stampCaption ?: "Gallery photo",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    if (item.isCurated) {
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(4.dp)
          .size(18.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Outlined.Star, contentDescription = "Curated", tint = OmoideAccentOrange, modifier = Modifier.size(12.dp))
      }
    }
    if (item.mediaType == MediaType.VIDEO) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = "Video",
        tint = Color.White,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(4.dp)
          .size(16.dp),
      )
    }
  }
}
