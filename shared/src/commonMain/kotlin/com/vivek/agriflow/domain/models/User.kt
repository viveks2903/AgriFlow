package com.vivek.agriflow.domain.models

import com.vivek.agriflow.domain.enums.UserRole
import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val phone: String,
    val name: String,
    val role: UserRole,
    val farmId: String?,
    val fcmToken: String? = null,
)
