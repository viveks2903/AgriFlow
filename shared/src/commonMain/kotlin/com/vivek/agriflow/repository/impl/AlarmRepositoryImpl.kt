package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.repository.AlarmRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class AlarmRepositoryImpl(
    private val client: HttpClient,
) : AlarmRepository {

    override suspend fun getAlarms(farmId: String): Result<List<FieldAlarm>> = runCatching {
        client.get(ApiRoutes.Alarms.LIST) {
            parameter("farmId", farmId)
        }.body()
    }

    override suspend fun createAlarm(alarm: FieldAlarm): Result<FieldAlarm> = runCatching {
        client.post(ApiRoutes.Alarms.CREATE) { setBody(alarm) }.body()
    }

    override suspend fun updateAlarm(alarm: FieldAlarm): Result<FieldAlarm> = runCatching {
        client.put(ApiRoutes.Alarms.byId(alarm.id)) { setBody(alarm) }.body()
    }

    override suspend fun deleteAlarm(id: String): Result<Unit> = runCatching {
        client.delete(ApiRoutes.Alarms.byId(id))
    }

    override suspend fun getAiSuggestions(farmId: String, fieldId: String): Result<List<FieldAlarm>> =
        runCatching {
            client.get(ApiRoutes.Alarms.SUGGESTIONS) {
                parameter("farmId", farmId)
                parameter("fieldId", fieldId)
            }.body()
        }
}
