package com.vivek.agriflow.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun createHttpClient(
    baseUrl: String,
    tokenProvider: TokenProvider,
    networkLoggingEnabled: Boolean,
): HttpClient = HttpClient(Darwin) {
    commonConfig(baseUrl, tokenProvider, networkLoggingEnabled)
}
