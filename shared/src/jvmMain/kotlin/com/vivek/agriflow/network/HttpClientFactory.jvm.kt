package com.vivek.agriflow.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.java.Java

actual fun createHttpClient(
    baseUrl: String,
    tokenProvider: TokenProvider,
): HttpClient = HttpClient(Java) {
    commonConfig(baseUrl, tokenProvider)
}
