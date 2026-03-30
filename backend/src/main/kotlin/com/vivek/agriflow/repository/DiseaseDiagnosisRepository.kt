package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.DiseaseDiagnosisEntity
import org.springframework.data.jpa.repository.JpaRepository

interface DiseaseDiagnosisRepository : JpaRepository<DiseaseDiagnosisEntity, String> {
    fun findByFarmIdOrderByDiagnosedAtDesc(farmId: String): List<DiseaseDiagnosisEntity>
}
