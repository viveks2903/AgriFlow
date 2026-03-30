package com.vivek.agriflow.service

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.entity.WeatherAlertConfigEntity
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.WeatherAlertConfigRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

@Service
class WeatherService(
    private val farmRepo: FarmRepository,
    private val alertConfigRepo: WeatherAlertConfigRepository,
) {
    fun getCurrentWeather(farmId: String): WeatherResponseDto {
        // Stub data — will be replaced with WeatherAPI.com integration
        val current = WeatherDataDto(
            temperatureCelsius = 32.0, humidity = 65, windSpeedKmh = 12.0,
            uvIndex = 7, rainfallMm = 0.0, description = "Partly cloudy",
        )
        val forecasts = (1..5).map { day ->
            WeatherForecastDto(
                date = LocalDate.now().plusDays(day.toLong()).toString(),
                minTempCelsius = 24.0 + day, maxTempCelsius = 34.0 + day,
                rainfallMm = if (day == 3) 8.0 else 0.0,
                humidity = 60 + day * 2, description = if (day == 3) "Rain expected" else "Sunny",
            )
        }
        return WeatherResponseDto(current = current, forecasts = forecasts)
    }

    fun getAlertConfig(farmId: String): WeatherAlertConfigDto {
        val config = alertConfigRepo.findByFarmId(farmId).orElseGet {
            alertConfigRepo.save(WeatherAlertConfigEntity(id = UUID.randomUUID().toString(), farmId = farmId))
        }
        return config.toDto()
    }

    @Transactional
    fun updateAlertConfig(farmId: String, request: UpdateAlertConfigRequest): WeatherAlertConfigDto {
        val config = alertConfigRepo.findByFarmId(farmId).orElseGet {
            alertConfigRepo.save(WeatherAlertConfigEntity(id = UUID.randomUUID().toString(), farmId = farmId))
        }
        request.rainAlertMm?.let { config.rainAlertMm = it }
        request.heatAlertCelsius?.let { config.heatAlertCelsius = it }
        request.coldAlertCelsius?.let { config.coldAlertCelsius = it }
        request.windAlertKmh?.let { config.windAlertKmh = it }
        request.enablePesticideWarning?.let { config.enablePesticideWarning = it }
        return alertConfigRepo.save(config).toDto()
    }

    private fun WeatherAlertConfigEntity.toDto() = WeatherAlertConfigDto(
        farmId = farmId, rainAlertMm = rainAlertMm,
        heatAlertCelsius = heatAlertCelsius, coldAlertCelsius = coldAlertCelsius,
        windAlertKmh = windAlertKmh, enablePesticideWarning = enablePesticideWarning,
    )
}
