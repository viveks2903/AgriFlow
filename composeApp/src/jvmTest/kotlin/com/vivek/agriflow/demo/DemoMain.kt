package com.vivek.agriflow.demo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.russhwolf.settings.PreferencesSettings
import com.vivek.agriflow.App
import com.vivek.agriflow.advisor.SprayLogStore
import com.vivek.agriflow.di.appModule
import com.vivek.agriflow.di.sharedModule
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.FinanceRepository
import com.vivek.agriflow.repository.MandiRepository
import com.vivek.agriflow.repository.WeatherRepository
import com.vivek.agriflow.testing.FakeAlarmRepository
import com.vivek.agriflow.testing.FakeAuthRepository
import com.vivek.agriflow.testing.FakeFarmRepository
import com.vivek.agriflow.testing.FakeFinanceRepository
import com.vivek.agriflow.testing.FakeMandiRepository
import com.vivek.agriflow.testing.FakeWeatherRepository
import kotlinx.serialization.json.Json
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.prefs.Preferences

/**
 * Runs the real desktop app with sample farm data — no backend, database or Supabase needed.
 *
 *   ./gradlew :composeApp:runDemo
 *
 * Sign in with any 10-digit number and any password. Dashboard, Farm Plan, Spray Safety Log,
 * Sell or Hold, Weather and Reminders use sample data; other screens call the local backend
 * (http://localhost:8080) and show an error if it isn't running.
 */
fun main() {
    startKoin {
        allowOverride(true)
        modules(
            module {
                single(named("baseUrl")) { "http://localhost:8080" }
                single(named("supabaseUrl")) { "https://demo.invalid" }
                single(named("supabaseApiKey")) { "demo" }
                single(named("appEnvironmentName")) { "demo" }
                single(named("networkLoggingEnabled")) { false }
            },
            sharedModule,
            appModule,
            module {
                single<AuthRepository> { FakeAuthRepository() }
                single<WeatherRepository> { FakeWeatherRepository() }
                single<FinanceRepository> { FakeFinanceRepository() }
                single<AlarmRepository> { FakeAlarmRepository() }
                single<MandiRepository> { FakeMandiRepository() }
                single<FarmRepository> { FakeFarmRepository() }
                // Separate store so demo sprays never mix with the real app's data.
                single { SprayLogStore(PreferencesSettings(Preferences.userRoot().node("agriflow-demo")), get<Json>()) }
            },
        )
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "AgriFlow — demo data",
            state = rememberWindowState(width = 430.dp, height = 900.dp),
        ) { App() }
    }
}
