package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.FarmExpenseEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface FarmExpenseRepository : JpaRepository<FarmExpenseEntity, String> {
    fun findByFarmIdAndDateBetween(farmId: String, start: LocalDate, end: LocalDate): List<FarmExpenseEntity>
    fun findByFarmId(farmId: String): List<FarmExpenseEntity>
}
