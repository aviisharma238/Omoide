package com.omoide.app.ui.museum

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.omoide.app.core.security.BiometricHelper
import com.omoide.app.data.model.DayCalendarUi
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.MonthOverviewSection
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.PlaceholderStyle
import com.omoide.app.ui.board.AddMemoryBottomSheet
import com.omoide.app.ui.board.EditDayMetadataDialog
import com.omoide.app.ui.board.NoteEditorSheet
import com.omoide.app.ui.board.SoundtrackPickerSheet
import com.omoide.app.ui.board.TodaysBoardSection
import com.omoide.app.ui.board.VoiceMemoRecorderSheet
import com.omoide.app.ui.board.omoideFieldColors
import com.omoide.app.ui.capture.CameraCaptureDialog
import com.omoide.app.ui.components.MonochromeCheckBadge
import com.omoide.app.ui.components.MonochromeStreakPill
import com.omoide.app.ui.components.OmoideLogo
import com.omoide.app.ui.components.PostageStampFrame
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideDivider
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextMuted
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideTileEmpty
import com.omoide.app.ui.theme.OmoideWeekdayPill
import com.omoide.app.ui.theme.OmoideWeekdayPillActive
import com.omoide.app.ui.theme.OmoideWhite
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class BoardDetent {
  CALENDAR_FULL,
  SPLIT,
  BOARD_EXPANDED,
}

