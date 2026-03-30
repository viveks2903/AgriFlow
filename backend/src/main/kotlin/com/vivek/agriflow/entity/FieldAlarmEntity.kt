package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "field_alarms")
data class FieldAlarmEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(name = "field_id", nullable = false, length = 36)
    val fieldId: String = "",
    @Column(nullable = false, length = 200)
    var title: String = "",
    @Column(name = "activity_type", nullable = false, length = 30)
    var activityType: String = "",
    @Column(name = "scheduled_at", nullable = false)
    var scheduledAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "recurrence_days")
    var recurrenceDays: Int? = null,
    @Column(name = "weather_condition", length = 200)
    var weatherCondition: String? = null,
    @Column(name = "is_ai_suggested")
    var isAiSuggested: Boolean = false,
    @Column(name = "based_on_year")
    var basedOnYear: Int? = null,
    @Column(length = 500)
    var notes: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
