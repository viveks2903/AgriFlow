package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.network.dto.UpdateProfileRequest

interface AuthRepository {
    suspend fun signIn(phone: String, password: String): Result<User>
    suspend fun restoreSession(): Result<User?>
    suspend fun logout(): Result<Unit>
    suspend fun getMe(): Result<User>
    suspend fun updateProfile(request: UpdateProfileRequest): Result<User>
}
