package com.omoide.app.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.omoide.app.data.model.DeviceAudioTrack
import com.omoide.app.data.model.MediaItem
import com.omoide.app.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.roundToInt

class DeviceGalleryScanner(private val context: Context) {

  private val geoCache = ConcurrentHashMap<String, String>()

  fun hasAnyMediaReadPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      hasPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
        hasPermission(Manifest.permission.READ_MEDIA_VIDEO) ||
        hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      hasPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
        hasPermission(Manifest.permission.READ_MEDIA_VIDEO)
    } else {
      hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  fun isPartialMediaAccessOnly(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
    val fullImages = hasPermission(Manifest.permission.READ_MEDIA_IMAGES)
    val fullVideo = hasPermission(Manifest.permission.READ_MEDIA_VIDEO)
    val partial = hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    return partial && !fullImages && !fullVideo
  }

  fun hasAudioReadPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      hasPermission(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
      hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  private fun hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

  fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
    val handler = Handler(Looper.getMainLooper())
    val observer = object : ContentObserver(handler) {
      override fun onChange(selfChange: Boolean) {
        trySend(Unit)
      }
    }
    val resolver = context.contentResolver
    resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
    resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
    awaitClose { resolver.unregisterContentObserver(observer) }
  }

  /**
   * Fast Phase-1 MediaStore cursor scan with zero stream/EXIF/Geocoder I/O so large libraries
   * populate Home, Calendar, and Gallery almost instantaneously.
   */
  suspend fun scanDeviceVisualMedia(limit: Int = 1200): List<MediaItem> = withContext(Dispatchers.IO) {
    if (!hasAnyMediaReadPermission()) return@withContext emptyList()
    val results = ArrayList<MediaItem>(256)
    results += queryVisualCollection(
      collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
      mediaType = MediaType.PHOTO,
      limit = limit,
    )
    results += queryVisualCollection(
      collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
      mediaType = MediaType.VIDEO,
      limit = limit / 3,
    )
    results.sortByDescending { it.takenAtMillis }
    if (results.size > limit) results.subList(0, limit) else results
  }

  private fun queryVisualCollection(
    collection: Uri,
    mediaType: MediaType,
    limit: Int,
  ): List<MediaItem> {
    val items = mutableListOf<MediaItem>()
    val projection = buildList {
      add(MediaStore.MediaColumns._ID)
      add(MediaStore.MediaColumns.DATE_TAKEN)
      add(MediaStore.MediaColumns.DATE_ADDED)
      add(MediaStore.MediaColumns.DATE_MODIFIED)
      add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
      add(MediaStore.MediaColumns.WIDTH)
      add(MediaStore.MediaColumns.HEIGHT)
      add(MediaStore.MediaColumns.SIZE)
      if (mediaType == MediaType.VIDEO) {
        add(MediaStore.Video.VideoColumns.DURATION)
      }
    }.toTypedArray()

    val sortOrder = "${MediaStore.MediaColumns.DATE_TAKEN} DESC, ${MediaStore.MediaColumns.DATE_ADDED} DESC"
    val zoneId = ZoneId.systemDefault()

    context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
      val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
      val takenCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
      val addedCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
      val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
      val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
      val widthCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
      val heightCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
      val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
      val durationCol = if (mediaType == MediaType.VIDEO) {
        cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
      } else -1

      var count = 0
      while (cursor.moveToNext() && count < limit) {
        val id = cursor.getLong(idCol)
        val contentUri = ContentUris.withAppendedId(collection, id)
        val takenAt = resolveTimestampMillis(
          dateTakenMs = if (takenCol >= 0) cursor.getLong(takenCol) else 0L,
          dateAddedSec = if (addedCol >= 0) cursor.getLong(addedCol) else 0L,
          dateModifiedSec = if (modCol >= 0) cursor.getLong(modCol) else 0L,
        )
        val localDate = epochMillisToLocalDate(takenAt, zoneId)
        val album = if (bucketCol >= 0) cursor.getString(bucketCol) else null
        val w = if (widthCol >= 0) cursor.getInt(widthCol) else 0
        val h = if (heightCol >= 0) cursor.getInt(heightCol) else 0
        val fileBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
        val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L

        items += MediaItem(
          id = "ms_${mediaType.name.lowercase()}_$id",
          date = localDate,
          uri = contentUri.toString(),
          mediaType = mediaType,
          stampCaption = null,
          sortOrder = count,
          isCurated = false,
          isLocked = false,
          takenAtMillis = takenAt,
          albumName = album ?: "Camera Roll",
          locationName = null,
          width = w,
          height = h,
          durationMs = duration,
          fileSizeBytes = fileBytes,
        )
        count++
      }
    }
    return items
  }

  /**
   * Phase-2 lazy EXIF + Geocoder city lookup invoked on demand for a specific day/photo.
   */
  suspend fun resolveCityForPhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
      val targetUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        hasPermission(Manifest.permission.ACCESS_MEDIA_LOCATION)
      ) {
        MediaStore.setRequireOriginal(uri)
      } else {
        uri
      }
      val latLong = context.contentResolver.openInputStream(targetUri)?.use { stream ->
        ExifInterface(stream).latLong
      } ?: return@withContext null

      val key = "${(latLong[0] * 20).roundToInt()}_${(latLong[1] * 20).roundToInt()}"
      geoCache[key]?.let { return@withContext it }

      val city = reverseGeocodeCity(latLong[0], latLong[1])
      if (!city.isNullOrBlank()) {
        geoCache[key] = city
      }
      city
    }.getOrNull()
  }

  @Suppress("DEPRECATION")
  private suspend fun reverseGeocodeCity(lat: Double, lon: Double): String? {
    val geocoder = Geocoder(context, Locale.getDefault())
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      suspendCancellableCoroutine { cont ->
        geocoder.getFromLocation(lat, lon, 1) { addresses ->
          val addr = addresses.firstOrNull()
          val label = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
          if (cont.isActive) cont.resume(label)
        }
      }
    } else {
      val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
      addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
    }
  }

  suspend fun queryDeviceAudioTracks(limit: Int = 80): List<DeviceAudioTrack> =
    withContext(Dispatchers.IO) {
      if (!hasAudioReadPermission()) return@withContext emptyList()
      val tracks = mutableListOf<DeviceAudioTrack>()
      val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
      )
      val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
      val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
      context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        null,
        sortOrder,
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
        val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
        while (cursor.moveToNext() && tracks.size < limit) {
          val id = cursor.getLong(idCol)
          val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
          tracks += DeviceAudioTrack(
            id = "audio_$id",
            title = (if (titleCol >= 0) cursor.getString(titleCol) else null) ?: "Untitled Track",
            artist = (if (artistCol >= 0) cursor.getString(artistCol) else null)
              ?.takeIf { it != "<unknown>" } ?: "Unknown Artist",
            contentUri = uri.toString(),
            durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(1000L) else 180_000L,
          )
        }
      }
      tracks
    }
}

fun resolveTimestampMillis(
  dateTakenMs: Long,
  dateAddedSec: Long,
  dateModifiedSec: Long,
  fallbackNowMs: Long = System.currentTimeMillis(),
): Long = when {
  dateTakenMs > 0L -> dateTakenMs
  dateAddedSec > 0L -> dateAddedSec * 1000L
  dateModifiedSec > 0L -> dateModifiedSec * 1000L
  else -> fallbackNowMs
}

fun epochMillisToLocalDate(
  millis: Long,
  zoneId: ZoneId = ZoneId.systemDefault(),
): LocalDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
