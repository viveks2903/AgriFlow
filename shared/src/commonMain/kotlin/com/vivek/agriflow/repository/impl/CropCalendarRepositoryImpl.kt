package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.remote.CropCalendarRemoteDataSource
import com.vivek.agriflow.network.dto.CropCalendarResponse
import com.vivek.agriflow.repository.CropCalendarRepository

class CropCalendarRepositoryImpl(
    private val remote: CropCalendarRemoteDataSource,
) : CropCalendarRepository {
    override suspend fun getFieldCalendar(farmId: String, fieldId: String): Result<CropCalendarResponse> =
        runCatching { remote.getFieldCalendar(farmId, fieldId) }

    override suspend fun generateFieldCalendar(farmId: String, fieldId: String): Result<CropCalendarResponse> =
        runCatching { remote.generateFieldCalendar(farmId, fieldId) }
}
