package com.example.dnevnikgrades.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MarksDao {
    @Query("SELECT * FROM marks ORDER BY date DESC")
    abstract fun observeAll(): Flow<List<MarkEntity>>

    @Query("SELECT * FROM marks ORDER BY date DESC")
    abstract suspend fun getAll(): List<MarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<MarkEntity>)

    @Query("DELETE FROM marks")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(items: List<MarkEntity>) {
        deleteAll()
        insertAll(items)
    }

    @Query("SELECT * FROM sync_meta WHERE id = 0")
    abstract fun observeMeta(): Flow<SyncMetaEntity?>

    @Query("SELECT * FROM sync_meta WHERE id = 0")
    abstract suspend fun getMeta(): SyncMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMeta(meta: SyncMetaEntity)
}
