package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class AlarmLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.fieldAlarmQueries

    fun observeAlarms(farmId: String): Flow<List<CachedFieldAlarm>> =
        queries.selectAlarmsByFarm(farmId, ::mapAlarm).asFlow().mapToList(Dispatchers.Default)

    fun getAlarms(farmId: String): List<CachedFieldAlarm> =
        queries.selectAlarmsByFarm(farmId, ::mapAlarm).executeAsList()

    fun findByLocalId(localId: String): CachedFieldAlarm? =
        queries.selectAlarmByLocalId(localId, ::mapAlarm).executeAsOneOrNull()

    fun findByRemoteId(remoteId: String): CachedFieldAlarm? =
        queries.selectAlarmByRemoteId(remoteId, ::mapAlarm).executeAsOneOrNull()

    fun upsert(record: CachedFieldAlarm) {
        queries.upsertAlarm(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            field_id = record.fieldId,
            title = record.title,
            activity_type = record.activityType,
            scheduled_at = record.scheduledAt,
            recurrence_days = record.recurrenceDays,
            weather_condition = record.weatherCondition,
            is_ai_suggested = record.isAiSuggested,
            based_on_year = record.basedOnYear,
            notes = record.notes,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun replaceFarmSnapshot(farmId: String, alarms: List<CachedFieldAlarm>) {
        queries.transaction {
            queries.clearSyncedAlarmsByFarm(farmId)
            alarms.forEach(::upsert)
        }
    }

    fun markDeleted(localId: String, updatedAtEpochMs: Long) {
        queries.markAlarmDeleted(updatedAtEpochMs, localId)
    }

    fun markSynced(localId: String, remoteId: String?, updatedAtEpochMs: Long, isDeleted: Boolean = false) {
        queries.markAlarmSynced(
            remote_id = remoteId,
            is_synced = true,
            updated_at_epoch_ms = updatedAtEpochMs,
            is_deleted = isDeleted,
            local_id = localId,
        )
    }

    fun delete(localId: String) {
        queries.deleteAlarmByLocalId(localId)
    }

    private fun mapAlarm(
        localId: String,
        remoteId: String?,
        farmId: String,
        fieldId: String,
        title: String,
        activityType: String,
        scheduledAt: String,
        recurrenceDays: Long?,
        weatherCondition: String?,
        isAiSuggested: Boolean,
        basedOnYear: Long?,
        notes: String?,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedFieldAlarm =
        CachedFieldAlarm(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            fieldId = fieldId,
            title = title,
            activityType = activityType,
            scheduledAt = scheduledAt,
            recurrenceDays = recurrenceDays,
            weatherCondition = weatherCondition,
            isAiSuggested = isAiSuggested,
            basedOnYear = basedOnYear,
            notes = notes,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )
}
