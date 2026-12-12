package com.vivek.agriflow.network

import com.chuckerteam.chucker.api.ChuckerCollector
import com.chuckerteam.chucker.api.ChuckerInterceptor
import com.chuckerteam.chucker.api.RetentionManager
import com.vivek.agriflow.data.local.AndroidPlatformContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

actual fun createHttpClient(
    baseUrl: String,
    tokenProvider: TokenProvider,
    networkLoggingEnabled: Boolean,
): HttpClient {
    val context = AndroidPlatformContext.requireContext()
    val chuckerInterceptor = ChuckerInterceptor.Builder(context)
        .collector(
            ChuckerCollector(
                context = context,
                showNotification = true,
                retentionPeriod = RetentionManager.Period.ONE_DAY,
            ),
        )
        .maxContentLength(250_000L)
        .alwaysReadResponseBody(true)
        .build()

    return HttpClient(OkHttp) {
        commonConfig(baseUrl, tokenProvider, networkLoggingEnabled)
        engine {
            addInterceptor(chuckerInterceptor)
        }
    }
}
