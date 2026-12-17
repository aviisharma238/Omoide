package com.omoide.app.data.repository

import android.content.Context
import android.net.Uri
import com.omoide.app.data.local.AudioMemoEntity
import com.omoide.app.data.local.DayEntryEntity
import com.omoide.app.data.local.MediaItemEntity
import com.omoide.app.data.local.MemorySearchFtsEntity
import com.omoide.app.data.local.NoteEntryEntity
import com.omoide.app.data.local.OmoideDao
import com.omoide.app.data.local.SoundtrackEntity
import com.omoide.app.data.local.encodeAmplitudes
import com.omoide.app.data.local.toDomain
import com.omoide.app.data.media.DeviceGalleryScanner
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.DayCalendarUi
import com.omoide.app.data.model.DayEntry
import com.omoide.app.data.model.DeviceAudioTrack
import com.omoide.app.data.model.GalleryAlbum
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.MuseumPreferences
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.PlaceholderStyle
import com.omoide.app.data.model.SearchFilter
import com.omoide.app.data.model.SearchResultItem
import com.omoide.app.data.model.SearchResultType
import com.omoide.app.data.model.Soundtrack
import com.omoide.app.data.prefs.MuseumPreferencesStore
import com.omoide.app.data.seed.SampleMuseumSeeder
import com.omoide.app.ui.components.defaultWaveform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