@Composable
fun MuseumScreen(
  viewModel: MuseumViewModel,
  streakDays: Int,
  onOpenSearch: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenFullGallery: () -> Unit,
  onOpenViewer: (date: LocalDate, mediaId: String) -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = context as? FragmentActivity

  var detent by remember { mutableStateOf(BoardDetent.SPLIT) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showAddSheet by remember { mutableStateOf(false) }
  var showCameraDialog by remember { mutableStateOf(false) }
  var showVoiceSheet by remember { mutableStateOf(false) }
  var showSoundtrackSheet by remember { mutableStateOf(false) }
  var editingNote by remember { mutableStateOf<NoteEntry?>(null) }
  var showNoteSheet by remember { mutableStateOf(false) }
  var showMetadataDialog by remember { mutableStateOf(false) }
  var showMonthPicker by remember { mutableStateOf(false) }
  var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
  var captionTargetMedia by remember { mutableStateOf<MediaItem?>(null) }

  val galleryPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onPermissionUpdated()
  }

  val audioPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) {
    viewModel.loadDeviceAudioTracks()
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickMultipleVisualMedia(10),
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      viewModel.addPickedMedia(uris)
    }
  }

  fun requestGalleryAccess() {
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
    galleryPermissionLauncher.launch(perms)
  }

  fun openMediaGuarded(date: LocalDate, media: MediaItem) {
    val needsLock = (media.isLocked || state.selectedDayBoard?.dayEntry?.isLocked == true) &&
      state.preferences.biometricLockEnabled &&
      media.id !in state.unlockedSessionIds
    if (needsLock) {
      BiometricHelper.authenticate(
        activity = activity,
        title = "Unlock Private Memory",
        onSuccess = {
          viewModel.unlockIdForSession(media.id)
          onOpenViewer(date, media.id)
        },
      )
    } else {
      onOpenViewer(date, media.id)
    }
  }

  val isMultiMonth = state.preferences.multiMonthCalendarMode

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(OmoideBlack)
      .statusBarsPadding(),
  ) {
    // Top Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isMultiMonth) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          OmoideLogo(size = 30.dp, showDarkBadge = true)
          Spacer(Modifier.width(8.dp))
          Text(
            text = state.overviewYear.toString(),
            color = OmoideWhite,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = { viewModel.stepOverviewYear(-1) }, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year", tint = OmoideTextSecondary, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = { viewModel.stepOverviewYear(1) }, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year", tint = OmoideTextSecondary, modifier = Modifier.size(18.dp))
          }
        }
      } else {
        Row(
          modifier = Modifier.clickable { showMonthPicker = true },
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OmoideLogo(size = 32.dp, showDarkBadge = true)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = state.preferences.museumTitle.uppercase(Locale.getDefault()),
              color = OmoideWhite,
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 0.8.sp,
            )
            Text(
              text = state.currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
              color = OmoideTextSecondary,
              fontSize = 12.sp,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MonochromeStreakPill(streakDays = streakDays)

        // Toggle between Multi-Month Timeline and Postage-Stamp Split Board
        CircularHeaderIconButton(
          onClick = { viewModel.toggleMultiMonthMode() },
          contentDescription = if (isMultiMonth) "Switch to Stamp & Board view" else "Switch to Multi-Month grid",
        ) {
          Icon(
            imageVector = if (isMultiMonth) Icons.Outlined.AutoAwesomeMosaic else Icons.Outlined.CalendarViewMonth,
            contentDescription = null,
            tint = OmoideWhite,
            modifier = Modifier.size(18.dp),
          )
        }

        CircularHeaderIconButton(
          onClick = { showAddSheet = true },
          contentDescription = "Add memory",
          inverted = true,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = OmoideBlack, modifier = Modifier.size(19.dp))
        }

        Box {
          CircularHeaderIconButton(
            onClick = { showOverflowMenu = true },
            contentDescription = "More options",
          ) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(18.dp))
          }
          DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { showOverflowMenu = false },
            containerColor = OmoideSurfaceDark,
          ) {
            DropdownMenuItem(
              text = { Text("Search Memories", color = OmoideWhite) },
              leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = OmoideWhite) },
              onClick = { showOverflowMenu = false; onOpenSearch() },
            )
            DropdownMenuItem(
              text = { Text("Full Photo Gallery", color = OmoideWhite) },
              onClick = { showOverflowMenu = false; onOpenFullGallery() },
            )
            DropdownMenuItem(
              text = { Text("Jump to Today", color = OmoideWhite) },
              onClick = { showOverflowMenu = false; viewModel.jumpToToday() },
            )
            DropdownMenuItem(
              text = {
                Text(
                  if (state.hasGalleryPermission) "Sync Device Photos" else "Connect Camera Roll",
                  color = OmoideWhite,
                )
              },
              onClick = {
                showOverflowMenu = false
                if (state.hasGalleryPermission) viewModel.onPermissionUpdated() else requestGalleryAccess()
              },
            )
            DropdownMenuItem(
              text = { Text("Settings", color = OmoideWhite) },
              onClick = { showOverflowMenu = false; onOpenSettings() },
            )
          }
        }
      }
    }

    if (!state.hasGalleryPermission || state.isPartialGalleryAccess) {
      Row(
        modifier = Modifier
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(OmoideTileEmpty)
          .border(1.dp, OmoideDivider, RoundedCornerShape(12.dp))
          .clickable { requestGalleryAccess() }
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = OmoideWhite, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (state.isPartialGalleryAccess) "Partial photo access — tap to grant more" else "Connect Camera Roll to populate calendar",
            color = OmoideTextSecondary,
            fontSize = 11.sp,
          )
        }
        Text("Allow", color = OmoideWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    if (isMultiMonth) {
      MultiMonthOverviewList(
        sections = state.multiMonthSections,
        today = state.today,
        onMonthHeaderClick = { ym ->
          viewModel.jumpToMonth(ym)
          viewModel.setMultiMonthMode(false)
        },
        onDayClick = { date ->
          viewModel.selectDate(date)
          viewModel.setMultiMonthMode(false)
        },
        onDayLongPress = { date -> longPressedDate = date },
      )
    } else {
      // Split Postage-Stamp Calendar + Todays Board
      AnimatedVisibility(visible = detent != BoardDetent.BOARD_EXPANDED) {
        var horizontalDrag by remember { mutableFloatStateOf(0f) }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
              detectHorizontalDragGestures(
                onDragEnd = {
                  if (horizontalDrag > 70f) viewModel.stepMonth(-1)
                  else if (horizontalDrag < -70f) viewModel.stepMonth(1)
                  horizontalDrag = 0f
                },
                onHorizontalDrag = { _, dragAmount -> horizontalDrag += dragAmount },
              )
            },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = { viewModel.stepMonth(-1) }, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.KeyboardDoubleArrowLeft, contentDescription = "Previous month", tint = OmoideTextSecondary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(18.dp))
            AnimatedContent(
              targetState = state.currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "MonthLabel",
            ) { monthLabel ->
              Text(
                text = monthLabel,
                color = OmoideWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { showMonthPicker = true },
              )
            }
            Spacer(Modifier.width(18.dp))
            IconButton(onClick = { viewModel.stepMonth(1) }, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.KeyboardDoubleArrowRight, contentDescription = "Next month", tint = OmoideTextSecondary, modifier = Modifier.size(18.dp))
            }
          }

          val activeDow = state.selectedDate.dayOfWeek
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            WEEKDAY_LABELS_SUNDAY_FIRST.forEach { (dow, label) ->
              val highlighted = dow == activeDow
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(22.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(if (highlighted) OmoideWeekdayPillActive else OmoideWeekdayPill),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  color = if (highlighted) OmoideBlack else OmoideTextSecondary,
                  fontSize = 9.sp,
                  fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                )
              }
            }
          }

          val cells = remember(state.currentMonth) { buildMonthGridDates(state.currentMonth) }
          val rows = remember(cells) { cells.chunked(7) }
          val tileAspect = if (detent == BoardDetent.CALENDAR_FULL) 0.92f else if (rows.size >= 6) 1.2f else 1.06f

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            rows.forEach { week ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                week.forEach { date ->
                  if (date == null) {
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(tileAspect)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OmoideSurfaceDark),
                    )
                  } else {
                    val cellUi = state.monthCells[date]
                    val isSelected = date == state.selectedDate
                    val isToday = date == state.today
                    CalendarDayTile(
                      date = date,
                      cell = cellUi,
                      isToday = isToday,
                      isSelected = isSelected,
                      aspectRatio = tileAspect,
                      onTap = {
                        val hero = cellUi?.heroMedia
                        if (isSelected && hero != null) {
                          openMediaGuarded(date, hero)
                        } else {
                          viewModel.selectDate(date)
                        }
                      },
                      onLongPress = { longPressedDate = date },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Context Bar
      val board = state.selectedDayBoard
      val locationLabel = board?.dayEntry?.locationName
        ?: board?.allMedia?.firstNotNullOfOrNull { it.locationName }
        ?: "Add Location"
      val moodLabel = board?.dayEntry?.moodHeadline ?: "Tap to add mood"
      val eyebrow = when {
        state.selectedDate == state.today -> "TODAY"
        state.selectedDate == state.today.minusDays(1) -> "YESTERDAY"
        else -> state.selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
          .uppercase(Locale.getDefault())
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .weight(1f)
            .clickable { showMetadataDialog = true },
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = OmoideTextSecondary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(
              text = locationLabel,
              color = if (board?.dayEntry?.locationName != null) OmoideWhite else OmoideTextSecondary,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = OmoideTextSecondary, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              text = state.selectedDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
              color = OmoideTextSecondary,
              fontSize = 12.sp,
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.End,
          modifier = Modifier.clickable { showMetadataDialog = true },
        ) {
          Text(eyebrow, color = OmoideTextSecondary, fontSize = 9.sp, letterSpacing = 0.8.sp)
          Text(
            text = moodLabel,
            color = if (board?.dayEntry?.moodHeadline != null) OmoideWhite else OmoideTextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Split Divider Handle
      var verticalDrag by remember { mutableFloatStateOf(0f) }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .pointerInput(detent) {
            detectVerticalDragGestures(
              onDragEnd = {
                if (verticalDrag < -45f) {
                  detent = when (detent) {
                    BoardDetent.CALENDAR_FULL -> BoardDetent.SPLIT
                    BoardDetent.SPLIT -> BoardDetent.BOARD_EXPANDED
                    BoardDetent.BOARD_EXPANDED -> BoardDetent.BOARD_EXPANDED
                  }
                } else if (verticalDrag > 45f) {
                  detent = when (detent) {
                    BoardDetent.BOARD_EXPANDED -> BoardDetent.SPLIT
                    BoardDetent.SPLIT -> BoardDetent.CALENDAR_FULL
                    BoardDetent.CALENDAR_FULL -> BoardDetent.CALENDAR_FULL
                  }
                }
                verticalDrag = 0f
              },
              onVerticalDrag = { _, dragAmount -> verticalDrag += dragAmount },
            )
          },
        contentAlignment = Alignment.Center,
      ) {
        HorizontalDivider(color = OmoideDivider)
        Box(
          modifier = Modifier
            .width(58.dp)
            .height(20.dp)
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            .background(OmoideTileEmpty)
            .border(1.dp, OmoideDivider, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            .clickable {
              detent = when (detent) {
                BoardDetent.SPLIT -> BoardDetent.BOARD_EXPANDED
                BoardDetent.BOARD_EXPANDED -> BoardDetent.SPLIT
                BoardDetent.CALENDAR_FULL -> BoardDetent.SPLIT
              }
            },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (detent == BoardDetent.BOARD_EXPANDED) Icons.Rounded.ArrowDropDown else Icons.Rounded.ArrowDropUp,
            contentDescription = "Expand or collapse board",
            tint = OmoideTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = detent != BoardDetent.CALENDAR_FULL,
        modifier = Modifier.weight(1f),
      ) {
        TodaysBoardSection(
          board = board,
          today = state.today,
          gridMode = state.preferences.boardGridMode,
          playback = state.playback,
          unlockedSessionIds = state.unlockedSessionIds,
          onToggleGridMode = { viewModel.toggleBoardGridMode() },
          onMediaClick = { item -> openMediaGuarded(state.selectedDate, item) },
          onSetHeroStamp = { item -> viewModel.setHeroStamp(state.selectedDate, item.id) },
          onCameraClick = { showCameraDialog = true },
          onPickGalleryClick = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
          },
          onRecordVoiceClick = { showVoiceSheet = true },
          onVoiceMemoAction = { memo ->
            val needsAuth = memo.isLocked &&
              state.preferences.biometricLockEnabled &&
              memo.id !in state.unlockedSessionIds
            if (needsAuth) {
              BiometricHelper.authenticate(
                activity = activity,
                title = "Unlock Voice Memo",
                onSuccess = {
                  viewModel.unlockIdForSession(memo.id)
                  viewModel.toggleAudioMemoPlay(memo)
                },
              )
            } else {
              viewModel.toggleAudioMemoPlay(memo)
            }
          },
          onToggleVoiceLock = { memo -> viewModel.toggleAudioMemoLock(memo.id) },
          onDeleteVoiceMemo = { memo -> viewModel.deleteAudioMemo(memo.id) },
          onSeekAudio = { id, frac -> viewModel.seekAudio(id, frac) },
          onPlaySoundtrack = { viewModel.toggleSoundtrackPlay() },
          onEditSoundtrack = {
            viewModel.loadDeviceAudioTracks()
            showSoundtrackSheet = true
          },
          onEditNote = { note ->
            editingNote = note
            showNoteSheet = true
          },
        )
      }
    }
  }

  // Modals & Sheets
  if (showAddSheet) {
    val label = if (state.selectedDate == state.today) {
      "Today"
    } else {
      state.selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }
    AddMemoryBottomSheet(
      dateLabel = label,
      onDismiss = { showAddSheet = false },
      onPickPhotos = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
      },
      onOpenCamera = { showCameraDialog = true },
      onRecordVoice = { showVoiceSheet = true },
      onPickSoundtrack = {
        viewModel.loadDeviceAudioTracks()
        showSoundtrackSheet = true
      },
      onWriteNote = {
        editingNote = state.selectedDayBoard?.notes?.firstOrNull()
        showNoteSheet = true
      },
      onEditMoodLocation = { showMetadataDialog = true },
    )
  }

  if (showCameraDialog) {
    CameraCaptureDialog(
      onDismiss = { showCameraDialog = false },
      onPhotoCaptured = { uri -> viewModel.addPickedMedia(listOf(uri)) },
    )
  }

  if (showVoiceSheet) {
    VoiceMemoRecorderSheet(
      recordingState = state.recording,
      onStartRecording = { viewModel.startRecording() },
      onSaveRecording = { title, locked -> viewModel.finishAndSaveRecording(title, locked) },
      onCancelRecording = { viewModel.cancelRecording() },
      onDismiss = { showVoiceSheet = false },
    )
  }

  if (showSoundtrackSheet) {
    SoundtrackPickerSheet(
      deviceTracks = state.deviceAudioTracks,
      hasAudioPermission = state.hasAudioPermission,
      onRequestAudioPermission = {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          Manifest.permission.READ_MEDIA_AUDIO
        } else {
          Manifest.permission.READ_EXTERNAL_STORAGE
        }
        audioPermissionLauncher.launch(perm)
      },
      onSaveSoundtrack = { title, artist, uri, link, dur ->
        viewModel.saveSoundtrack(title, artist, uri, link, dur)
      },
      onDismiss = { showSoundtrackSheet = false },
    )
  }

  if (showNoteSheet) {
    NoteEditorSheet(
      initialBody = editingNote?.bodyText.orEmpty(),
      onSave = { text -> viewModel.saveNote(editingNote?.id, text) },
      onDelete = editingNote?.let { note -> { viewModel.deleteNote(note.id) } },
      onDismiss = { showNoteSheet = false },
    )
  }

  if (showMetadataDialog) {
    EditDayMetadataDialog(
      initialMood = state.selectedDayBoard?.dayEntry?.moodHeadline.orEmpty(),
      initialLocation = state.selectedDayBoard?.dayEntry?.locationName.orEmpty(),
      onSave = { mood, loc -> viewModel.updateDayMetadata(state.selectedDate, mood, loc) },
      onDismiss = { showMetadataDialog = false },
    )
  }

  if (showMonthPicker) {
    MonthYearJumpDialog(
      currentMonth = state.currentMonth,
      onSelectMonth = { ym ->
        viewModel.jumpToMonth(ym)
        showMonthPicker = false
      },
      onJumpToday = {
        viewModel.jumpToToday()
        showMonthPicker = false
      },
      onDismiss = { showMonthPicker = false },
    )
  }

  longPressedDate?.let { targetDate ->
    val cell = state.monthCells[targetDate]
    AlertDialog(
      onDismissRequest = { longPressedDate = null },
      containerColor = OmoideSurfaceDark,
      titleContentColor = OmoideTextPrimary,
      textContentColor = OmoideTextPrimary,
      title = {
        Text(targetDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())))
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = {
            viewModel.selectDate(targetDate)
            longPressedDate = null
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
          }) {
            Text("Add Photo / Pick Stamp", color = OmoideWhite)
          }
          cell?.heroMedia?.let { hero ->
            TextButton(onClick = {
              longPressedDate = null
              captionTargetMedia = hero
            }) {
              Text("Edit Stamp Caption", color = OmoideWhite)
            }
          }
          if (cell?.heroMedia == null) {
            TextButton(onClick = {
              viewModel.cycleEmptyPlaceholder(targetDate)
              longPressedDate = null
            }) {
              Text("Toggle Empty Tile Sticker", color = OmoideWhite)
            }
          }
          TextButton(onClick = {
            viewModel.toggleDayLock(targetDate)
            longPressedDate = null
          }) {
            Text(
              if (cell?.isLocked == true) "Unlock Day" else "Lock Day with Biometrics",
              color = OmoideWhite,
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { longPressedDate = null }) {
          Text("Close", color = OmoideTextSecondary)
        }
      },
    )
  }

  captionTargetMedia?.let { media ->
    var captionText by remember(media.id) { mutableStateOf(media.stampCaption.orEmpty()) }
    AlertDialog(
      onDismissRequest = { captionTargetMedia = null },
      containerColor = OmoideSurfaceDark,
      titleContentColor = OmoideTextPrimary,
      textContentColor = OmoideTextPrimary,
      title = { Text("Stamp Handwritten Caption") },
      text = {
        OutlinedTextField(
          value = captionText,
          onValueChange = { captionText = it },
          label = { Text("Short caption") },
          singleLine = true,
          colors = omoideFieldColors(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updateStampCaption(media.id, captionText)
            captionTargetMedia = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = OmoideWhite, contentColor = OmoideBlack),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { captionTargetMedia = null }) {
          Text("Cancel", color = OmoideTextSecondary)
        }
      },
    )
  }
}

