package com.vivek.agriflow.domain.enums

import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    FARMER,
    MANAGER,
    ADMIN,
}
