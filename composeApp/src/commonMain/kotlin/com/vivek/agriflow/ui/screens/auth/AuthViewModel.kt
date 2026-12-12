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
    val password: String = "",
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val error: String? = null,
    val user: User? = null,
    val isAuthenticated: Boolean = false,
)

sealed interface AuthAction {
    data class UpdatePhone(val phone: String) : AuthAction
    data class UpdatePassword(val password: String) : AuthAction
    data object Submit : AuthAction
    data object ClearError : AuthAction
}

class AuthViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    init {
        restoreSession()
    }

    fun onAction(action: AuthAction) {
        when (action) {
            is AuthAction.UpdatePhone -> _state.value = _state.value.copy(phone = action.phone, error = null)
            is AuthAction.UpdatePassword -> _state.value = _state.value.copy(password = action.password, error = null)
            AuthAction.Submit -> signIn()
            AuthAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun restoreSession() {
        viewModelScope.launch {
            authRepository.restoreSession()
                .onSuccess { user ->
                    _state.value = _state.value.copy(
                        isCheckingSession = false,
                        user = user,
                        isAuthenticated = user != null,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isCheckingSession = false,
                        error = null,
                    )
                }
        }
    }

    private fun signIn() {
        val phone = _state.value.phone
        if (phone.length != 10) {
            _state.value = _state.value.copy(error = "Enter a valid 10-digit phone number")
            return
        }
        val password = _state.value.password
        if (password.isBlank()) {
            _state.value = _state.value.copy(error = "Enter your password")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.signIn(phone = "+91$phone", password = password)
                .onSuccess { user ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        user = user,
                        isAuthenticated = true,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to sign in",
                    )
                }
        }
    }
}
