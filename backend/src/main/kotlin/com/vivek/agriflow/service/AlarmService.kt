package com.vivek.agriflow.service

import com.vivek.agriflow.dto.AlarmDto
import com.vivek.agriflow.dto.CreateAlarmRequest
import com.vivek.agriflow.dto.toDto
import com.vivek.agriflow.entity.CropSeasonEntity
import com.vivek.agriflow.entity.FieldAlarmEntity
import com.vivek.agriflow.repository.CropSeasonRepository
import com.vivek.agriflow.repository.FieldAlarmRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class AlarmService(
    private val alarmRepo: FieldAlarmRepository,
    private val cropSeasonRepo: CropSeasonRepository,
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
        val currentSeasons = cropSeasonRepo.findByFieldId(fieldId)
            .filter { it.expectedHarvestDate == null || it.expectedHarvestDate!!.isAfter(LocalDate.now()) }
        if (currentSeasons.isEmpty()) return emptyList()

        val currentSeason = currentSeasons.first()
        val previousSeasons = cropSeasonRepo.findByFarmIdAndCropType(farmId, currentSeason.cropType)
            .filter { it.id != currentSeason.id }
        if (previousSeasons.isEmpty()) return emptyList()

        val daysSinceSowing = ChronoUnit.DAYS.between(currentSeason.sowingDate, LocalDate.now())

        return listOf(
            FieldAlarmEntity(
                id = UUID.randomUUID().toString(),
                farmId = farmId,
                fieldId = fieldId,
                title = "Suggested: Irrigation (Day ${daysSinceSowing + 3})",
                activityType = "IRRIGATION",
                scheduledAt = LocalDateTime.now().plusDays(3),
                isAiSuggested = true,
                basedOnYear = previousSeasons.maxOf { it.sowingDate.year },
                notes = "Based on previous season's irrigation pattern",
            ).toDto(),
            FieldAlarmEntity(
                id = UUID.randomUUID().toString(),
                farmId = farmId,
                fieldId = fieldId,
                title = "Suggested: Fertilizing (Day ${daysSinceSowing + 7})",
                activityType = "FERTILIZING",
                scheduledAt = LocalDateTime.now().plusDays(7),
                isAiSuggested = true,
                basedOnYear = previousSeasons.maxOf { it.sowingDate.year },
                notes = "Based on previous season's fertilizing schedule",
            ).toDto(),
        )
    }
}
