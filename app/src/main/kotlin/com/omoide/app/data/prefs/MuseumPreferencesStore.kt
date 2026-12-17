package com.omoide.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    val HAS_SEEDED_DEMO = booleanPreferencesKey("has_seeded_demo")
    val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
  }

  val preferences: Flow<MuseumPreferences> = context.omoideDataStore.data.map { prefs ->
    MuseumPreferences(
      museumTitle = prefs[Keys.MUSEUM_TITLE] ?: "YOUR MUSEUM",
      autoPopulateFromGallery = prefs[Keys.AUTO_POPULATE] ?: true,
      boardGridMode = prefs[Keys.BOARD_GRID_MODE] ?: false,
      hasSeededDemo = prefs[Keys.HAS_SEEDED_DEMO] ?: false,
      biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: true,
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

  suspend fun markDemoSeeded(seeded: Boolean = true) {
    context.omoideDataStore.edit { it[Keys.HAS_SEEDED_DEMO] = seeded }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    context.omoideDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
  }
}
