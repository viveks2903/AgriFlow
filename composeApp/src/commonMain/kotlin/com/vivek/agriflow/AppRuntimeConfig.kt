package com.vivek.agriflow

data class AppRuntimeConfig(
    val environmentName: String,
    val apiBaseUrl: String,
    val supabaseUrl: String,
    val supabaseApiKey: String,
    val appDisplayName: String,
    val networkLoggingEnabled: Boolean,
)

expect object PlatformRuntimeConfig {
    val current: AppRuntimeConfig
}

internal fun defaultAppDisplayName(environmentName: String): String = when (environmentName.lowercase()) {
    "local" -> "AgriFlow Local"
    "uat" -> "AgriFlow UAT"
    else -> "AgriFlow"
}
