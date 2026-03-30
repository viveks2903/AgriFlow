package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.models.User
import kotlinx.serialization.Serializable

@Serializable
data class SendOtpRequest(val phone: String)

@Serializable
data class SendOtpResponse(val message: String)

@Serializable
data class VerifyOtpRequest(val phone: String, val otp: String)

@Serializable
data class VerifyOtpResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: User,
)

@Serializable
data class RefreshTokenRequest(val refreshToken: String)

@Serializable
data class RefreshTokenResponse(
    val accessToken: String,
    val refreshToken: String,
)

@Serializable
data class UpdateProfileRequest(
    val name: String,
    val farmName: String? = null,
    val state: String? = null,
    val district: String? = null,
)
