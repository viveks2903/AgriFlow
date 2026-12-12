package com.vivek.agriflow.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class SupabasePasswordSignInRequest(
    val phone: String,
    val password: String,
)

@Serializable
data class SupabaseRefreshTokenRequest(
    @SerialName("refresh_token")
    val refreshToken: String,
)

@Serializable
data class SupabaseTokenResponse(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("refresh_token")
    val refreshToken: String,
    @SerialName("expires_in")
    val expiresIn: Long? = null,
    @SerialName("token_type")
    val tokenType: String? = null,
)

@Serializable
data class SupabaseErrorResponse(
    val error: String? = null,
    @SerialName("error_description")
    val errorDescription: String? = null,
    val msg: String? = null,
)

@Serializable
data class UpdateProfileRequest(
    val name: String,
    val farmName: String? = null,
    val state: String? = null,
    val district: String? = null,
)
