package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class AttendanceLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.attendanceRecordQueries

    fun observeAttendanceByEmployee(
        employeeId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<CachedAttendanceRecord>> =
        queries.selectAttendanceByEmployeeAndDateRange(employeeId, startDate, endDate, ::mapAttendance)
            .asFlow()
            .mapToList(Dispatchers.Default)

    fun observeAttendanceByFarm(
        farmId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<CachedAttendanceRecord>> =
        queries.selectAttendanceByFarmAndDateRange(farmId, startDate, endDate, ::mapAttendance)
            .asFlow()
            .mapToList(Dispatchers.Default)

    fun getAttendanceByFarm(
        farmId: String,
        startDate: String,
        endDate: String,
    ): List<CachedAttendanceRecord> =
        queries.selectAttendanceByFarmAndDateRange(farmId, startDate, endDate, ::mapAttendance)
            .executeAsList()

    fun findByEmployeeAndDate(employeeId: String, date: String): CachedAttendanceRecord? =
        queries.selectAttendanceByEmployeeAndDate(employeeId, date, ::mapAttendance).executeAsOneOrNull()

    fun findByLocalId(localId: String): CachedAttendanceRecord? =
        queries.selectAttendanceByLocalId(localId, ::mapAttendance).executeAsOneOrNull()

    fun findByRemoteId(remoteId: String): CachedAttendanceRecord? =
        queries.selectAttendanceByRemoteId(remoteId, ::mapAttendance).executeAsOneOrNull()

    fun upsert(record: CachedAttendanceRecord) {
        queries.upsertAttendanceRecord(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            employee_id = record.employeeId,
            date = record.date,
            status = record.status,
            marked_by = record.markedBy,
            notes = record.notes,
            synced_at_epoch_ms = record.syncedAtEpochMs,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun replaceFarmSnapshot(
        farmId: String,
        startDate: String,
        endDate: String,
        records: List<CachedAttendanceRecord>,
    ) {
        queries.transaction {
            queries.clearSyncedAttendanceByFarmAndRange(farmId, startDate, endDate)
            records.forEach(::upsert)
        }
    }

    fun markSynced(
        localId: String,
        remoteId: String?,
        syncedAtEpochMs: Long?,
        updatedAtEpochMs: Long,
    ) {
        queries.markAttendanceSynced(
            remote_id = remoteId,
            synced_at_epoch_ms = syncedAtEpochMs,
            updated_at_epoch_ms = updatedAtEpochMs,
            local_id = localId,
        )
    }

    fun delete(localId: String) {
        queries.deleteAttendanceByLocalId(localId)
    }

    private fun mapAttendance(
        localId: String,
        remoteId: String?,
        farmId: String,
        employeeId: String,
        date: String,
        status: String,
        markedBy: String,
        notes: String?,
        syncedAtEpochMs: Long?,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedAttendanceRecord =
        CachedAttendanceRecord(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            employeeId = employeeId,
            date = date,
            status = status,
            markedBy = markedBy,
            notes = notes,
            syncedAtEpochMs = syncedAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )
}
