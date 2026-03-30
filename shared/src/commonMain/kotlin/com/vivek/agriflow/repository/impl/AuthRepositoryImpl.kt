package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.domain.models.AuthTokens
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.TokenProvider
import com.vivek.agriflow.network.dto.RefreshTokenRequest
import com.vivek.agriflow.network.dto.RefreshTokenResponse
import com.vivek.agriflow.network.dto.SendOtpRequest
import com.vivek.agriflow.network.dto.UpdateProfileRequest
import com.vivek.agriflow.network.dto.VerifyOtpRequest
import com.vivek.agriflow.network.dto.VerifyOtpResponse
import com.vivek.agriflow.repository.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class AuthRepositoryImpl(
    private val client: HttpClient,
    private val tokenProvider: TokenProvider,
) : AuthRepository {

    override suspend fun sendOtp(phone: String): Result<Unit> = runCatching {
        client.post(ApiRoutes.Auth.SEND_OTP) {
            setBody(SendOtpRequest(phone))
        }
    }

    override suspend fun verifyOtp(phone: String, otp: String): Result<Pair<AuthTokens, User>> =
        runCatching {
            val response: VerifyOtpResponse = client.post(ApiRoutes.Auth.VERIFY_OTP) {
                setBody(VerifyOtpRequest(phone, otp))
            }.body()
            val tokens = AuthTokens(response.accessToken, response.refreshToken)
            tokenProvider.saveTokens(tokens)
            tokens to response.user
        }

    override suspend fun refreshToken(refreshToken: String): Result<AuthTokens> = runCatching {
        val response: RefreshTokenResponse = client.post(ApiRoutes.Auth.REFRESH) {
            setBody(RefreshTokenRequest(refreshToken))
        }.body()
        val tokens = AuthTokens(response.accessToken, response.refreshToken)
        tokenProvider.saveTokens(tokens)
        tokens
    }

    override suspend fun logout(): Result<Unit> = runCatching {
        client.post(ApiRoutes.Auth.LOGOUT)
        tokenProvider.clearTokens()
    }

    override suspend fun getMe(): Result<User> = runCatching {
        client.get(ApiRoutes.Auth.ME).body()
    }

    override suspend fun updateProfile(request: UpdateProfileRequest): Result<User> = runCatching {
        client.put(ApiRoutes.Auth.PROFILE) { setBody(request) }.body()
    }
}
