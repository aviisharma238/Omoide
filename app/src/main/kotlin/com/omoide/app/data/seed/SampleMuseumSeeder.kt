package com.omoide.app.data.seed

import android.content.Context
import com.omoide.app.data.local.DayEntryEntity
import com.omoide.app.data.local.MediaItemEntity
import com.omoide.app.data.local.NoteEntryEntity
import com.omoide.app.data.local.OmoideDao
import com.omoide.app.data.local.SoundtrackEntity
import com.omoide.app.data.local.AudioMemoEntity
import com.omoide.app.data.local.encodeAmplitudes
import com.omoide.app.data.model.MediaType
import com.omoide.app.data.model.PlaceholderStyle
import com.omoide.app.data.seed.SampleArtGenerator.ArtPreset
import com.omoide.app.ui.components.defaultWaveform
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Populates a curated editorial month matching the Omoide sample UI on first launch,
 * anchored around the current calendar month + today so "TODAY" and Todays Board light up live.
 */
object SampleMuseumSeeder {

  suspend fun seedInitialMuseum(context: Context, dao: OmoideDao) {
    val today = LocalDate.now()
    val currentYm = YearMonth.from(today)
    val zone = ZoneId.systemDefault()

    fun dateForDay(dayOfMonth: Int): LocalDate =
      currentYm.atDay(dayOfMonth.coerceIn(1, currentYm.lengthOfMonth()))

    fun millisAt(date: LocalDate, hour: Int = 16): Long =
      date.atTime(hour, 15).atZone(zone).toInstant().toEpochMilli()

    val stampedDays = listOf(
      Triple(3, ArtPreset.GRILLS_CLOSEUP, "grills installed"),
      Triple(5, ArtPreset.NIGHT_DATE, "went on a date"),
      Triple(9, ArtPreset.REUNION_BOOTH, "friends reunion"),
      Triple(10, ArtPreset.CROISSANT_CAFE, "croissant date"),
      Triple(14, ArtPreset.NIGHT_EVENTS, "night events"),
      Triple(15, ArtPreset.MIDNIGHT_HANGOUT, "late night"),
      Triple(17, ArtPreset.STUDY_DESK, "maths assignment"),
      Triple(18, ArtPreset.DINNER_CANDLE, "dinner night"),
      Triple(20, ArtPreset.FASHION_RUNWAY, "fashion week begins"),
      Triple(22, ArtPreset.SUNSET_DRESS, "golden hour"),
    )

    val mediaList = mutableListOf<MediaItemEntity>()
    val dayEntries = mutableListOf<DayEntryEntity>()

    // Seed stamped calendar days (avoiding colliding with today so today gets its rich board)
    for ((dayNum, preset, caption) in stampedDays) {
      val d = dateForDay(dayNum)
      if (d == today) continue
      val uri = SampleArtGenerator.ensureGenerated(context, preset)
      val id = "demo_media_${d}"
      mediaList += MediaItemEntity(
        id = id,
        dateIso = d.toString(),
        uri = uri,
        mediaType = MediaType.PHOTO.name,
        stampCaption = caption,
        sortOrder = 0,
        isCurated = true,
        isLocked = false,
        takenAtMillis = millisAt(d, 17),
        albumName = "Omoide Museum",
        locationName = "Lagos",
        width = 540,
        height = 540,
        isDemoSample = true,
      )
      // Give Day 14 a second photo so it renders the stacked cobalt multi-memory card
      if (dayNum == 14) {
        val extraUri = SampleArtGenerator.ensureGenerated(context, ArtPreset.BEACH_FRIENDS)
        mediaList += MediaItemEntity(
          id = "demo_media_${d}_2",
          dateIso = d.toString(),
          uri = extraUri,
          mediaType = MediaType.PHOTO.name,
          stampCaption = "afterparty",
          sortOrder = 1,
          isCurated = true,
          isLocked = false,
          takenAtMillis = millisAt(d, 21),
          albumName = "Omoide Museum",
          locationName = "Lagos",
          width = 540,
          height = 540,
          isDemoSample = true,
        )
      }
      dayEntries += DayEntryEntity(
        dateIso = d.toString(),
        moodHeadline = caption.replaceFirstChar { it.uppercase() },
        locationName = "Lagos",
        heroMediaId = id,
        placeholderStyle = PlaceholderStyle.NONE.name,
      )
    }

    // Subtle empty-day prompt icons matching reference screenshot
    val cameraPromptDays = listOf(6, 12, 16, 24)
    val stickerDays = listOf(7, 11, 23)
    for (dayNum in cameraPromptDays) {
      val d = dateForDay(dayNum)
      if (d != today && dayEntries.none { it.dateIso == d.toString() }) {
        dayEntries += DayEntryEntity(
          dateIso = d.toString(),
          placeholderStyle = PlaceholderStyle.CAMERA_PROMPT.name,
        )
      }
    }
    for (dayNum in stickerDays) {
      val d = dateForDay(dayNum)
      if (d != today && dayEntries.none { it.dateIso == d.toString() }) {
        dayEntries += DayEntryEntity(
          dateIso = d.toString(),
          placeholderStyle = PlaceholderStyle.STICKER_BANDAGE.name,
        )
      }
    }

    // Seed TODAY's rich multi-modal board matching the reference screenshot
    val beanieUri = SampleArtGenerator.ensureGenerated(context, ArtPreset.BEANIE_PORTRAIT)
    val beachUri = SampleArtGenerator.ensureGenerated(context, ArtPreset.BEACH_FRIENDS)
    val todayBeachId = "demo_today_beach"
    val todayBeanieId = "demo_today_beanie"

    mediaList += MediaItemEntity(
      id = todayBeachId,
      dateIso = today.toString(),
      uri = beachUri,
      mediaType = MediaType.PHOTO.name,
      stampCaption = "coastal walk",
      sortOrder = 0,
      isCurated = true,
      isLocked = false,
      takenAtMillis = millisAt(today, 14),
      albumName = "Omoide Museum",
      locationName = "Lagos",
      width = 540,
      height = 540,
      isDemoSample = true,
    )
    mediaList += MediaItemEntity(
      id = todayBeanieId,
      dateIso = today.toString(),
      uri = beanieUri,
      mediaType = MediaType.PHOTO.name,
      stampCaption = "rainy fit",
      sortOrder = 1,
      isCurated = true,
      isLocked = false,
      takenAtMillis = millisAt(today, 17),
      albumName = "Omoide Museum",
      locationName = "Lagos",
      width = 540,
      height = 540,
      isDemoSample = true,
    )
    dayEntries += DayEntryEntity(
      dateIso = today.toString(),
      moodHeadline = "A Rainy Afternoon",
      locationName = "Lagos",
      heroMediaId = todayBeanieId,
      placeholderStyle = PlaceholderStyle.NONE.name,
    )

    dao.upsertMediaItems(mediaList)
    dayEntries.forEach { dao.upsertDayEntry(it) }

    // Locked voice memo on Today (2:34 MIN)
    dao.upsertAudioMemo(
      AudioMemoEntity(
        id = "demo_voice_today",
        dateIso = today.toString(),
        title = "Late afternoon thoughts",
        filePath = "demo://voice_memo_today",
        durationMs = 154_000L,
        amplitudesJson = encodeAmplitudes(defaultWaveform(seed = 19)),
        isLocked = true,
        createdAtMillis = millisAt(today, 18),
      ),
    )

    // Museum Of Sound track on Today
    dao.upsertSoundtrack(
      SoundtrackEntity(
        id = "demo_sound_today",
        dateIso = today.toString(),
        title = "SEE YOU AGAIN",
        artist = "TYLER THE CREATOR",
        sourceUri = "demo://soundtrack_see_you_again",
        externalLink = "https://open.spotify.com/search/See%20You%20Again%20Tyler%20The%20Creator",
        amplitudesJson = encodeAmplitudes(defaultWaveform(seed = 42)),
        durationMs = 154_000L,
      ),
    )

    // Handwritten journal note on Today
    dao.upsertNote(
      NoteEntryEntity(
        id = "demo_note_today",
        dateIso = today.toString(),
        bodyText = "Heavy rain started right after 3pm.\nMet everyone by the water, warm tea & vinyl records.",
        updatedAtMillis = millisAt(today, 19),
      ),
    )
  }
}
