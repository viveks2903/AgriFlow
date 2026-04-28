package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.WeatherHistoryEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface WeatherHistoryRepository : JpaRepository<WeatherHistoryEntity, String> {
    fun findByFarmIdAndDateBetweenOrderByDateDesc(
        farmId: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<WeatherHistoryEntity>

    fun existsByFarmIdAndDate(farmId: String, date: LocalDate): Boolean
}
