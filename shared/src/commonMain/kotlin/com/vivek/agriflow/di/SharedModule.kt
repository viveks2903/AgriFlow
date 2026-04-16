package com.vivek.agriflow.di

import com.vivek.agriflow.network.TokenProvider
import com.vivek.agriflow.network.TokenProviderImpl
import com.vivek.agriflow.network.createHttpClient
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.DiseaseRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FinanceRepository
import com.vivek.agriflow.repository.WeatherRepository
import com.vivek.agriflow.repository.impl.AlarmRepositoryImpl
import com.vivek.agriflow.repository.impl.AttendanceRepositoryImpl
import com.vivek.agriflow.repository.impl.AuthRepositoryImpl
import com.vivek.agriflow.repository.impl.DiseaseRepositoryImpl
import com.vivek.agriflow.repository.impl.FarmRepositoryImpl
import com.vivek.agriflow.repository.impl.FinanceRepositoryImpl
import com.vivek.agriflow.repository.impl.WeatherRepositoryImpl
import com.russhwolf.settings.Settings
import org.koin.core.qualifier.named
import org.koin.dsl.module

val sharedModule = module {
    single { Settings() }

    single<TokenProvider> {
        TokenProviderImpl(
            settings = get(),
            baseUrl = get(named("baseUrl")),
        )
    }

    single {
        createHttpClient(
            baseUrl = get(named("baseUrl")),
            tokenProvider = get(),
        )
    }

    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<AttendanceRepository> { AttendanceRepositoryImpl(get()) }
    single<WeatherRepository> { WeatherRepositoryImpl(get()) }
    single<DiseaseRepository> { DiseaseRepositoryImpl(get()) }
    single<FinanceRepository> { FinanceRepositoryImpl(get()) }
    single<AlarmRepository> { AlarmRepositoryImpl(get()) }
    single<FarmRepository> { FarmRepositoryImpl(get()) }
}
