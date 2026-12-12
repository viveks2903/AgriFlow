package com.vivek.agriflow

private fun stringSetting(propertyName: String, envName: String, defaultValue: String): String {
    return System.getProperty(propertyName)
        ?.takeIf { it.isNotBlank() }
        ?: System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: defaultValue
}

private fun booleanSetting(propertyName: String, envName: String, defaultValue: Boolean): Boolean {
    return System.getProperty(propertyName)
        ?.takeIf { it.isNotBlank() }
        ?.toBooleanStrictOrNull()
        ?: System.getenv(envName)?.takeIf { it.isNotBlank() }?.toBooleanStrictOrNull()
        ?: defaultValue
}

actual object PlatformRuntimeConfig {
    actual val current: AppRuntimeConfig by lazy {
        val environmentName = stringSetting("agriflow.env", "AGRIFLOW_ENV_NAME", "local")
        AppRuntimeConfig(
            environmentName = environmentName,
            apiBaseUrl = stringSetting("agriflow.apiBaseUrl", "AGRIFLOW_API_BASE_URL", "http://localhost:8080"),
            supabaseUrl = stringSetting("agriflow.supabaseUrl", "AGRIFLOW_SUPABASE_URL", "https://your-project-ref.supabase.co"),
            supabaseApiKey = stringSetting("agriflow.supabaseApiKey", "AGRIFLOW_SUPABASE_API_KEY", "YOUR_SUPABASE_PUBLISHABLE_KEY"),
            appDisplayName = stringSetting("agriflow.appDisplayName", "AGRIFLOW_APP_DISPLAY_NAME", defaultAppDisplayName(environmentName)),
            networkLoggingEnabled = booleanSetting("agriflow.networkLoggingEnabled", "AGRIFLOW_NETWORK_LOGGING_ENABLED", environmentName != "prod"),
        )
    }
}
