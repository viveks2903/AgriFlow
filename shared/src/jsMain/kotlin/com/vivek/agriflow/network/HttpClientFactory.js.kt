package com.vivek.agriflow.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js

actual fun createHttpClient(
    baseUrl: String,
    tokenProvider: TokenProvider,
): HttpClient = HttpClient(Js) {
    commonConfig(baseUrl, tokenProvider)
}
