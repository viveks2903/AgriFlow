package com.vivek.agriflow.dto

import com.vivek.agriflow.entity.AttendanceStatus
import java.time.LocalDate

data class MarkAttendanceRequest(
    val employeeId: String,
    val date: LocalDate,
    val status: AttendanceStatus,
    val notes: String? = null,
)

data class BulkMarkAttendanceRequest(
    val date: LocalDate,
    val records: List<MarkAttendanceRequest>,
)

data class AttendanceRecordDto(
    val id: String,
    val employeeId: String,
    val date: LocalDate,
    val status: AttendanceStatus,
    val markedBy: String,
    val notes: String?,
)

data class AttendanceSummaryDto(
    val farmId: String,
    val month: String,
    val employees: List<EmployeeAttendanceSummary>,
)

data class EmployeeAttendanceSummary(
    val employeeId: String,
    val employeeName: String,
    val presentDays: Int,
    val absentDays: Int,
    val halfDays: Int,
    val leaveDays: Int,
    val totalAmount: Double,
)

data class SalaryDto(
    val employeeId: String,
    val employeeName: String,
    val month: String,
    val totalDays: Int,
    val presentDays: Int,
    val halfDays: Int,
    val leaveDays: Int,
    val absentDays: Int,
    val dailyWage: Double,
    val totalAmount: Double,
)

fun com.vivek.agriflow.entity.AttendanceRecordEntity.toDto() = AttendanceRecordDto(
    id = id, employeeId = employeeId, date = date,
    status = status, markedBy = markedBy, notes = notes,
)
