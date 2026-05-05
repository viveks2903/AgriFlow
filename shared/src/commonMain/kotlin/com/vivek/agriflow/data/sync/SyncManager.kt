package com.vivek.agriflow.data.sync

import com.vivek.agriflow.data.local.AlarmLocalDataSource
import com.vivek.agriflow.data.local.AttendanceLocalDataSource
import com.vivek.agriflow.data.local.EmployeeLocalDataSource
import com.vivek.agriflow.data.local.FinanceLocalDataSource
import com.vivek.agriflow.data.local.PendingSyncOperation
import com.vivek.agriflow.data.local.SyncEntityType
import com.vivek.agriflow.data.local.SyncOperation
import com.vivek.agriflow.data.local.SyncQueueLocalDataSource
import com.vivek.agriflow.data.local.generateLocalId
import com.vivek.agriflow.data.local.safeEnumValueOf
import com.vivek.agriflow.data.remote.AlarmRemoteDataSource
import com.vivek.agriflow.data.remote.AttendanceRemoteDataSource
import com.vivek.agriflow.data.remote.FinanceRemoteDataSource
import com.vivek.agriflow.domain.enums.AttendanceStatus
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.network.NetworkMonitor
import com.vivek.agriflow.network.dto.CreateAlarmRequest
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateEmployeeRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.network.dto.UpdateEmployeeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

data class SyncStatus(
    val isOnline: Boolean,
    val isSyncing: Boolean,
    val pendingOperations: Long,
)

