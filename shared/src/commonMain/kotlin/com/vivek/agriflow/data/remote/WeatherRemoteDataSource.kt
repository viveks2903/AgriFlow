package com.vivek.agriflow.data.remote

import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.dto.UpdateAlertConfigRequest
import com.vivek.agriflow.network.dto.WeatherAlertsResponse
import com.vivek.agriflow.network.dto.WeatherHistoryResponse
import com.vivek.agriflow.network.dto.WeatherResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class WeatherRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun getCurrentWeather(farmId: String): WeatherResponse =
        client.get(ApiRoutes.Weather.CURRENT) { parameter("farmId", farmId) }.body()

    suspend fun getAlerts(farmId: String): WeatherAlertsResponse =
        client.get(ApiRoutes.Weather.ALERTS) { parameter("farmId", farmId) }.body()

    suspend fun getAlertConfig(farmId: String): WeatherAlertConfig =
        client.get(ApiRoutes.Weather.ALERT_CONFIG) { parameter("farmId", farmId) }.body()

    suspend fun updateAlertConfig(farmId: String, request: UpdateAlertConfigRequest): WeatherAlertConfig =
        client.put(ApiRoutes.Weather.ALERT_CONFIG) {
            parameter("farmId", farmId)
            setBody(request)
        }.body()

    suspend fun getWeatherHistory(farmId: String, days: Int): WeatherHistoryResponse =
        client.get(ApiRoutes.Weather.HISTORY) {
            parameter("farmId", farmId)
            parameter("days", days)
        }.body()
}
