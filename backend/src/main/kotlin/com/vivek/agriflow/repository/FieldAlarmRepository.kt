package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.FieldAlarmEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDateTime

interface FieldAlarmRepository : JpaRepository<FieldAlarmEntity, String> {
    fun findByFarmIdOrderByScheduledAtAsc(farmId: String): List<FieldAlarmEntity>
    fun findByFieldIdAndIsAiSuggestedTrueOrderByScheduledAtAsc(fieldId: String): List<FieldAlarmEntity>
    fun findByScheduledAtBetween(start: LocalDateTime, end: LocalDateTime): List<FieldAlarmEntity>
}
