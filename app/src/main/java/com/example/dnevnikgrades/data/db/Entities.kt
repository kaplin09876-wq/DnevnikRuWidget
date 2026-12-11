package com.example.dnevnikgrades.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

const val HOMEWORK_TYPE = "Домашняя работа"

@Entity(tableName = "marks")
data class MarkEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val value: Int,
    /** epoch millis, начало дня оценки */
    val date: Long,
    val type: String
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val id: Int = 0,
    val lastSyncAt: Long = 0L,
    val lastError: String? = null
)
