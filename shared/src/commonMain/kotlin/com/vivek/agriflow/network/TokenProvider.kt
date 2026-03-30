package com.vivek.agriflow.network

import com.vivek.agriflow.domain.models.AuthTokens

interface TokenProvider {
    suspend fun getTokens(): AuthTokens?
    suspend fun refreshTokens(): AuthTokens?
    suspend fun saveTokens(tokens: AuthTokens)
    suspend fun clearTokens()
}
