package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.PesticideEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface PesticideRepository : JpaRepository<PesticideEntity, String> {
    fun findByType(type: String): List<PesticideEntity>

    @Query("SELECT p FROM PesticideEntity p WHERE LOWER(p.cropsJson) LIKE LOWER(CONCAT('%', :crop, '%'))")
    fun findByCrop(crop: String): List<PesticideEntity>

    @Query("SELECT p FROM PesticideEntity p WHERE p.type = :type AND LOWER(p.cropsJson) LIKE LOWER(CONCAT('%', :crop, '%'))")
    fun findByTypeAndCrop(type: String, crop: String): List<PesticideEntity>
}
