package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.FarmIncomeEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface FarmIncomeRepository : JpaRepository<FarmIncomeEntity, String> {
    fun findByFarmIdAndDateBetween(farmId: String, start: LocalDate, end: LocalDate): List<FarmIncomeEntity>
    fun findByFarmId(farmId: String): List<FarmIncomeEntity>
}
