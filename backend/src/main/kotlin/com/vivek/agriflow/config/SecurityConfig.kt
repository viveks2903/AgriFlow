package com.vivek.agriflow.config

import com.vivek.agriflow.security.SupabaseJwtAuthenticationConverter
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(SupabaseAuthProperties::class, SecurityExposureProperties::class)
class SecurityConfig(
    private val supabaseJwtAuthenticationConverter: SupabaseJwtAuthenticationConverter,
    private val securityExposureProperties: SecurityExposureProperties,
    private val supabaseAuthProperties: SupabaseAuthProperties,
) {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                if (securityExposureProperties.exposeActuatorPublic) {
                    auth.requestMatchers("/actuator/**").permitAll()
                }
                if (securityExposureProperties.exposeSwaggerPublic) {
                    auth.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                }
                if (securityExposureProperties.exposeH2ConsolePublic) {
                    auth.requestMatchers("/h2-console/**").permitAll()
                }
                auth
                    .anyRequest().authenticated()
            }
            .headers { it.frameOptions { fo -> fo.sameOrigin() } }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            }
            .oauth2ResourceServer { oauth2 ->
                oauth2.jwt { jwt ->
                    jwt.jwtAuthenticationConverter(supabaseJwtAuthenticationConverter)
                }
            }
        return http.build()
    }

    @Bean
    fun jwtDecoder(): JwtDecoder {
        val decoder = NimbusJwtDecoder.withJwkSetUri(supabaseAuthProperties.resolvedJwkSetUri).build()
        decoder.setJwtValidator(
            DelegatingOAuth2TokenValidator(
                JwtValidators.createDefaultWithIssuer(supabaseAuthProperties.resolvedIssuer),
                audienceValidator(supabaseAuthProperties.requiredAudience),
            )
        )
        return decoder
    }

    private fun audienceValidator(requiredAudience: String): OAuth2TokenValidator<Jwt> = OAuth2TokenValidator { jwt ->
        val audience = jwt.audience
        if (requiredAudience.isBlank() || audience.contains(requiredAudience)) {
            OAuth2TokenValidatorResult.success()
        } else {
            OAuth2TokenValidatorResult.failure(
                OAuth2Error(
                    "invalid_token",
                    "The required Supabase audience '$requiredAudience' is missing",
                    null,
                )
            )
        }
    }
}
