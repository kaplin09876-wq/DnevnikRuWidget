package com.example.dnevnikgrades.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [MarkEntity::class, SyncMetaEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun marksDao(): MarksDao
}
