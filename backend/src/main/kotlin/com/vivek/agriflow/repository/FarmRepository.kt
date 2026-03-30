package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.FarmEntity
import org.springframework.data.jpa.repository.JpaRepository

interface FarmRepository : JpaRepository<FarmEntity, String> {
    fun findByOwnerId(ownerId: String): List<FarmEntity>
}
