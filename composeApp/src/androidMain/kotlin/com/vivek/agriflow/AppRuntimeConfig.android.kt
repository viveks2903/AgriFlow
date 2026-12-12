package com.vivek.agriflow

actual object PlatformRuntimeConfig {
    actual val current: AppRuntimeConfig = AppRuntimeConfig(
        environmentName = BuildConfig.AGRIFLOW_ENV_NAME,
        apiBaseUrl = BuildConfig.API_BASE_URL,
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseApiKey = BuildConfig.SUPABASE_API_KEY,
        appDisplayName = BuildConfig.APP_DISPLAY_NAME,
        networkLoggingEnabled = BuildConfig.NETWORK_LOGGING_ENABLED,
    )
}
