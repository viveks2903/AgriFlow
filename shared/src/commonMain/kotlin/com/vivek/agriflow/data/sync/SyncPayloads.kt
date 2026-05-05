package com.vivek.agriflow.data.sync

import kotlinx.serialization.Serializable

@Serializable
data class AttendanceSyncPayload(
    val localId: String,
    val remoteId: String? = null,
    val farmId: String,
    val employeeId: String,
    val date: String,
    val status: String,
    val markedBy: String,
    val notes: String? = null,
    val updatedAtEpochMs: Long,
)

@Serializable
data class ExpenseSyncPayload(
    val localId: String,
    val remoteId: String? = null,
    val farmId: String,
    val date: String,
    val category: String,
    val description: String,
    val amountRs: Double,
    val cropSeasonId: String? = null,
    val updatedAtEpochMs: Long,
)

@Serializable
data class IncomeSyncPayload(
    val localId: String,
    val remoteId: String? = null,
    val farmId: String,
    val date: String,
    val cropType: String,
    val quantityKg: Double,
    val pricePerKgRs: Double,
    val totalAmountRs: Double,
    val buyer: String? = null,
    val updatedAtEpochMs: Long,
)

@Serializable
data class AlarmSyncPayload(
    val localId: String,
    val remoteId: String? = null,
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: String,
    val recurrenceDays: Int? = null,
    val weatherCondition: String? = null,
    val isAiSuggested: Boolean = false,
    val basedOnYear: Int? = null,
    val notes: String? = null,
    val updatedAtEpochMs: Long,
)

@Serializable
data class EmployeeSyncPayload(
    val localId: String,
    val remoteId: String? = null,
    val farmId: String,
    val name: String,
    val phone: String? = null,
    val role: String,
    val dailyWage: Double,
    val joinDate: String,
    val isActive: Boolean,
    val updatedAtEpochMs: Long,
)
