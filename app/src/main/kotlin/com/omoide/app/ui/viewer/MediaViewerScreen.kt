package com.omoide.app.ui.viewer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.core.media.StampCardExporter
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.ui.board.omoideFieldColors
import com.omoide.app.ui.theme.CaveatFamily
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideAccentOrange
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaViewerScreen(
  repository: OmoideRepository,
  dateIso: String,
  initialMediaId: String,
  libraryMode: Boolean,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val date = remember(dateIso) { LocalDate.parse(dateIso) }

  val dayBoard by repository.observeDayBoard(date).collectAsStateWithLifecycle(initialValue = null)
  val allGallery by repository.observeAllGalleryMedia().collectAsStateWithLifecycle(initialValue = emptyList())

  val items = remember(libraryMode, dayBoard, allGallery) {
    if (libraryMode) allGallery else dayBoard?.allMedia.orEmpty()
  }

  val startIdx = remember(items, initialMediaId) {
    items.indexOfFirst { it.id == initialMediaId }.coerceAtLeast(0)
  }

  val pagerState = rememberPagerState(initialPage = startIdx) { items.size.coerceAtLeast(1) }
  val currentMedia = items.getOrNull(pagerState.currentPage)

  var showCaptionDialog by remember { mutableStateOf(false) }
  var showInfoSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var isExporting by remember { mutableStateOf(false) }

  var pendingTrashId by remember { mutableStateOf<String?>(null) }
  val trashLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      pendingTrashId?.let { id ->
        scope.launch {
          repository.deleteMediaItem(id)
          if (items.size <= 1) onBack()
        }
      }
    }
    pendingTrashId = null
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack),
  ) {
    if (items.isNotEmpty()) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        val item = items[page]
        if (item.mediaType == MediaType.VIDEO) {
          VideoPlayerPage(uri = item.uri, isCurrentPage = pagerState.currentPage == page)
        } else {
          ZoomablePhotoPage(item = item)
        }
      }
    } else {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No media available", color = OmoideTextSecondary)
      }
    }

    // Top overlay bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
          ),
        )
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.45f)),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
      }

      currentMedia?.let { media ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = media.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
            color = OmoideTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "${pagerState.currentPage + 1} / ${items.size}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = OmoideTextSecondary,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        currentMedia?.let { media ->
          IconButton(
            onClick = { showInfoSheet = true },
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.45f)),
          ) {
            Icon(Icons.Outlined.Info, contentDescription = "Details", tint = Color.White)
          }
        }
      }
    }

    // Bottom Editorial Bar
    currentMedia?.let { media ->
      val isHero = dayBoard?.dayEntry?.heroMediaId == media.id
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
            ),
          )
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Handwritten stamp caption pill
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xCC1C1C22))
            .clickable { showCaptionDialog = true }
            .padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = media.stampCaption ?: "Tap to write handwritten stamp caption...",
            fontFamily = CaveatFamily,
            fontSize = 20.sp,
            color = if (media.stampCaption != null) OmoideTextPrimary else OmoideTextSecondary,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          Icon(Icons.Outlined.Edit, contentDescription = "Edit caption", tint = OmoideAccentOrange, modifier = Modifier.size(16.dp))
        }

        // Action row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          ViewerActionChip(
            icon = if (isHero) Icons.Outlined.Star else Icons.Outlined.StarBorder,
            label = if (isHero) "Stamped" else "Set Stamp",
            highlighted = isHero,
            onClick = { scope.launch { repository.setHeroStamp(media.date, media.id) } },
          )
          ViewerActionChip(
            icon = Icons.Outlined.Share,
            label = if (isExporting) "Exporting" else "Share Stamp",
            highlighted = false,
            onClick = {
              if (!isExporting) {
                isExporting = true
                scope.launch {
                  val intent = StampCardExporter.exportAndShareStamp(
                    context = context,
                    media = media,
                    locationName = dayBoard?.dayEntry?.locationName ?: media.locationName,
                  )
                  isExporting = false
                  if (intent != null) {
                    context.startActivity(Intent.createChooser(intent, "Share Omoide Stamp"))
                  }
                }
              }
            },
          )
          ViewerActionChip(
            icon = if (media.isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            label = if (media.isLocked) "Locked" else "Lock",
            highlighted = media.isLocked,
            onClick = { scope.launch { repository.toggleMediaLock(media.id) } },
          )
          ViewerActionChip(
            icon = Icons.Outlined.DeleteOutline,
            label = "Delete",
            highlighted = false,
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && media.uri.startsWith("content://media/")) {
                pendingTrashId = media.id
                val pi = MediaStore.createTrashRequest(context.contentResolver, listOf(Uri.parse(media.uri)), true)
                trashLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
              } else {
                showDeleteConfirm = true
              }
            },
          )
        }
      }
    }
  }

  if (showCaptionDialog && currentMedia != null) {
    var draft by remember(currentMedia.id) { mutableStateOf(currentMedia.stampCaption.orEmpty()) }
    AlertDialog(
      onDismissRequest = { showCaptionDialog = false },
      containerColor = OmoideSurfaceDark,
      titleContentColor = OmoideTextPrimary,
      textContentColor = OmoideTextPrimary,
      title = { Text("Stamp Handwritten Caption") },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          label = { Text("Short memory caption") },
          singleLine = true,
          colors = omoideFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            scope.launch { repository.updateStampCaption(currentMedia.id, draft) }
            showCaptionDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideAccentOrange),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCaptionDialog = false }) {
          Text("Cancel", color = OmoideTextSecondary)
        }
      },
    )
  }

  if (showInfoSheet && currentMedia != null) {
    ModalBottomSheet(
      onDismissRequest = { showInfoSheet = false },
      containerColor = OmoideSurfaceDark,
      contentColor = OmoideTextPrimary,
    ) {
      val instantText = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.getDefault())
        .format(Instant.ofEpochMilli(currentMedia.takenAtMillis).atZone(ZoneId.systemDefault()))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Memory Details", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        InfoRow("Captured", instantText)
        InfoRow("Album", currentMedia.albumName ?: "Omoide Museum")
        InfoRow("Location", currentMedia.locationName ?: dayBoard?.dayEntry?.locationName ?: "Not tagged")
        if (currentMedia.width > 0 && currentMedia.height > 0) {
          InfoRow("Resolution", "${currentMedia.width} × ${currentMedia.height}")
        }
        InfoRow("Source", if (currentMedia.isDemoSample) "Sample Museum Art" else currentMedia.uri.take(48))
      }
    }
  }

  if (showDeleteConfirm && currentMedia != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = OmoideSurfaceDark,
      titleContentColor = OmoideTextPrimary,
      textContentColor = OmoideTextSecondary,
      title = { Text("Remove from Omoide?") },
      text = { Text("This removes the memory card from your Omoide museum board.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            scope.launch {
              repository.deleteMediaItem(currentMedia.id)
              if (items.size <= 1) onBack()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A)),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel", color = OmoideTextSecondary)
        }
      },
    )
  }
}

