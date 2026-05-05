package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class SyncQueueLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.syncQueueQueries

    fun observePendingCount(): Flow<Long> =
        queries.countQueueItems().asFlow().mapToOne(Dispatchers.Default)

    fun observeQueue(): Flow<List<PendingSyncOperation>> =
        queries.selectAllQueueItems(::mapQueueItem).asFlow().mapToList(Dispatchers.Default)

    fun nextPending(): PendingSyncOperation? =
        queries.selectNextQueueItem(::mapQueueItem).executeAsOneOrNull()

    fun findByEntity(entityType: SyncEntityType, entityId: String): PendingSyncOperation? =
        queries.selectQueueItemByEntity(entityType.name, entityId, ::mapQueueItem).executeAsOneOrNull()

    fun upsert(item: PendingSyncOperation) {
        queries.upsertQueueItem(
            id = item.id,
            entity_type = item.entityType.name,
            entity_id = item.entityId,
            operation = item.operation.name,
            payload = item.payload,
            created_at_epoch_ms = item.createdAtEpochMs,
            updated_at_epoch_ms = item.updatedAtEpochMs,
            attempt_count = item.attemptCount,
            last_error = item.lastError,
        )
    }

    fun deleteById(id: String) {
        queries.deleteQueueItemById(id)
    }

    fun deleteByEntity(entityType: SyncEntityType, entityId: String) {
        queries.deleteQueueItemByEntity(entityType.name, entityId)
    }

    fun markFailure(id: String, attemptCount: Long, lastError: String?, updatedAtEpochMs: Long) {
        queries.markQueueItemFailure(
            attempt_count = attemptCount,
            last_error = lastError,
            updated_at_epoch_ms = updatedAtEpochMs,
            id = id,
        )
    }

    private fun mapQueueItem(
        id: String,
        entityType: String,
        entityId: String,
        operation: String,
        payload: String,
        createdAtEpochMs: Long,
        updatedAtEpochMs: Long,
        attemptCount: Long,
        lastError: String?,
    ): PendingSyncOperation =
        PendingSyncOperation(
            id = id,
            entityType = entityType.safeEnumValueOf<SyncEntityType>() ?: SyncEntityType.ATTENDANCE,
            entityId = entityId,
            operation = operation.safeEnumValueOf<SyncOperation>() ?: SyncOperation.UPSERT,
            payload = payload,
            createdAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            attemptCount = attemptCount,
            lastError = lastError,
        )
}
