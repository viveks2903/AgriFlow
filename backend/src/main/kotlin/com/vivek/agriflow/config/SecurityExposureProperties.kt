package com.vivek.agriflow.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "agriflow.security")
data class SecurityExposureProperties(
    val exposeSwaggerPublic: Boolean = false,
    val exposeActuatorPublic: Boolean = false,
    val exposeH2ConsolePublic: Boolean = false,
)
