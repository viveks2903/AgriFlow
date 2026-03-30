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
data class WeatherAlertResponse(
    val alerts: List<WeatherAlertItem>,
)

@Serializable
data class WeatherAlertItem(
    val title: String,
    val description: String,
    val severity: String,
    val issuedAt: String,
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
