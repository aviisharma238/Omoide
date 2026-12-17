package com.omoide.app.ui.board

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.core.media.AudioPlaybackState
import com.omoide.app.core.media.formatDurationMinLabel
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.Soundtrack
import com.omoide.app.ui.components.AudioWaveformBar
import com.omoide.app.ui.components.defaultWaveform
import com.omoide.app.ui.theme.CaveatFamily
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextMuted
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodaysBoardSection(
  board: DayBoardAggregate?,
  today: LocalDate,
  gridMode: Boolean,
  playback: AudioPlaybackState,
  unlockedSessionIds: Set<String>,
  onToggleGridMode: () -> Unit,
  onMediaClick: (MediaItem) -> Unit,
  onSetHeroStamp: (MediaItem) -> Unit,
  onCameraClick: () -> Unit,
  onPickGalleryClick: () -> Unit,
  onRecordVoiceClick: () -> Unit,
  onVoiceMemoAction: (AudioMemo) -> Unit,
  onToggleVoiceLock: (AudioMemo) -> Unit,
  onDeleteVoiceMemo: (AudioMemo) -> Unit,
  onSeekAudio: (String, Float) -> Unit,
  onPlaySoundtrack: () -> Unit,
  onEditSoundtrack: () -> Unit,
  onEditNote: (NoteEntry?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val date = board?.date ?: today
  val boardTitle = if (date == today) {
    "Todays Board"
  } else {
    "${date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))} Board"
  }
  val media = board?.allMedia.orEmpty()
  val memos = board?.audioMemos.orEmpty()
  val soundtrack = board?.soundtrack
  val primaryNote = board?.notes?.firstOrNull()

  Column(modifier = modifier.fillMaxSize()) {
    // Section Header ("Todays Board" + 4-square layout switch icon)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = boardTitle,
        color = OmoideTextPrimary,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
      )
      IconButton(
        onClick = onToggleGridMode,
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.GridView,
          contentDescription = "Switch board layout",
          tint = if (gridMode) OmoideWhite else OmoideTextSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 108.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (gridMode) {
        item {
          CleanBoardMediaGrid(
            media = media,
            heroId = board?.dayEntry?.heroMediaId,
            onMediaClick = onMediaClick,
            onSetHeroStamp = onSetHeroStamp,
            onCameraClick = onCameraClick,
            onPickGalleryClick = onPickGalleryClick,
          )
        }
        if (memos.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              memos.forEach { memo ->
                VoiceMemoCapsule(
                  memo = memo,
                  playback = playback,
                  isSessionUnlocked = memo.id in unlockedSessionIds,
                  onClick = { onVoiceMemoAction(memo) },
                  onToggleLock = { onToggleVoiceLock(memo) },
                  onDelete = { onDeleteVoiceMemo(memo) },
                  onSeek = { frac -> onSeekAudio(memo.id, frac) },
                )
              }
            }
          }
        }
        item {
          MuseumOfSoundBlock(
            soundtrack = soundtrack,
            playback = playback,
            onPlayToggle = onPlaySoundtrack,
            onEditTrack = onEditSoundtrack,
            onSeek = { frac -> soundtrack?.let { onSeekAudio(it.id, frac) } },
          )
        }
        item {
          JournalNoteCard(note = primaryNote, onClick = { onEditNote(primaryNote) })
        }
      } else {
        // Bento Scrapbook Mode matching reference mockup
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Left column: stacked photo tiles + vertical camera capture slot
            BentoPhotoCluster(
              media = media,
              onMediaClick = onMediaClick,
              onCameraClick = onCameraClick,
              onPickGalleryClick = onPickGalleryClick,
              modifier = Modifier.weight(0.47f),
            )

            // Right column: Voice memo + Museum of Sound + Journal Note
            Column(
              modifier = Modifier.weight(0.53f),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (memos.isEmpty()) {
                EmptyVoicePromptPill(onClick = onRecordVoiceClick)
              } else {
                memos.take(2).forEach { memo ->
                  VoiceMemoCapsule(
                    memo = memo,
                    playback = playback,
                    isSessionUnlocked = memo.id in unlockedSessionIds,
                    onClick = { onVoiceMemoAction(memo) },
                    onToggleLock = { onToggleVoiceLock(memo) },
                    onDelete = { onDeleteVoiceMemo(memo) },
                    onSeek = { frac -> onSeekAudio(memo.id, frac) },
                  )
                }
              }

              MuseumOfSoundBlock(
                soundtrack = soundtrack,
                playback = playback,
                onPlayToggle = onPlaySoundtrack,
                onEditTrack = onEditSoundtrack,
                onSeek = { frac -> soundtrack?.let { onSeekAudio(it.id, frac) } },
              )

              JournalNoteCard(
                note = primaryNote,
                onClick = { onEditNote(primaryNote) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BentoPhotoCluster(
  media: List<MediaItem>,
  onMediaClick: (MediaItem) -> Unit,
  onCameraClick: () -> Unit,
  onPickGalleryClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.height(228.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Stacked Photos Column
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight(),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (media.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(OmoideTileEmpty)
            .border(1.dp, Color(0x18FFFFFF), RoundedCornerShape(10.dp))
            .clickable(onClick = onPickGalleryClick)
            .padding(10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = OmoideTextMuted, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text("Add Photos", color = OmoideTextSecondary, fontSize = 11.sp)
          }
        }
      } else if (media.size == 1) {
        BoardMediaThumbnail(
          item = media.first(),
          extraCount = 0,
          onClick = { onMediaClick(media.first()) },
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        BoardMediaThumbnail(
          item = media[0],
          extraCount = 0,
          onClick = { onMediaClick(media[0]) },
          modifier = Modifier
            .fillMaxWidth()
            .weight(0.47f),
        )
        BoardMediaThumbnail(
          item = media[1],
          extraCount = (media.size - 2).coerceAtLeast(0),
          onClick = { onMediaClick(media[1]) },
          modifier = Modifier
            .fillMaxWidth()
            .weight(0.53f),
        )
      }
    }

    // Vertical quick-camera slot (matches middle vertical tile in sample screenshot)
    Box(
      modifier = Modifier
        .width(44.dp)
        .fillMaxHeight()
        .clip(RoundedCornerShape(10.dp))
        .background(OmoideTileEmpty)
        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(10.dp))
        .clickable(onClick = onCameraClick),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Outlined.PhotoCamera,
        contentDescription = "Quick capture photo",
        tint = OmoideTextMuted,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun BoardMediaThumbnail(
  item: MediaItem,
  extraCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(OmoideTileEmpty)
      .clickable(onClick = onClick),
  ) {
    AsyncImage(
      model = ImageRequest.Builder(context)
        .data(Uri.parse(item.uri))
        .size(480)
        .build(),
      contentDescription = item.stampCaption ?: "Memory photo",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    if (item.mediaType == MediaType.VIDEO) {
      Icon(
        imageVector = Icons.Rounded.Videocam,
        contentDescription = "Video",
        tint = Color.White,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(5.dp)
          .size(16.dp),
      )
    }
    if (extraCount > 0) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(6.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(Color.Black.copy(alpha = 0.68f))
          .padding(horizontal = 6.dp, vertical = 2.dp),
      ) {
        Text("+$extraCount", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun CleanBoardMediaGrid(
  media: List<MediaItem>,
  heroId: String?,
  onMediaClick: (MediaItem) -> Unit,
  onSetHeroStamp: (MediaItem) -> Unit,
  onCameraClick: () -> Unit,
  onPickGalleryClick: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val rows = media.chunked(3)
    rows.forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rowItems.forEach { item ->
          val isHero = item.id == heroId
          Box(
            modifier = Modifier
              .weight(1f)
              .aspectRatio(1f),
          ) {
            BoardMediaThumbnail(
              item = item,
              extraCount = 0,
              onClick = { onMediaClick(item) },
              modifier = Modifier.fillMaxSize(),
            )
            IconButton(
              onClick = { onSetHeroStamp(item) },
              modifier = Modifier
                .align(Alignment.TopStart)
                .size(28.dp),
            ) {
              Icon(
                imageVector = if (isHero) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                contentDescription = "Set as calendar stamp",
                tint = if (isHero) OmoideWhite else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
        repeat(3 - rowItems.size) {
          Spacer(Modifier.weight(1f))
        }
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(OmoideTileEmpty)
          .clickable(onClick = onCameraClick)
          .padding(12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Shoot", color = OmoideTextPrimary, fontSize = 13.sp)
      }
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(OmoideTileEmpty)
          .clickable(onClick = onPickGalleryClick)
          .padding(12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Pick Photos", color = OmoideTextPrimary, fontSize = 13.sp)
      }
    }
  }
}

@Composable
private fun VoiceMemoCapsule(
  memo: AudioMemo,
  playback: AudioPlaybackState,
  isSessionUnlocked: Boolean,
  onClick: () -> Unit,
  onToggleLock: () -> Unit,
  onDelete: () -> Unit,
  onSeek: (Float) -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }
  val isCurrentlyPlaying = playback.activeId == memo.id && playback.isPlaying
  val progress = if (playback.activeId == memo.id) playback.progress else 0f
  val lockedVisible = memo.isLocked && !isSessionUnlocked

  Box {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(OmoideTileEmpty)
        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp))
        .combinedClickable(
          onClick = onClick,
          onLongClick = { showMenu = true },
        )
        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AudioWaveformBar(
        amplitudes = memo.amplitudes,
        progress = progress,
        activeColor = OmoideWhite,
        inactiveColor = OmoideTextSecondary.copy(alpha = 0.65f),
        onSeek = if (!lockedVisible) onSeek else null,
        modifier = Modifier
          .weight(1f)
          .height(22.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = formatDurationMinLabel(memo.durationMs),
        fontFamily = JetBrainsMonoFamily,
        fontSize = 8.sp,
        color = OmoideTextSecondary,
      )
      Spacer(Modifier.width(6.dp))
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(OmoideSurfaceElevated),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = when {
            lockedVisible -> Icons.Outlined.Lock
            isCurrentlyPlaying -> Icons.Rounded.Pause
            else -> Icons.Rounded.PlayArrow
          },
          contentDescription = if (lockedVisible) "Locked voice memo" else "Play voice memo",
          tint = OmoideTextPrimary,
          modifier = Modifier.size(15.dp),
        )
      }
    }

    DropdownMenu(
      expanded = showMenu,
      onDismissRequest = { showMenu = false },
      containerColor = OmoideSurfaceDark,
    ) {
      DropdownMenuItem(
        text = { Text(if (memo.isLocked) "Remove Lock" else "Lock with Biometrics", color = OmoideTextPrimary) },
        onClick = { showMenu = false; onToggleLock() },
      )
      DropdownMenuItem(
        text = { Text("Delete Voice Memo", color = OmoideTextSecondary) },
        onClick = { showMenu = false; onDelete() },
      )
    }
  }
}

@Composable
private fun EmptyVoicePromptPill(onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(OmoideTileEmpty)
      .border(1.dp, Color(0x10FFFFFF), RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text("No voice memo", color = OmoideTextMuted, fontSize = 11.sp)
    Text("+ Record", color = OmoideWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium)
  }
}

@Composable
private fun MuseumOfSoundBlock(
  soundtrack: Soundtrack?,
  playback: AudioPlaybackState,
  onPlayToggle: () -> Unit,
  onEditTrack: () -> Unit,
  onSeek: (Float) -> Unit,
) {
  val context = LocalContext.current
  val isPlaying = soundtrack != null && playback.activeId == soundtrack.id && playback.isPlaying
  val progress = if (soundtrack != null && playback.activeId == soundtrack.id) playback.progress else 0f

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Text(
      text = if (soundtrack != null) "${soundtrack.title} / ${soundtrack.artist}" else "TAP TO PICK DAILY SONG",
      fontFamily = JetBrainsMonoFamily,
      fontSize = 9.sp,
      letterSpacing = 0.4.sp,
      color = if (soundtrack != null) OmoideTextPrimary else OmoideTextMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onEditTrack),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(OmoideTileEmpty)
        .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(22.dp))
        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AudioWaveformBar(
        amplitudes = soundtrack?.amplitudes ?: defaultWaveform(42),
        progress = progress,
        activeColor = OmoideWhite,
        inactiveColor = OmoideTextSecondary.copy(alpha = 0.65f),
        onSeek = if (soundtrack != null) onSeek else null,
        modifier = Modifier
          .weight(1f)
          .height(22.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = formatDurationMinLabel(soundtrack?.durationMs ?: 0L),
        fontFamily = JetBrainsMonoFamily,
        fontSize = 8.sp,
        color = OmoideTextSecondary,
      )
      Spacer(Modifier.width(6.dp))
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(OmoideWhite)
          .clickable {
            when {
              soundtrack == null -> onEditTrack()
              soundtrack.sourceUri.isNotBlank() -> onPlayToggle()
              !soundtrack.externalLink.isNullOrBlank() -> {
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(soundtrack.externalLink)))
                }
              }
              else -> onEditTrack()
            }
          },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = "Play soundtrack",
          tint = OmoideBlack,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onEditTrack)
        .padding(top = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.Headphones,
          contentDescription = null,
          tint = OmoideTextSecondary,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Museum Of Sound", color = OmoideTextSecondary, fontSize = 11.sp)
      }
      val link = soundtrack?.externalLink
      if (!link.isNullOrBlank()) {
        Text(
          text = "Open",
          color = OmoideWhite,
          fontSize = 11.sp,
          modifier = Modifier.clickable {
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
            }
          },
        )
      }
    }
  }
}

@Composable
private fun JournalNoteCard(
  note: NoteEntry?,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF17171B))
      .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(10.dp),
  ) {
    Icon(
      imageVector = Icons.Outlined.Edit,
      contentDescription = "Edit note",
      tint = OmoideTextSecondary,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(14.dp),
    )
    Text(
      text = note?.bodyText ?: "Tap to write a note or reflection for this day...",
      fontFamily = CaveatFamily,
      fontSize = 15.sp,
      lineHeight = 18.sp,
      color = if (note != null) OmoideTextPrimary else OmoideTextMuted,
      maxLines = 4,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(end = 18.dp),
    )
  }
}
