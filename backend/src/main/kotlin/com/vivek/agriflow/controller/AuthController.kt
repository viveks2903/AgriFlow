package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.AuthService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/send-otp")
    fun sendOtp(@RequestBody request: SendOtpRequest): ResponseEntity<SendOtpResponse> {
        authService.sendOtp(request.phone)
        return ResponseEntity.ok(SendOtpResponse("OTP sent successfully"))
    }

    @PostMapping("/verify-otp")
    fun verifyOtp(@RequestBody request: VerifyOtpRequest): ResponseEntity<VerifyOtpResponse> {
        val result = authService.verifyOtp(request.phone, request.otp)
        return ResponseEntity.ok(
            VerifyOtpResponse(
                accessToken = result.accessToken,
                refreshToken = result.refreshToken,
                user = result.user.toDto(),
            )
        )
    }

    @PostMapping("/refresh")
    fun refresh(@RequestBody request: RefreshTokenRequest): ResponseEntity<RefreshTokenResponse> {
        val result = authService.refreshToken(request.refreshToken)
        return ResponseEntity.ok(RefreshTokenResponse(result.accessToken, result.refreshToken))
    }

    @PostMapping("/logout")
    fun logout(auth: Authentication): ResponseEntity<Void> {
        authService.logout(auth.principal as String)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/me")
    fun me(auth: Authentication): ResponseEntity<UserDto> {
        val user = authService.getUser(auth.principal as String)
        return ResponseEntity.ok(user.toDto())
    }

    @PutMapping("/profile")
    fun updateProfile(
        auth: Authentication,
        @RequestBody request: UpdateProfileRequest,
    ): ResponseEntity<UserDto> {
        val user = authService.updateProfile(
            userId = auth.principal as String,
            name = request.name,
            farmName = request.farmName,
            state = request.state,
            district = request.district,
        )
        return ResponseEntity.ok(user.toDto())
    }
}
