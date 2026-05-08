package com.vivek.agriflow.data.remote

import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.CropCalendarResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post

class CropCalendarRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getFieldCalendar(farmId: String, fieldId: String): CropCalendarResponse =
        client.get(ApiRoutes.Calendar.field(fieldId)) {
            parameter("farmId", farmId)
        }.body()

    suspend fun generateFieldCalendar(farmId: String, fieldId: String): CropCalendarResponse =
        client.post(ApiRoutes.Calendar.generate(fieldId)) {
            parameter("farmId", farmId)
        }.body()
}
