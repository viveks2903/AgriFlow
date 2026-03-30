package com.vivek.agriflow.domain.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.serializers.LocalDateIso8601Serializer
import kotlinx.serialization.Serializable

@Serializable
data class WeatherData(
    val temperatureCelsius: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val uvIndex: Int,
    val rainfallMm: Double,
    val description: String,
    val iconCode: String? = null,
)

@Serializable
data class WeatherForecast(
    @Serializable(with = LocalDateIso8601Serializer::class)
    val date: LocalDate,
    val minTempCelsius: Double,
    val maxTempCelsius: Double,
    val rainfallMm: Double,
    val humidity: Int,
    val description: String,
    val iconCode: String? = null,
)

@Serializable
data class WeatherAlertConfig(
    val farmId: String,
    val rainAlertMm: Double = 5.0,
    val heatAlertCelsius: Double = 40.0,
    val coldAlertCelsius: Double = 5.0,
    val windAlertKmh: Double = 30.0,
    val enablePesticideWarning: Boolean = true,
)
