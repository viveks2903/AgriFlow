package com.vivek.agriflow.service

import com.vivek.agriflow.config.JwtProperties
import com.vivek.agriflow.entity.FarmEntity
import com.vivek.agriflow.entity.RefreshTokenEntity
import com.vivek.agriflow.entity.UserEntity
import com.vivek.agriflow.repository.FarmRepository
import com.vivek.agriflow.repository.RefreshTokenRepository
import com.vivek.agriflow.repository.UserRepository
import com.vivek.agriflow.security.JwtTokenProvider
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val farmRepository: FarmRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val otpService: OtpService,
    private val jwtTokenProvider: JwtTokenProvider,
    private val jwtProperties: JwtProperties,
) {
    fun sendOtp(phone: String): Boolean = otpService.sendOtp(phone)

    @Transactional
    fun verifyOtp(phone: String, otp: String): AuthResult {
        if (!otpService.verifyOtp(phone, otp)) {
            throw IllegalArgumentException("Invalid OTP")
        }

        val user = userRepository.findByPhone(phone).orElseGet {
            val farm = farmRepository.save(FarmEntity(name = "My Farm"))
            userRepository.save(UserEntity(phone = phone, name = phone, farmId = farm.id))
        }

        val accessToken = jwtTokenProvider.generateAccessToken(user.id, user.role.name)
        val refreshToken = jwtTokenProvider.generateRefreshToken(user.id)

        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = user.id,
                token = refreshToken,
                expiresAt = LocalDateTime.now().plusDays(jwtProperties.refreshTokenExpiryDays),
            )
        )

        return AuthResult(accessToken = accessToken, refreshToken = refreshToken, user = user)
    }

    @Transactional
    fun refreshToken(refreshToken: String): TokenResult {
        val stored = refreshTokenRepository.findByToken(refreshToken)
            .orElseThrow { IllegalArgumentException("Invalid refresh token") }

        if (stored.expiresAt.isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(stored)
            throw IllegalArgumentException("Refresh token expired")
        }

        val user = userRepository.findById(stored.userId)
            .orElseThrow { IllegalArgumentException("User not found") }

        refreshTokenRepository.delete(stored)

        val newAccessToken = jwtTokenProvider.generateAccessToken(user.id, user.role.name)
        val newRefreshToken = jwtTokenProvider.generateRefreshToken(user.id)

        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = user.id,
                token = newRefreshToken,
                expiresAt = LocalDateTime.now().plusDays(jwtProperties.refreshTokenExpiryDays),
            )
        )

        return TokenResult(accessToken = newAccessToken, refreshToken = newRefreshToken)
    }

    @Transactional
    fun logout(userId: String) {
        refreshTokenRepository.deleteByUserId(userId)
    }

    fun getUser(userId: String): UserEntity =
        userRepository.findById(userId).orElseThrow { IllegalArgumentException("User not found") }

    @Transactional
    fun updateProfile(userId: String, name: String, farmName: String?, state: String?, district: String?): UserEntity {
        val user = getUser(userId)
        user.name = name
        val updated = userRepository.save(user)

        if (user.farmId != null && (farmName != null || state != null || district != null)) {
            farmRepository.findById(user.farmId!!).ifPresent { farm ->
                farmName?.let { farm.name = it }
                state?.let { farm.state = it }
                district?.let { farm.district = it }
                farmRepository.save(farm)
            }
        }

        return updated
    }

    data class AuthResult(val accessToken: String, val refreshToken: String, val user: UserEntity)
    data class TokenResult(val accessToken: String, val refreshToken: String)
}
