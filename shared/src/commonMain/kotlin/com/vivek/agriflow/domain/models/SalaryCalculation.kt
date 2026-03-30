package com.vivek.agriflow.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class SalaryCalculation(
    val employeeId: String,
    val month: String, // "YYYY-MM" (e.g. "2026-03")
    val totalDays: Int,
    val presentDays: Int,
    val halfDays: Int,
    val leaveDays: Int,
    val absentDays: Int,
    val totalAmount: Double,
    val dailyWage: Double,
)
