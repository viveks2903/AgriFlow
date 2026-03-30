package com.vivek.agriflow.dto

import java.time.LocalDate

data class CreateEmployeeRequest(
    val name: String,
    val phone: String? = null,
    val role: String = "field_worker",
    val dailyWage: Double,
    val joinDate: LocalDate = LocalDate.now(),
)

data class UpdateEmployeeRequest(
    val name: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val dailyWage: Double? = null,
    val isActive: Boolean? = null,
)

data class EmployeeDto(
    val id: String,
    val farmId: String,
    val name: String,
    val phone: String?,
    val role: String,
    val dailyWage: Double,
    val joinDate: LocalDate,
    val isActive: Boolean,
)

fun com.vivek.agriflow.entity.EmployeeEntity.toDto() = EmployeeDto(
    id = id, farmId = farmId, name = name, phone = phone,
    role = role, dailyWage = dailyWage, joinDate = joinDate, isActive = isActive,
)