class SyncManager(
    appScope: CoroutineScope,
    private val json: Json,
    private val networkMonitor: NetworkMonitor,
    private val syncQueueLocal: SyncQueueLocalDataSource,
    private val employeeLocal: EmployeeLocalDataSource,
    private val attendanceLocal: AttendanceLocalDataSource,
    private val financeLocal: FinanceLocalDataSource,
    private val alarmLocal: AlarmLocalDataSource,
    private val attendanceRemote: AttendanceRemoteDataSource,
    private val financeRemote: FinanceRemoteDataSource,
    private val alarmRemote: AlarmRemoteDataSource,
) {
    private val mutex = Mutex()
    private val syncing = MutableStateFlow(false)

    val status: StateFlow<SyncStatus> = combine(
        networkMonitor.isOnline,
        syncQueueLocal.observePendingCount(),
        syncing,
    ) { isOnline, pendingCount, isSyncing ->
        SyncStatus(
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingOperations = pendingCount,
        )
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = SyncStatus(
            isOnline = networkMonitor.currentStatus(),
            isSyncing = false,
            pendingOperations = 0,
        ),
    )

    init {
        appScope.launch {
            combine(networkMonitor.isOnline, syncQueueLocal.observePendingCount()) { isOnline, pending ->
                isOnline to pending
            }.collect { (isOnline, pending) ->
                if (isOnline && pending > 0) {
                    syncNow()
                }
            }
        }
    }

    suspend fun syncNow() {
        if (!networkMonitor.currentStatus()) {
            return
        }

        mutex.withLock {
            if (syncing.value) return
            syncing.value = true
            try {
                while (networkMonitor.currentStatus()) {
                    val next = syncQueueLocal.nextPending() ?: break
                    val processed = process(next)
                    if (!processed) {
                        break
                    }
                }
            } finally {
                syncing.value = false
            }
        }
    }

    fun enqueue(
        entityType: SyncEntityType,
        entityId: String,
        operation: SyncOperation,
        payload: String,
    ) {
        val now = Clock.System.now().toEpochMilliseconds()
        val existing = syncQueueLocal.findByEntity(entityType, entityId)
        val queueItem = when {
            existing == null -> PendingSyncOperation(
                id = generateLocalId("sync"),
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payload = payload,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                attemptCount = 0,
                lastError = null,
            )
            existing.operation == SyncOperation.CREATE && operation == SyncOperation.UPDATE ->
                existing.copy(payload = payload, updatedAtEpochMs = now, lastError = null)
            else ->
                existing.copy(
                    operation = operation,
                    payload = payload,
                    updatedAtEpochMs = now,
                    lastError = null,
                )
        }

        syncQueueLocal.upsert(queueItem)
    }

    fun remove(entityType: SyncEntityType, entityId: String) {
        syncQueueLocal.deleteByEntity(entityType, entityId)
    }

    private suspend fun process(operation: PendingSyncOperation): Boolean {
        val now = Clock.System.now().toEpochMilliseconds()
        return runCatching {
            when (operation.entityType) {
                SyncEntityType.ATTENDANCE -> syncAttendance(operation, now)
                SyncEntityType.EXPENSE -> syncExpense(operation, now)
                SyncEntityType.INCOME -> syncIncome(operation, now)
                SyncEntityType.ALARM -> syncAlarm(operation, now)
                SyncEntityType.EMPLOYEE -> syncEmployee(operation, now)
            }
            syncQueueLocal.deleteById(operation.id)
            true
        }.getOrElse { throwable ->
            syncQueueLocal.markFailure(
                id = operation.id,
                attemptCount = operation.attemptCount + 1,
                lastError = throwable.message,
                updatedAtEpochMs = now,
            )
            false
        }
    }

    private suspend fun syncAttendance(operation: PendingSyncOperation, now: Long) {
        val payload = json.decodeFromString<AttendanceSyncPayload>(operation.payload)
        val status = payload.status.safeEnumValueOf<AttendanceStatus>() ?: AttendanceStatus.PRESENT
        val remote = attendanceRemote.markAttendance(
            MarkAttendanceRequest(
                employeeId = payload.employeeId,
                date = payload.date,
                status = status,
                notes = payload.notes,
            )
        )
        attendanceLocal.markSynced(
            localId = payload.localId,
            remoteId = remote.id,
            syncedAtEpochMs = now,
            updatedAtEpochMs = now,
        )
    }

    private suspend fun syncExpense(operation: PendingSyncOperation, now: Long) {
        val payload = json.decodeFromString<ExpenseSyncPayload>(operation.payload)
        when (operation.operation) {
            SyncOperation.CREATE, SyncOperation.UPDATE -> {
                val category = payload.category.safeEnumValueOf<ExpenseCategory>() ?: ExpenseCategory.OTHER
                val remote = financeRemote.addExpense(
                    farmId = payload.farmId,
                    request = CreateExpenseRequest(
                        date = payload.date,
                        category = category,
                        description = payload.description,
                        amountRs = payload.amountRs,
                        cropSeasonId = payload.cropSeasonId,
                    ),
                )
                financeLocal.markExpenseSynced(
                    localId = payload.localId,
                    remoteId = remote.id,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.DELETE -> {
                if (payload.remoteId != null) {
                    financeRemote.deleteExpense(payload.remoteId)
                }
                financeLocal.deleteExpense(payload.localId)
            }
            SyncOperation.UPSERT -> Unit
        }
    }

    private suspend fun syncIncome(operation: PendingSyncOperation, now: Long) {
        val payload = json.decodeFromString<IncomeSyncPayload>(operation.payload)
        when (operation.operation) {
            SyncOperation.CREATE, SyncOperation.UPDATE -> {
                val cropType = payload.cropType.safeEnumValueOf<CropType>() ?: CropType.OTHER
                val remote = financeRemote.addIncome(
                    farmId = payload.farmId,
                    request = CreateIncomeRequest(
                        date = payload.date,
                        cropType = cropType,
                        quantityKg = payload.quantityKg,
                        pricePerKgRs = payload.pricePerKgRs,
                        buyer = payload.buyer,
                    ),
                )
                financeLocal.markIncomeSynced(
                    localId = payload.localId,
                    remoteId = remote.id,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.DELETE -> {
                if (payload.remoteId != null) {
                    financeRemote.deleteIncome(payload.remoteId)
                }
                financeLocal.deleteIncome(payload.localId)
            }
            SyncOperation.UPSERT -> Unit
        }
    }

    private suspend fun syncAlarm(operation: PendingSyncOperation, now: Long) {
        val payload = json.decodeFromString<AlarmSyncPayload>(operation.payload)
        when (operation.operation) {
            SyncOperation.CREATE -> {
                val remote = alarmRemote.createAlarm(payload.toCreateRequest())
                alarmLocal.markSynced(
                    localId = payload.localId,
                    remoteId = remote.id,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.UPDATE -> {
                val remoteId = requireNotNull(payload.remoteId) { "Cannot update alarm without remote id" }
                val remote = alarmRemote.updateAlarm(remoteId, payload.toCreateRequest())
                alarmLocal.markSynced(
                    localId = payload.localId,
                    remoteId = remote.id,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.DELETE -> {
                if (payload.remoteId != null) {
                    alarmRemote.deleteAlarm(payload.remoteId)
                }
                alarmLocal.delete(payload.localId)
            }
            SyncOperation.UPSERT -> Unit
        }
    }

    private suspend fun syncEmployee(operation: PendingSyncOperation, now: Long) {
        val payload = json.decodeFromString<EmployeeSyncPayload>(operation.payload)
        when (operation.operation) {
            SyncOperation.CREATE -> {
                val remote = attendanceRemote.addEmployee(
                    farmId = payload.farmId,
                    request = CreateEmployeeRequest(
                        name = payload.name,
                        phone = payload.phone,
                        role = payload.role,
                        dailyWage = payload.dailyWage,
                        joinDate = payload.joinDate,
                    ),
                )
                employeeLocal.markSynced(
                    localId = payload.localId,
                    remoteId = remote.id,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.UPDATE, SyncOperation.DELETE -> {
                val remoteId = requireNotNull(payload.remoteId) { "Cannot sync employee without remote id" }
                if (payload.isActive) {
                    attendanceRemote.updateEmployee(
                        id = remoteId,
                        request = UpdateEmployeeRequest(
                            name = payload.name,
                            phone = payload.phone,
                            role = payload.role,
                            dailyWage = payload.dailyWage,
                            isActive = true,
                        ),
                    )
                } else {
                    attendanceRemote.deactivateEmployee(remoteId)
                }
                employeeLocal.markSynced(
                    localId = payload.localId,
                    remoteId = remoteId,
                    updatedAtEpochMs = now,
                )
            }
            SyncOperation.UPSERT -> Unit
        }
    }
}

private fun AlarmSyncPayload.toCreateRequest(): CreateAlarmRequest =
    CreateAlarmRequest(
        farmId = farmId,
        fieldId = fieldId,
        title = title,
        activityType = activityType,
        scheduledAt = scheduledAt,
        recurrenceDays = recurrenceDays,
        weatherCondition = weatherCondition,
        notes = notes,
    )
