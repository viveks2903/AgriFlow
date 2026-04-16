package com.vivek.agriflow.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.User
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val phone: String = "",
    val otp: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val otpSent: Boolean = false,
    val user: User? = null,
    val isVerified: Boolean = false,
)

sealed interface AuthAction {
    data class UpdatePhone(val phone: String) : AuthAction
    data class UpdateOtp(val otp: String) : AuthAction
    data object SendOtp : AuthAction
    data object VerifyOtp : AuthAction
    data object ClearError : AuthAction
}

class AuthViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    fun onAction(action: AuthAction) {
        when (action) {
            is AuthAction.UpdatePhone -> _state.value = _state.value.copy(phone = action.phone)
            is AuthAction.UpdateOtp -> _state.value = _state.value.copy(otp = action.otp)
            AuthAction.SendOtp -> sendOtp()
            AuthAction.VerifyOtp -> verifyOtp()
            AuthAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun sendOtp() {
        val phone = _state.value.phone
        if (phone.length != 10) {
            _state.value = _state.value.copy(error = "Enter a valid 10-digit phone number")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.sendOtp("+91$phone")
                .onSuccess {
                    _state.value = _state.value.copy(isLoading = false, otpSent = true)
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to send OTP",
                    )
                }
        }
    }

    private fun verifyOtp() {
        val otp = _state.value.otp
        if (otp.length != 6) {
            _state.value = _state.value.copy(error = "Enter a valid 6-digit OTP")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.verifyOtp("+91${_state.value.phone}", otp)
                .onSuccess { (_, user) ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        user = user,
                        isVerified = true,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Invalid OTP",
                    )
                }
        }
    }
}
