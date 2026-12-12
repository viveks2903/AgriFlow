@file:Suppress("UnsafeCastFromDynamic")

package com.vivek.agriflow

private fun webRuntimeConfig(): dynamic = js("globalThis.__AGRIFLOW_CONFIG__ || null")

private fun dynamicString(key: String): String? = webRuntimeConfig()?.let { config ->
    (config[key] as? String)?.takeIf { it.isNotBlank() }
}

private fun dynamicBoolean(key: String): Boolean? = webRuntimeConfig()?.let { config ->
    config[key] as? Boolean
}

actual object PlatformRuntimeConfig {
    actual val current: AppRuntimeConfig by lazy {
        val environmentName = dynamicString("environmentName") ?: "local"
        AppRuntimeConfig(
            environmentName = environmentName,
            apiBaseUrl = dynamicString("apiBaseUrl") ?: "http://localhost:8080",
            supabaseUrl = dynamicString("supabaseUrl") ?: "https://your-project-ref.supabase.co",
            supabaseApiKey = dynamicString("supabaseApiKey") ?: "YOUR_SUPABASE_PUBLISHABLE_KEY",
            appDisplayName = dynamicString("appDisplayName") ?: defaultAppDisplayName(environmentName),
            networkLoggingEnabled = dynamicBoolean("networkLoggingEnabled") ?: (environmentName != "prod"),
        )
    }
}
