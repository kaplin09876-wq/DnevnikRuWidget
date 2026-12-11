package com.example.dnevnikgrades.data

import com.example.dnevnikgrades.data.auth.DnevnikError
import com.example.dnevnikgrades.data.auth.TokenStore
import com.example.dnevnikgrades.data.db.MarkEntity
import com.example.dnevnikgrades.data.db.MarksDao
import com.example.dnevnikgrades.data.db.SyncMetaEntity
import com.example.dnevnikgrades.data.net.DnevnikMarksSource
import com.example.dnevnikgrades.data.net.ErrorMapper
import com.example.dnevnikgrades.data.net.MarkMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

sealed interface SyncResult {
    data class Success(val count: Int) : SyncResult
    data class Failure(val error: DnevnikError) : SyncResult
}

class MarksRepository(
    private val dao: MarksDao,
    private val tokenStore: TokenStore,
    private val realSource: DnevnikMarksSource,
    private val demoSource: DnevnikMarksSource
) {
    fun observeMarks(): Flow<List<MarkEntity>> = dao.observeAll()
    fun observeMeta(): Flow<SyncMetaEntity?> = dao.observeMeta()
    suspend fun currentMarks(): List<MarkEntity> = dao.getAll()
    suspend fun currentMeta(): SyncMetaEntity? = dao.getMeta()

    suspend fun sync(): SyncResult {
        val token = tokenStore.get() ?: return SyncResult.Failure(DnevnikError.NotLoggedIn)
        return try {
            val source = if (token == TokenStore.DEMO_TOKEN) demoSource else realSource
            val entities = source.fetchMarks(token).mapNotNull { MarkMapper.toEntity(it) }
            dao.replaceAll(entities)
            dao.upsertMeta(SyncMetaEntity(0, System.currentTimeMillis(), null))
            SyncResult.Success(entities.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val err = ErrorMapper.map(e)
            if (err is DnevnikError.TokenExpired) tokenStore.clear()
            val prev = dao.getMeta()
            dao.upsertMeta(SyncMetaEntity(0, prev?.lastSyncAt ?: 0L, err.message))
            SyncResult.Failure(err)
        }
    }
}
