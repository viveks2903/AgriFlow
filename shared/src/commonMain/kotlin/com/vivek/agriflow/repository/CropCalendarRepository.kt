package com.vivek.agriflow.repository

import com.vivek.agriflow.network.dto.CropCalendarResponse

interface CropCalendarRepository {
    suspend fun getFieldCalendar(farmId: String, fieldId: String): Result<CropCalendarResponse>
    suspend fun generateFieldCalendar(farmId: String, fieldId: String): Result<CropCalendarResponse>
}
