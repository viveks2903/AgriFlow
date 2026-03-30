package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.WeatherAlertConfigEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface WeatherAlertConfigRepository : JpaRepository<WeatherAlertConfigEntity, String> {
    fun findByFarmId(farmId: String): Optional<WeatherAlertConfigEntity>
}
