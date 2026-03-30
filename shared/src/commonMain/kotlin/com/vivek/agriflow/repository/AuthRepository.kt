package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.AuthTokens
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.network.dto.UpdateProfileRequest

interface AuthRepository {
    suspend fun sendOtp(phone: String): Result<Unit>
    suspend fun verifyOtp(phone: String, otp: String): Result<Pair<AuthTokens, User>>
    suspend fun refreshToken(refreshToken: String): Result<AuthTokens>
    suspend fun logout(): Result<Unit>
    suspend fun getMe(): Result<User>
    suspend fun updateProfile(request: UpdateProfileRequest): Result<User>
}
