package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.ActivityType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class FieldActivity(
    val id: String,
    val cropSeasonId: String,
    val activityType: ActivityType,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val date: LocalDate,
    val notes: String? = null,
    val quantity: Double? = null,
    val cost: Double? = null,
)
