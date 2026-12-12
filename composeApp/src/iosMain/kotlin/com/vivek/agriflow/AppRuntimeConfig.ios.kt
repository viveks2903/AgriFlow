package com.vivek.agriflow

import kotlin.native.Platform
import platform.Foundation.NSBundle

private fun infoPlistValue(key: String): String? {
    return NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String
}

@OptIn(kotlin.experimental.ExperimentalNativeApi::class) // Platform.isDebugBinary
actual object PlatformRuntimeConfig {
    actual val current: AppRuntimeConfig by lazy {
        val environmentName = infoPlistValue("AgriFlowEnvironmentName") ?: "local"
        AppRuntimeConfig(
            environmentName = environmentName,
            apiBaseUrl = infoPlistValue("AgriFlowApiBaseUrl") ?: "http://localhost:8080",
            supabaseUrl = infoPlistValue("AgriFlowSupabaseUrl") ?: "https://your-project-ref.supabase.co",
            supabaseApiKey = infoPlistValue("AgriFlowSupabaseApiKey") ?: "YOUR_SUPABASE_PUBLISHABLE_KEY",
            appDisplayName = infoPlistValue("AgriFlowAppDisplayName") ?: defaultAppDisplayName(environmentName),
            networkLoggingEnabled = Platform.isDebugBinary,
        )
    }
}
