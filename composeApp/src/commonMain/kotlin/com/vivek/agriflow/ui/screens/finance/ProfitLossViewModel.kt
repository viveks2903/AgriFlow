package com.vivek.agriflow.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfitLossState(
    val summary: FinanceSummaryResponse? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

class ProfitLossViewModel(
    private val financeRepository: FinanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfitLossState())
    val state: StateFlow<ProfitLossState> = _state.asStateFlow()

    init {
        loadSummary()
    }

    fun loadSummary() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    financeRepository.getSummary(farmId)
                        .onSuccess { summary ->
                            _state.value = _state.value.copy(summary = summary, isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load summary",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }
}
