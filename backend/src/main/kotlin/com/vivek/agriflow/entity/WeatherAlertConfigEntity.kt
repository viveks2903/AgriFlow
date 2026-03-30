package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "weather_alert_configs")
data class WeatherAlertConfigEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, unique = true, length = 36)
    val farmId: String = "",
    @Column(name = "rain_alert_mm")
    var rainAlertMm: Double = 5.0,
    @Column(name = "heat_alert_celsius")
    var heatAlertCelsius: Double = 40.0,
    @Column(name = "cold_alert_celsius")
    var coldAlertCelsius: Double = 5.0,
    @Column(name = "wind_alert_kmh")
    var windAlertKmh: Double = 30.0,
    @Column(name = "enable_pesticide_warning")
    var enablePesticideWarning: Boolean = true,
)
