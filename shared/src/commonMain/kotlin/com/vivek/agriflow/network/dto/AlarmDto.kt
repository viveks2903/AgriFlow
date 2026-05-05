package com.vivek.agriflow.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateAlarmRequest(
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: String,
    val recurrenceDays: Int? = null,
    val weatherCondition: String? = null,
    val notes: String? = null,
)

@Serializable
data class AlarmResponse(
    val id: String,
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: String,
    val recurrenceDays: Int? = null,
    val weatherCondition: String? = null,
    val isAiSuggested: Boolean = false,
    val basedOnYear: Int? = null,
    val notes: String? = null,
)
