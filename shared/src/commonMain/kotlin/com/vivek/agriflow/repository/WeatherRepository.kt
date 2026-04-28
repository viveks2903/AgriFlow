package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.WeatherAlertConfig
import com.vivek.agriflow.network.dto.UpdateAlertConfigRequest
import com.vivek.agriflow.network.dto.WeatherAlertResponse
import com.vivek.agriflow.network.dto.WeatherResponse

interface WeatherRepository {
    suspend fun getCurrentWeather(farmId: String): Result<WeatherResponse>
    suspend fun getAlerts(farmId: String): Result<WeatherAlertResponse>
    suspend fun getAlertConfig(farmId: String): Result<WeatherAlertConfig>
    suspend fun updateAlertConfig(farmId: String, request: UpdateAlertConfigRequest): Result<WeatherAlertConfig>
}
