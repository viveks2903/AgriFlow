package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.ActivityType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.serializers.LocalDateTimeIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class FieldAlarm(
    val id: String,
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activity: ActivityType,
    @Serializable(with = LocalDateTimeIso8601Serializer::class)
    val scheduledAt: LocalDateTime,
    val recurrenceDays: Int? = null, // null = one-time; otherwise repeat every N days
    val weatherCondition: String? = null, // e.g. "skip if rain > 3mm"
    val isAiSuggested: Boolean = false,
    val basedOnYear: Int? = null,
    val notes: String? = null,
)
