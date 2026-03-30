package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.FieldEntity
import org.springframework.data.jpa.repository.JpaRepository

interface FieldRepository : JpaRepository<FieldEntity, String> {
    fun findByFarmId(farmId: String): List<FieldEntity>
}
