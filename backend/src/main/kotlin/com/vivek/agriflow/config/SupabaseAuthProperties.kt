package com.vivek.agriflow.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "agriflow.supabase")
data class SupabaseAuthProperties(
    val url: String = "https://your-project-ref.supabase.co",
    val issuer: String? = null,
    val jwkSetUri: String? = null,
    val requiredAudience: String = "authenticated",
) {
    private val normalizedUrl: String
        get() = url.trim().trimEnd('/')

    val resolvedIssuer: String
        get() = issuer?.takeIf { it.isNotBlank() } ?: "${normalizedUrl}/auth/v1"

    val resolvedJwkSetUri: String
        get() = jwkSetUri?.takeIf { it.isNotBlank() } ?: "${resolvedIssuer}/.well-known/jwks.json"
}
