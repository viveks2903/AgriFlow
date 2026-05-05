package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.FieldAlarm
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun observeAlarms(farmId: String): Flow<List<FieldAlarm>>
    suspend fun refreshAlarms(farmId: String): Result<Unit>

    suspend fun getAlarms(farmId: String): Result<List<FieldAlarm>>
    suspend fun createAlarm(alarm: FieldAlarm): Result<FieldAlarm>
    suspend fun updateAlarm(alarm: FieldAlarm): Result<FieldAlarm>
    suspend fun deleteAlarm(id: String): Result<Unit>
    suspend fun getAiSuggestions(farmId: String, fieldId: String): Result<List<FieldAlarm>>
}
