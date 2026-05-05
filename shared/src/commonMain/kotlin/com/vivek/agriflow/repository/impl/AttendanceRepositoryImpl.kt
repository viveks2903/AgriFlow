package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.calculator.SalaryCalculator
import com.vivek.agriflow.data.local.AttendanceLocalDataSource
import com.vivek.agriflow.data.local.CachedAttendanceRecord
import com.vivek.agriflow.data.local.CachedEmployee
import com.vivek.agriflow.data.local.EmployeeLocalDataSource
import com.vivek.agriflow.data.local.currentMonthKey
import com.vivek.agriflow.data.local.generateLocalId
import com.vivek.agriflow.data.local.monthRange
import com.vivek.agriflow.data.remote.AttendanceRemoteDataSource
import com.vivek.agriflow.data.sync.AttendanceSyncPayload
import com.vivek.agriflow.data.sync.EmployeeSyncPayload
import com.vivek.agriflow.data.sync.SyncManager
import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.domain.models.SalaryCalculation
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.network.dto.BulkMarkAttendanceRequest
import com.vivek.agriflow.network.dto.EmployeeAttendanceSummary
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.repository.AttendanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AttendanceRepositoryImpl(
    private val appScope: CoroutineScope,
    private val json: Json,
    private val employeeLocal: EmployeeLocalDataSource,
    private val attendanceLocal: AttendanceLocalDataSource,
    private val remote: AttendanceRemoteDataSource,
    private val syncManager: SyncManager,
) : AttendanceRepository {

    override fun observeEmployees(farmId: String): Flow<List<Employee>> =
        employeeLocal.observeEmployees(farmId, activeOnly = true).map { employees ->
            employees.map(CachedEmployee::toDomain)
        }

    override fun observeAttendanceSummary(farmId: String, month: String): Flow<AttendanceSummaryResponse> {
        val normalizedMonth = month.ifBlank { currentMonthKey() }
        val range = monthRange(normalizedMonth)
        return combine(
            employeeLocal.observeEmployees(farmId, activeOnly = true),
            attendanceLocal.observeAttendanceByFarm(farmId, range.start, range.end),
        ) { employees, records ->
            AttendanceSummaryResponse(
                farmId = farmId,
                month = normalizedMonth,
                employees = employees.map { employee ->
                    val employeeIds = setOfNotNull(employee.localId, employee.remoteId)
                    val relevant = records.filter { it.employeeId in employeeIds }
                    val present = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.PRESENT.name }
                    val absent = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.ABSENT.name }
                    val half = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.HALF_DAY.name }
                    val leave = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.LEAVE.name }
                    EmployeeAttendanceSummary(
                        employeeId = employee.remoteId ?: employee.localId,
                        employeeName = employee.name,
                        presentDays = present,
                        absentDays = absent,
                        halfDays = half,
                        leaveDays = leave,
                        totalAmount = present * employee.dailyWage + half * employee.dailyWage / 2.0,
                    )
                },
            )
        }
    }

    override fun observeAttendanceHistory(employeeId: String, month: String?): Flow<List<AttendanceRecord>> {
        val range = monthRange(month)
        return attendanceLocal.observeAttendanceByEmployee(employeeId, range.start, range.end)
            .map { records -> records.map(CachedAttendanceRecord::toDomain) }
    }

    override suspend fun refreshEmployees(farmId: String): Result<Unit> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val remoteEmployees = remote.getEmployees(farmId)
        val cached = remoteEmployees.map { employee ->
            val existing = employeeLocal.findByRemoteId(employee.id)
            CachedEmployee(
                localId = existing?.localId ?: employee.id,
                remoteId = employee.id,
                farmId = employee.farmId,
                name = employee.name,
                phone = employee.phone.ifBlank { null },
                role = employee.role,
                dailyWage = employee.dailyWage,
                joinDate = employee.joinDate.toString(),
                isActive = employee.isActive,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }
        employeeLocal.replaceFarmSnapshot(farmId, cached)
    }

    override suspend fun refreshAttendanceMonth(farmId: String, month: String): Result<Unit> = runCatching {
        val normalizedMonth = month.ifBlank { currentMonthKey() }
        val range = monthRange(normalizedMonth)
        val now = Clock.System.now().toEpochMilliseconds()
        val remoteRecords = remote.getFarmAttendanceRecords(farmId, normalizedMonth)
        val cached = remoteRecords.map { record ->
            val employee = employeeLocal.findByRemoteId(record.employeeId)
            val existing = attendanceLocal.findByRemoteId(record.id)
                ?: attendanceLocal.findByEmployeeAndDate(record.employeeId, record.date.toString())
                ?: employee?.localId?.let { attendanceLocal.findByEmployeeAndDate(it, record.date.toString()) }
            CachedAttendanceRecord(
                localId = existing?.localId ?: generateLocalId("attendance"),
                remoteId = record.id,
                farmId = farmId,
                employeeId = employee?.remoteId ?: employee?.localId ?: record.employeeId,
                date = record.date.toString(),
                status = record.status.name,
                markedBy = record.markedBy,
                notes = record.notes,
                syncedAtEpochMs = now,
                updatedAtEpochMs = now,
                isSynced = true,
                isDeleted = false,
            )
        }
        attendanceLocal.replaceFarmSnapshot(farmId, range.start, range.end, cached)
    }

    override suspend fun getEmployees(farmId: String): Result<List<Employee>> = runCatching {
        val local = employeeLocal.getEmployees(farmId, activeOnly = true).map(CachedEmployee::toDomain)
        if (local.isNotEmpty()) {
            appScope.launch { refreshEmployees(farmId) }
            local
        } else {
            refreshEmployees(farmId).getOrThrow()
            employeeLocal.getEmployees(farmId, activeOnly = true).map(CachedEmployee::toDomain)
        }
    }

    override suspend fun addEmployee(farmId: String, employee: Employee): Result<Employee> = runCatching {
        val now = Clock.System.now().toEpochMilliseconds()
        val existing = employee.id.takeIf(String::isNotBlank)?.let {
            employeeLocal.findByRemoteId(it) ?: employeeLocal.findByLocalId(it)
        }
        val localId = existing?.localId ?: generateLocalId("employee")
        val remoteId = existing?.remoteId ?: employee.id.takeIf { it.isNotBlank() && it != localId }
        val cached = CachedEmployee(
            localId = localId,
            remoteId = remoteId,
            farmId = farmId,
            name = employee.name,
            phone = employee.phone.ifBlank { null },
            role = employee.role,
            dailyWage = employee.dailyWage,
            joinDate = employee.joinDate.toString(),
            isActive = employee.isActive,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        employeeLocal.upsert(cached)
        syncManager.enqueue(
            entityType = com.vivek.agriflow.data.local.SyncEntityType.EMPLOYEE,
            entityId = localId,
            operation = if (remoteId == null) com.vivek.agriflow.data.local.SyncOperation.CREATE else com.vivek.agriflow.data.local.SyncOperation.UPDATE,
            payload = json.encodeToString(
                EmployeeSyncPayload(
                    localId = localId,
                    remoteId = remoteId,
                    farmId = farmId,
                    name = employee.name,
                    phone = employee.phone.ifBlank { null },
                    role = employee.role,
                    dailyWage = employee.dailyWage,
                    joinDate = employee.joinDate.toString(),
                    isActive = employee.isActive,
                    updatedAtEpochMs = now,
                )
            ),
        )
        cached.toDomain()
    }

    override suspend fun updateEmployee(employee: Employee): Result<Employee> =
        addEmployee(employee.farmId, employee)

    override suspend fun deactivateEmployee(id: String): Result<Unit> = runCatching {
        val existing = employeeLocal.findByRemoteId(id) ?: employeeLocal.findByLocalId(id)
            ?: error("Employee not found in local cache")
        val now = Clock.System.now().toEpochMilliseconds()
        val updated = existing.copy(
            isActive = false,
            updatedAtEpochMs = now,
            isSynced = false,
        )
        employeeLocal.upsert(updated)
        syncManager.enqueue(
            entityType = com.vivek.agriflow.data.local.SyncEntityType.EMPLOYEE,
            entityId = updated.localId,
            operation = com.vivek.agriflow.data.local.SyncOperation.UPDATE,
            payload = json.encodeToString(
                EmployeeSyncPayload(
                    localId = updated.localId,
                    remoteId = updated.remoteId,
                    farmId = updated.farmId,
                    name = updated.name,
                    phone = updated.phone,
                    role = updated.role,
                    dailyWage = updated.dailyWage,
                    joinDate = updated.joinDate,
                    isActive = false,
                    updatedAtEpochMs = now,
                )
            ),
        )
    }

    override suspend fun markAttendance(request: MarkAttendanceRequest): Result<AttendanceRecord> = runCatching {
        val employee = employeeLocal.findByRemoteId(request.employeeId) ?: employeeLocal.findByLocalId(request.employeeId)
            ?: error("Employee must be cached before attendance can be marked offline")
        val now = request.updatedAtEpochMs ?: Clock.System.now().toEpochMilliseconds()
        val existing = attendanceKeysFor(employee, request.employeeId)
            .mapNotNull { attendanceLocal.findByEmployeeAndDate(it, request.date) }
            .firstOrNull()
        val cached = CachedAttendanceRecord(
            localId = existing?.localId ?: generateLocalId("attendance"),
            remoteId = existing?.remoteId,
            farmId = employee.farmId,
            employeeId = employee.remoteId ?: employee.localId,
            date = request.date,
            status = request.status.name,
            markedBy = request.markedBy ?: existing?.markedBy ?: "offline-user",
            notes = request.notes,
            syncedAtEpochMs = existing?.syncedAtEpochMs,
            updatedAtEpochMs = now,
            isSynced = false,
            isDeleted = false,
        )
        attendanceLocal.upsert(cached)
        syncManager.enqueue(
            entityType = com.vivek.agriflow.data.local.SyncEntityType.ATTENDANCE,
            entityId = cached.localId,
            operation = com.vivek.agriflow.data.local.SyncOperation.UPSERT,
            payload = json.encodeToString(
                AttendanceSyncPayload(
                    localId = cached.localId,
                    remoteId = cached.remoteId,
                    farmId = cached.farmId,
                    employeeId = cached.employeeId,
                    date = cached.date,
                    status = cached.status,
                    markedBy = cached.markedBy,
                    notes = cached.notes,
                    updatedAtEpochMs = cached.updatedAtEpochMs,
                )
            ),
        )
        cached.toDomain()
    }

    override suspend fun bulkMarkAttendance(request: BulkMarkAttendanceRequest): Result<List<AttendanceRecord>> = runCatching {
        request.records.map { record ->
            markAttendance(
                record.copy(
                    date = request.date,
                )
            ).getOrThrow()
        }
    }

    override suspend fun getAttendanceHistory(employeeId: String, month: String?): Result<List<AttendanceRecord>> =
        runCatching {
            val range = monthRange(month)
            appScope.launch {
                runCatching {
                    val employee = employeeLocal.findByRemoteId(employeeId) ?: employeeLocal.findByLocalId(employeeId)
                    val farmId = employee?.farmId ?: return@runCatching
                    val remoteRecords = remote.getAttendanceHistory(employeeId, month)
                    val now = Clock.System.now().toEpochMilliseconds()
                    val cached = remoteRecords.map { record ->
                        val existing = attendanceLocal.findByRemoteId(record.id)
                            ?: attendanceLocal.findByEmployeeAndDate(record.employeeId, record.date.toString())
                        CachedAttendanceRecord(
                            localId = existing?.localId ?: generateLocalId("attendance"),
                            remoteId = record.id,
                            farmId = farmId,
                            employeeId = record.employeeId,
                            date = record.date.toString(),
                            status = record.status.name,
                            markedBy = record.markedBy,
                            notes = record.notes,
                            syncedAtEpochMs = now,
                            updatedAtEpochMs = now,
                            isSynced = true,
                            isDeleted = false,
                        )
                    }
                    cached.forEach(attendanceLocal::upsert)
                }
            }
            val employee = employeeLocal.findByRemoteId(employeeId) ?: employeeLocal.findByLocalId(employeeId)
                ?: error("Employee not found in local cache")
            val employeeIds = setOfNotNull(employee.localId, employee.remoteId)
            attendanceLocal.getAttendanceByFarm(
                farmId = employee.farmId,
                startDate = range.start,
                endDate = range.end,
            ).filter { it.employeeId in employeeIds }.map(CachedAttendanceRecord::toDomain)
        }

    override suspend fun getAttendanceSummary(farmId: String, month: String): Result<AttendanceSummaryResponse> =
        runCatching {
            appScope.launch {
                refreshEmployees(farmId)
                refreshAttendanceMonth(farmId, month)
            }
            val employees = employeeLocal.getEmployees(farmId, activeOnly = true)
            val range = monthRange(month)
            val records = attendanceLocal.getAttendanceByFarm(farmId, range.start, range.end)
            AttendanceSummaryResponse(
                farmId = farmId,
                month = month.ifBlank { currentMonthKey() },
                employees = employees.map { employee ->
                    val employeeIds = setOfNotNull(employee.localId, employee.remoteId)
                    val relevant = records.filter { it.employeeId in employeeIds }
                    val present = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.PRESENT.name }
                    val absent = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.ABSENT.name }
                    val half = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.HALF_DAY.name }
                    val leave = relevant.count { it.status == com.vivek.agriflow.domain.enums.AttendanceStatus.LEAVE.name }
                    EmployeeAttendanceSummary(
                        employeeId = employee.remoteId ?: employee.localId,
                        employeeName = employee.name,
                        presentDays = present,
                        absentDays = absent,
                        halfDays = half,
                        leaveDays = leave,
                        totalAmount = present * employee.dailyWage + half * employee.dailyWage / 2.0,
                    )
                },
            )
        }

    override suspend fun calculateSalary(employeeId: String, month: String): Result<SalaryCalculation> = runCatching {
        val employee = employeeLocal.findByRemoteId(employeeId) ?: employeeLocal.findByLocalId(employeeId)
            ?: error("Employee not found in local cache")
        val range = monthRange(month)
        val records = attendanceLocal.getAttendanceByFarm(employee.farmId, range.start, range.end)
            .filter { it.employeeId == employeeId || it.employeeId == employee.localId || it.employeeId == employee.remoteId }
            .map(CachedAttendanceRecord::toDomain)
        SalaryCalculator.calculate(
            employeeId = employee.remoteId ?: employee.localId,
            month = month,
            dailyWage = employee.dailyWage,
            attendanceRecords = records,
        )
    }

    private fun attendanceKeysFor(employee: CachedEmployee, requestedEmployeeId: String): List<String> =
        buildList {
            add(requestedEmployeeId)
            add(employee.localId)
            employee.remoteId?.let(::add)
        }.distinct()
}
