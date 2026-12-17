package com.omoide.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    DayEntryEntity::class,
    MediaItemEntity::class,
    AudioMemoEntity::class,
    SoundtrackEntity::class,
    NoteEntryEntity::class,
    MemorySearchFtsEntity::class,
  ],
  version = 1,
  exportSchema = true,
)
abstract class OmoideDatabase : RoomDatabase() {
  abstract fun omoideDao(): OmoideDao

  companion object {
    fun build(context: Context): OmoideDatabase =
      Room.databaseBuilder(
        context.applicationContext,
        OmoideDatabase::class.java,
        "omoide_museum.db",
      ).fallbackToDestructiveMigration(dropAllTables = true)
        .build()
  }
}
