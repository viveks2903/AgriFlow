package com.vivek.agriflow.service

import com.fasterxml.jackson.databind.JsonNode
import com.vivek.agriflow.dto.*
import com.vivek.agriflow.entity.WeatherAlertConfigEntity
import com.vivek.agriflow.entity.WeatherHistoryEntity
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.WeatherAlertConfigRepository
import com.vivek.agriflow.repository.WeatherHistoryRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.client.RestTemplate
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Service
class WeatherService(
    private val farmRepo: FarmRepository,
    private val alertConfigRepo: WeatherAlertConfigRepository,
    private val weatherHistoryRepo: WeatherHistoryRepository,
    private val restTemplate: RestTemplate,
) {
    private val log = LoggerFactory.getLogger(WeatherService::class.java)

    companion object {
        // Open-Meteo API — free, no key required
        private const val OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"
    }

    // ─── Current weather + 7-day forecast ─────────────────────────

    fun getCurrentWeather(farmId: String): WeatherResponseDto {
        val farm = farmRepo.findById(farmId).orElseThrow { RuntimeException("Farm not found") }
        val lat = farm.locationLat ?: 28.6139  // default: New Delhi
        val lng = farm.locationLng ?: 77.2090

        val url = buildString {
            append(OPEN_METEO_URL)
            append("?latitude=$lat&longitude=$lng")
            append("&current=temperature_2m,relative_humidity_2m,wind_speed_10m,rain,weather_code,uv_index")
            append("&daily=temperature_2m_max,temperature_2m_min,rain_sum,relative_humidity_2m_mean,weather_code")
            append("&timezone=auto")
            append("&forecast_days=7")
        }

        return try {
            val response = restTemplate.getForObject(url, JsonNode::class.java)!!
            parseWeatherResponse(response)
        } catch (e: Exception) {
            log.error("Open-Meteo API call failed for farm $farmId: ${e.message}")
            fallbackWeatherResponse()
        }
    }

    private fun parseWeatherResponse(json: JsonNode): WeatherResponseDto {
        val currentNode = json["current"]
        val current = WeatherDataDto(
            temperatureCelsius = currentNode["temperature_2m"].asDouble(),
            humidity = currentNode["relative_humidity_2m"].asInt(),
            windSpeedKmh = currentNode["wind_speed_10m"].asDouble(),
            uvIndex = currentNode["uv_index"]?.asInt() ?: 0,
            rainfallMm = currentNode["rain"].asDouble(),
            description = weatherCodeToDescription(currentNode["weather_code"].asInt()),
            iconCode = currentNode["weather_code"].asText(),
        )

        val daily = json["daily"]
        val dates = daily["time"].map { it.asText() }
        val maxTemps = daily["temperature_2m_max"].map { it.asDouble() }
        val minTemps = daily["temperature_2m_min"].map { it.asDouble() }
        val rainSums = daily["rain_sum"].map { it.asDouble() }
        val humidities = daily["relative_humidity_2m_mean"].map { it.asInt() }
        val weatherCodes = daily["weather_code"].map { it.asInt() }

        // Skip today (index 0), show next days
        val forecasts = (1 until dates.size).map { i ->
            WeatherForecastDto(
                date = dates[i],
                minTempCelsius = minTemps[i],
                maxTempCelsius = maxTemps[i],
                rainfallMm = rainSums[i],
                humidity = humidities[i],
                description = weatherCodeToDescription(weatherCodes[i]),
            )
        }

        return WeatherResponseDto(current = current, forecasts = forecasts)
    }

    private fun fallbackWeatherResponse(): WeatherResponseDto {
        val current = WeatherDataDto(
            temperatureCelsius = 0.0, humidity = 0, windSpeedKmh = 0.0,
            uvIndex = 0, rainfallMm = 0.0, description = "Weather data unavailable",
        )
        return WeatherResponseDto(current = current, forecasts = emptyList())
    }

    private fun weatherCodeToDescription(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Moderate rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71 -> "Light snowfall"
        73 -> "Moderate snowfall"
        75 -> "Heavy snowfall"
        77 -> "Snow grains"
        80 -> "Light rain showers"
        81 -> "Moderate rain showers"
        82 -> "Violent rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

    // ─── Smart alerts ──────────────────────────────────────────────

    fun getAlerts(farmId: String): WeatherAlertsResponseDto {
        val weather = getCurrentWeather(farmId)
        val config = getAlertConfig(farmId)

        val alerts = mutableListOf<WeatherAlertDto>()

        // Check current conditions
        val current = weather.current
        if (current.temperatureCelsius >= config.heatAlertCelsius) {
            alerts.add(
                WeatherAlertDto(
                    title = "Extreme Heat Warning",
                    description = "Temperature is ${current.temperatureCelsius}°C, above your threshold of ${config.heatAlertCelsius}°C. Ensure crops have adequate irrigation and consider shade nets for sensitive plants.",
                    severity = "HIGH",
                    type = "HEAT",
                )
            )
        }
        if (current.temperatureCelsius <= config.coldAlertCelsius) {
            alerts.add(
                WeatherAlertDto(
                    title = "Frost/Cold Warning",
                    description = "Temperature is ${current.temperatureCelsius}°C, below your threshold of ${config.coldAlertCelsius}°C. Protect tender crops with mulch or row covers.",
                    severity = "HIGH",
                    type = "COLD",
                )
            )
        }
        if (current.windSpeedKmh >= config.windAlertKmh) {
            alerts.add(
                WeatherAlertDto(
                    title = "High Wind Alert",
                    description = "Wind speed is ${current.windSpeedKmh} km/h, above your threshold of ${config.windAlertKmh} km/h. Secure loose materials and avoid spraying.",
                    severity = "MEDIUM",
                    type = "WIND",
                )
            )
        }

        // Check forecast for upcoming rain
        val rainForecast = weather.forecasts.filter { it.rainfallMm >= config.rainAlertMm }
        if (rainForecast.isNotEmpty()) {
            val nextRainDay = rainForecast.first()
            alerts.add(
                WeatherAlertDto(
                    title = "Rain Expected",
                    description = "Rain of ${nextRainDay.rainfallMm}mm forecast on ${nextRainDay.date}. Plan harvesting or drying operations accordingly.",
                    severity = if (nextRainDay.rainfallMm >= config.rainAlertMm * 3) "HIGH" else "MEDIUM",
                    type = "RAIN",
                )
            )
        }

        // Check forecast for upcoming heat/cold waves
        weather.forecasts.forEach { day ->
            if (day.maxTempCelsius >= config.heatAlertCelsius) {
                alerts.add(
                    WeatherAlertDto(
                        title = "Heat Wave Expected — ${day.date}",
                        description = "Max temperature of ${day.maxTempCelsius}°C expected. Plan extra irrigation.",
                        severity = "MEDIUM",
                        type = "HEAT",
                    )
                )
            }
            if (day.minTempCelsius <= config.coldAlertCelsius) {
                alerts.add(
                    WeatherAlertDto(
                        title = "Cold Snap Expected — ${day.date}",
                        description = "Min temperature of ${day.minTempCelsius}°C expected. Protect frost-sensitive crops.",
                        severity = "MEDIUM",
                        type = "COLD",
                    )
                )
            }
        }

        // Pesticide spray window
        val sprayWindow = if (config.enablePesticideWarning) {
            calculatePesticideSprayWindow(weather)
        } else null

        return WeatherAlertsResponseDto(alerts = alerts, pesticideSprayWindow = sprayWindow)
    }

    private fun calculatePesticideSprayWindow(weather: WeatherResponseDto): PesticideSprayWindowDto {
        val current = weather.current
        val now = LocalTime.now()

        // Can't spray if: raining, too windy (>15 km/h), or very hot (>35°C)
        val isRaining = current.rainfallMm > 0.5
        val isTooWindy = current.windSpeedKmh > 15.0
        val isTooHot = current.temperatureCelsius > 35.0
        val isTooEarly = now.isBefore(LocalTime.of(6, 0))
        val isTooLate = now.isAfter(LocalTime.of(10, 0)) && now.isBefore(LocalTime.of(16, 0))

        // Check if rain is expected in the next 4 hours (approximate via next day forecast)
        val rainSoon = weather.forecasts.firstOrNull()?.let { it.rainfallMm > 2.0 } ?: false

        val reasons = mutableListOf<String>()
        if (isRaining) reasons.add("currently raining (${current.rainfallMm}mm)")
        if (isTooWindy) reasons.add("wind too high (${current.windSpeedKmh} km/h — max 15)")
        if (isTooHot) reasons.add("temperature too high (${current.temperatureCelsius}°C — avoid above 35°C)")
        if (rainSoon) reasons.add("rain expected soon")
        if (isTooLate) reasons.add("midday heat — spray early morning (6-10 AM) or late afternoon (4-6 PM)")

        val canSpray = reasons.isEmpty() && !isTooEarly
        val reason = if (canSpray) {
            "Conditions are good for spraying. Low wind, no rain, moderate temperature."
        } else {
            "Do not spray now: ${reasons.joinToString("; ")}."
        }

        // Suggest next safe window
        val nextWindow = if (!canSpray) {
            if (now.isBefore(LocalTime.of(6, 0))) {
                "Today 6:00 AM — 10:00 AM (if no rain)"
            } else if (now.isBefore(LocalTime.of(16, 0))) {
                "Today 4:00 PM — 6:00 PM (if wind calms)"
            } else {
                "Tomorrow 6:00 AM — 10:00 AM"
            }
        } else null

        return PesticideSprayWindowDto(
            canSprayNow = canSpray,
            reason = reason,
            nextSafeWindow = nextWindow,
        )
    }

    // ─── Alert config ──────────────────────────────────────────────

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

    // ─── Weather history ───────────────────────────────────────────

    fun getWeatherHistory(farmId: String, days: Int = 30): WeatherHistoryResponseDto {
        val endDate = LocalDate.now()
        val startDate = endDate.minusDays(days.toLong())
        val records = weatherHistoryRepo.findByFarmIdAndDateBetweenOrderByDateDesc(farmId, startDate, endDate)
        return WeatherHistoryResponseDto(
            farmId = farmId,
            history = records.map {
                WeatherHistoryDto(
                    date = it.date.toString(),
                    minTemp = it.minTemp,
                    maxTemp = it.maxTemp,
                    rainfallMm = it.rainfallMm,
                    humidity = it.humidity,
                )
            },
        )
    }

    /**
     * Scheduled task: runs daily at 11 PM to store today's weather for all farms.
     */
    @Scheduled(cron = "0 0 23 * * *")
    @Transactional
    fun storeDaily() {
        val today = LocalDate.now()
        val farms = farmRepo.findAll()
        var saved = 0

        farms.forEach { farm ->
            if (weatherHistoryRepo.existsByFarmIdAndDate(farm.id, today)) return@forEach
            try {
                val weather = getCurrentWeather(farm.id)
                // Use today's forecast (first entry) for min/max, or current for humidity
                val todayForecast = weather.forecasts.firstOrNull()
                val entity = WeatherHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    farmId = farm.id,
                    date = today,
                    minTemp = todayForecast?.minTempCelsius ?: weather.current.temperatureCelsius,
                    maxTemp = todayForecast?.maxTempCelsius ?: weather.current.temperatureCelsius,
                    rainfallMm = weather.current.rainfallMm,
                    humidity = weather.current.humidity,
                )
                weatherHistoryRepo.save(entity)
                saved++
            } catch (e: Exception) {
                log.error("Failed to store weather for farm ${farm.id}: ${e.message}")
            }
        }
        log.info("Weather history: stored data for $saved/${farms.size} farms")
    }
}
