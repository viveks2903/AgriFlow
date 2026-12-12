package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.local.SessionStore
import com.vivek.agriflow.domain.models.AuthTokens
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.network.TokenProvider
import com.vivek.agriflow.network.dto.SupabaseErrorResponse
import com.vivek.agriflow.network.dto.SupabasePasswordSignInRequest
import com.vivek.agriflow.network.dto.SupabaseTokenResponse
import com.vivek.agriflow.network.dto.UpdateProfileRequest
import com.vivek.agriflow.repository.AuthRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

class AuthRepositoryImpl(
    private val client: HttpClient,
    private val tokenProvider: TokenProvider,
    private val sessionStore: SessionStore,
    private val supabaseUrl: String,
    private val supabaseApiKey: String,
) : AuthRepository {

    override suspend fun signIn(phone: String, password: String): Result<User> =
        runCatching {
            val response = client.post("${supabaseUrl.trimEnd('/')}/auth/v1/token?grant_type=password") {
                expectSuccess = false
                header("apikey", supabaseApiKey)
                setBody(SupabasePasswordSignInRequest(phone = phone, password = password))
            }
            if (!response.status.isSuccess()) {
                val errorBody = runCatching { response.body<SupabaseErrorResponse>() }
                    .getOrElse { SupabaseErrorResponse() }
                throw IllegalStateException(signInErrorMessage(response.status, errorBody))
            }

            val body: SupabaseTokenResponse = response.body()
            val tokens = AuthTokens(body.accessToken, body.refreshToken)
            tokenProvider.saveTokens(tokens)

            try {
                fetchCurrentUser()
            } catch (error: Throwable) {
                if (error.isUnauthorized()) {
                    clearLocalSession()
                    throw IllegalStateException(
                        "This phone number is not provisioned in AgriFlow yet. Contact your administrator."
                    )
                }
                throw IllegalStateException(
                    "Signed in to Supabase, but AgriFlow could not load your account. Try again."
                )
            }
        }

    override suspend fun restoreSession(): Result<User?> = runCatching {
        tokenProvider.getTokens() ?: return@runCatching null
        runCatching {
            fetchCurrentUser()
        }.recoverCatching { error ->
            if (error.isUnauthorized()) {
                clearLocalSession()
                null
            } else {
                sessionStore.getUser() ?: throw error
            }
        }.getOrThrow()
    }

    override suspend fun logout(): Result<Unit> {
        val result = runCatching {
            val accessToken = tokenProvider.getTokens()?.accessToken
            if (accessToken != null) {
                client.post("${supabaseUrl.trimEnd('/')}/auth/v1/logout") {
                    expectSuccess = false
                    header("apikey", supabaseApiKey)
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                }
            }
        }
        clearLocalSession()
        return result.map { Unit }
    }

    override suspend fun getMe(): Result<User> =
        runCatching {
            fetchCurrentUser()
        }.recoverCatching {
            if (it.isUnauthorized()) {
                clearLocalSession()
                throw IllegalStateException("Your session has expired. Please sign in again.")
            }
            sessionStore.getUser() ?: throw it
        }

    override suspend fun updateProfile(request: UpdateProfileRequest): Result<User> = runCatching {
        client.put(ApiRoutes.Auth.PROFILE) { setBody(request) }.body<User>().also(sessionStore::saveUser)
    }

    private suspend fun fetchCurrentUser(): User =
        client.get(ApiRoutes.Auth.ME).body<User>().also(sessionStore::saveUser)

    private suspend fun clearLocalSession() {
        tokenProvider.clearTokens()
        sessionStore.clear()
    }

    private fun signInErrorMessage(status: HttpStatusCode, error: SupabaseErrorResponse): String {
        val rawMessage = error.errorDescription
            ?.takeIf { it.isNotBlank() }
            ?: error.msg?.takeIf { it.isNotBlank() }
            ?: error.error?.takeIf { it.isNotBlank() }

        return when (status) {
            HttpStatusCode.BadRequest,
            HttpStatusCode.Unauthorized,
            HttpStatusCode.UnprocessableEntity,
            -> "Invalid phone number or password"

            else -> rawMessage ?: "Failed to sign in"
        }
    }

    private fun Throwable.isUnauthorized(): Boolean =
        this is ClientRequestException && response.status == HttpStatusCode.Unauthorized
}
