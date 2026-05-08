package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.CropType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class CropCalendarMilestoneResponse(
    val title: String,
    val activityType: String,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val scheduledDate: LocalDate,
    val dayOffset: Int,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val windowStartDate: LocalDate,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val windowEndDate: LocalDate,
    val status: String,
    val rationale: String,
)

@Serializable
data class CropCalendarResponse(
    val farmId: String,
    val fieldId: String,
    val fieldName: String,
    val cropType: CropType,
    val cropLabel: String,
    val soilType: String? = null,
    val locationLabel: String,
    val seasonId: String,
    val seasonLengthDays: Int,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val sowingDate: LocalDate,
    @Serializable(with = LocalDateIso8601Serializer::class)
    val expectedHarvestDate: LocalDate,
    val basedOnYear: Int? = null,
    val sourceSummary: String,
    val syncedAiAlarmCount: Int = 0,
    val milestones: List<CropCalendarMilestoneResponse> = emptyList(),
)
