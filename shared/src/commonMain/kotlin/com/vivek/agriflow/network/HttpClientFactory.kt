package com.vivek.agriflow.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

expect fun createHttpClient(
    baseUrl: String,
    tokenProvider: TokenProvider,
    networkLoggingEnabled: Boolean,
): HttpClient

internal fun HttpClientConfig<*>.commonConfig(
    baseUrl: String,
    tokenProvider: TokenProvider,
    networkLoggingEnabled: Boolean,
) {
    expectSuccess = true

    defaultRequest {
        url(baseUrl)
        contentType(ContentType.Application.Json)
    }

    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
            prettyPrint = false
            encodeDefaults = true
        })
    }

    if (networkLoggingEnabled) {
        install(Logging) {
            level = LogLevel.HEADERS
        }
    }

    install(Auth) {
        bearer {
            loadTokens {
                tokenProvider.getTokens()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                tokenProvider.refreshTokens()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            sendWithoutRequest { request ->
                val path = request.url.build().encodedPath
                path.startsWith("/api/")
            }
        }
    }
}
