package com.omoide.app.ui.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omoide.app.data.model.MuseumPreferences
import com.omoide.app.data.repository.OmoideRepository
import com.omoide.app.ui.board.omoideFieldColors
import com.omoide.app.ui.components.OmoideLogo
import com.omoide.app.ui.theme.OmoideAccentOrange
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
  repository: OmoideRepository,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs by repository.preferences.collectAsStateWithLifecycle(initialValue = MuseumPreferences())

  var titleDraft by remember(prefs.museumTitle) { mutableStateOf(prefs.museumTitle) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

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
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = OmoideTextPrimary)
      }
      Text("MUSEUM SETTINGS", color = OmoideTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Brand Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(OmoideTileEmpty)
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OmoideLogo(size = 50.dp, showDarkBadge = true)
        Spacer(Modifier.width(14.dp))
        Column {
          Text("OMOIDE", color = OmoideTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
          Text("Personal Photo Museum • v1.0", color = OmoideTextSecondary, fontSize = 12.sp)
        }
      }

      // Museum Name
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(OmoideTileEmpty)
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Museum Identity", color = OmoideTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        OutlinedTextField(
          value = titleDraft,
          onValueChange = { titleDraft = it },
          label = { Text("Header title") },
          singleLine = true,
          colors = omoideFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            scope.launch {
              repository.setMuseumTitle(titleDraft)
              statusMessage = "Museum title saved"
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideAccentOrange),
        ) {
          Text("Save Title")
        }
      }

      // Curation & Privacy switches
      SettingSwitchCard(
        title = "Auto-populate from Camera Roll",
        subtitle = "Show device photos as calendar stamps automatically by capture date",
        checked = prefs.autoPopulateFromGallery,
        onCheckedChange = { enabled ->
          scope.launch { repository.setAutoPopulateFromGallery(enabled) }
        },
      )

      SettingSwitchCard(
        title = "Biometric Vault Lock",
        subtitle = "Require fingerprint, face, or device PIN for locked audio & memories",
        checked = prefs.biometricLockEnabled,
        onCheckedChange = { enabled ->
          scope.launch { repository.setBiometricLockEnabled(enabled) }
        },
      )

      // Actions
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(OmoideTileEmpty)
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Library & Backup", color = OmoideTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)

        ActionTile("Sync Device Photos Now", "Re-scan MediaStore and EXIF locations") {
          scope.launch {
            val count = repository.syncDeviceGallery()
            statusMessage = "Synced $count media items from device"
          }
        }

        ActionTile("Export Museum Archive (JSON)", "Save & share your captions, notes, and soundtracks") {
          scope.launch {
            val file = repository.exportMuseumArchive()
            statusMessage = "Exported ${file.name}"
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "application/json"
              putExtra(Intent.EXTRA_STREAM, uri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export Omoide Archive"))
          }
        }

        ActionTile("Clear Sample Museum Entries", "Remove preloaded demo photos, audio, and notes") {
          scope.launch {
            repository.clearDemoMemories()
            statusMessage = "Sample museum entries cleared"
          }
        }

        ActionTile("Restore Sample Museum Entries", "Re-seed the editorial sample board for previewing") {
          scope.launch {
            repository.reseedDemoMemories()
            statusMessage = "Sample museum restored"
          }
        }
      }

      statusMessage?.let { msg ->
        Text(msg, color = OmoideAccentOrange, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun SettingSwitchCard(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(OmoideTileEmpty)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, color = OmoideTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
      Text(subtitle, color = OmoideTextSecondary, fontSize = 12.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedTrackColor = OmoideAccentOrange),
    )
  }
}

@Composable
private fun ActionTile(title: String, subtitle: String, onClick: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF232329))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 11.dp),
  ) {
    Text(title, color = OmoideTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    Text(subtitle, color = OmoideTextSecondary, fontSize = 12.sp)
  }
}
