package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.domain.models.WeatherData
import com.vivek.agriflow.domain.models.WeatherForecast
import kotlinx.serialization.Serializable

@Serializable
data class WeatherResponse(
    val current: WeatherData,
    val forecasts: List<WeatherForecast>,
)

@Serializable
data class WeatherAlertItem(
    val title: String,
    val description: String,
    val severity: String,
    val type: String,
)

@Serializable
data class PesticideSprayWindow(
    val canSprayNow: Boolean,
    val reason: String,
    val nextSafeWindow: String? = null,
)

@Serializable
data class WeatherAlertsResponse(
    val alerts: List<WeatherAlertItem>,
    val pesticideSprayWindow: PesticideSprayWindow? = null,
)

@Serializable
data class UpdateAlertConfigRequest(
    val rainAlertMm: Double,
    val heatAlertCelsius: Double,
    val coldAlertCelsius: Double,
    val windAlertKmh: Double,
    val enablePesticideWarning: Boolean,
)

@Serializable
data class WeatherAlertConfigResponse(
    val config: WeatherAlertConfig,
)

@Serializable
data class WeatherHistoryItem(
    val date: String,
    val minTemp: Double? = null,
    val maxTemp: Double? = null,
    val rainfallMm: Double? = null,
    val humidity: Int? = null,
)

@Serializable
data class WeatherHistoryResponse(
    val farmId: String,
    val history: List<WeatherHistoryItem>,
)
