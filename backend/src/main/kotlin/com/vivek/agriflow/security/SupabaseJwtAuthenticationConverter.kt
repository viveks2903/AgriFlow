package com.vivek.agriflow.security

import com.vivek.agriflow.repository.UserRepository
import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component

@Component
class SupabaseJwtAuthenticationConverter(
    private val userRepository: UserRepository,
) : Converter<Jwt, UsernamePasswordAuthenticationToken> {

    override fun convert(jwt: Jwt): UsernamePasswordAuthenticationToken {
        val phone = jwt.getClaimAsString("phone")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: throw BadCredentialsException("Supabase token is missing a phone claim")

        val user = userRepository.findByPhone(phone)
            .orElseThrow { BadCredentialsException("Backend user is not provisioned for phone $phone") }

        return UsernamePasswordAuthenticationToken(
            user.id,
            jwt.tokenValue,
            listOf(SimpleGrantedAuthority("ROLE_${user.role.name}")),
        )
    }
}
