package com.vivek.agriflow.controller

import com.vivek.agriflow.dto.*
import com.vivek.agriflow.service.AuthService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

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
