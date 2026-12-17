package com.omoide.app.data.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth

enum class MediaType {
  PHOTO,
  VIDEO,
}

enum class TriageState {
  UNREVIEWED,
  KEPT,
  TRASH_QUEUED,
}

enum class PlaceholderStyle {
  NONE,
  CAMERA_PROMPT,
  STICKER_BANDAGE,
}

enum class SearchFilter {
  ALL,
  PHOTOS,
  VIDEOS,
  AUDIO,
  SOUNDTRACKS,
  NOTES,
  LOCKED,
}

@Immutable
data class DayEntry(
  val date: LocalDate,
  val moodHeadline: String? = null,
  val locationName: String? = null,
  val heroMediaId: String? = null,
  val placeholderStyle: PlaceholderStyle = PlaceholderStyle.NONE,
  val isLocked: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class MediaItem(
  val id: String,
  val date: LocalDate,
  val uri: String,
  val mediaType: MediaType = MediaType.PHOTO,
  val stampCaption: String? = null,
  val sortOrder: Int = 0,
  val isCurated: Boolean = false,
  val isLocked: Boolean = false,
  val takenAtMillis: Long = System.currentTimeMillis(),
  val albumName: String? = null,
  val locationName: String? = null,
  val width: Int = 0,
  val height: Int = 0,
  val durationMs: Long = 0L,
  val fileSizeBytes: Long = 0L,
  val triageState: TriageState = TriageState.UNREVIEWED,
  val reviewedAtMillis: Long? = null,
)

@Immutable
data class AudioMemo(
  val id: String,
  val date: LocalDate,
  val title: String,
  val filePath: String,
  val durationMs: Long,
  val amplitudes: List<Float>,
  val isLocked: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class Soundtrack(
  val id: String,
  val date: LocalDate,
  val title: String,
  val artist: String,
  val sourceUri: String,
  val externalLink: String? = null,
  val amplitudes: List<Float>,
  val durationMs: Long,
)

@Immutable
data class NoteEntry(
  val id: String,
  val date: LocalDate,
  val bodyText: String,
  val doodleJson: String? = null,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class DayBoardAggregate(
  val date: LocalDate,
  val dayEntry: DayEntry,
  val curatedMedia: List<MediaItem>,
  val deviceMedia: List<MediaItem>,
  val audioMemos: List<AudioMemo>,
  val soundtrack: Soundtrack?,
  val notes: List<NoteEntry>,
) {
  val allMedia: List<MediaItem>
    get() = (curatedMedia + deviceMedia).distinctBy { it.id }

  val heroMedia: MediaItem?
    get() = allMedia.firstOrNull { it.id == dayEntry.heroMediaId }
      ?: curatedMedia.firstOrNull()
      ?: deviceMedia.firstOrNull()
}

@Immutable
data class DayCalendarUi(
  val date: LocalDate,
  val heroMedia: MediaItem?,
  val mediaCount: Int,
  val curatedCount: Int,
  val hasAudioOrNote: Boolean,
  val placeholderStyle: PlaceholderStyle,
  val isLocked: Boolean,
)

@Immutable
data class MonthOverviewSection(
  val yearMonth: YearMonth,
  val sortedPercent: Int,
  val cells: Map<LocalDate, DayCalendarUi>,
)

@Immutable
data class HomeDashboardUi(
  val streakDays: Int = 0,
  val onThisDayMedia: List<MediaItem> = emptyList(),
  val onThisDaySortedPercent: Int = 0,
  val unreviewedMedia: List<MediaItem> = emptyList(),
  val todayMedia: List<MediaItem> = emptyList(),
  val yesterdayMedia: List<MediaItem> = emptyList(),
  val last7DaysMedia: List<MediaItem> = emptyList(),
  val screenshotsMedia: List<MediaItem> = emptyList(),
  val videosMedia: List<MediaItem> = emptyList(),
  val voiceMemosCount: Int = 0,
  val lockedCount: Int = 0,
)

@Immutable
data class ProfileStatsUi(
  val streakDays: Int = 0,
  val sortedPercent: Int = 0,
  val savedBytes: Long = 0L,
  val trashQueueCount: Int = 0,
  val trashQueueBytes: Long = 0L,
  val trashQueueItems: List<MediaItem> = emptyList(),
  val activeDates: Set<LocalDate> = emptySet(),
)

@Immutable
data class GalleryAlbum(
  val name: String,
  val coverUri: String,
  val count: Int,
)

@Immutable
data class DeviceAudioTrack(
  val id: String,
  val title: String,
  val artist: String,
  val contentUri: String,
  val durationMs: Long,
)

@Immutable
data class SearchResultItem(
  val id: String,
  val type: SearchResultType,
  val date: LocalDate,
  val title: String,
  val subtitle: String,
  val thumbnailUri: String? = null,
  val isLocked: Boolean = false,
)

enum class SearchResultType {
  PHOTO,
  DAY_STORY,
  AUDIO_MEMO,
  SOUNDTRACK,
  NOTE,
}

@Immutable
data class MuseumPreferences(
  val museumTitle: String = "YOUR MUSEUM",
  val autoPopulateFromGallery: Boolean = true,
  val boardGridMode: Boolean = false,
  val multiMonthCalendarMode: Boolean = true,
  val biometricLockEnabled: Boolean = true,
  val freedBytesTotal: Long = 0L,
)
