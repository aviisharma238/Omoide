package com.omoide.app.ui.board

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.omoide.app.core.media.RecordingState
import com.omoide.app.core.media.formatDurationMinLabel
import com.omoide.app.data.model.DeviceAudioTrack
import com.omoide.app.ui.components.AudioWaveformBar
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideDivider
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemoryBottomSheet(
  dateLabel: String,
  onDismiss: () -> Unit,
  onPickPhotos: () -> Unit,
  onOpenCamera: () -> Unit,
  onRecordVoice: () -> Unit,
  onPickSoundtrack: () -> Unit,
  onWriteNote: () -> Unit,
  onEditMoodLocation: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = OmoideSurfaceDark,
    contentColor = OmoideTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Add to $dateLabel",
        color = OmoideTextPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Curate photos, sounds, and reflections onto this day's board",
        color = OmoideTextSecondary,
        fontSize = 13.sp,
      )
      Spacer(Modifier.height(4.dp))
      SheetActionRow(Icons.Outlined.PhotoLibrary, "Choose Photos / Videos", "Pick from gallery to stamp onto calendar") {
        onDismiss(); onPickPhotos()
      }
      SheetActionRow(Icons.Outlined.CameraAlt, "Take Photo Now", "Capture directly onto today's board") {
        onDismiss(); onOpenCamera()
      }
      SheetActionRow(Icons.Outlined.Mic, "Record Voice Memo", "Capture a voice reflection with optional biometric lock") {
        onDismiss(); onRecordVoice()
      }
      SheetActionRow(Icons.Outlined.Headphones, "Museum Of Sound", "Attach a track or song memory for this day") {
        onDismiss(); onPickSoundtrack()
      }
      SheetActionRow(Icons.Outlined.EditNote, "Write Journal Note", "Add a handwritten-style note card") {
        onDismiss(); onWriteNote()
      }
      SheetActionRow(Icons.Outlined.Tune, "Set Mood & Location", "Edit day headline and place tag") {
        onDismiss(); onEditMoodLocation()
      }
    }
  }
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(OmoideTileEmpty)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(OmoideSurfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = OmoideTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
      Text(subtitle, color = OmoideTextSecondary, fontSize = 12.sp)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceMemoRecorderSheet(
  recordingState: RecordingState,
  onStartRecording: () -> Boolean,
  onSaveRecording: (title: String, isLocked: Boolean) -> Unit,
  onCancelRecording: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var hasMicPerm by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  val permLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted -> hasMicPerm = granted }

  var title by remember { mutableStateOf("Voice Reflection") }
  var isLocked by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      if (recordingState.isRecording) {
        onCancelRecording()
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = {
      onCancelRecording()
      onDismiss()
    },
    containerColor = OmoideSurfaceDark,
    contentColor = OmoideTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text("Record Voice Memo", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = OmoideTextPrimary)

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Memo title") },
        singleLine = true,
        colors = omoideFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(OmoideTileEmpty)
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            contentDescription = null,
            tint = if (isLocked) OmoideWhite else OmoideTextSecondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(10.dp))
          Column {
            Text("Lock with Biometrics", color = OmoideTextPrimary, fontSize = 14.sp)
            Text("Require fingerprint/PIN to play back", color = OmoideTextSecondary, fontSize = 11.sp)
          }
        }
        Switch(
          checked = isLocked,
          onCheckedChange = { isLocked = it },
          colors = SwitchDefaults.colors(
            checkedThumbColor = OmoideBlack,
            checkedTrackColor = OmoideWhite,
          ),
        )
      }

      // Live waveform preview bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(OmoideTileEmpty)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AudioWaveformBar(
          amplitudes = if (recordingState.liveAmplitudes.isEmpty()) List(24) { 0.2f } else recordingState.liveAmplitudes,
          progress = if (recordingState.isRecording) 1f else 0f,
          activeColor = OmoideWhite,
          inactiveColor = OmoideTextSecondary.copy(alpha = 0.45f),
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = formatDurationMinLabel(recordingState.elapsedMs),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
          color = OmoideTextPrimary,
        )
      }

      errorMsg?.let { Text(it, color = OmoideWhite, fontSize = 12.sp) }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!hasMicPerm) {
          Button(
            onClick = { permLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
          ) {
            Text("Allow Microphone")
          }
        } else if (!recordingState.isRecording) {
          Button(
            onClick = {
              val started = onStartRecording()
              if (!started) errorMsg = "Microphone unavailable on this device"
            },
            colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
            shape = CircleShape,
          ) {
            Icon(Icons.Outlined.Mic, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Start Recording")
          }
        } else {
          TextButton(onClick = {
            onCancelRecording()
            onDismiss()
          }) {
            Text("Discard", color = OmoideTextSecondary)
          }
          Button(
            onClick = {
              onSaveRecording(title, isLocked)
              onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
            shape = CircleShape,
          ) {
            Icon(Icons.Rounded.Stop, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Stop & Save")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundtrackPickerSheet(
  deviceTracks: List<DeviceAudioTrack>,
  hasAudioPermission: Boolean,
  onRequestAudioPermission: () -> Unit,
  onSaveSoundtrack: (title: String, artist: String, sourceUri: String, externalLink: String?, durationMs: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var artist by remember { mutableStateOf("") }
  var externalLink by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = OmoideSurfaceDark,
    contentColor = OmoideTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Headphones, contentDescription = null, tint = OmoideWhite)
        Spacer(Modifier.width(8.dp))
        Text("Museum Of Sound", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = OmoideTextPrimary)
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Song title") },
        singleLine = true,
        colors = omoideFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = artist,
        onValueChange = { artist = it },
        label = { Text("Artist") },
        singleLine = true,
        colors = omoideFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = externalLink,
        onValueChange = { externalLink = it },
        label = { Text("Spotify / YouTube Music link (optional)") },
        singleLine = true,
        colors = omoideFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          if (title.isNotBlank()) {
            onSaveSoundtrack(
              title,
              artist.ifBlank { "UNKNOWN ARTIST" },
              "",
              externalLink.ifBlank { null },
              0L,
            )
            onDismiss()
          }
        },
        enabled = title.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Pin Song to Day Board")
      }

      HorizontalDivider(color = OmoideDivider)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Device Audio Library", color = OmoideTextSecondary, fontSize = 13.sp)
        if (!hasAudioPermission) {
          TextButton(onClick = onRequestAudioPermission) {
            Text("Scan Local Music", color = OmoideWhite)
          }
        }
      }

      if (deviceTracks.isEmpty()) {
        Text(
          text = if (hasAudioPermission) "No local music files found on device." else "Grant audio permission to pick local MP3/M4A files, or enter any track above.",
          color = OmoideTextSecondary,
          fontSize = 12.sp,
        )
      } else {
        LazyColumn(
          modifier = Modifier.height(180.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(deviceTracks, key = { it.id }) { track ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(OmoideTileEmpty)
                .clickable {
                  onSaveSoundtrack(track.title, track.artist, track.contentUri, null, track.durationMs)
                  onDismiss()
                }
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = OmoideWhite)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = OmoideTextPrimary, fontSize = 14.sp, maxLines = 1)
                Text(track.artist, color = OmoideTextSecondary, fontSize = 12.sp, maxLines = 1)
              }
              Text(
                formatDurationMinLabel(track.durationMs),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = OmoideTextSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
  initialBody: String,
  onSave: (String) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  var body by remember { mutableStateOf(initialBody) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = OmoideSurfaceDark,
    contentColor = OmoideTextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Day Reflection Note", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = OmoideTextPrimary)
      OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        placeholder = { Text("What made today memorable?") },
        minLines = 4,
        maxLines = 8,
        colors = omoideFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (onDelete != null) {
          TextButton(onClick = { onDelete(); onDismiss() }) {
            Text("Delete Note", color = OmoideTextSecondary)
          }
        } else {
          Spacer(Modifier.width(1.dp))
        }
        Button(
          onClick = {
            onSave(body)
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
        ) {
          Text("Save Note")
        }
      }
    }
  }
}

@Composable
fun EditDayMetadataDialog(
  initialMood: String,
  initialLocation: String,
  onSave: (mood: String?, location: String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var mood by remember { mutableStateOf(initialMood) }
  var location by remember { mutableStateOf(initialLocation) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = OmoideSurfaceDark,
    titleContentColor = OmoideTextPrimary,
    textContentColor = OmoideTextPrimary,
    title = { Text("Day Context & Mood") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = mood,
          onValueChange = { mood = it },
          label = { Text("Mood or title") },
          singleLine = true,
          colors = omoideFieldColors(),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("Location") },
          singleLine = true,
          colors = omoideFieldColors(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(mood.ifBlank { null }, location.ifBlank { null })
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = OmoideTextSecondary) }
    },
  )
}

@Composable
fun omoideFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedTextColor = OmoideTextPrimary,
  unfocusedTextColor = OmoideTextPrimary,
  focusedBorderColor = OmoideWhite,
  unfocusedBorderColor = Color(0x33FFFFFF),
  focusedLabelColor = OmoideWhite,
  unfocusedLabelColor = OmoideTextSecondary,
  cursorColor = OmoideWhite,
)
