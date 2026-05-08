package com.vivek.agriflow.dto

import java.time.LocalDate

data class CropCalendarMilestoneDto(
    val title: String,
    val activityType: String,
    val scheduledDate: LocalDate,
    val dayOffset: Int,
    val windowStartDate: LocalDate,
    val windowEndDate: LocalDate,
    val status: String,
    val rationale: String,
)

data class CropCalendarDto(
    val farmId: String,
    val fieldId: String,
    val fieldName: String,
    val cropType: String,
    val cropLabel: String,
    val soilType: String?,
    val locationLabel: String,
    val seasonId: String,
    val seasonLengthDays: Int,
    val sowingDate: LocalDate,
    val expectedHarvestDate: LocalDate,
    val basedOnYear: Int?,
    val sourceSummary: String,
    val syncedAiAlarmCount: Int,
    val milestones: List<CropCalendarMilestoneDto>,
)
