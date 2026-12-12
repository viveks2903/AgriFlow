package com.vivek.agriflow.di

import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

/**
 * Statically checks that every definition in the app's Koin graph (including the new
 * DashboardViewModel deps, SprayLogStore and the three advisor ViewModels) can be constructed.
 * No network or database is touched.
 */
class KoinGraphTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun appGraphResolves() {
        module { includes(sharedModule, appModule) }.verify(
            extraTypes = listOf(
                // Provided by initKoin()'s runtime-config module via named qualifiers.
                String::class, Boolean::class,
                // HttpClient is built by the expect/actual createHttpClient() factory, which
                // supplies the platform engine; the static checker only sees HttpClient's constructor.
                io.ktor.client.engine.HttpClientEngine::class,
                io.ktor.client.HttpClientConfig::class,
            ),
        )
    }
}
