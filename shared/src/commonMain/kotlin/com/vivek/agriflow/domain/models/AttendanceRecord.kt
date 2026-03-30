package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.AttendanceStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class AttendanceRecord(
    val id: String,
    val employeeId: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val date: LocalDate,
    val status: AttendanceStatus,
    val markedBy: String,
    val notes: String? = null,
    val isSynced: Boolean = true,
)
