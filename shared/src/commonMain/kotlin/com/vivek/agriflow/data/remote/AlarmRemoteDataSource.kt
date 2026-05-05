package com.vivek.agriflow.data.remote

import com.vivek.agriflow.domain.enums.ActivityType
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.AlarmResponse
import com.vivek.agriflow.network.dto.CreateAlarmRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.datetime.LocalDateTime

class AlarmRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getAlarms(farmId: String): List<FieldAlarm> =
        client.get(ApiRoutes.Alarms.LIST) {
            parameter("farmId", farmId)
        }.body<List<AlarmResponse>>().map { it.toDomain() }

    suspend fun createAlarm(request: CreateAlarmRequest): FieldAlarm =
        client.post(ApiRoutes.Alarms.CREATE) {
            setBody(request)
        }.body<AlarmResponse>().toDomain()

    suspend fun updateAlarm(remoteId: String, request: CreateAlarmRequest): FieldAlarm =
        client.put(ApiRoutes.Alarms.byId(remoteId)) {
            setBody(request)
        }.body<AlarmResponse>().toDomain()

    suspend fun deleteAlarm(remoteId: String) {
        client.delete(ApiRoutes.Alarms.byId(remoteId))
    }

    suspend fun getAiSuggestions(farmId: String, fieldId: String): List<FieldAlarm> =
        client.get(ApiRoutes.Alarms.SUGGESTIONS) {
            parameter("farmId", farmId)
            parameter("fieldId", fieldId)
        }.body<List<AlarmResponse>>().map { it.toDomain() }
}

private fun AlarmResponse.toDomain(): FieldAlarm =
    FieldAlarm(
        id = id,
        farmId = farmId,
        fieldId = fieldId,
        title = title,
        activity = enumValues<ActivityType>().firstOrNull { it.name == activityType } ?: ActivityType.OTHER,
        scheduledAt = LocalDateTime.parse(scheduledAt),
        recurrenceDays = recurrenceDays,
        weatherCondition = weatherCondition,
        isAiSuggested = isAiSuggested,
        basedOnYear = basedOnYear,
        notes = notes,
    )
