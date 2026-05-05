package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.AttendanceStatus
import kotlinx.serialization.Serializable

@Serializable
data class MarkAttendanceRequest(
    val employeeId: String,
    val date: String,
    val status: AttendanceStatus,
    val notes: String? = null,
    val markedBy: String? = null,
    val updatedAtEpochMs: Long? = null,
)

@Serializable
data class BulkMarkAttendanceRequest(
    val date: String,
    val records: List<MarkAttendanceRequest>,
)

@Serializable
data class AttendanceSummaryResponse(
    val farmId: String,
    val month: String,
    val employees: List<EmployeeAttendanceSummary>,
)

@Serializable
data class EmployeeAttendanceSummary(
    val employeeId: String,
    val employeeName: String,
    val presentDays: Int,
    val absentDays: Int,
    val halfDays: Int,
    val leaveDays: Int,
    val totalAmount: Double,
)
