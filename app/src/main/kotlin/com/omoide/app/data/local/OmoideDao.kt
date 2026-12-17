package com.omoide.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OmoideDao {
  // Day Entries
  @Query("SELECT * FROM day_entries WHERE dateIso BETWEEN :startIso AND :endIso")
  fun observeDayEntriesInRange(startIso: String, endIso: String): Flow<List<DayEntryEntity>>

  @Query("SELECT * FROM day_entries")
  fun observeAllDayEntries(): Flow<List<DayEntryEntity>>

  @Query("SELECT * FROM day_entries WHERE dateIso = :dateIso LIMIT 1")
  fun observeDayEntry(dateIso: String): Flow<DayEntryEntity?>

  @Query("SELECT * FROM day_entries WHERE dateIso = :dateIso LIMIT 1")
  suspend fun getDayEntry(dateIso: String): DayEntryEntity?

  @Query("SELECT * FROM day_entries ORDER BY dateIso DESC")
  suspend fun getAllDayEntries(): List<DayEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDayEntry(entry: DayEntryEntity)

  // Media Items
  @Query("SELECT * FROM media_items WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY sortOrder ASC, takenAtMillis DESC")
  fun observeMediaInRange(startIso: String, endIso: String): Flow<List<MediaItemEntity>>

  @Query("SELECT * FROM media_items WHERE dateIso = :dateIso ORDER BY isCurated DESC, sortOrder ASC, takenAtMillis DESC")
  fun observeMediaForDate(dateIso: String): Flow<List<MediaItemEntity>>

  @Query("SELECT * FROM media_items ORDER BY takenAtMillis DESC")
  fun observeAllMedia(): Flow<List<MediaItemEntity>>

  @Query("SELECT * FROM media_items WHERE monthDayKey = :monthDayKey AND dateIso != :todayIso ORDER BY takenAtMillis DESC LIMIT 60")
  fun observeOnThisDayMedia(monthDayKey: String, todayIso: String): Flow<List<MediaItemEntity>>

  @Query("SELECT * FROM media_items WHERE triageState = 'TRASH_QUEUED' ORDER BY takenAtMillis DESC")
  fun observeTrashQueuedMedia(): Flow<List<MediaItemEntity>>

  @Query("SELECT * FROM media_items ORDER BY takenAtMillis DESC")
  suspend fun getAllMedia(): List<MediaItemEntity>

  @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
  suspend fun getMediaById(id: String): MediaItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMediaItems(items: List<MediaItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMediaItem(item: MediaItemEntity)

  @Query("DELETE FROM media_items WHERE id = :id")
  suspend fun deleteMediaById(id: String)

  @Query("DELETE FROM media_items WHERE id IN (:ids)")
  suspend fun deleteMediaByIds(ids: List<String>)

  // Audio Memos
  @Query("SELECT * FROM audio_memos WHERE dateIso BETWEEN :startIso AND :endIso")
  fun observeAudioInRange(startIso: String, endIso: String): Flow<List<AudioMemoEntity>>

  @Query("SELECT * FROM audio_memos WHERE dateIso = :dateIso ORDER BY createdAtMillis DESC")
  fun observeAudioForDate(dateIso: String): Flow<List<AudioMemoEntity>>

  @Query("SELECT COUNT(*) FROM audio_memos")
  fun observeAudioMemoCount(): Flow<Int>

  @Query("SELECT * FROM audio_memos WHERE id = :id LIMIT 1")
  suspend fun getAudioById(id: String): AudioMemoEntity?

  @Query("SELECT * FROM audio_memos ORDER BY createdAtMillis DESC")
  suspend fun getAllAudioMemos(): List<AudioMemoEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAudioMemo(memo: AudioMemoEntity)

  @Query("DELETE FROM audio_memos WHERE id = :id")
  suspend fun deleteAudioMemoById(id: String)

  // Soundtracks
  @Query("SELECT * FROM soundtracks WHERE dateIso BETWEEN :startIso AND :endIso")
  fun observeSoundtracksInRange(startIso: String, endIso: String): Flow<List<SoundtrackEntity>>

  @Query("SELECT * FROM soundtracks WHERE dateIso = :dateIso LIMIT 1")
  fun observeSoundtrackForDate(dateIso: String): Flow<SoundtrackEntity?>

  @Query("SELECT * FROM soundtracks")
  suspend fun getAllSoundtracks(): List<SoundtrackEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSoundtrack(soundtrack: SoundtrackEntity)

  @Query("DELETE FROM soundtracks WHERE dateIso = :dateIso")
  suspend fun deleteSoundtrackForDate(dateIso: String)

  // Notes
  @Query("SELECT * FROM notes WHERE dateIso BETWEEN :startIso AND :endIso")
  fun observeNotesInRange(startIso: String, endIso: String): Flow<List<NoteEntryEntity>>

  @Query("SELECT * FROM notes WHERE dateIso = :dateIso ORDER BY updatedAtMillis DESC")
  fun observeNotesForDate(dateIso: String): Flow<List<NoteEntryEntity>>

  @Query("SELECT * FROM notes ORDER BY updatedAtMillis DESC")
  suspend fun getAllNotes(): List<NoteEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: NoteEntryEntity)

  @Query("DELETE FROM notes WHERE id = :id")
  suspend fun deleteNoteById(id: String)

  // FTS4 Incremental Search Index
  @Query("SELECT rowid, * FROM memory_search_fts WHERE memory_search_fts MATCH :ftsQuery LIMIT 80")
  fun searchFts(ftsQuery: String): Flow<List<MemorySearchFtsEntity>>

  @Query("SELECT rowid, * FROM memory_search_fts ORDER BY dateIso DESC LIMIT 50")
  fun observeRecentSearchEntries(): Flow<List<MemorySearchFtsEntity>>

  @Query("SELECT COUNT(*) FROM memory_search_fts")
  suspend fun getSearchIndexCount(): Int

  @Query("DELETE FROM memory_search_fts WHERE entryId = :entryId")
  suspend fun deleteSearchEntryById(entryId: String)

  @Query("DELETE FROM memory_search_fts WHERE entryId IN (:entryIds)")
  suspend fun deleteSearchEntriesByIds(entryIds: List<String>)

  @Query("DELETE FROM memory_search_fts")
  suspend fun clearSearchIndex()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSearchEntries(entries: List<MemorySearchFtsEntity>)

  @Transaction
  suspend fun upsertSearchEntry(entry: MemorySearchFtsEntity) {
    deleteSearchEntryById(entry.entryId)
    insertSearchEntries(listOf(entry))
  }

  @Transaction
  suspend fun upsertSearchEntries(entries: List<MemorySearchFtsEntity>) {
    if (entries.isEmpty()) return
    entries.chunked(200).forEach { chunk ->
      deleteSearchEntriesByIds(chunk.map { it.entryId })
      insertSearchEntries(chunk)
    }
  }

  @Transaction
  suspend fun replaceSearchIndex(entries: List<MemorySearchFtsEntity>) {
    clearSearchIndex()
    if (entries.isNotEmpty()) {
      insertSearchEntries(entries)
    }
  }
}