@Composable
private fun ZoomablePhotoPage(item: MediaItem) {
  val context = LocalContext.current
  var scale by remember(item.id) { mutableFloatStateOf(1f) }
  var offset by remember(item.id) { mutableStateOf(Offset.Zero) }
  val transformState = rememberTransformableState { zoomChange, panChange, _ ->
    val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
    scale = nextScale
    offset = if (nextScale > 1.01f) offset + panChange else Offset.Zero
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(item.id) {
        detectTapGestures(
          onDoubleTap = {
            if (scale > 1.1f) {
              scale = 1f
              offset = Offset.Zero
            } else {
              scale = 2.4f
            }
          },
        )
      }
      .transformable(state = transformState),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = ImageRequest.Builder(context)
        .data(Uri.parse(item.uri))
        .build(),
      contentDescription = item.stampCaption ?: "Memory photo",
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          translationX = offset.x
          translationY = offset.y
        },
    )
  }
}

@Composable
private fun VideoPlayerPage(uri: String, isCurrentPage: Boolean) {
  val context = LocalContext.current
  val exoPlayer = remember(uri) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(Media3Item.fromUri(Uri.parse(uri)))
      prepare()
    }
  }
  LaunchedEffect(isCurrentPage) {
    exoPlayer.playWhenReady = isCurrentPage
  }
  DisposableEffect(exoPlayer) {
    onDispose { exoPlayer.release() }
  }
  AndroidView(
    factory = { ctx ->
      PlayerView(ctx).apply {
        player = exoPlayer
        useController = true
      }
    },
    modifier = Modifier.fillMaxSize(),
  )
}

@Composable
private fun ViewerActionChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  highlighted: Boolean,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 6.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (highlighted) OmoideAccentOrange else OmoideTextPrimary,
      modifier = Modifier.size(21.dp),
    )
    Spacer(Modifier.height(3.dp))
    Text(
      text = label,
      color = if (highlighted) OmoideAccentOrange else OmoideTextSecondary,
      fontSize = 11.sp,
    )
  }
}

@Composable
private fun InfoRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(OmoideTileEmpty)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, color = OmoideTextSecondary, fontSize = 13.sp)
    Text(value, color = OmoideTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
  }
}
