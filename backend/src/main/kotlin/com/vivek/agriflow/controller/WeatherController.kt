package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.WeatherService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/weather")
class WeatherController(private val weatherService: WeatherService) {

    @GetMapping("/current")
    fun current(@RequestParam farmId: String): ResponseEntity<WeatherResponseDto> =
        ResponseEntity.ok(weatherService.getCurrentWeather(farmId))

    @GetMapping("/alerts")
    fun alerts(@RequestParam farmId: String): ResponseEntity<WeatherAlertsResponseDto> =
        ResponseEntity.ok(weatherService.getAlerts(farmId))

    @GetMapping("/alert-config")
    fun getAlertConfig(@RequestParam farmId: String): ResponseEntity<WeatherAlertConfigDto> =
        ResponseEntity.ok(weatherService.getAlertConfig(farmId))

    @PutMapping("/alert-config")
    fun updateAlertConfig(
        @RequestParam farmId: String,
        @RequestBody request: UpdateAlertConfigRequest,
    ): ResponseEntity<WeatherAlertConfigDto> =
        ResponseEntity.ok(weatherService.updateAlertConfig(farmId, request))

    @GetMapping("/history")
    fun history(
        @RequestParam farmId: String,
        @RequestParam(defaultValue = "30") days: Int,
    ): ResponseEntity<WeatherHistoryResponseDto> =
        ResponseEntity.ok(weatherService.getWeatherHistory(farmId, days))
}
