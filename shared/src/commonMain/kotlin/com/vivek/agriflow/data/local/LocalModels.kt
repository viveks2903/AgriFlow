package com.vivek.agriflow.data.local

import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.enums.AttendanceStatus
import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.domain.enums.SoilType
import com.vivek.agriflow.domain.models.AttendanceRecord
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.network.dto.WeatherHistoryItem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

data class CachedEmployee(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val name: String,
    val phone: String?,
    val role: String,
    val dailyWage: Double,
    val joinDate: String,
    val isActive: Boolean,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): Employee =
        Employee(
            id = remoteId ?: localId,
            name = name,
            phone = phone.orEmpty(),
            role = role,
            dailyWage = dailyWage,
            farmId = farmId,
            joinDate = LocalDate.parse(joinDate),
            isActive = isActive,
        )
}

data class CachedField(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val name: String,
    val areaAcres: Double,
    val soilType: String,
    val gpsPolygon: String?,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): Field =
        Field(
            id = remoteId ?: localId,
            farmId = farmId,
            name = name,
            areaAcres = areaAcres,
            soilType = soilType.safeEnumValueOf<SoilType>() ?: SoilType.LOAMY,
            gpsPolygon = gpsPolygon,
        )
}

data class CachedAttendanceRecord(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val employeeId: String,
    val date: String,
    val status: String,
    val markedBy: String,
    val notes: String?,
    val syncedAtEpochMs: Long?,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): AttendanceRecord =
        AttendanceRecord(
            id = remoteId ?: localId,
            employeeId = employeeId,
            date = LocalDate.parse(date),
            status = status.safeEnumValueOf<AttendanceStatus>() ?: AttendanceStatus.PRESENT,
            markedBy = markedBy,
            notes = notes,
            isSynced = isSynced,
        )
}

data class CachedFarmExpense(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val date: String,
    val category: String,
    val description: String,
    val amountRs: Double,
    val cropSeasonId: String?,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): FarmExpense =
        FarmExpense(
            id = remoteId ?: localId,
            farmId = farmId,
            date = LocalDate.parse(date),
            category = category.safeEnumValueOf<ExpenseCategory>() ?: ExpenseCategory.OTHER,
            description = description,
            amountRs = amountRs,
            cropSeasonId = cropSeasonId,
        )
}

data class CachedFarmIncome(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val date: String,
    val cropType: String,
    val quantityKg: Double,
    val pricePerKgRs: Double,
    val totalAmountRs: Double,
    val buyer: String?,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): FarmIncome =
        FarmIncome(
            id = remoteId ?: localId,
            farmId = farmId,
            date = LocalDate.parse(date),
            cropType = cropType.safeEnumValueOf<CropType>() ?: CropType.OTHER,
            quantityKg = quantityKg,
            pricePerKgRs = pricePerKgRs,
            totalAmountRs = totalAmountRs,
            buyer = buyer,
        )
}

data class CachedFieldAlarm(
    val localId: String,
    val remoteId: String?,
    val farmId: String,
    val fieldId: String,
    val title: String,
    val activityType: String,
    val scheduledAt: String,
    val recurrenceDays: Long?,
    val weatherCondition: String?,
    val isAiSuggested: Boolean,
    val basedOnYear: Long?,
    val notes: String?,
    val updatedAtEpochMs: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
) {
    fun toDomain(): FieldAlarm =
        FieldAlarm(
            id = localId,
            farmId = farmId,
            fieldId = fieldId,
            title = title,
            activity = activityType.safeEnumValueOf<ActivityType>() ?: ActivityType.OTHER,
            scheduledAt = LocalDateTime.parse(scheduledAt),
            recurrenceDays = recurrenceDays?.toInt(),
            weatherCondition = weatherCondition,
            isAiSuggested = isAiSuggested,
            basedOnYear = basedOnYear?.toInt(),
            notes = notes,
        )
}

data class CachedWeatherHistory(
    val localId: String,
    val farmId: String,
    val date: String,
    val minTemp: Double?,
    val maxTemp: Double?,
    val rainfallMm: Double?,
    val humidity: Long?,
    val fetchedAtEpochMs: Long,
) {
    fun toDto(): WeatherHistoryItem =
        WeatherHistoryItem(
            date = date,
            minTemp = minTemp,
            maxTemp = maxTemp,
            rainfallMm = rainfallMm,
            humidity = humidity?.toInt(),
        )
}

data class PendingSyncOperation(
    val id: String,
    val entityType: SyncEntityType,
    val entityId: String,
    val operation: SyncOperation,
    val payload: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val attemptCount: Long,
    val lastError: String?,
)

enum class SyncEntityType {
    ATTENDANCE,
    EXPENSE,
    INCOME,
    ALARM,
    EMPLOYEE,
}

enum class SyncOperation {
    CREATE,
    UPDATE,
    DELETE,
    UPSERT,
}

internal inline fun <reified T : Enum<T>> String.safeEnumValueOf(): T? =
    enumValues<T>().firstOrNull { it.name == this }
