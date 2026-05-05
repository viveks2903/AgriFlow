package com.vivek.agriflow.data.local

import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.network.dto.WeatherAlertsResponse
import com.vivek.agriflow.network.dto.WeatherResponse
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class WeatherCacheStore(
    private val settings: Settings,
    private val json: Json,
) {
    fun saveCurrentWeather(farmId: String, response: WeatherResponse, cachedAtEpochMs: Long) {
        settings.putString(currentKey(farmId), json.encodeToString(CachedWeatherResponse(cachedAtEpochMs, response)))
    }

    fun getCurrentWeather(farmId: String): CachedWeatherResponse? =
        settings.getStringOrNull(currentKey(farmId))
            ?.let { runCatching { json.decodeFromString<CachedWeatherResponse>(it) }.getOrNull() }

    fun saveAlerts(farmId: String, response: WeatherAlertsResponse, cachedAtEpochMs: Long) {
        settings.putString(alertsKey(farmId), json.encodeToString(CachedWeatherAlerts(cachedAtEpochMs, response)))
    }

    fun getAlerts(farmId: String): CachedWeatherAlerts? =
        settings.getStringOrNull(alertsKey(farmId))
            ?.let { runCatching { json.decodeFromString<CachedWeatherAlerts>(it) }.getOrNull() }

    fun saveAlertConfig(farmId: String, config: WeatherAlertConfig, cachedAtEpochMs: Long) {
        settings.putString(configKey(farmId), json.encodeToString(CachedAlertConfig(cachedAtEpochMs, config)))
    }

    fun getAlertConfig(farmId: String): CachedAlertConfig? =
        settings.getStringOrNull(configKey(farmId))
            ?.let { runCatching { json.decodeFromString<CachedAlertConfig>(it) }.getOrNull() }

    @Serializable
    data class CachedWeatherResponse(
        val cachedAtEpochMs: Long,
        val response: WeatherResponse,
    )

    @Serializable
    data class CachedWeatherAlerts(
        val cachedAtEpochMs: Long,
        val response: WeatherAlertsResponse,
    )

    @Serializable
    data class CachedAlertConfig(
        val cachedAtEpochMs: Long,
        val config: WeatherAlertConfig,
    )

    private fun currentKey(farmId: String) = "weather_current_$farmId"
    private fun alertsKey(farmId: String) = "weather_alerts_$farmId"
    private fun configKey(farmId: String) = "weather_alert_config_$farmId"
}
