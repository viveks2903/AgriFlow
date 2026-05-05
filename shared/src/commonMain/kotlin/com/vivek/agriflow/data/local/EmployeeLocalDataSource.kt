package com.vivek.agriflow.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class EmployeeLocalDataSource(
    localDatabase: LocalDatabase,
) {
    private val queries = localDatabase.database.employeeQueries

    fun observeEmployees(
        farmId: String,
        activeOnly: Boolean = false,
    ): Flow<List<CachedEmployee>> = employeeQuery(farmId, activeOnly).asFlow().mapToList(Dispatchers.Default)

    fun getEmployees(
        farmId: String,
        activeOnly: Boolean = false,
    ): List<CachedEmployee> = employeeQuery(farmId, activeOnly).executeAsList()

    fun findByLocalId(localId: String): CachedEmployee? =
        queries.selectEmployeeByLocalId(localId, ::mapEmployee).executeAsOneOrNull()

    fun findByRemoteId(remoteId: String): CachedEmployee? =
        queries.selectEmployeeByRemoteId(remoteId, ::mapEmployee).executeAsOneOrNull()

    fun upsert(record: CachedEmployee) {
        queries.upsertEmployee(
            local_id = record.localId,
            remote_id = record.remoteId,
            farm_id = record.farmId,
            name = record.name,
            phone = record.phone,
            role = record.role,
            daily_wage = record.dailyWage,
            join_date = record.joinDate,
            is_active = record.isActive,
            updated_at_epoch_ms = record.updatedAtEpochMs,
            is_synced = record.isSynced,
            is_deleted = record.isDeleted,
        )
    }

    fun replaceFarmSnapshot(farmId: String, employees: List<CachedEmployee>) {
        queries.transaction {
            queries.clearSyncedEmployeesByFarm(farmId)
            employees.forEach(::upsert)
        }
    }

    fun markDeleted(localId: String, updatedAtEpochMs: Long) {
        queries.markEmployeeDeleted(updatedAtEpochMs, localId)
    }

    fun markSynced(localId: String, remoteId: String?, updatedAtEpochMs: Long, isDeleted: Boolean = false) {
        queries.markEmployeeSynced(
            remote_id = remoteId,
            is_synced = true,
            updated_at_epoch_ms = updatedAtEpochMs,
            is_deleted = isDeleted,
            local_id = localId,
        )
    }

    fun delete(localId: String) {
        queries.deleteEmployeeByLocalId(localId)
    }

    private fun employeeQuery(farmId: String, activeOnly: Boolean) =
        if (activeOnly) queries.selectActiveEmployeesByFarm(farmId, ::mapEmployee)
        else queries.selectEmployeesByFarm(farmId, ::mapEmployee)

    private fun mapEmployee(
        localId: String,
        remoteId: String?,
        farmId: String,
        name: String,
        phone: String?,
        role: String,
        dailyWage: Double,
        joinDate: String,
        isActive: Boolean,
        updatedAtEpochMs: Long,
        isSynced: Boolean,
        isDeleted: Boolean,
    ): CachedEmployee =
        CachedEmployee(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            name = name,
            phone = phone,
            role = role,
            dailyWage = dailyWage,
            joinDate = joinDate,
            isActive = isActive,
            updatedAtEpochMs = updatedAtEpochMs,
            isSynced = isSynced,
            isDeleted = isDeleted,
        )
}
