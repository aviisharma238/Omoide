package com.omoide.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayEntry
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.PlaceholderStyle
import com.omoide.app.data.model.Soundtrack
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Entity(tableName = "day_entries")
data class DayEntryEntity(
  @PrimaryKey val dateIso: String,
  val moodHeadline: String? = null,
  val locationName: String? = null,
  val heroMediaId: String? = null,
  val placeholderStyle: String = PlaceholderStyle.NONE.name,
  val isLocked: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "media_items",
  indices = [Index("dateIso"), Index("takenAtMillis")],
)
data class MediaItemEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val uri: String,
  val mediaType: String = MediaType.PHOTO.name,
  val stampCaption: String? = null,
  val sortOrder: Int = 0,
  val isCurated: Boolean = false,
  val isLocked: Boolean = false,
  val takenAtMillis: Long,
  val albumName: String? = null,
  val locationName: String? = null,
  val width: Int = 0,
  val height: Int = 0,
  val durationMs: Long = 0L,
  val isDemoSample: Boolean = false,
)

@Entity(
  tableName = "audio_memos",
  indices = [Index("dateIso")],
)
data class AudioMemoEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val title: String,
  val filePath: String,
  val durationMs: Long,
  val amplitudesJson: String,
  val isLocked: Boolean = false,
  val createdAtMillis: Long,
)

@Entity(
  tableName = "soundtracks",
  indices = [Index("dateIso")],
)
data class SoundtrackEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val title: String,
  val artist: String,
  val sourceUri: String,
  val externalLink: String? = null,
  val amplitudesJson: String,
  val durationMs: Long,
)

@Entity(
  tableName = "notes",
  indices = [Index("dateIso")],
)
data class NoteEntryEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val bodyText: String,
  val doodleJson: String? = null,
  val updatedAtMillis: Long,
)

@Fts4
@Entity(tableName = "memory_search_fts")
data class MemorySearchFtsEntity(
  @PrimaryKey
  @ColumnInfo(name = "rowid")
  val rowId: Int = 0,
  val entryId: String,
  val entryType: String,
  val dateIso: String,
  val title: String,
  val subtitle: String,
  val searchableText: String,
  val thumbnailUri: String?,
  val isLocked: Boolean,
)

private val json = Json { ignoreUnknownKeys = true }

fun DayEntryEntity.toDomain(): DayEntry = DayEntry(
  date = LocalDate.parse(dateIso),
  moodHeadline = moodHeadline,
  locationName = locationName,
  heroMediaId = heroMediaId,
  placeholderStyle = runCatching { PlaceholderStyle.valueOf(placeholderStyle) }
    .getOrDefault(PlaceholderStyle.NONE),
  isLocked = isLocked,
  updatedAtMillis = updatedAtMillis,
)

fun DayEntry.toEntity(): DayEntryEntity = DayEntryEntity(
  dateIso = date.toString(),
  moodHeadline = moodHeadline,
  locationName = locationName,
  heroMediaId = heroMediaId,
  placeholderStyle = placeholderStyle.name,
  isLocked = isLocked,
  updatedAtMillis = updatedAtMillis,
)

fun MediaItemEntity.toDomain(): MediaItem = MediaItem(
  id = id,
  date = LocalDate.parse(dateIso),
  uri = uri,
  mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.PHOTO),
  stampCaption = stampCaption,
  sortOrder = sortOrder,
  isCurated = isCurated,
  isLocked = isLocked,
  takenAtMillis = takenAtMillis,
  albumName = albumName,
  locationName = locationName,
  width = width,
  height = height,
  durationMs = durationMs,
  isDemoSample = isDemoSample,
)

fun MediaItem.toEntity(): MediaItemEntity = MediaItemEntity(
  id = id,
  dateIso = date.toString(),
  uri = uri,
  mediaType = mediaType.name,
  stampCaption = stampCaption,
  sortOrder = sortOrder,
  isCurated = isCurated,
  isLocked = isLocked,
  takenAtMillis = takenAtMillis,
  albumName = albumName,
  locationName = locationName,
  width = width,
  height = height,
  durationMs = durationMs,
  isDemoSample = isDemoSample,
)

fun AudioMemoEntity.toDomain(): AudioMemo = AudioMemo(
  id = id,
  date = LocalDate.parse(dateIso),
  title = title,
  filePath = filePath,
  durationMs = durationMs,
  amplitudes = decodeAmplitudes(amplitudesJson),
  isLocked = isLocked,
  createdAtMillis = createdAtMillis,
)

fun AudioMemo.toEntity(): AudioMemoEntity = AudioMemoEntity(
  id = id,
  dateIso = date.toString(),
  title = title,
  filePath = filePath,
  durationMs = durationMs,
  amplitudesJson = encodeAmplitudes(amplitudes),
  isLocked = isLocked,
  createdAtMillis = createdAtMillis,
)

fun SoundtrackEntity.toDomain(): Soundtrack = Soundtrack(
  id = id,
  date = LocalDate.parse(dateIso),
  title = title,
  artist = artist,
  sourceUri = sourceUri,
  externalLink = externalLink,
  amplitudes = decodeAmplitudes(amplitudesJson),
  durationMs = durationMs,
)

fun Soundtrack.toEntity(): SoundtrackEntity = SoundtrackEntity(
  id = id,
  dateIso = date.toString(),
  title = title,
  artist = artist,
  sourceUri = sourceUri,
  externalLink = externalLink,
  amplitudesJson = encodeAmplitudes(amplitudes),
  durationMs = durationMs,
)

fun NoteEntryEntity.toDomain(): NoteEntry = NoteEntry(
  id = id,
  date = LocalDate.parse(dateIso),
  bodyText = bodyText,
  doodleJson = doodleJson,
  updatedAtMillis = updatedAtMillis,
)

fun NoteEntry.toEntity(): NoteEntryEntity = NoteEntryEntity(
  id = id,
  dateIso = date.toString(),
  bodyText = bodyText,
  doodleJson = doodleJson,
  updatedAtMillis = updatedAtMillis,
)

fun encodeAmplitudes(values: List<Float>): String = json.encodeToString(values)

fun decodeAmplitudes(raw: String): List<Float> =
  runCatching { json.decodeFromString<List<Float>>(raw) }.getOrDefault(emptyList())
