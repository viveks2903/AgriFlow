package com.vivek.agriflow.di

import com.vivek.agriflow.data.local.AlarmLocalDataSource
import com.vivek.agriflow.data.local.AttendanceLocalDataSource
import com.vivek.agriflow.data.local.DatabaseDriverFactory
import com.vivek.agriflow.data.local.EmployeeLocalDataSource
import com.vivek.agriflow.data.local.FieldLocalDataSource
import com.vivek.agriflow.data.local.FinanceLocalDataSource
import com.vivek.agriflow.data.local.LocalDatabase
import com.vivek.agriflow.data.local.SessionStore
import com.vivek.agriflow.data.local.SyncQueueLocalDataSource
import com.vivek.agriflow.data.local.WeatherCacheStore
import com.vivek.agriflow.data.local.WeatherLocalDataSource
import com.vivek.agriflow.data.remote.AnalyticsRemoteDataSource
import com.vivek.agriflow.data.remote.AlarmRemoteDataSource
import com.vivek.agriflow.data.remote.AttendanceRemoteDataSource
import com.vivek.agriflow.data.remote.CropCalendarRemoteDataSource
import com.vivek.agriflow.data.remote.FarmRemoteDataSource
import com.vivek.agriflow.data.remote.FinanceRemoteDataSource
import com.vivek.agriflow.data.remote.LoanReportRemoteDataSource
import com.vivek.agriflow.data.remote.MandiRemoteDataSource
import com.vivek.agriflow.data.remote.WeatherRemoteDataSource
import com.vivek.agriflow.data.sync.SyncManager
import com.vivek.agriflow.network.NetworkMonitor
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.network.TokenProvider
import com.vivek.agriflow.network.TokenProviderImpl
import com.vivek.agriflow.network.createHttpClient
import com.vivek.agriflow.notifications.AlarmScheduler
import com.vivek.agriflow.reports.LoanReportSharer
import com.vivek.agriflow.repository.AnalyticsRepository
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.CropCalendarRepository
import com.vivek.agriflow.repository.DiseaseRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FinanceRepository
import com.vivek.agriflow.repository.LoanReportRepository
import com.vivek.agriflow.repository.MandiRepository
import com.vivek.agriflow.repository.WeatherRepository
import com.vivek.agriflow.repository.impl.AnalyticsRepositoryImpl
import com.vivek.agriflow.repository.impl.AlarmRepositoryImpl
import com.vivek.agriflow.repository.impl.AttendanceRepositoryImpl
import com.vivek.agriflow.repository.impl.AuthRepositoryImpl
import com.vivek.agriflow.repository.impl.CropCalendarRepositoryImpl
import com.vivek.agriflow.repository.impl.DiseaseRepositoryImpl
import com.vivek.agriflow.repository.impl.FarmRepositoryImpl
import com.vivek.agriflow.repository.impl.FinanceRepositoryImpl
import com.vivek.agriflow.repository.impl.LoanReportRepositoryImpl
import com.vivek.agriflow.repository.impl.MandiRepositoryImpl
import com.vivek.agriflow.repository.impl.WeatherRepositoryImpl
import com.russhwolf.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.koin.core.qualifier.named
import org.koin.dsl.module

val sharedModule = module {
    single { Settings() }
    single(named("appScope")) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
            prettyPrint = false
        }
    }

    single { DatabaseDriverFactory() }
    single { LocalDatabase(get()) }
    single { SessionStore(get(), get()) }
    single { WeatherCacheStore(get(), get()) }
    single { SprayLogStore(get(), get()) }
    single { NetworkMonitor() }
    single { AlarmScheduler() }
    single { LoanReportSharer() }

    single { EmployeeLocalDataSource(get()) }
    single { FieldLocalDataSource(get()) }
    single { AttendanceLocalDataSource(get()) }
    single { FinanceLocalDataSource(get()) }
    single { AlarmLocalDataSource(get()) }
    single { WeatherLocalDataSource(get()) }
    single { SyncQueueLocalDataSource(get()) }

    single<TokenProvider> {
        TokenProviderImpl(
            settings = get(),
            supabaseUrl = get(named("supabaseUrl")),
            supabaseApiKey = get(named("supabaseApiKey")),
        )
    }

    single {
        createHttpClient(
            baseUrl = get(named("baseUrl")),
            tokenProvider = get(),
            networkLoggingEnabled = get(named("networkLoggingEnabled")),
        )
    }

    single { AnalyticsRemoteDataSource(get()) }
    single { AttendanceRemoteDataSource(get()) }
    single { FinanceRemoteDataSource(get()) }
    single { LoanReportRemoteDataSource(get()) }
    single { AlarmRemoteDataSource(get()) }
    single { FarmRemoteDataSource(get()) }
    single { CropCalendarRemoteDataSource(get()) }
    single { MandiRemoteDataSource(get()) }
    single { WeatherRemoteDataSource(get()) }
    single {
        SyncManager(
            appScope = get(named("appScope")),
            json = get(),
            networkMonitor = get(),
            syncQueueLocal = get(),
            employeeLocal = get(),
            attendanceLocal = get(),
            financeLocal = get(),
            alarmLocal = get(),
            attendanceRemote = get(),
            financeRemote = get(),
            alarmRemote = get(),
        )
    }

    single<AuthRepository> {
        AuthRepositoryImpl(
            client = get(),
            tokenProvider = get(),
            sessionStore = get(),
            supabaseUrl = get(named("supabaseUrl")),
            supabaseApiKey = get(named("supabaseApiKey")),
        )
    }
    single<AnalyticsRepository> { AnalyticsRepositoryImpl(get()) }
    single<LoanReportRepository> { LoanReportRepositoryImpl(get()) }
    single<AttendanceRepository> {
        AttendanceRepositoryImpl(
            appScope = get(named("appScope")),
            json = get(),
            employeeLocal = get(),
            attendanceLocal = get(),
            remote = get(),
            syncManager = get(),
        )
    }
    single<WeatherRepository> { WeatherRepositoryImpl(get()) }
    single<MandiRepository> { MandiRepositoryImpl(get()) }
    single<CropCalendarRepository> { CropCalendarRepositoryImpl(get()) }
    single<DiseaseRepository> { DiseaseRepositoryImpl(get()) }
    single<FinanceRepository> {
        FinanceRepositoryImpl(
            appScope = get(named("appScope")),
            json = get(),
            local = get(),
            remote = get(),
            syncManager = get(),
        )
    }
    single<AlarmRepository> {
        AlarmRepositoryImpl(
            appScope = get(named("appScope")),
            json = get(),
            local = get(),
            remote = get(),
            syncManager = get(),
            scheduler = get(),
        )
    }
    single<FarmRepository> {
        FarmRepositoryImpl(
            appScope = get(named("appScope")),
            fieldLocal = get(),
            fieldRemote = get(),
            client = get(),
        )
    }
}
