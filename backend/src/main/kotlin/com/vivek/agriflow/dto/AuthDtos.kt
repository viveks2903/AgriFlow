package com.vivek.agriflow.dto

data class SendOtpRequest(val phone: String)
data class SendOtpResponse(val message: String)

data class VerifyOtpRequest(val phone: String, val otp: String)
data class VerifyOtpResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: UserDto,
)

data class RefreshTokenRequest(val refreshToken: String)
data class RefreshTokenResponse(val accessToken: String, val refreshToken: String)

data class UpdateProfileRequest(
    val name: String,
    val farmName: String? = null,
    val state: String? = null,
    val district: String? = null,
)

data class UserDto(
    val id: String,
    val phone: String,
    val name: String?,
    val role: String,
    val farmId: String?,
)

fun com.vivek.agriflow.entity.UserEntity.toDto() = UserDto(
    id = id,
    phone = phone,
    name = name,
    role = role.name,
    farmId = farmId,
)
