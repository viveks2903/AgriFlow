package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "refresh_tokens")
data class RefreshTokenEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id", nullable = false, length = 36)
    val userId: String = "",
    @Column(nullable = false, unique = true, length = 500)
    val token: String = "",
    @Column(name = "expires_at", nullable = false)
    val expiresAt: LocalDateTime = LocalDateTime.now(),
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