class OmoideRepository(
  private val context: Context,
  private val dao: OmoideDao,
  private val scanner: DeviceGalleryScanner,
  private val prefsStore: MuseumPreferencesStore,
) {

  val preferences: Flow<MuseumPreferences> = prefsStore.preferences

  suspend fun ensureInitialized() {
    val currentPrefs = prefsStore.preferences.first()
    if (!currentPrefs.hasSeededDemo) {
      SampleMuseumSeeder.seedInitialMuseum(context, dao)
      prefsStore.markDemoSeeded(true)
      rebuildSearchIndex()
    }
    if (scanner.hasAnyMediaReadPermission()) {
      syncDeviceGallery()
    }
  }

  suspend fun syncDeviceGallery(): Int = withContext(Dispatchers.IO) {
    val scanned = scanner.scanDeviceVisualMedia()
    if (scanned.isEmpty()) return@withContext 0

    val existingById = dao.getAllMedia().associateBy { it.id }
    val entitiesToUpsert = scanned.map { item ->
      val prev = existingById[item.id]
      MediaItemEntity(
        id = item.id,
        dateIso = item.date.toString(),
        uri = item.uri,
        mediaType = item.mediaType.name,
        stampCaption = prev?.stampCaption ?: item.stampCaption,
        sortOrder = prev?.sortOrder ?: item.sortOrder,
        isCurated = prev?.isCurated ?: false,
        isLocked = prev?.isLocked ?: false,
        takenAtMillis = item.takenAtMillis,
        albumName = item.albumName,
        locationName = prev?.locationName ?: item.locationName,
        width = item.width,
        height = item.height,
        durationMs = item.durationMs,
        isDemoSample = false,
      )
    }
    dao.upsertMediaItems(entitiesToUpsert)

    // Auto-fill location on days that don't yet have a manual location
    entitiesToUpsert
      .filter { !it.locationName.isNullOrBlank() }
      .groupBy { it.dateIso }
      .forEach { (dateIso, items) ->
        val existingDay = dao.getDayEntry(dateIso)
        if (existingDay == null || existingDay.locationName.isNullOrBlank()) {
          val city = items.firstNotNullOfOrNull { it.locationName }
          if (!city.isNullOrBlank()) {
            dao.upsertDayEntry(
              (existingDay ?: DayEntryEntity(dateIso = dateIso)).copy(locationName = city),
            )
          }
        }
      }

    rebuildSearchIndex()
    entitiesToUpsert.size
  }

  fun observeMonthCells(yearMonth: YearMonth): Flow<Map<LocalDate, DayCalendarUi>> {
    val startIso = yearMonth.atDay(1).toString()
    val endIso = yearMonth.atEndOfMonth().toString()

    val roomFlow = combine(
      dao.observeDayEntriesInRange(startIso, endIso),
      dao.observeMediaInRange(startIso, endIso),
      dao.observeAudioInRange(startIso, endIso),
      dao.observeSoundtracksInRange(startIso, endIso),
      dao.observeNotesInRange(startIso, endIso),
    ) { dayList, mediaList, audioList, soundList, noteList ->
      MonthRawData(dayList, mediaList, audioList, soundList, noteList)
    }

    return combine(roomFlow, prefsStore.preferences) { raw, prefs ->
      val dayEntries = raw.dayList.associateBy { LocalDate.parse(it.dateIso) }
      val mediaByDate = raw.mediaList.map { it.toDomain() }.groupBy { it.date }
      val audioDates = raw.audioList.map { LocalDate.parse(it.dateIso) }.toSet()
      val soundDates = raw.soundList.map { LocalDate.parse(it.dateIso) }.toSet()
      val noteDates = raw.noteList.map { LocalDate.parse(it.dateIso) }.toSet()

      val map = mutableMapOf<LocalDate, DayCalendarUi>()
      for (day in 1..yearMonth.lengthOfMonth()) {
        val date = yearMonth.atDay(day)
        val entry = dayEntries[date]?.toDomain()
        val allMedia = mediaByDate[date].orEmpty()
        val curated = allMedia.filter { it.isCurated }
        val visibleMedia = if (prefs.autoPopulateFromGallery) allMedia else curated

        val hero = visibleMedia.firstOrNull { it.id == entry?.heroMediaId }
          ?: curated.firstOrNull()
          ?: visibleMedia.firstOrNull()

        val hasUncuratedWaiting = !prefs.autoPopulateFromGallery && curated.isEmpty() && allMedia.isNotEmpty()
        val placeholder = when {
          hero != null -> PlaceholderStyle.NONE
          hasUncuratedWaiting -> PlaceholderStyle.CAMERA_PROMPT
          else -> entry?.placeholderStyle ?: PlaceholderStyle.NONE
        }

        map[date] = DayCalendarUi(
          date = date,
          heroMedia = hero,
          mediaCount = visibleMedia.size,
          hasAudioOrNote = date in audioDates || date in soundDates || date in noteDates,
          placeholderStyle = placeholder,
          isLocked = entry?.isLocked ?: false,
        )
      }
      map
    }
  }

  fun observeDayBoard(date: LocalDate): Flow<DayBoardAggregate> {
    val iso = date.toString()
    return combine(
      dao.observeDayEntry(iso),
      dao.observeMediaForDate(iso),
      dao.observeAudioForDate(iso),
      dao.observeSoundtrackForDate(iso),
      dao.observeNotesForDate(iso),
    ) { dayEntity, mediaEntities, audioEntities, soundtrackEntity, noteEntities ->
      val media = mediaEntities.map { it.toDomain() }
      val curated = media.filter { it.isCurated }
      val device = media.filter { !it.isCurated }
      DayBoardAggregate(
        date = date,
        dayEntry = dayEntity?.toDomain() ?: DayEntry(date = date),
        curatedMedia = curated,
        deviceMedia = device,
        audioMemos = audioEntities.map { it.toDomain() },
        soundtrack = soundtrackEntity?.toDomain(),
        notes = noteEntities.map { it.toDomain() },
      )
    }
  }

  fun observeAllGalleryMedia(): Flow<List<MediaItem>> =
    dao.observeAllMedia().map { list -> list.map { it.toDomain() } }

  fun observeAlbums(): Flow<List<GalleryAlbum>> =
    observeAllGalleryMedia().map { items ->
      items.groupBy { it.albumName ?: "Omoide Museum" }
        .map { (album, list) ->
          GalleryAlbum(
            name = album,
            coverUri = list.first().uri,
            count = list.size,
          )
        }
        .sortedByDescending { it.count }
    }

  suspend fun getMediaById(id: String): MediaItem? = dao.getMediaById(id)?.toDomain()

  fun searchMemories(query: String, filter: SearchFilter): Flow<List<SearchResultItem>> {
    val ftsQuery = buildFtsPrefixQuery(query)
    val baseFlow = if (ftsQuery.isBlank()) {
      dao.observeRecentSearchEntries()
    } else {
      dao.searchFts(ftsQuery)
    }

    return baseFlow.map { rows ->
      rows.mapNotNull { row ->
        val type = runCatching { SearchResultType.valueOf(row.entryType) }.getOrNull()
          ?: return@mapNotNull null
        val include = when (filter) {
          SearchFilter.ALL -> true
          SearchFilter.PHOTOS -> type == SearchResultType.PHOTO
          SearchFilter.VIDEOS -> type == SearchResultType.PHOTO && row.subtitle.contains("video", ignoreCase = true)
          SearchFilter.AUDIO -> type == SearchResultType.AUDIO_MEMO
          SearchFilter.SOUNDTRACKS -> type == SearchResultType.SOUNDTRACK
          SearchFilter.NOTES -> type == SearchResultType.NOTE || type == SearchResultType.DAY_STORY
          SearchFilter.LOCKED -> row.isLocked
        }
        if (!include) null
        else SearchResultItem(
          id = row.entryId,
          type = type,
          date = LocalDate.parse(row.dateIso),
          title = row.title,
          subtitle = row.subtitle,
          thumbnailUri = row.thumbnailUri,
          isLocked = row.isLocked,
        )
      }
    }
  }

  suspend fun addMediaUrisToDay(
    date: LocalDate,
    uris: List<Uri>,
    caption: String? = null,
    setAsHero: Boolean = true,
  ) {
    if (uris.isEmpty()) return
    val now = System.currentTimeMillis()
    val existing = dao.observeMediaForDate(date.toString()).first()
    val startOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
    var firstId: String? = null

    val newEntities = uris.mapIndexed { idx, uri ->
      val id = "curated_${UUID.randomUUID()}"
      if (idx == 0) firstId = id
      val city = scanner.resolveCityForPhoto(uri)
      MediaItemEntity(
        id = id,
        dateIso = date.toString(),
        uri = uri.toString(),
        mediaType = MediaType.PHOTO.name,
        stampCaption = if (idx == 0) caption?.takeIf { it.isNotBlank() } else null,
        sortOrder = startOrder + idx,
        isCurated = true,
        isLocked = false,
        takenAtMillis = now + idx,
        albumName = "Omoide Museum",
        locationName = city,
        isDemoSample = false,
      )
    }
    dao.upsertMediaItems(newEntities)

    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    val updatedHero = if (setAsHero || day.heroMediaId == null) firstId else day.heroMediaId
    val resolvedLocation = day.locationName ?: newEntities.firstNotNullOfOrNull { it.locationName }
    dao.upsertDayEntry(
      day.copy(
        heroMediaId = updatedHero,
        locationName = resolvedLocation,
        placeholderStyle = PlaceholderStyle.NONE.name,
        updatedAtMillis = now,
      ),
    )
    rebuildSearchIndex()
  }

  suspend fun setHeroStamp(date: LocalDate, mediaId: String) {
    val item = dao.getMediaById(mediaId) ?: return
    dao.upsertMediaItem(item.copy(dateIso = date.toString(), isCurated = true))
    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    dao.upsertDayEntry(
      day.copy(
        heroMediaId = mediaId,
        placeholderStyle = PlaceholderStyle.NONE.name,
        updatedAtMillis = System.currentTimeMillis(),
      ),
    )
    rebuildSearchIndex()
  }

  suspend fun updateStampCaption(mediaId: String, caption: String?) {
    val item = dao.getMediaById(mediaId) ?: return
    dao.upsertMediaItem(item.copy(stampCaption = caption?.trim()?.ifBlank { null }, isCurated = true))
    rebuildSearchIndex()
  }

  suspend fun toggleMediaLock(mediaId: String) {
    val item = dao.getMediaById(mediaId) ?: return
    dao.upsertMediaItem(item.copy(isLocked = !item.isLocked))
    rebuildSearchIndex()
  }

  suspend fun updateDayMetadata(date: LocalDate, moodHeadline: String?, locationName: String?) {
    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    dao.upsertDayEntry(
      day.copy(
        moodHeadline = moodHeadline?.trim()?.ifBlank { null },
        locationName = locationName?.trim()?.ifBlank { null },
        updatedAtMillis = System.currentTimeMillis(),
      ),
    )
    rebuildSearchIndex()
  }

  suspend fun cycleEmptyPlaceholder(date: LocalDate) {
    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    val next = when (runCatching { PlaceholderStyle.valueOf(day.placeholderStyle) }.getOrDefault(PlaceholderStyle.NONE)) {
      PlaceholderStyle.NONE -> PlaceholderStyle.CAMERA_PROMPT
      PlaceholderStyle.CAMERA_PROMPT -> PlaceholderStyle.STICKER_BANDAGE
      PlaceholderStyle.STICKER_BANDAGE -> PlaceholderStyle.NONE
    }
    dao.upsertDayEntry(day.copy(placeholderStyle = next.name, updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun toggleDayLock(date: LocalDate) {
    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    dao.upsertDayEntry(day.copy(isLocked = !day.isLocked, updatedAtMillis = System.currentTimeMillis()))
    rebuildSearchIndex()
  }

  suspend fun saveAudioMemo(
    date: LocalDate,
    title: String,
    filePath: String,
    durationMs: Long,
    amplitudes: List<Float>,
    isLocked: Boolean,
  ) {
    dao.upsertAudioMemo(
      AudioMemoEntity(
        id = "audio_${UUID.randomUUID()}",
        dateIso = date.toString(),
        title = title.trim().ifBlank { "Voice Note" },
        filePath = filePath,
        durationMs = durationMs.coerceAtLeast(1000L),
        amplitudesJson = encodeAmplitudes(amplitudes.ifEmpty { defaultWaveform() }),
        isLocked = isLocked,
        createdAtMillis = System.currentTimeMillis(),
      ),
    )
    rebuildSearchIndex()
  }

  suspend fun toggleAudioMemoLock(memoId: String) {
    val memo = dao.getAudioById(memoId) ?: return
    dao.upsertAudioMemo(memo.copy(isLocked = !memo.isLocked))
    rebuildSearchIndex()
  }

  suspend fun saveSoundtrack(
    date: LocalDate,
    title: String,
    artist: String,
    sourceUri: String,
    externalLink: String?,
    durationMs: Long,
    amplitudes: List<Float> = defaultWaveform(seed = title.hashCode()),
  ) {
    dao.deleteSoundtrackForDate(date.toString())
    dao.upsertSoundtrack(
      SoundtrackEntity(
        id = "sound_${UUID.randomUUID()}",
        dateIso = date.toString(),
        title = title.trim().uppercase(Locale.getDefault()).ifBlank { "UNTITLED TRACK" },
        artist = artist.trim().uppercase(Locale.getDefault()).ifBlank { "UNKNOWN ARTIST" },
        sourceUri = sourceUri,
        externalLink = externalLink?.trim()?.ifBlank { null },
        amplitudesJson = encodeAmplitudes(amplitudes),
        durationMs = durationMs.coerceAtLeast(1000L),
      ),
    )
    rebuildSearchIndex()
  }

  suspend fun saveNote(date: LocalDate, noteId: String?, bodyText: String, doodleJson: String? = null) {
    val trimmed = bodyText.trim()
    if (trimmed.isBlank() && doodleJson.isNullOrBlank()) {
      if (noteId != null) dao.deleteNoteById(noteId)
    } else {
      dao.upsertNote(
        NoteEntryEntity(
          id = noteId ?: "note_${UUID.randomUUID()}",
          dateIso = date.toString(),
          bodyText = trimmed,
          doodleJson = doodleJson,
          updatedAtMillis = System.currentTimeMillis(),
        ),
      )
    }
    rebuildSearchIndex()
  }

  suspend fun deleteMediaItem(mediaId: String) {
    dao.deleteMediaById(mediaId)
    rebuildSearchIndex()
  }

  suspend fun deleteAudioMemo(memoId: String) {
    val memo = dao.getAudioById(memoId)
    if (memo != null && !memo.filePath.startsWith("demo://")) {
      runCatching { File(memo.filePath).delete() }
    }
    dao.deleteAudioMemoById(memoId)
    rebuildSearchIndex()
  }

  suspend fun deleteNote(noteId: String) {
    dao.deleteNoteById(noteId)
    rebuildSearchIndex()
  }

  suspend fun queryDeviceAudioTracks(): List<DeviceAudioTrack> = scanner.queryDeviceAudioTracks()

  fun hasGalleryPermission(): Boolean = scanner.hasAnyMediaReadPermission()
  fun isPartialGalleryAccessOnly(): Boolean = scanner.isPartialMediaAccessOnly()
  fun hasAudioPermission(): Boolean = scanner.hasAudioReadPermission()

  suspend fun setMuseumTitle(title: String) = prefsStore.setMuseumTitle(title)
  suspend fun setAutoPopulateFromGallery(enabled: Boolean) = prefsStore.setAutoPopulateFromGallery(enabled)
  suspend fun setBoardGridMode(gridMode: Boolean) = prefsStore.setBoardGridMode(gridMode)
  suspend fun setBiometricLockEnabled(enabled: Boolean) = prefsStore.setBiometricLockEnabled(enabled)

  suspend fun clearDemoMemories() {
    dao.deleteDemoMedia()
    dao.deleteAudioMemoById("demo_voice_today")
    dao.deleteSoundtrackForDate(LocalDate.now().toString())
    dao.deleteNoteById("demo_note_today")
    rebuildSearchIndex()
  }

  suspend fun reseedDemoMemories() {
    SampleMuseumSeeder.seedInitialMuseum(context, dao)
    prefsStore.markDemoSeeded(true)
    rebuildSearchIndex()
  }

  suspend fun exportMuseumArchive(): File = withContext(Dispatchers.IO) {
    val exportDir = File(context.filesDir, "backups").apply { mkdirs() }
    val outFile = File(exportDir, "omoide_museum_backup_${System.currentTimeMillis()}.json")
    val snapshot = MuseumArchiveSnapshot(
      exportedAtMillis = System.currentTimeMillis(),
      dayEntries = dao.getAllDayEntries().map {
        ArchiveDay(it.dateIso, it.moodHeadline, it.locationName, it.heroMediaId, it.isLocked)
      },
      mediaCaptions = dao.getAllMedia()
        .filter { !it.stampCaption.isNullOrBlank() || it.isCurated }
        .map { ArchiveMedia(it.id, it.dateIso, it.uri, it.stampCaption, it.isCurated, it.isLocked) },
      soundtracks = dao.getAllSoundtracks().map {
        ArchiveSoundtrack(it.dateIso, it.title, it.artist, it.externalLink)
      },
      notes = dao.getAllNotes().map { ArchiveNote(it.dateIso, it.bodyText) },
    )
    outFile.writeText(archiveJson.encodeToString(snapshot))
    outFile
  }

  suspend fun rebuildSearchIndex() = withContext(Dispatchers.IO) {
    val entries = mutableListOf<MemorySearchFtsEntity>()
    val days = dao.getAllDayEntries()
    val media = dao.getAllMedia()
    val audios = dao.getAllAudioMemos()
    val tracks = dao.getAllSoundtracks()
    val notes = dao.getAllNotes()

    val mediaByDate = media.groupBy { it.dateIso }

    for (day in days) {
      if (day.moodHeadline.isNullOrBlank() && day.locationName.isNullOrBlank()) continue
      val date = LocalDate.parse(day.dateIso)
      val monthLabel = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
      val heroThumb = mediaByDate[day.dateIso]?.firstOrNull { it.id == day.heroMediaId }?.uri
        ?: mediaByDate[day.dateIso]?.firstOrNull()?.uri
      entries += MemorySearchFtsEntity(
        entryId = "day_${day.dateIso}",
        entryType = SearchResultType.DAY_STORY.name,
        dateIso = day.dateIso,
        title = day.moodHeadline ?: "${monthLabel} ${date.dayOfMonth}",
        subtitle = listOfNotNull(day.locationName, day.dateIso).joinToString(" • "),
        searchableText = listOfNotNull(
          day.moodHeadline,
          day.locationName,
          day.dateIso,
          monthLabel,
          date.year.toString(),
        ).joinToString(" "),
        thumbnailUri = heroThumb,
        isLocked = day.isLocked,
      )
    }

    for (item in media) {
      val date = LocalDate.parse(item.dateIso)
      val monthLabel = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
      entries += MemorySearchFtsEntity(
        entryId = item.id,
        entryType = SearchResultType.PHOTO.name,
        dateIso = item.dateIso,
        title = item.stampCaption ?: item.albumName ?: "Memory ${item.dateIso}",
        subtitle = "${item.mediaType.lowercase()} • ${item.locationName ?: item.dateIso}",
        searchableText = listOfNotNull(
          item.stampCaption,
          item.albumName,
          item.locationName,
          item.mediaType,
          item.dateIso,
          monthLabel,
        ).joinToString(" "),
        thumbnailUri = item.uri,
        isLocked = item.isLocked,
      )
    }

    for (memo in audios) {
      entries += MemorySearchFtsEntity(
        entryId = memo.id,
        entryType = SearchResultType.AUDIO_MEMO.name,
        dateIso = memo.dateIso,
        title = memo.title,
        subtitle = "Voice memo • ${memo.dateIso}",
        searchableText = "${memo.title} voice audio memo ${memo.dateIso}",
        thumbnailUri = null,
        isLocked = memo.isLocked,
      )
    }

    for (track in tracks) {
      entries += MemorySearchFtsEntity(
        entryId = track.id,
        entryType = SearchResultType.SOUNDTRACK.name,
        dateIso = track.dateIso,
        title = "${track.title} / ${track.artist}",
        subtitle = "Museum Of Sound • ${track.dateIso}",
        searchableText = "${track.title} ${track.artist} museum of sound song music ${track.dateIso}",
        thumbnailUri = null,
        isLocked = false,
      )
    }

    for (note in notes) {
      entries += MemorySearchFtsEntity(
        entryId = note.id,
        entryType = SearchResultType.NOTE.name,
        dateIso = note.dateIso,
        title = note.bodyText.lineSequence().firstOrNull()?.take(48) ?: "Note",
        subtitle = "Journal note • ${note.dateIso}",
        searchableText = "${note.bodyText} note journal ${note.dateIso}",
        thumbnailUri = null,
        isLocked = false,
      )
    }

    dao.replaceSearchIndex(entries)
  }
}

private val archiveJson = Json { prettyPrint = true }

fun buildFtsPrefixQuery(raw: String): String {
  val tokens = raw.trim()
    .split(Regex("\\s+"))
    .map { it.replace(Regex("[^A-Za-z0-9]"), "").lowercase(Locale.ROOT) }
    .filter { it.isNotBlank() }
  if (tokens.isEmpty()) return ""
  return tokens.joinToString(" ") { "$it*" }
}

@Serializable
private data class MuseumArchiveSnapshot(
  val exportedAtMillis: Long,
  val dayEntries: List<ArchiveDay>,
  val mediaCaptions: List<ArchiveMedia>,
  val soundtracks: List<ArchiveSoundtrack>,
  val notes: List<ArchiveNote>,
)

@Serializable
private data class ArchiveDay(
  val dateIso: String,
  val moodHeadline: String?,
  val locationName: String?,
  val heroMediaId: String?,
  val isLocked: Boolean,
)

@Serializable
private data class ArchiveMedia(
  val id: String,
  val dateIso: String,
  val uri: String,
  val stampCaption: String?,
  val isCurated: Boolean,
  val isLocked: Boolean,
)

@Serializable
private data class ArchiveSoundtrack(
  val dateIso: String,
  val title: String,
  val artist: String,
  val externalLink: String?,
)

@Serializable
private data class ArchiveNote(
  val dateIso: String,
  val bodyText: String,
)

private data class MonthRawData(
  val dayList: List<DayEntryEntity>,
  val mediaList: List<MediaItemEntity>,
  val audioList: List<AudioMemoEntity>,
  val soundList: List<SoundtrackEntity>,
  val noteList: List<NoteEntryEntity>,
)
