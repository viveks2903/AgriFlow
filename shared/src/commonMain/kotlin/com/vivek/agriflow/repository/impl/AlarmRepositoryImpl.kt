package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.local.AlarmLocalDataSource
import com.vivek.agriflow.data.local.CachedFieldAlarm
import com.vivek.agriflow.data.local.SyncEntityType
import com.vivek.agriflow.data.local.SyncOperation
import com.vivek.agriflow.data.local.generateLocalId
import com.vivek.agriflow.data.remote.AlarmRemoteDataSource
import com.vivek.agriflow.data.sync.AlarmSyncPayload
import com.vivek.agriflow.data.sync.SyncManager
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.notifications.AlarmScheduler
import com.vivek.agriflow.repository.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AlarmRepositoryImpl(
    private val appScope: CoroutineScope,
    private val json: Json,
    private val local: AlarmLocalDataSource,
    private val remote: AlarmRemoteDataSource,
    private val syncManager: SyncManager,
    private val scheduler: AlarmScheduler,
) : AlarmRepository {

    override fun observeAlarms(farmId: String): Flow<List<FieldAlarm>> =
        local.observeAlarms(farmId).map { alarms -> alarms.map(CachedFieldAlarm::toDomain) }

    override suspend fun refreshAlarms(farmId: String): Result<Unit> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val cachedBeforeRefresh = local.getAlarms(farmId)
        val remoteAlarms = remote.getAlarms(farmId)
        val cached = remoteAlarms.map { alarm ->
            val existing = local.findByRemoteId(alarm.id) ?: local.findByLocalId(alarm.id)
            CachedFieldAlarm(
                localId = existing?.localId ?: alarm.id,
                remoteId = alarm.id,
                farmId = alarm.farmId,
                fieldId = alarm.fieldId,
                title = alarm.title,
                activityType = alarm.activity.name,
                scheduledAt = alarm.scheduledAt.toString(),
                recurrenceDays = alarm.recurrenceDays?.toLong(),
                weatherCondition = alarm.weatherCondition,
                isAiSuggested = alarm.isAiSuggested,
                basedOnYear = alarm.basedOnYear?.toLong(),
                notes = alarm.notes,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }

        val refreshedLocalIds = cached.mapTo(mutableSetOf()) { it.localId }
        cachedBeforeRefresh
            .filter { it.isSynced && it.localId !in refreshedLocalIds }
            .forEach { scheduler.cancel(it.localId) }

        local.replaceFarmSnapshot(farmId, cached)
        cached.map(CachedFieldAlarm::toDomain).forEach(scheduler::schedule)
    }

    override suspend fun getAlarms(farmId: String): Result<List<FieldAlarm>> = runCatching {
        val cachedAlarms = local.getAlarms(farmId).map(CachedFieldAlarm::toDomain)
        if (cachedAlarms.isNotEmpty()) {
            appScope.launch { refreshAlarms(farmId) }
            cachedAlarms
        } else {
            refreshAlarms(farmId).getOrThrow()
            local.getAlarms(farmId).map(CachedFieldAlarm::toDomain)
        }
    }

    override suspend fun createAlarm(alarm: FieldAlarm): Result<FieldAlarm> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val localId = alarm.id.takeIf(String::isNotBlank) ?: generateLocalId("alarm")
        val cached = CachedFieldAlarm(
            localId = localId,
            remoteId = null,
            farmId = alarm.farmId,
            fieldId = alarm.fieldId,
            title = alarm.title,
            activityType = alarm.activity.name,
            scheduledAt = alarm.scheduledAt.toString(),
            recurrenceDays = alarm.recurrenceDays?.toLong(),
            weatherCondition = alarm.weatherCondition,
            isAiSuggested = alarm.isAiSuggested,
            basedOnYear = alarm.basedOnYear?.toLong(),
            notes = alarm.notes,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        local.upsert(cached)
        scheduler.schedule(cached.toDomain())
        syncManager.enqueue(
            entityType = SyncEntityType.ALARM,
            entityId = localId,
            operation = SyncOperation.CREATE,
            payload = json.encodeToString(cached.toSyncPayload()),
        )
        cached.toDomain()
    }

    override suspend fun updateAlarm(alarm: FieldAlarm): Result<FieldAlarm> = runCatching {
        val existing = local.findByLocalId(alarm.id) ?: local.findByRemoteId(alarm.id)
            ?: error("Alarm not found in local cache")
        val now = Clock.System.now().toEpochMilliseconds()
        val updated = existing.copy(
            farmId = alarm.farmId,
            fieldId = alarm.fieldId,
            title = alarm.title,
            activityType = alarm.activity.name,
            scheduledAt = alarm.scheduledAt.toString(),
            recurrenceDays = alarm.recurrenceDays?.toLong(),
            weatherCondition = alarm.weatherCondition,
            isAiSuggested = alarm.isAiSuggested,
            basedOnYear = alarm.basedOnYear?.toLong(),
            notes = alarm.notes,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        local.upsert(updated)
        scheduler.cancel(existing.localId)
        scheduler.schedule(updated.toDomain())
        syncManager.enqueue(
            entityType = SyncEntityType.ALARM,
            entityId = updated.localId,
            operation = SyncOperation.UPDATE,
            payload = json.encodeToString(updated.toSyncPayload()),
        )
        updated.toDomain()
    }

    override suspend fun deleteAlarm(id: String): Result<Unit> = runCatching {
        val existing = local.findByLocalId(id) ?: local.findByRemoteId(id)
            ?: error("Alarm not found in local cache")
        val now = Clock.System.now().toEpochMilliseconds()
        scheduler.cancel(existing.localId)
        if (existing.remoteId == null) {
            local.delete(existing.localId)
            syncManager.remove(SyncEntityType.ALARM, existing.localId)
        } else {
            local.markDeleted(existing.localId, now)
            syncManager.enqueue(
                entityType = SyncEntityType.ALARM,
                entityId = existing.localId,
                operation = SyncOperation.DELETE,
                payload = json.encodeToString(existing.copy(updatedAtEpochMs = now).toSyncPayload()),
            )
        }
    }

    override suspend fun getAiSuggestions(farmId: String, fieldId: String): Result<List<FieldAlarm>> = runCatching {
        remote.getAiSuggestions(farmId, fieldId)
    }
}

private fun CachedFieldAlarm.toSyncPayload(): AlarmSyncPayload =
    AlarmSyncPayload(
        localId = localId,
        remoteId = remoteId,
        farmId = farmId,
        fieldId = fieldId,
        title = title,
        activityType = activityType,
        scheduledAt = scheduledAt,
        recurrenceDays = recurrenceDays?.toInt(),
        weatherCondition = weatherCondition,
        isAiSuggested = isAiSuggested,
        basedOnYear = basedOnYear?.toInt(),
        notes = notes,
        updatedAtEpochMs = updatedAtEpochMs,
    )
