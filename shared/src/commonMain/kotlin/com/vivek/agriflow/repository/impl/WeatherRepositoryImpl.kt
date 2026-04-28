package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.UpdateAlertConfigRequest
import com.vivek.agriflow.network.dto.WeatherAlertsResponse
import com.vivek.agriflow.network.dto.WeatherHistoryResponse
import com.vivek.agriflow.network.dto.WeatherResponse
import com.vivek.agriflow.repository.WeatherRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class WeatherRepositoryImpl(
    private val client: HttpClient,
) : WeatherRepository {

    override suspend fun getCurrentWeather(farmId: String): Result<WeatherResponse> = runCatching {
        client.get(ApiRoutes.Weather.CURRENT) { parameter("farmId", farmId) }.body()
    }

    override suspend fun getAlerts(farmId: String): Result<WeatherAlertsResponse> = runCatching {
        client.get(ApiRoutes.Weather.ALERTS) { parameter("farmId", farmId) }.body()
    }

    override suspend fun getAlertConfig(farmId: String): Result<WeatherAlertConfig> = runCatching {
        client.get(ApiRoutes.Weather.ALERT_CONFIG) { parameter("farmId", farmId) }.body()
    }

    override suspend fun updateAlertConfig(
        farmId: String,
        request: UpdateAlertConfigRequest,
    ): Result<WeatherAlertConfig> = runCatching {
        client.put(ApiRoutes.Weather.ALERT_CONFIG) {
            parameter("farmId", farmId)
            setBody(request)
        }.body()
    }

    override suspend fun getWeatherHistory(farmId: String, days: Int): Result<WeatherHistoryResponse> =
        runCatching {
            client.get(ApiRoutes.Weather.HISTORY) {
                parameter("farmId", farmId)
                parameter("days", days)
            }.body()
        }
}
