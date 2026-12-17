package com.omoide.app.ui.museum

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.omoide.app.core.media.AudioPlaybackState
import com.omoide.app.core.media.OmoideAudioRecorder
import com.omoide.app.core.media.OmoidePlayerController
import com.omoide.app.core.media.RecordingState
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.DayCalendarUi
import com.omoide.app.data.model.DeviceAudioTrack
import com.omoide.app.data.model.HomeDashboardUi
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MonthOverviewSection
import com.omoide.app.data.model.MuseumPreferences
import com.omoide.app.data.model.ProfileStatsUi
import com.omoide.app.data.repository.OmoideRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class MuseumUiState(
  val currentMonth: YearMonth = YearMonth.now(),
  val overviewYear: Int = LocalDate.now().year,
  val selectedDate: LocalDate = LocalDate.now(),
  val today: LocalDate = LocalDate.now(),
  val monthCells: Map<LocalDate, DayCalendarUi> = emptyMap(),
  val multiMonthSections: List<MonthOverviewSection> = emptyList(),
  val selectedDayBoard: DayBoardAggregate? = null,
  val preferences: MuseumPreferences = MuseumPreferences(),
  val playback: AudioPlaybackState = AudioPlaybackState(),
  val recording: RecordingState = RecordingState(),
  val unlockedSessionIds: Set<String> = emptySet(),
  val hasGalleryPermission: Boolean = false,
  val isPartialGalleryAccess: Boolean = false,
  val hasAudioPermission: Boolean = false,
  val deviceAudioTracks: List<DeviceAudioTrack> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MuseumViewModel(
  private val repository: OmoideRepository,
  private val audioRecorder: OmoideAudioRecorder,
  private val playerController: OmoidePlayerController,
) : ViewModel() {

  private val currentMonth = MutableStateFlow(YearMonth.now())
  private val overviewYear = MutableStateFlow(LocalDate.now().year)
  private val selectedDate = MutableStateFlow(LocalDate.now())
  private val unlockedIds = MutableStateFlow<Set<String>>(emptySet())
  private val permissionVersion = MutableStateFlow(0)
  private val deviceTracks = MutableStateFlow<List<DeviceAudioTrack>>(emptyList())

  val homeDashboard: StateFlow<HomeDashboardUi> = repository.observeHomeDashboard()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = HomeDashboardUi(),
    )

  val profileStats: StateFlow<ProfileStatsUi> = repository.observeProfileStats()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ProfileStatsUi(),
    )

  private val monthCellsFlow = currentMonth.flatMapLatest { ym ->
    repository.observeMonthCells(ym)
  }

  private val multiMonthFlow = overviewYear.flatMapLatest { year ->
    repository.observeMultiMonthOverview(year)
  }

  private val dayBoardFlow = selectedDate.flatMapLatest { date ->
    viewModelScope.launch { repository.enrichLocationForDate(date) }
    repository.observeDayBoard(date)
  }

  private val coreDataFlow = combine(
    currentMonth,
    selectedDate,
    monthCellsFlow,
    dayBoardFlow,
    repository.preferences,
  ) { month, date, cells, board, prefs ->
    CoreMuseumSlice(month, date, cells, board, prefs)
  }

  private val overviewSliceFlow = combine(
    overviewYear,
    multiMonthFlow,
  ) { year, sections ->
    year to sections
  }

  private val auxFlow = combine(
    unlockedIds,
    permissionVersion,
    deviceTracks,
    overviewSliceFlow,
  ) { unlocked, _, tracks, (year, sections) ->
    AuxSlice(unlocked, tracks, year, sections)
  }

  val uiState: StateFlow<MuseumUiState> = combine(
    coreDataFlow,
    playerController.state,
    audioRecorder.state,
    auxFlow,
  ) { core, playback, recording, aux ->
    MuseumUiState(
      currentMonth = core.month,
      overviewYear = aux.overviewYear,
      selectedDate = core.date,
      today = LocalDate.now(),
      monthCells = core.cells,
      multiMonthSections = aux.sections,
      selectedDayBoard = core.board,
      preferences = core.prefs,
      playback = playback,
      recording = recording,
      unlockedSessionIds = aux.unlocked,
      hasGalleryPermission = repository.hasGalleryPermission(),
      isPartialGalleryAccess = repository.isPartialGalleryAccessOnly(),
      hasAudioPermission = repository.hasAudioPermission(),
      deviceAudioTracks = aux.tracks,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = MuseumUiState(
      hasGalleryPermission = repository.hasGalleryPermission(),
      isPartialGalleryAccess = repository.isPartialGalleryAccessOnly(),
      hasAudioPermission = repository.hasAudioPermission(),
    ),
  )

  fun onPermissionUpdated() {
    permissionVersion.value++
    viewModelScope.launch {
      repository.syncDeviceGallery()
      deviceTracks.value = repository.queryDeviceAudioTracks()
    }
  }

  fun loadDeviceAudioTracks() {
    viewModelScope.launch {
      deviceTracks.value = repository.queryDeviceAudioTracks()
    }
  }

  fun selectDate(date: LocalDate) {
    selectedDate.value = date
    val ym = YearMonth.from(date)
    if (currentMonth.value != ym) {
      currentMonth.value = ym
    }
  }

  fun stepMonth(deltaMonths: Long) {
    val next = currentMonth.value.plusMonths(deltaMonths)
    currentMonth.value = next
    val curDay = selectedDate.value.dayOfMonth.coerceAtMost(next.lengthOfMonth())
    selectedDate.value = next.atDay(curDay)
  }

  fun stepOverviewYear(deltaYears: Int) {
    overviewYear.value = (overviewYear.value + deltaYears).coerceIn(1990, LocalDate.now().year + 1)
  }

  fun jumpToMonth(yearMonth: YearMonth) {
    currentMonth.value = yearMonth
    val today = LocalDate.now()
    selectedDate.value = if (YearMonth.from(today) == yearMonth) today else yearMonth.atDay(1)
  }

  fun jumpToToday() {
    val today = LocalDate.now()
    currentMonth.value = YearMonth.from(today)
    overviewYear.value = today.year
    selectedDate.value = today
  }

  fun toggleMultiMonthMode() {
    val next = !uiState.value.preferences.multiMonthCalendarMode
    viewModelScope.launch { repository.setMultiMonthCalendarMode(next) }
  }

  fun setMultiMonthMode(enabled: Boolean) {
    viewModelScope.launch { repository.setMultiMonthCalendarMode(enabled) }
  }

  fun toggleBoardGridMode() {
    val next = !uiState.value.preferences.boardGridMode
    viewModelScope.launch { repository.setBoardGridMode(next) }
  }

  fun addPickedMedia(uris: List<Uri>, caption: String? = null) {
    val date = selectedDate.value
    viewModelScope.launch {
      repository.addMediaUrisToDay(date = date, uris = uris, caption = caption, setAsHero = true)
    }
  }

  fun setHeroStamp(date: LocalDate, mediaId: String) {
    viewModelScope.launch { repository.setHeroStamp(date, mediaId) }
  }

  fun updateStampCaption(mediaId: String, caption: String?) {
    viewModelScope.launch { repository.updateStampCaption(mediaId, caption) }
  }

  fun updateDayMetadata(date: LocalDate, mood: String?, location: String?) {
    viewModelScope.launch { repository.updateDayMetadata(date, mood, location) }
  }

  fun cycleEmptyPlaceholder(date: LocalDate) {
    viewModelScope.launch { repository.cycleEmptyPlaceholder(date) }
  }

  fun toggleDayLock(date: LocalDate) {
    viewModelScope.launch { repository.toggleDayLock(date) }
  }

  fun unlockIdForSession(id: String) {
    unlockedIds.value = unlockedIds.value + id
  }

  fun toggleAudioMemoPlay(memo: AudioMemo) {
    playerController.togglePlay(memo.id, memo.filePath, memo.durationMs)
  }

  fun toggleSoundtrackPlay() {
    val track = uiState.value.selectedDayBoard?.soundtrack ?: return
    playerController.togglePlay(track.id, track.sourceUri, track.durationMs)
  }

  fun seekAudio(id: String, fraction: Float) {
    playerController.seekToFraction(id, fraction)
  }

  fun startRecording(): Boolean = audioRecorder.start(viewModelScope)

  fun finishAndSaveRecording(title: String, isLocked: Boolean) {
    val result = audioRecorder.stopAndFinish() ?: return
    val date = selectedDate.value
    viewModelScope.launch {
      repository.saveAudioMemo(
        date = date,
        title = title,
        filePath = result.filePath,
        durationMs = result.durationMs,
        amplitudes = result.amplitudes,
        isLocked = isLocked,
      )
    }
  }

  fun cancelRecording() {
    audioRecorder.cancel()
  }

  fun toggleAudioMemoLock(memoId: String) {
    viewModelScope.launch { repository.toggleAudioMemoLock(memoId) }
  }

  fun deleteAudioMemo(memoId: String) {
    if (uiState.value.playback.activeId == memoId) {
      playerController.stop()
    }
    viewModelScope.launch { repository.deleteAudioMemo(memoId) }
  }

  fun saveSoundtrack(title: String, artist: String, sourceUri: String, externalLink: String?, durationMs: Long) {
    val date = selectedDate.value
    viewModelScope.launch {
      repository.saveSoundtrack(
        date = date,
        title = title,
        artist = artist,
        sourceUri = sourceUri,
        externalLink = externalLink,
        durationMs = durationMs,
      )
    }
  }

  fun saveNote(noteId: String?, bodyText: String) {
    val date = selectedDate.value
    viewModelScope.launch { repository.saveNote(date, noteId, bodyText) }
  }

  fun deleteNote(noteId: String) {
    viewModelScope.launch { repository.deleteNote(noteId) }
  }

  fun restoreFromTrashQueue(media: MediaItem) {
    viewModelScope.launch {
      repository.setMediaTriage(media.id, com.omoide.app.data.model.TriageState.KEPT)
    }
  }

  fun commitTrashDeletion(items: List<MediaItem>) {
    viewModelScope.launch {
      repository.commitTrashDeletion(items)
    }
  }

  class Factory(
    private val repository: OmoideRepository,
    private val audioRecorder: OmoideAudioRecorder,
    private val playerController: OmoidePlayerController,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      MuseumViewModel(repository, audioRecorder, playerController) as T
  }
}

private data class CoreMuseumSlice(
  val month: YearMonth,
  val date: LocalDate,
  val cells: Map<LocalDate, DayCalendarUi>,
  val board: DayBoardAggregate,
  val prefs: MuseumPreferences,
)

private data class AuxSlice(
  val unlocked: Set<String>,
  val tracks: List<DeviceAudioTrack>,
  val overviewYear: Int,
  val sections: List<MonthOverviewSection>,
)
