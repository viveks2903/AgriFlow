package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(
    name = "weather_history",
    uniqueConstraints = [UniqueConstraint(columnNames = ["farm_id", "date"])],
)
data class WeatherHistoryEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(nullable = false)
    val date: LocalDate = LocalDate.now(),
    @Column(name = "min_temp")
    val minTemp: Double? = null,
    @Column(name = "max_temp")
    val maxTemp: Double? = null,
    @Column(name = "rainfall_mm")
    val rainfallMm: Double? = null,
    @Column
    val humidity: Int? = null,
)