@Composable
private fun MultiMonthOverviewList(
  sections: List<MonthOverviewSection>,
  today: LocalDate,
  onMonthHeaderClick: (YearMonth) -> Unit,
  onDayClick: (LocalDate) -> Unit,
  onDayLongPress: (LocalDate) -> Unit,
) {
  val context = LocalContext.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 106.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    items(sections, key = { it.yearMonth.toString() }, contentType = { "month_section" }) { section ->
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onMonthHeaderClick(section.yearMonth) },
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = section.yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
              color = OmoideWhite,
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(OmoideTileEmpty)
                .border(1.dp, OmoideDivider, CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
              Text(
                text = "${section.sortedPercent}% >",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = OmoideTextSecondary,
              )
            }
          }
          Icon(
            imageVector = Icons.Rounded.MoreHoriz,
            contentDescription = "Open month stamp board",
            tint = OmoideTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }

        val gridDates = remember(section.yearMonth) { buildMonthGridDates(section.yearMonth) }
        val rows = remember(gridDates) { gridDates.chunked(7) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          rows.forEach { week ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              week.forEach { date ->
                if (date == null) {
                  Spacer(Modifier.weight(1f))
                } else {
                  val cell = section.cells[date]
                  val hero = cell?.heroMedia
                  val isToday = date == today
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .aspectRatio(0.76f)
                      .clip(RoundedCornerShape(8.dp))
                      .background(OmoideTileEmpty)
                      .then(
                        if (isToday) Modifier.border(1.5.dp, OmoideWhite, RoundedCornerShape(8.dp))
                        else Modifier.border(0.75.dp, Color(0x14FFFFFF), RoundedCornerShape(8.dp)),
                      )
                      .combinedClickable(
                        onClick = { onDayClick(date) },
                        onLongClick = { onDayLongPress(date) },
                      ),
                  ) {
                    if (hero != null) {
                      AsyncImage(
                        model = ImageRequest.Builder(context)
                          .data(Uri.parse(hero.uri))
                          .size(150)
                          .build(),
                        contentDescription = "Day ${date.dayOfMonth}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    }
                    // Top-left crisp day numeral badge
                    Box(
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xB3000000))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                      Text(
                        text = date.dayOfMonth.toString(),
                        color = if (hero != null || isToday) OmoideWhite else OmoideTextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }

                    // Bottom-right monochrome checkmark when curated
                    if (hero != null && (cell.curatedCount > 0)) {
                      MonochromeCheckBadge(
                        checked = true,
                        size = 15.dp,
                        modifier = Modifier
                          .align(Alignment.BottomEnd)
                          .padding(3.dp),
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

@Composable
private fun CalendarDayTile(
  date: LocalDate,
  cell: DayCalendarUi?,
  isToday: Boolean,
  isSelected: Boolean,
  aspectRatio: Float,
  onTap: () -> Unit,
  onLongPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val hero = cell?.heroMedia

  Box(
    modifier = modifier
      .aspectRatio(aspectRatio)
      .clip(RoundedCornerShape(10.dp))
      .background(if (isSelected) OmoideSurfaceElevated else OmoideTileEmpty)
      .then(
        if (isSelected && hero == null) {
          Modifier.border(1.2.dp, OmoideWhite.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
        } else {
          Modifier
        },
      )
      .combinedClickable(
        onClick = onTap,
        onLongClick = onLongPress,
      ),
  ) {
    Text(
      text = date.dayOfMonth.toString(),
      color = if (isSelected || isToday) OmoideWhite else OmoideTextMuted,
      fontSize = 9.sp,
      fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 4.dp, bottom = 2.dp),
    )

    if (hero != null) {
      PostageStampFrame(
        date = date,
        isToday = isToday,
        isSelected = isSelected,
        mediaCount = cell.mediaCount,
        caption = hero.stampCaption,
        modifier = Modifier
          .fillMaxSize()
          .padding(start = 1.dp, end = 6.dp, top = 1.dp, bottom = 3.dp),
      ) {
        AsyncImage(
          model = ImageRequest.Builder(context)
            .data(Uri.parse(hero.uri))
            .size(160)
            .build(),
          contentDescription = hero.stampCaption ?: "Memory for ${date.dayOfMonth}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        if (cell.isLocked || hero.isLocked) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = 0.58f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = OmoideWhite, modifier = Modifier.size(14.dp))
          }
        } else if (hero.mediaType == MediaType.VIDEO) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Video",
            tint = OmoideWhite,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(2.dp)
              .size(12.dp),
          )
        }
      }
    } else {
      when (cell?.placeholderStyle ?: PlaceholderStyle.NONE) {
        PlaceholderStyle.CAMERA_PROMPT -> {
          CameraSmileGlyph(
            modifier = Modifier
              .align(Alignment.Center)
              .size(18.dp),
          )
        }
        PlaceholderStyle.STICKER_BANDAGE -> {
          BandageStickerGlyph(
            modifier = Modifier
              .align(Alignment.Center)
              .size(20.dp),
          )
        }
        PlaceholderStyle.NONE -> Unit
      }
      if (cell?.hasAudioOrNote == true) {
        Box(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(5.dp)
            .size(5.dp)
            .clip(CircleShape)
            .background(OmoideWhite),
        )
      }
    }
  }
}

@Composable
private fun CameraSmileGlyph(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val stroke = 1.6.dp.toPx()
    val color = Color(0xFF4C4C4C)
    drawRoundRect(
      color = color,
      topLeft = Offset(stroke, stroke),
      size = Size(size.width - stroke * 2, size.height - stroke * 2),
      cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
      style = Stroke(width = stroke),
    )
    drawCircle(color = color, radius = 1.3.dp.toPx(), center = Offset(size.width * 0.36f, size.height * 0.42f))
    drawCircle(color = color, radius = 1.3.dp.toPx(), center = Offset(size.width * 0.64f, size.height * 0.42f))
    drawArc(
      color = color,
      startAngle = 20f,
      sweepAngle = 140f,
      useCenter = false,
      topLeft = Offset(size.width * 0.32f, size.height * 0.45f),
      size = Size(size.width * 0.36f, size.height * 0.24f),
      style = Stroke(width = stroke),
    )
  }
}

@Composable
private fun BandageStickerGlyph(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.graphicsLayer { rotationZ = -38f }) {
    val w = size.width
    val h = size.height * 0.46f
    val top = (size.height - h) / 2f
    drawRoundRect(
      color = Color(0xFF4C4C4C),
      topLeft = Offset(0f, top),
      size = Size(w, h),
      cornerRadius = CornerRadius(h / 2f, h / 2f),
    )
    val dotColor = OmoideTileEmpty
    val r = 1.dp.toPx()
    drawCircle(dotColor, r, Offset(w * 0.42f, size.height * 0.42f))
    drawCircle(dotColor, r, Offset(w * 0.58f, size.height * 0.42f))
    drawCircle(dotColor, r, Offset(w * 0.42f, size.height * 0.58f))
    drawCircle(dotColor, r, Offset(w * 0.58f, size.height * 0.58f))
  }
}

@Composable
private fun CircularHeaderIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  inverted: Boolean = false,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(36.dp)
      .clip(CircleShape)
      .background(if (inverted) OmoideWhite else OmoideTileEmpty)
      .then(if (!inverted) Modifier.border(1.dp, OmoideDivider, CircleShape) else Modifier)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun MonthYearJumpDialog(
  currentMonth: YearMonth,
  onSelectMonth: (YearMonth) -> Unit,
  onJumpToday: () -> Unit,
  onDismiss: () -> Unit,
) {
  var year by remember { mutableStateOf(currentMonth.year) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = OmoideSurfaceDark,
    titleContentColor = OmoideTextPrimary,
    textContentColor = OmoideTextPrimary,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = { year-- }) {
          Icon(Icons.Rounded.KeyboardDoubleArrowLeft, contentDescription = "Previous year", tint = OmoideTextSecondary)
        }
        Text(year.toString(), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        IconButton(onClick = { year++ }) {
          Icon(Icons.Rounded.KeyboardDoubleArrowRight, contentDescription = "Next year", tint = OmoideTextSecondary)
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val months = (1..12).chunked(3)
        months.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            row.forEach { m ->
              val ym = YearMonth.of(year, m)
              val active = ym == currentMonth
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (active) OmoideWhite else OmoideTileEmpty)
                  .clickable { onSelectMonth(ym) }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                  color = if (active) OmoideBlack else OmoideWhite,
                  fontSize = 13.sp,
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onJumpToday) {
        Text("Today", color = OmoideWhite)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = OmoideTextSecondary)
      }
    },
  )
}
