package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.EmployeeEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EmployeeRepository : JpaRepository<EmployeeEntity, String> {
    fun findByFarmIdAndIsActiveTrue(farmId: String): List<EmployeeEntity>
    fun findByFarmId(farmId: String): List<EmployeeEntity>
}
