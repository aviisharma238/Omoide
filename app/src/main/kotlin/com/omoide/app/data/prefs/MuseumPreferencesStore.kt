package com.omoide.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.omoide.app.data.model.MuseumPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.omoideDataStore by preferencesDataStore(name = "omoide_museum_prefs")

class MuseumPreferencesStore(private val context: Context) {

  private object Keys {
    val MUSEUM_TITLE = stringPreferencesKey("museum_title")
    val AUTO_POPULATE = booleanPreferencesKey("auto_populate_gallery")
    val BOARD_GRID_MODE = booleanPreferencesKey("board_grid_mode")
    val MULTI_MONTH_CALENDAR = booleanPreferencesKey("multi_month_calendar")
    val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
    val FREED_BYTES_TOTAL = longPreferencesKey("freed_bytes_total")
  }

  val preferences: Flow<MuseumPreferences> = context.omoideDataStore.data.map { prefs ->
    MuseumPreferences(
      museumTitle = prefs[Keys.MUSEUM_TITLE] ?: "YOUR MUSEUM",
      autoPopulateFromGallery = prefs[Keys.AUTO_POPULATE] ?: true,
      boardGridMode = prefs[Keys.BOARD_GRID_MODE] ?: false,
      multiMonthCalendarMode = prefs[Keys.MULTI_MONTH_CALENDAR] ?: true,
      biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: true,
      freedBytesTotal = prefs[Keys.FREED_BYTES_TOTAL] ?: 0L,
    )
  }

  suspend fun setMuseumTitle(title: String) {
    val trimmed = title.trim().ifBlank { "YOUR MUSEUM" }
    context.omoideDataStore.edit { it[Keys.MUSEUM_TITLE] = trimmed }
  }

  suspend fun setAutoPopulateFromGallery(enabled: Boolean) {
    context.omoideDataStore.edit { it[Keys.AUTO_POPULATE] = enabled }
  }

  suspend fun setBoardGridMode(gridMode: Boolean) {
    context.omoideDataStore.edit { it[Keys.BOARD_GRID_MODE] = gridMode }
  }

  suspend fun setMultiMonthCalendarMode(multiMonth: Boolean) {
    context.omoideDataStore.edit { it[Keys.MULTI_MONTH_CALENDAR] = multiMonth }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    context.omoideDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
  }

  suspend fun addFreedBytes(bytes: Long) {
    if (bytes <= 0L) return
    context.omoideDataStore.edit { prefs ->
      val current = prefs[Keys.FREED_BYTES_TOTAL] ?: 0L
      prefs[Keys.FREED_BYTES_TOTAL] = current + bytes
    }
  }
}
