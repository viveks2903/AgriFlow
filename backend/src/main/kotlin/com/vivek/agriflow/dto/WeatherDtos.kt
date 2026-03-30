package com.vivek.agriflow.dto

data class WeatherDataDto(
    val temperatureCelsius: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val uvIndex: Int,
    val rainfallMm: Double,
    val description: String,
    val iconCode: String? = null,
)

data class WeatherForecastDto(
    val date: String,
    val minTempCelsius: Double,
    val maxTempCelsius: Double,
    val rainfallMm: Double,
    val humidity: Int,
    val description: String,
)

data class WeatherResponseDto(
    val current: WeatherDataDto,
    val forecasts: List<WeatherForecastDto>,
)

data class WeatherAlertConfigDto(
    val farmId: String,
    val rainAlertMm: Double,
    val heatAlertCelsius: Double,
    val coldAlertCelsius: Double,
    val windAlertKmh: Double,
    val enablePesticideWarning: Boolean,
)

data class UpdateAlertConfigRequest(
    val rainAlertMm: Double?,
    val heatAlertCelsius: Double?,
    val coldAlertCelsius: Double?,
    val windAlertKmh: Double?,
    val enablePesticideWarning: Boolean?,
)
