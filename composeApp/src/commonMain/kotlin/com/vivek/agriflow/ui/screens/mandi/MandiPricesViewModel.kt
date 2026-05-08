package com.vivek.agriflow.ui.screens.mandi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.network.dto.MandiPricesResponse
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.MandiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MandiPricesState(
    val data: MandiPricesResponse? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val farmId: String? = null,
)

class MandiPricesViewModel(
    private val mandiRepository: MandiRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MandiPricesState())
    val state: StateFlow<MandiPricesState> = _state.asStateFlow()

    init {
        loadPrices()
    }

    fun loadPrices() {
        viewModelScope.launch {
            val activeFarmId = _state.value.farmId
            if (activeFarmId == null) {
                bootstrap()
            } else {
                loadForFarm(activeFarmId)
            }
        }
    }

    private suspend fun bootstrap() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        authRepository.getMe()
            .onSuccess { user ->
                val farmId = user.farmId
                if (farmId.isNullOrBlank()) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = "No farm is linked to this account",
                    )
                    return@onSuccess
                }
                _state.value = _state.value.copy(farmId = farmId)
                loadForFarm(farmId)
            }
            .onFailure {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = it.message ?: "Failed to load user",
                )
            }
    }

    private suspend fun loadForFarm(farmId: String) {
        _state.value = _state.value.copy(isLoading = true, error = null)
        mandiRepository.getPrices(farmId)
            .onSuccess { response ->
                _state.value = _state.value.copy(
                    data = response,
                    farmId = farmId,
                    isLoading = false,
                    error = null,
                )
            }
            .onFailure {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = it.message ?: "Failed to load mandi prices",
                )
            }
    }
}
