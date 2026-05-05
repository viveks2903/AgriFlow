package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class FieldLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.fieldQueries

    fun observeFields(farmId: String): Flow<List<CachedField>> =
        queries.selectFieldsByFarm(farmId, ::mapField).asFlow().mapToList(Dispatchers.Default)

    fun getFields(farmId: String): List<CachedField> =
        queries.selectFieldsByFarm(farmId, ::mapField).executeAsList()

    fun findByLocalId(localId: String): CachedField? =
        queries.selectFieldByLocalId(localId, ::mapField).executeAsOneOrNull()

    fun findByRemoteId(remoteId: String): CachedField? =
        queries.selectFieldByRemoteId(remoteId, ::mapField).executeAsOneOrNull()

    fun upsert(record: CachedField) {
        queries.upsertField(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            name = record.name,
            area_acres = record.areaAcres,
            soil_type = record.soilType,
            gps_polygon = record.gpsPolygon,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun replaceFarmSnapshot(farmId: String, fields: List<CachedField>) {
        queries.transaction {
            queries.clearSyncedFieldsByFarm(farmId)
            fields.forEach(::upsert)
        }
    }

    fun delete(localId: String) {
        queries.deleteFieldByLocalId(localId)
    }

    private fun mapField(
        localId: String,
        remoteId: String?,
        farmId: String,
        name: String,
        areaAcres: Double,
        soilType: String,
        gpsPolygon: String?,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedField =
        CachedField(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            name = name,
            areaAcres = areaAcres,
            soilType = soilType,
            gpsPolygon = gpsPolygon,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )
}
