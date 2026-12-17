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
import com.omoide.app.data.local.toEntity
import com.omoide.app.data.local.toMonthDayKey
import com.omoide.app.data.media.DeviceGalleryScanner
import com.omoide.app.data.media.epochMillisToLocalDate
import com.omoide.app.data.model.AudioMemo
import com.omoide.app.data.model.DayBoardAggregate
import com.omoide.app.data.model.DayCalendarUi
import com.omoide.app.data.model.DayEntry
import com.omoide.app.data.model.DeviceAudioTrack
import com.omoide.app.data.model.GalleryAlbum
import com.omoide.app.data.model.HomeDashboardUi
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.MonthOverviewSection
import com.omoide.app.data.model.MuseumPreferences
import com.omoide.app.data.model.NoteEntry
import com.omoide.app.data.model.PlaceholderStyle
import com.omoide.app.data.model.ProfileStatsUi
import com.omoide.app.data.model.SearchFilter
import com.omoide.app.data.model.SearchResultItem
import com.omoide.app.data.model.SearchResultType
import com.omoide.app.data.model.Soundtrack
import com.omoide.app.data.model.TriageState
import com.omoide.app.data.prefs.MuseumPreferencesStore
import com.omoide.app.ui.components.defaultWaveform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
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

  suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
    val legacySampleDir = File(context.filesDir, "sample_memories")
    if (legacySampleDir.exists()) {
      legacySampleDir.deleteRecursively()
    }
    if (scanner.hasAnyMediaReadPermission()) {
      syncDeviceGallery()
    }
  }

  suspend fun syncDeviceGallery(): Int = withContext(Dispatchers.IO) {
    val scanned = scanner.scanDeviceVisualMedia()
    if (scanned.isEmpty()) return@withContext 0

    val existingById = dao.getAllMedia().associateBy { it.id }
    val newEntities = ArrayList<MediaItemEntity>(scanned.size)
    val ftsDelta = ArrayList<MemorySearchFtsEntity>()

    for (item in scanned) {
      val prev = existingById[item.id]
      val entity = MediaItemEntity(
        id = item.id,
        dateIso = item.date.toString(),
        monthDayKey = item.date.toMonthDayKey(),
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
        fileSizeBytes = item.fileSizeBytes,
        triageState = prev?.triageState ?: TriageState.UNREVIEWED.name,
        reviewedAtMillis = prev?.reviewedAtMillis,
      )
      newEntities += entity
      if (prev == null) {
        ftsDelta += buildFtsForMedia(entity)
      }
    }

    dao.upsertMediaItems(newEntities)
    if (ftsDelta.isNotEmpty()) {
      dao.upsertSearchEntries(ftsDelta)
    }
    newEntities.size
  }

  /**
   * Phase-2 lazy EXIF city lookup triggered only for the currently opened day.
   */
  suspend fun enrichLocationForDate(date: LocalDate) = withContext(Dispatchers.IO) {
    val iso = date.toString()
    val existingDay = dao.getDayEntry(iso)
    if (existingDay != null && !existingDay.locationName.isNullOrBlank()) return@withContext

    val dayMedia = dao.observeMediaForDate(iso).first()
      .filter { it.mediaType == MediaType.PHOTO.name }
      .take(4)

    for (item in dayMedia) {
      val city = item.locationName ?: scanner.resolveCityForPhoto(Uri.parse(item.uri))
      if (!city.isNullOrBlank()) {
        if (item.locationName == null) {
          val updated = item.copy(locationName = city)
          dao.upsertMediaItem(updated)
          dao.upsertSearchEntry(buildFtsForMedia(updated))
        }
        val day = existingDay ?: DayEntryEntity(dateIso = iso)
        val updatedDay = day.copy(locationName = city, updatedAtMillis = System.currentTimeMillis())
        dao.upsertDayEntry(updatedDay)
        dao.upsertSearchEntry(buildFtsForDay(updatedDay, item.uri))
        break
      }
    }
  }

  fun observeHomeDashboard(): Flow<HomeDashboardUi> {
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val weekStart = today.minusDays(6)

    return combine(
      dao.observeAllMedia(),
      dao.observeOnThisDayMedia(today.toMonthDayKey(), today.toString()),
      dao.observeAudioMemoCount(),
    ) { allMediaEntities, onThisDayEntities, audioCount ->
      val allItems = allMediaEntities.map { it.toDomain() }
      val visible = allItems.filter { it.triageState != TriageState.TRASH_QUEUED }
      val onThisDay = onThisDayEntities.map { it.toDomain() }
        .filter { it.triageState != TriageState.TRASH_QUEUED }

      val onThisDayReviewed = onThisDay.count { it.triageState != TriageState.UNREVIEWED || it.isCurated }
      val onThisDayPct = if (onThisDay.isEmpty()) 0 else (onThisDayReviewed * 100 / onThisDay.size)

      val unreviewed = visible.filter { it.triageState == TriageState.UNREVIEWED && !it.isCurated }
      val todayList = visible.filter { it.date == today }
      val yesterdayList = visible.filter { it.date == yesterday }
      val last7List = visible.filter { !it.date.isBefore(weekStart) && !it.date.isAfter(today) }
      val screenshots = visible.filter {
        it.albumName?.contains("screenshot", ignoreCase = true) == true
      }
      val videos = visible.filter { it.mediaType == MediaType.VIDEO }
        .sortedByDescending { it.fileSizeBytes }
      val lockedCount = visible.count { it.isLocked }

      val activeDates = buildActiveDatesSet(allItems)
      val streak = calculateCurrentStreakDays(activeDates, today)

      HomeDashboardUi(
        streakDays = streak,
        onThisDayMedia = onThisDay,
        onThisDaySortedPercent = onThisDayPct,
        unreviewedMedia = unreviewed,
        todayMedia = todayList,
        yesterdayMedia = yesterdayList,
        last7DaysMedia = last7List,
        screenshotsMedia = screenshots,
        videosMedia = videos,
        voiceMemosCount = audioCount,
        lockedCount = lockedCount,
      )
    }.flowOn(Dispatchers.Default)
  }

  fun observeProfileStats(): Flow<ProfileStatsUi> {
    val today = LocalDate.now()
    return combine(
      dao.observeAllMedia(),
      prefsStore.preferences,
    ) { entities, prefs ->
      val items = entities.map { it.toDomain() }
      val total = items.size
      val sortedCount = items.count { it.triageState != TriageState.UNREVIEWED || it.isCurated }
      val sortedPct = if (total == 0) 0 else (sortedCount * 100 / total)

      val trashItems = items.filter { it.triageState == TriageState.TRASH_QUEUED }
      val trashBytes = trashItems.sumOf { it.fileSizeBytes }
      val activeDates = buildActiveDatesSet(items)
      val streak = calculateCurrentStreakDays(activeDates, today)

      ProfileStatsUi(
        streakDays = streak,
        sortedPercent = sortedPct,
        savedBytes = prefs.freedBytesTotal,
        trashQueueCount = trashItems.size,
        trashQueueBytes = trashBytes,
        trashQueueItems = trashItems,
        activeDates = activeDates,
      )
    }.flowOn(Dispatchers.Default)
  }

  fun observeMultiMonthOverview(year: Int): Flow<List<MonthOverviewSection>> {
    val startIso = "$year-01-01"
    val endIso = "$year-12-31"

    return combine(
      dao.observeDayEntriesInRange(startIso, endIso),
      dao.observeMediaInRange(startIso, endIso),
      prefsStore.preferences,
    ) { dayList, mediaList, prefs ->
      val dayEntries = dayList.associateBy { LocalDate.parse(it.dateIso) }
      val mediaByDate = mediaList.map { it.toDomain() }
        .filter { it.triageState != TriageState.TRASH_QUEUED }
        .groupBy { it.date }

      val currentYear = LocalDate.now().year
      val maxMonth = if (year == currentYear) LocalDate.now().monthValue else 12

      (maxMonth downTo 1).mapNotNull { m ->
        val ym = YearMonth.of(year, m)
        val monthMedia = (1..ym.lengthOfMonth()).flatMap { day ->
          mediaByDate[ym.atDay(day)].orEmpty()
        }
        val monthEntries = (1..ym.lengthOfMonth()).mapNotNull { day ->
          dayEntries[ym.atDay(day)]
        }
        if (monthMedia.isEmpty() && monthEntries.isEmpty() && ym != YearMonth.now()) {
          return@mapNotNull null
        }

        val sortedInMonth = monthMedia.count { it.triageState != TriageState.UNREVIEWED || it.isCurated }
        val sortedPct = if (monthMedia.isEmpty()) 0 else (sortedInMonth * 100 / monthMedia.size)

        val cells = HashMap<LocalDate, DayCalendarUi>(ym.lengthOfMonth())
        for (day in 1..ym.lengthOfMonth()) {
          val date = ym.atDay(day)
          val entry = dayEntries[date]?.toDomain()
          val dayMedia = mediaByDate[date].orEmpty()
          val curated = dayMedia.filter { it.isCurated || it.triageState == TriageState.KEPT }
          val visibleMedia = if (prefs.autoPopulateFromGallery) dayMedia else curated

          val hero = visibleMedia.firstOrNull { it.id == entry?.heroMediaId }
            ?: curated.firstOrNull()
            ?: visibleMedia.firstOrNull()

          cells[date] = DayCalendarUi(
            date = date,
            heroMedia = hero,
            mediaCount = visibleMedia.size,
            curatedCount = curated.size,
            hasAudioOrNote = false,
            placeholderStyle = entry?.placeholderStyle ?: PlaceholderStyle.NONE,
            isLocked = entry?.isLocked ?: false,
          )
        }
        MonthOverviewSection(
          yearMonth = ym,
          sortedPercent = sortedPct,
          cells = cells,
        )
      }
    }.flowOn(Dispatchers.Default)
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
      val mediaByDate = raw.mediaList.map { it.toDomain() }
        .filter { it.triageState != TriageState.TRASH_QUEUED }
        .groupBy { it.date }
      val audioDates = raw.audioList.map { LocalDate.parse(it.dateIso) }.toSet()
      val soundDates = raw.soundList.map { LocalDate.parse(it.dateIso) }.toSet()
      val noteDates = raw.noteList.map { LocalDate.parse(it.dateIso) }.toSet()

      val map = HashMap<LocalDate, DayCalendarUi>(yearMonth.lengthOfMonth())
      for (day in 1..yearMonth.lengthOfMonth()) {
        val date = yearMonth.atDay(day)
        val entry = dayEntries[date]?.toDomain()
        val allMedia = mediaByDate[date].orEmpty()
        val curated = allMedia.filter { it.isCurated || it.triageState == TriageState.KEPT }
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
          curatedCount = curated.size,
          hasAudioOrNote = date in audioDates || date in soundDates || date in noteDates,
          placeholderStyle = placeholder,
          isLocked = entry?.isLocked ?: false,
        )
      }
      map
    }.flowOn(Dispatchers.Default)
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
        .filter { it.triageState != TriageState.TRASH_QUEUED }
      val curated = media.filter { it.isCurated || it.triageState == TriageState.KEPT }
      val device = media.filter { !it.isCurated && it.triageState == TriageState.UNREVIEWED }
      DayBoardAggregate(
        date = date,
        dayEntry = dayEntity?.toDomain() ?: DayEntry(date = date),
        curatedMedia = curated,
        deviceMedia = device,
        audioMemos = audioEntities.map { it.toDomain() },
        soundtrack = soundtrackEntity?.toDomain(),
        notes = noteEntities.map { it.toDomain() },
      )
    }.flowOn(Dispatchers.Default)
  }

  fun observeAllGalleryMedia(): Flow<List<MediaItem>> =
    dao.observeAllMedia().map { list ->
      list.map { it.toDomain() }.filter { it.triageState != TriageState.TRASH_QUEUED }
    }.flowOn(Dispatchers.Default)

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
    }.flowOn(Dispatchers.Default)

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

  suspend fun setMediaTriage(
    mediaId: String,
    triageState: TriageState,
    caption: String? = null,
  ) = withContext(Dispatchers.IO) {
    val existing = dao.getMediaById(mediaId) ?: return@withContext
    val now = System.currentTimeMillis()
    val updated = existing.copy(
      triageState = triageState.name,
      isCurated = triageState == TriageState.KEPT || existing.isCurated && triageState != TriageState.TRASH_QUEUED,
      stampCaption = caption?.trim()?.ifBlank { null } ?: existing.stampCaption,
      reviewedAtMillis = now,
    )
    dao.upsertMediaItem(updated)
    dao.upsertSearchEntry(buildFtsForMedia(updated))

    if (triageState == TriageState.KEPT) {
      val day = dao.getDayEntry(existing.dateIso) ?: DayEntryEntity(dateIso = existing.dateIso)
      if (day.heroMediaId == null) {
        dao.upsertDayEntry(day.copy(heroMediaId = mediaId, updatedAtMillis = now))
      }
    }
  }

  suspend fun commitTrashDeletion(items: List<MediaItem>) = withContext(Dispatchers.IO) {
    if (items.isEmpty()) return@withContext
    val ids = items.map { it.id }
    val bytes = items.sumOf { it.fileSizeBytes }
    dao.deleteMediaByIds(ids)
    dao.deleteSearchEntriesByIds(ids)
    prefsStore.addFreedBytes(bytes)
  }

  suspend fun addMediaUrisToDay(
    date: LocalDate,
    uris: List<Uri>,
    caption: String? = null,
    setAsHero: Boolean = true,
  ) = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext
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
        monthDayKey = date.toMonthDayKey(),
        uri = uri.toString(),
        mediaType = MediaType.PHOTO.name,
        stampCaption = if (idx == 0) caption?.takeIf { it.isNotBlank() } else null,
        sortOrder = startOrder + idx,
        isCurated = true,
        isLocked = false,
        takenAtMillis = now + idx,
        albumName = "Omoide Museum",
        locationName = city,
        triageState = TriageState.KEPT.name,
        reviewedAtMillis = now,
      )
    }
    dao.upsertMediaItems(newEntities)
    dao.upsertSearchEntries(newEntities.map { buildFtsForMedia(it) })

    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    val updatedHero = if (setAsHero || day.heroMediaId == null) firstId else day.heroMediaId
    val resolvedLocation = day.locationName ?: newEntities.firstNotNullOfOrNull { it.locationName }
    val updatedDay = day.copy(
      heroMediaId = updatedHero,
      locationName = resolvedLocation,
      placeholderStyle = PlaceholderStyle.NONE.name,
      updatedAtMillis = now,
    )
    dao.upsertDayEntry(updatedDay)
    if (!updatedDay.moodHeadline.isNullOrBlank() || !updatedDay.locationName.isNullOrBlank()) {
      dao.upsertSearchEntry(buildFtsForDay(updatedDay, newEntities.firstOrNull()?.uri))
    }
  }

  suspend fun setHeroStamp(date: LocalDate, mediaId: String) = withContext(Dispatchers.IO) {
    val item = dao.getMediaById(mediaId) ?: return@withContext
    val now = System.currentTimeMillis()
    val updatedMedia = item.copy(
      dateIso = date.toString(),
      monthDayKey = date.toMonthDayKey(),
      isCurated = true,
      triageState = TriageState.KEPT.name,
      reviewedAtMillis = now,
    )
    dao.upsertMediaItem(updatedMedia)
    dao.upsertSearchEntry(buildFtsForMedia(updatedMedia))

    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    dao.upsertDayEntry(
      day.copy(
        heroMediaId = mediaId,
        placeholderStyle = PlaceholderStyle.NONE.name,
        updatedAtMillis = now,
      ),
    )
  }

  suspend fun updateStampCaption(mediaId: String, caption: String?) = withContext(Dispatchers.IO) {
    val item = dao.getMediaById(mediaId) ?: return@withContext
    val now = System.currentTimeMillis()
    val updated = item.copy(
      stampCaption = caption?.trim()?.ifBlank { null },
      isCurated = true,
      triageState = TriageState.KEPT.name,
      reviewedAtMillis = now,
    )
    dao.upsertMediaItem(updated)
    dao.upsertSearchEntry(buildFtsForMedia(updated))
  }

  suspend fun toggleMediaLock(mediaId: String) = withContext(Dispatchers.IO) {
    val item = dao.getMediaById(mediaId) ?: return@withContext
    val updated = item.copy(isLocked = !item.isLocked)
    dao.upsertMediaItem(updated)
    dao.upsertSearchEntry(buildFtsForMedia(updated))
  }

  suspend fun updateDayMetadata(date: LocalDate, moodHeadline: String?, locationName: String?) =
    withContext(Dispatchers.IO) {
      val iso = date.toString()
      val day = dao.getDayEntry(iso) ?: DayEntryEntity(dateIso = iso)
      val updated = day.copy(
        moodHeadline = moodHeadline?.trim()?.ifBlank { null },
        locationName = locationName?.trim()?.ifBlank { null },
        updatedAtMillis = System.currentTimeMillis(),
      )
      dao.upsertDayEntry(updated)
      if (updated.moodHeadline.isNullOrBlank() && updated.locationName.isNullOrBlank()) {
        dao.deleteSearchEntryById("day_$iso")
      } else {
        val thumb = dao.observeMediaForDate(iso).first().firstOrNull()?.uri
        dao.upsertSearchEntry(buildFtsForDay(updated, thumb))
      }
    }

  suspend fun cycleEmptyPlaceholder(date: LocalDate) = withContext(Dispatchers.IO) {
    val day = dao.getDayEntry(date.toString()) ?: DayEntryEntity(dateIso = date.toString())
    val next = when (runCatching { PlaceholderStyle.valueOf(day.placeholderStyle) }.getOrDefault(PlaceholderStyle.NONE)) {
      PlaceholderStyle.NONE -> PlaceholderStyle.CAMERA_PROMPT
      PlaceholderStyle.CAMERA_PROMPT -> PlaceholderStyle.STICKER_BANDAGE
      PlaceholderStyle.STICKER_BANDAGE -> PlaceholderStyle.NONE
    }
    dao.upsertDayEntry(day.copy(placeholderStyle = next.name, updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun toggleDayLock(date: LocalDate) = withContext(Dispatchers.IO) {
    val iso = date.toString()
    val day = dao.getDayEntry(iso) ?: DayEntryEntity(dateIso = iso)
    val updated = day.copy(isLocked = !day.isLocked, updatedAtMillis = System.currentTimeMillis())
    dao.upsertDayEntry(updated)
    if (!updated.moodHeadline.isNullOrBlank() || !updated.locationName.isNullOrBlank()) {
      val thumb = dao.observeMediaForDate(iso).first().firstOrNull()?.uri
      dao.upsertSearchEntry(buildFtsForDay(updated, thumb))
    }
  }

  suspend fun saveAudioMemo(
    date: LocalDate,
    title: String,
    filePath: String,
    durationMs: Long,
    amplitudes: List<Float>,
    isLocked: Boolean,
  ) = withContext(Dispatchers.IO) {
    val memo = AudioMemoEntity(
      id = "audio_${UUID.randomUUID()}",
      dateIso = date.toString(),
      title = title.trim().ifBlank { "Voice Note" },
      filePath = filePath,
      durationMs = durationMs.coerceAtLeast(1000L),
      amplitudesJson = encodeAmplitudes(amplitudes.ifEmpty { defaultWaveform() }),
      isLocked = isLocked,
      createdAtMillis = System.currentTimeMillis(),
    )
    dao.upsertAudioMemo(memo)
    dao.upsertSearchEntry(buildFtsForAudio(memo))
  }

  suspend fun toggleAudioMemoLock(memoId: String) = withContext(Dispatchers.IO) {
    val memo = dao.getAudioById(memoId) ?: return@withContext
    val updated = memo.copy(isLocked = !memo.isLocked)
    dao.upsertAudioMemo(updated)
    dao.upsertSearchEntry(buildFtsForAudio(updated))
  }

  suspend fun saveSoundtrack(
    date: LocalDate,
    title: String,
    artist: String,
    sourceUri: String,
    externalLink: String?,
    durationMs: Long,
    amplitudes: List<Float> = defaultWaveform(seed = title.hashCode()),
  ) = withContext(Dispatchers.IO) {
    dao.deleteSoundtrackForDate(date.toString())
    val track = SoundtrackEntity(
      id = "sound_${UUID.randomUUID()}",
      dateIso = date.toString(),
      title = title.trim().uppercase(Locale.getDefault()).ifBlank { "UNTITLED TRACK" },
      artist = artist.trim().uppercase(Locale.getDefault()).ifBlank { "UNKNOWN ARTIST" },
      sourceUri = sourceUri,
      externalLink = externalLink?.trim()?.ifBlank { null },
      amplitudesJson = encodeAmplitudes(amplitudes),
      durationMs = durationMs.coerceAtLeast(0L),
    )
    dao.upsertSoundtrack(track)
    dao.upsertSearchEntry(buildFtsForSoundtrack(track))
  }

  suspend fun saveNote(date: LocalDate, noteId: String?, bodyText: String, doodleJson: String? = null) =
    withContext(Dispatchers.IO) {
      val trimmed = bodyText.trim()
      if (trimmed.isBlank() && doodleJson.isNullOrBlank()) {
        if (noteId != null) {
          dao.deleteNoteById(noteId)
          dao.deleteSearchEntryById(noteId)
        }
      } else {
        val note = NoteEntryEntity(
          id = noteId ?: "note_${UUID.randomUUID()}",
          dateIso = date.toString(),
          bodyText = trimmed,
          doodleJson = doodleJson,
          updatedAtMillis = System.currentTimeMillis(),
        )
        dao.upsertNote(note)
        dao.upsertSearchEntry(buildFtsForNote(note))
      }
    }

  suspend fun deleteMediaItem(mediaId: String) = withContext(Dispatchers.IO) {
    dao.deleteMediaById(mediaId)
    dao.deleteSearchEntryById(mediaId)
  }

  suspend fun deleteAudioMemo(memoId: String) = withContext(Dispatchers.IO) {
    val memo = dao.getAudioById(memoId)
    if (memo != null && memo.filePath.startsWith("/")) {
      runCatching { File(memo.filePath).delete() }
    }
    dao.deleteAudioMemoById(memoId)
    dao.deleteSearchEntryById(memoId)
  }

  suspend fun deleteNote(noteId: String) = withContext(Dispatchers.IO) {
    dao.deleteNoteById(noteId)
    dao.deleteSearchEntryById(noteId)
  }

  suspend fun queryDeviceAudioTracks(): List<DeviceAudioTrack> = scanner.queryDeviceAudioTracks()

  fun hasGalleryPermission(): Boolean = scanner.hasAnyMediaReadPermission()
  fun isPartialGalleryAccessOnly(): Boolean = scanner.isPartialMediaAccessOnly()
  fun hasAudioPermission(): Boolean = scanner.hasAudioReadPermission()

  suspend fun setMuseumTitle(title: String) = prefsStore.setMuseumTitle(title)
  suspend fun setAutoPopulateFromGallery(enabled: Boolean) = prefsStore.setAutoPopulateFromGallery(enabled)
  suspend fun setBoardGridMode(gridMode: Boolean) = prefsStore.setBoardGridMode(gridMode)
  suspend fun setMultiMonthCalendarMode(multiMonth: Boolean) = prefsStore.setMultiMonthCalendarMode(multiMonth)
  suspend fun setBiometricLockEnabled(enabled: Boolean) = prefsStore.setBiometricLockEnabled(enabled)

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

  private fun buildActiveDatesSet(items: List<MediaItem>): Set<LocalDate> {
    val out = HashSet<LocalDate>()
    for (item in items) {
      val revMs = item.reviewedAtMillis
      if (revMs != null && revMs > 0L) {
        out += epochMillisToLocalDate(revMs)
      } else if (item.isCurated) {
        out += item.date
      }
    }
    return out
  }

  private fun buildFtsForDay(day: DayEntryEntity, heroThumb: String?): MemorySearchFtsEntity {
    val date = LocalDate.parse(day.dateIso)
    val monthLabel = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    return MemorySearchFtsEntity(
      entryId = "day_${day.dateIso}",
      entryType = SearchResultType.DAY_STORY.name,
      dateIso = day.dateIso,
      title = day.moodHeadline ?: "$monthLabel ${date.dayOfMonth}",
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

  private fun buildFtsForMedia(item: MediaItemEntity): MemorySearchFtsEntity {
    val date = LocalDate.parse(item.dateIso)
    val monthLabel = date.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    return MemorySearchFtsEntity(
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

  private fun buildFtsForAudio(memo: AudioMemoEntity): MemorySearchFtsEntity =
    MemorySearchFtsEntity(
      entryId = memo.id,
      entryType = SearchResultType.AUDIO_MEMO.name,
      dateIso = memo.dateIso,
      title = memo.title,
      subtitle = "Voice memo • ${memo.dateIso}",
      searchableText = "${memo.title} voice audio memo ${memo.dateIso}",
      thumbnailUri = null,
      isLocked = memo.isLocked,
    )

  private fun buildFtsForSoundtrack(track: SoundtrackEntity): MemorySearchFtsEntity =
    MemorySearchFtsEntity(
      entryId = track.id,
      entryType = SearchResultType.SOUNDTRACK.name,
      dateIso = track.dateIso,
      title = "${track.title} / ${track.artist}",
      subtitle = "Museum Of Sound • ${track.dateIso}",
      searchableText = "${track.title} ${track.artist} museum of sound song music ${track.dateIso}",
      thumbnailUri = null,
      isLocked = false,
    )

  private fun buildFtsForNote(note: NoteEntryEntity): MemorySearchFtsEntity =
    MemorySearchFtsEntity(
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

private val archiveJson = Json { prettyPrint = true }

fun calculateCurrentStreakDays(activeDates: Set<LocalDate>, today: LocalDate): Int {
  if (activeDates.isEmpty()) return 0
  var cursor = when {
    today in activeDates -> today
    today.minusDays(1) in activeDates -> today.minusDays(1)
    else -> return 0
  }
  var streak = 0
  while (cursor in activeDates) {
    streak++
    cursor = cursor.minusDays(1)
  }
  return streak
}

fun formatCompactStorageSize(bytes: Long): Pair<String, String> {
  if (bytes <= 0L) return "0" to "MB"
  val gb = bytes / (1024.0 * 1024.0 * 1024.0)
  return if (gb >= 1.0) {
    "%.1f".format(Locale.US, gb) to "GB"
  } else {
    val mb = (bytes / (1024.0 * 1024.0)).coerceAtLeast(1.0)
    "%.0f".format(Locale.US, mb) to "MB"
  }
}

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
