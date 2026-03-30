package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface UserRepository : JpaRepository<UserEntity, String> {
    fun findByPhone(phone: String): Optional<UserEntity>
    fun existsByPhone(phone: String): Boolean
}
