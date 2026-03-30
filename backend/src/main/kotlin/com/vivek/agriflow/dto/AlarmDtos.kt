package com.vivek.agriflow.dto

import java.time.LocalDateTime

data class CreateAlarmRequest(
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: LocalDateTime,
    val recurrenceDays: Int? = null,
    val weatherCondition: String? = null,
    val notes: String? = null,
)

data class AlarmDto(
    val id: String,
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: LocalDateTime,
    val recurrenceDays: Int?,
    val weatherCondition: String?,
    val isAiSuggested: Boolean,
    val basedOnYear: Int?,
    val notes: String?,
)

fun com.vivek.agriflow.entity.FieldAlarmEntity.toDto() = AlarmDto(
    id = id, farmId = farmId, fieldId = fieldId, title = title,
    activityType = activityType, scheduledAt = scheduledAt,
    recurrenceDays = recurrenceDays, weatherCondition = weatherCondition,
    isAiSuggested = isAiSuggested, basedOnYear = basedOnYear, notes = notes,
)
