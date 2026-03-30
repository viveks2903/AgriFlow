package com.vivek.agriflow.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "agriflow.jwt")
data class JwtProperties(
    val secret: String,
    val accessTokenExpiryMinutes: Long = 15,
    val refreshTokenExpiryDays: Long = 30,
)
