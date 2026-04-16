package com.vivek.agriflow.di

import com.vivek.agriflow.API_BASE_URL
import com.vivek.agriflow.di.sharedModule
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module

fun initKoin() {
    startKoin {
        modules(
            module {
                single(named("baseUrl")) { API_BASE_URL }
            },
            sharedModule,
            appModule,
        )
    }
}
