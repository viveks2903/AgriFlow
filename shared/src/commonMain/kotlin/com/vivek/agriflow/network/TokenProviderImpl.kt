package com.vivek.agriflow.network

import com.vivek.agriflow.domain.models.AuthTokens
import com.vivek.agriflow.network.dto.RefreshTokenRequest
import com.vivek.agriflow.network.dto.RefreshTokenResponse
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class TokenProviderImpl(
    private val settings: Settings,
    private val baseUrl: String,
) : TokenProvider {

    override suspend fun getTokens(): AuthTokens? {
        val access = settings.getStringOrNull(KEY_ACCESS_TOKEN) ?: return null
        val refresh = settings.getStringOrNull(KEY_REFRESH_TOKEN) ?: return null
        return AuthTokens(access, refresh)
    }

    override suspend fun refreshTokens(): AuthTokens? {
        val refresh = settings.getStringOrNull(KEY_REFRESH_TOKEN) ?: return null
        return try {
            val client = HttpClient {
                install(io.ktor.client.plugins.contentnegotiation.ContentNegotiation) {
                    json(Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    })
                }
            }
            val response: RefreshTokenResponse = client.post("$baseUrl${ApiRoutes.Auth.REFRESH}") {
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(refresh))
            }.body()
            client.close()
            val tokens = AuthTokens(response.accessToken, response.refreshToken)
            saveTokens(tokens)
            tokens
        } catch (e: Exception) {
            clearTokens()
            null
        }
    }

    override suspend fun saveTokens(tokens: AuthTokens) {
        settings.putString(KEY_ACCESS_TOKEN, tokens.accessToken)
        settings.putString(KEY_REFRESH_TOKEN, tokens.refreshToken)
    }

    override suspend fun clearTokens() {
        settings.remove(KEY_ACCESS_TOKEN)
        settings.remove(KEY_REFRESH_TOKEN)
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "auth_access_token"
        private const val KEY_REFRESH_TOKEN = "auth_refresh_token"
    }
}
