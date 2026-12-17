package com.omoide.app.ui.triage

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.TriageState
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.ui.board.omoideFieldColors
import com.omoide.app.ui.home.TriageBucket
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideDivider
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWhite
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SwipeTriageScreen(
  repository: OmoideRepository,
  bucket: TriageBucket,
  onBack: () -> Unit,
  onOpenViewer: (LocalDate, String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val imageLoader = remember(context) { SingletonImageLoader.get(context) }

  var queue by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
  var loaded by remember { mutableStateOf(false) }
  var index by remember { mutableIntStateOf(0) }
  val history = remember { mutableStateListOf<Pair<Int, MediaItem>>() }
  var showCaptionDialog by remember { mutableStateOf(false) }

  LaunchedEffect(bucket) {
    val dash = repository.observeHomeDashboard().first()
    queue = when (bucket) {
      TriageBucket.ON_THIS_DAY -> dash.onThisDayMedia
      TriageBucket.EVERYTHING -> dash.unreviewedMedia
      TriageBucket.TODAY -> dash.todayMedia
      TriageBucket.YESTERDAY -> dash.yesterdayMedia
      TriageBucket.LAST_7_DAYS -> dash.last7DaysMedia
      TriageBucket.SCREENSHOTS -> dash.screenshotsMedia
      TriageBucket.VIDEOS -> dash.videosMedia
    }
    loaded = true
  }

  // Preload next 2 photos in Coil memory cache for zero-latency swiping
  LaunchedEffect(index, queue) {
    for (offset in 1..2) {
      val next = queue.getOrNull(index + offset) ?: continue
      imageLoader.enqueue(
        ImageRequest.Builder(context)
          .data(Uri.parse(next.uri))
          .size(1080)
          .build(),
      )
    }
  }

  val currentItem = queue.getOrNull(index)
  val offsetX = remember(index) { Animatable(0f) }

  fun commitDecision(state: TriageState, caption: String? = null) {
    val item = currentItem ?: return
    history.add(index to item)
    index++
    scope.launch {
      repository.setMediaTriage(item.id, state, caption)
    }
  }

  fun undoLast() {
    val (prevIdx, prevItem) = history.removeLastOrNull() ?: return
    index = prevIdx
    scope.launch {
      repository.setMediaTriage(prevItem.id, TriageState.UNREVIEWED)
    }
  }

  val bucketTitle = when (bucket) {
    TriageBucket.ON_THIS_DAY -> "On this day"
    TriageBucket.EVERYTHING -> "Everything"
    TriageBucket.TODAY -> "Today"
    TriageBucket.YESTERDAY -> "Yesterday"
    TriageBucket.LAST_7_DAYS -> "Last 7 days"
    TriageBucket.SCREENSHOTS -> "Screenshots"
    TriageBucket.VIDEOS -> "Videos"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = OmoideWhite)
        }
        Column {
          Text(bucketTitle, color = OmoideWhite, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
          Text(
            text = if (!loaded) "Loading..." else "${(queue.size - index).coerceAtLeast(0)} remaining",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = OmoideTextSecondary,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (history.isNotEmpty()) {
          IconButton(onClick = ::undoLast) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = OmoideWhite)
          }
        }
        if (currentItem != null) {
          IconButton(onClick = { showCaptionDialog = true }) {
            Icon(Icons.Outlined.Edit, contentDescription = "Caption & Stamp", tint = OmoideWhite)
          }
        }
      }
    }

    // Main Swipe Deck
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (!loaded) {
        Text("Scanning queue...", color = OmoideTextSecondary)
      } else if (currentItem == null) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(OmoideWhite),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = OmoideBlack, modifier = Modifier.size(34.dp))
          }
          Text("All caught up", color = OmoideWhite, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
          Text("Every photo in $bucketTitle has been sorted.", color = OmoideTextSecondary, fontSize = 13.sp)
          Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
            shape = CircleShape,
          ) {
            Text("Done", fontWeight = FontWeight.SemiBold)
          }
        }
      } else {
        // Swipe Card
        Box(
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              translationX = offsetX.value
              rotationZ = (offsetX.value / 40f).coerceIn(-12f, 12f)
            }
            .clip(RoundedCornerShape(22.dp))
            .background(OmoideTileEmpty)
            .border(1.dp, OmoideDivider, RoundedCornerShape(22.dp))
            .pointerInput(currentItem.id) {
              detectHorizontalDragGestures(
                onDragEnd = {
                  scope.launch {
                    when {
                      offsetX.value > 220f -> {
                        offsetX.animateTo(1200f)
                        commitDecision(TriageState.KEPT)
                      }
                      offsetX.value < -220f -> {
                        offsetX.animateTo(-1200f)
                        commitDecision(TriageState.TRASH_QUEUED)
                      }
                      else -> offsetX.animateTo(0f, spring())
                    }
                  }
                },
                onHorizontalDrag = { _, dragAmount ->
                  scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                },
              )
            }
            .clickable { onOpenViewer(currentItem.date, currentItem.id) },
        ) {
          AsyncImage(
            model = ImageRequest.Builder(context)
              .data(Uri.parse(currentItem.uri))
              .size(1080)
              .build(),
            contentDescription = currentItem.stampCaption ?: "Photo to sort",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )

          // Date badge top-left
          Box(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(14.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xB8000000))
              .border(1.dp, OmoideDivider, RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Text(
              text = currentItem.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              color = OmoideWhite,
            )
          }

          // Monochrome Keep / Delete drag indicator
          if (offsetX.value > 60f) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(18.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(OmoideWhite)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
              Text("KEEP", color = OmoideBlack, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
          } else if (offsetX.value < -60f) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(18.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(OmoideBlack)
                .border(1.5.dp, OmoideWhite, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
              Text("ARCHIVE", color = OmoideWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
          }
        }
      }
    }

    // Bottom Monochrome Controls (Trash Queue ✕ / Keep & Stamp ✓)
    if (currentItem != null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 36.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(OmoideTileEmpty)
            .border(1.5.dp, OmoideWhite, CircleShape)
            .clickable { commitDecision(TriageState.TRASH_QUEUED) },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Move to archive trash queue", tint = OmoideWhite, modifier = Modifier.size(28.dp))
        }

        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(OmoideWhite)
            .clickable { commitDecision(TriageState.KEPT) },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Check, contentDescription = "Keep and stamp memory", tint = OmoideBlack, modifier = Modifier.size(28.dp))
        }
      }
    }
  }

  if (showCaptionDialog && currentItem != null) {
    var captionDraft by remember(currentItem.id) { mutableStateOf(currentItem.stampCaption.orEmpty()) }
    AlertDialog(
      onDismissRequest = { showCaptionDialog = false },
      containerColor = OmoideSurfaceDark,
      titleContentColor = OmoideTextPrimary,
      textContentColor = OmoideTextPrimary,
      title = { Text("Keep & Add Stamp Caption") },
      text = {
        OutlinedTextField(
          value = captionDraft,
          onValueChange = { captionDraft = it },
          label = { Text("Handwritten stamp caption") },
          singleLine = true,
          colors = omoideFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showCaptionDialog = false
            commitDecision(TriageState.KEPT, captionDraft)
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
        ) {
          Text("Keep & Stamp")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCaptionDialog = false }) {
          Text("Cancel", color = OmoideTextSecondary)
        }
      },
    )
  }
}
