package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.CropSeasonEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CropSeasonRepository : JpaRepository<CropSeasonEntity, String> {
    fun findByFieldId(fieldId: String): List<CropSeasonEntity>
    fun findByFarmId(farmId: String): List<CropSeasonEntity>
    fun findByFarmIdAndCropType(farmId: String, cropType: String): List<CropSeasonEntity>
}
