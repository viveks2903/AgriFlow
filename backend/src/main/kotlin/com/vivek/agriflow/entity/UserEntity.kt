package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "users")
data class UserEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(unique = true, nullable = false, length = 15)
    val phone: String = "",
    @Column(length = 200)
    var name: String? = null,
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    var role: UserRole = UserRole.FARMER,
    @Column(name = "farm_id", length = 36)
    var farmId: String? = null,
    @Column(name = "fcm_token", length = 500)
    var fcmToken: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)

enum class UserRole {
    FARMER,
    MANAGER,
    ADMIN,
}
