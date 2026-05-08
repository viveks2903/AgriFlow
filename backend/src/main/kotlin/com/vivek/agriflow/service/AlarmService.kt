package com.vivek.agriflow.service

import com.vivek.agriflow.dto.AlarmDto
import com.vivek.agriflow.dto.CreateAlarmRequest
import com.vivek.agriflow.dto.toDto
import com.vivek.agriflow.entity.FieldAlarmEntity
import com.vivek.agriflow.repository.FieldAlarmRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
class AlarmService(
    private val alarmRepo: FieldAlarmRepository,
    private val cropCalendarService: CropCalendarService,
) {
    fun getAlarms(farmId: String): List<AlarmDto> =
        alarmRepo.findByFarmIdOrderByScheduledAtAsc(farmId).map { it.toDto() }

    @Transactional
    fun createAlarm(request: CreateAlarmRequest): AlarmDto {
        val entity = FieldAlarmEntity(
            id = UUID.randomUUID().toString(),
            farmId = request.farmId,
            fieldId = request.fieldId,
            title = request.title,
            activityType = request.activityType,
            scheduledAt = request.scheduledAt,
            recurrenceDays = request.recurrenceDays,
            weatherCondition = request.weatherCondition,
            notes = request.notes,
        )
        return alarmRepo.save(entity).toDto()
    }

    @Transactional
    fun updateAlarm(id: String, request: CreateAlarmRequest): AlarmDto {
        val entity = alarmRepo.findById(id).orElseThrow { IllegalArgumentException("Alarm not found") }
        entity.title = request.title
        entity.activityType = request.activityType
        entity.scheduledAt = request.scheduledAt
        entity.recurrenceDays = request.recurrenceDays
        entity.weatherCondition = request.weatherCondition
        entity.notes = request.notes
        return alarmRepo.save(entity).toDto()
    }

    @Transactional
    fun deleteAlarm(id: String) = alarmRepo.deleteById(id)

    fun getAiSuggestions(farmId: String, fieldId: String): List<AlarmDto> {
        val calendar = cropCalendarService.getFieldCalendar(farmId, fieldId)
        return calendar.milestones
            .filter { milestone -> !milestone.scheduledDate.isBefore(java.time.LocalDate.now()) }
            .take(6)
            .map { milestone ->
                FieldAlarmEntity(
                    id = UUID.randomUUID().toString(),
                    farmId = farmId,
                    fieldId = fieldId,
                    title = milestone.title,
                    activityType = milestone.activityType,
                    scheduledAt = milestone.scheduledDate.atTime(6, 30),
                    isAiSuggested = true,
                    basedOnYear = calendar.basedOnYear,
                    notes = milestone.rationale,
                ).toDto()
            }
    }
}
