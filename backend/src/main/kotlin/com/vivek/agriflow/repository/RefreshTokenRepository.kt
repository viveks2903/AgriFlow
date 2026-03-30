package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.RefreshTokenEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface RefreshTokenRepository : JpaRepository<RefreshTokenEntity, String> {
    fun findByToken(token: String): Optional<RefreshTokenEntity>
    fun deleteByUserId(userId: String)
}
