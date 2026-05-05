package com.vivek.agriflow.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateEmployeeRequest(
    val name: String,
    val phone: String? = null,
    val role: String = "field_worker",
    val dailyWage: Double,
    val joinDate: String,
)

@Serializable
data class UpdateEmployeeRequest(
    val name: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val dailyWage: Double? = null,
    val isActive: Boolean? = null,
)
