package com.omoide.app.ui.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.ProfileStatsUi
import com.omoide.app.data.repository.formatCompactStorageSize
import com.omoide.app.ui.museum.buildMonthGridDates
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideDivider
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextMuted
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWhite
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  stats: ProfileStatsUi,
  onOpenSettings: () -> Unit,
  onRestoreTrashItem: (MediaItem) -> Unit,
  onCommitTrashDelete: (List<MediaItem>) -> Unit,
) {
  val context = LocalContext.current
  val today = LocalDate.now()
  var activityMonth by remember { mutableStateOf(YearMonth.from(today)) }
  var showArchiveSheet by remember { mutableStateOf(false) }

  val trashLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      onCommitTrashDelete(stats.trashQueueItems)
      showArchiveSheet = false
    }
  }

  val (savedValue, savedUnit) = formatCompactStorageSize(stats.savedBytes)
  val (queueValue, queueUnit) = formatCompactStorageSize(stats.trashQueueBytes)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 106.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // 1. Header
    item(key = "profile_header", contentType = "header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Profile", color = OmoideWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(OmoideTileEmpty)
            .border(1.dp, OmoideDivider, CircleShape)
            .clickable(onClick = onOpenSettings),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = OmoideWhite, modifier = Modifier.size(18.dp))
        }
      }
    }

    // 2. Progress Cards
    item(key = "progress_cards", contentType = "progress") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Progress", color = OmoideWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(OmoideTileEmpty)
              .border(1.dp, OmoideDivider, CircleShape)
              .clickable {
                val shareText = "Omoide Museum • ${stats.streakDays}-day streak • ${stats.sortedPercent}% sorted • $savedValue $savedUnit saved"
                val intent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Omoide Progress"))
              }
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Share", color = OmoideWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Outlined.Share, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(14.dp))
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Inverted crisp white streak card
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(18.dp))
              .background(OmoideWhite)
              .padding(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = null,
              tint = OmoideBlack,
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(18.dp),
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
              Text(
                text = stats.streakDays.toString(),
                color = OmoideBlack,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 30.sp,
              )
              Text("day streak", color = Color(0xFF333333), fontSize = 11.sp)
            }
          }

          // % Sorted Card with monochrome ring
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(18.dp))
              .background(OmoideTileEmpty)
              .border(1.dp, OmoideDivider, RoundedCornerShape(18.dp))
              .padding(12.dp),
          ) {
            val pct = stats.sortedPercent.coerceIn(0, 100)
            Canvas(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(18.dp),
            ) {
              drawArc(
                color = Color(0xFF383838),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 3.dp.toPx()),
              )
              drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = (pct / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
              )
            }
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
              Text(
                text = pct.toString(),
                color = OmoideWhite,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 30.sp,
              )
              Text("% sorted", color = OmoideTextSecondary, fontSize = 11.sp)
            }
          }

          // Space Saved Card
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(18.dp))
              .background(OmoideTileEmpty)
              .border(1.dp, OmoideDivider, RoundedCornerShape(18.dp))
              .padding(12.dp),
          ) {
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
              Text(
                text = savedValue,
                color = OmoideWhite,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 30.sp,
              )
              Text("$savedUnit saved", color = OmoideTextSecondary, fontSize = 11.sp)
            }
          }
        }
      }
    }

    // 3. Archive / Trash Queue Card
    item(key = "archive_queue", contentType = "archive") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Archive", color = OmoideWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(OmoideTileEmpty)
            .border(1.dp, OmoideDivider, RoundedCornerShape(18.dp))
            .clickable(enabled = stats.trashQueueCount > 0) { showArchiveSheet = true }
            .padding(horizontal = 16.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (stats.trashQueueCount > 0) {
              "$queueValue $queueUnit to delete"
            } else {
              "No queued deletions"
            },
            color = if (stats.trashQueueCount > 0) OmoideWhite else OmoideTextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
          )
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (stats.trashQueueCount > 0) OmoideWhite else OmoideSurfaceElevated)
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = stats.trashQueueCount.toString(),
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = if (stats.trashQueueCount > 0) OmoideBlack else OmoideTextSecondary,
            )
          }
        }
      }
    }

    // 4. Activity Streak Matrix
    item(key = "activity_matrix", contentType = "matrix") {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = activityMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
            color = OmoideWhite,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(OmoideTileEmpty)
                .clickable { activityMonth = activityMonth.minusMonths(1) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = OmoideWhite, modifier = Modifier.size(18.dp))
            }
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(OmoideTileEmpty)
                .clickable { activityMonth = activityMonth.plusMonths(1) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = OmoideWhite, modifier = Modifier.size(18.dp))
            }
          }
        }

        val gridDates = remember(activityMonth) { buildMonthGridDates(activityMonth) }
        val rows = remember(gridDates) { gridDates.chunked(7) }
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(OmoideSurfaceDark)
            .border(1.dp, OmoideDivider, RoundedCornerShape(18.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          rows.forEach { week ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              week.forEach { date ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f),
                  contentAlignment = Alignment.Center,
                ) {
                  if (date != null) {
                    val isToday = date == today
                    val active = date in stats.activeDates
                    val isPast = date.isBefore(today)
                    when {
                      isToday -> {
                        Box(
                          modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(OmoideWhite),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Today",
                            tint = OmoideBlack,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }
                      active -> {
                        Box(
                          modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(OmoideSurfaceElevated),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active day",
                            tint = OmoideWhite,
                            modifier = Modifier.size(15.dp),
                          )
                        }
                      }
                      isPast -> {
                        Icon(
                          imageVector = Icons.Rounded.Close,
                          contentDescription = "Missed day",
                          tint = OmoideTextMuted,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                      else -> {
                        Box(
                          modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2B2B2B)),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Archive Trash Review Sheet
  if (showArchiveSheet) {
    ModalBottomSheet(
      onDismissRequest = { showArchiveSheet = false },
      containerColor = OmoideSurfaceDark,
      contentColor = OmoideTextPrimary,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Archive Queue (${stats.trashQueueCount})", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = OmoideWhite)
        Text("Tap any photo to keep it instead, or delete the remaining batch.", color = OmoideTextSecondary, fontSize = 12.sp)

        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          modifier = Modifier.height(240.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(stats.trashQueueItems, key = { it.id }) { item ->
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(OmoideTileEmpty)
                .clickable { onRestoreTrashItem(item) },
            ) {
              AsyncImage(
                model = ImageRequest.Builder(context).data(Uri.parse(item.uri)).size(180).build(),
                contentDescription = "Tap to restore",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }

        Button(
          onClick = {
            val contentUris = stats.trashQueueItems
              .mapNotNull { runCatching { Uri.parse(it.uri) }.getOrNull() }
              .filter { it.scheme == "content" && it.authority == "media" }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && contentUris.isNotEmpty()) {
              val pi = MediaStore.createTrashRequest(context.contentResolver, contentUris, true)
              trashLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            } else {
              onCommitTrashDelete(stats.trashQueueItems)
              showArchiveSheet = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Move ${stats.trashQueueCount} Items to Trash ($queueValue $queueUnit)", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
