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

data class WeatherAlertDto(
    val title: String,
    val description: String,
    val severity: String, // LOW, MEDIUM, HIGH, CRITICAL
    val type: String, // RAIN, HEAT, COLD, WIND, PESTICIDE_WARNING
)

data class WeatherAlertsResponseDto(
    val alerts: List<WeatherAlertDto>,
    val pesticideSprayWindow: PesticideSprayWindowDto?,
)

data class PesticideSprayWindowDto(
    val canSprayNow: Boolean,
    val reason: String,
    val nextSafeWindow: String?, // e.g. "Tomorrow 6:00 AM - 10:00 AM"
)

data class WeatherHistoryDto(
    val date: String,
    val minTemp: Double?,
    val maxTemp: Double?,
    val rainfallMm: Double?,
    val humidity: Int?,
)

data class WeatherHistoryResponseDto(
    val farmId: String,
    val history: List<WeatherHistoryDto>,
)
