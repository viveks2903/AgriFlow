package com.vivek.agriflow.di

import com.vivek.agriflow.PlatformRuntimeConfig
import com.vivek.agriflow.di.sharedModule
import org.koin.mp.KoinPlatform
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module

fun initKoin() {
    if (KoinPlatform.getKoinOrNull() != null) return
    val appConfig = PlatformRuntimeConfig.current

    startKoin {
        modules(
            module {
                single(named("baseUrl")) { appConfig.apiBaseUrl }
                single(named("supabaseUrl")) { appConfig.supabaseUrl }
                single(named("supabaseApiKey")) { appConfig.supabaseApiKey }
                single(named("appEnvironmentName")) { appConfig.environmentName }
                single(named("networkLoggingEnabled")) { appConfig.networkLoggingEnabled }
            },
            sharedModule,
            appModule,
        )
    }
}
