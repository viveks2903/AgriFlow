package com.vivek.agriflow.domain.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class Employee(
    val id: String,
    val name: String,
    val phone: String,
    val role: String,
    val dailyWage: Double,
    val farmId: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val joinDate: LocalDate,
    val isActive: Boolean = true,
)
