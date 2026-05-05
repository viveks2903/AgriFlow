package com.vivek.agriflow.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.network.dto.FinanceSummaryResponse
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FinanceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfitLossState(
    val summary: FinanceSummaryResponse? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val farmId: String? = null,
)

class ProfitLossViewModel(
    private val financeRepository: FinanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private var summaryJob: Job? = null

    private val _state = MutableStateFlow(ProfitLossState())
    val state: StateFlow<ProfitLossState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun loadSummary() {
        val farmId = _state.value.farmId
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                error = null,
            )
            coroutineScope {
                val expensesResult = async { financeRepository.refreshExpenses(farmId) }
                val incomeResult = async { financeRepository.refreshIncome(farmId) }
                val error = expensesResult.await().exceptionOrNull()?.message
                    ?: incomeResult.await().exceptionOrNull()?.message
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = error,
                )
            }
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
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
                    observeSummary(farmId)
                    loadSummary()
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun observeSummary(farmId: String) {
        summaryJob?.cancel()
        summaryJob = viewModelScope.launch {
            financeRepository.observeSummary(farmId).collectLatest { summary ->
                _state.value = _state.value.copy(
                    summary = summary,
                )
            }
        }
    }
}
