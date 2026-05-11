package com.vivek.agriflow.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.network.dto.FinanceAnalyticsResponse
import com.vivek.agriflow.repository.AnalyticsRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AnalyticsState(
    val analytics: FinanceAnalyticsResponse? = null,
    val seasons: List<SeasonOption> = recentSeasonOptions(),
    val selectedSeasonKey: String = currentAgricultureSeasonKey(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val farmId: String? = null,
)

sealed interface AnalyticsAction {
    data class SelectSeason(val seasonKey: String) : AnalyticsAction
    data object Refresh : AnalyticsAction
}

class AnalyticsViewModel(
    private val analyticsRepository: AnalyticsRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AnalyticsState())
    val state: StateFlow<AnalyticsState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: AnalyticsAction) {
        when (action) {
            is AnalyticsAction.SelectSeason -> selectSeason(action.seasonKey)
            AnalyticsAction.Refresh -> refresh()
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
                    fetchAnalytics(farmId = farmId, seasonKey = _state.value.selectedSeasonKey)
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun refresh() {
        val farmId = _state.value.farmId
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            fetchAnalytics(farmId = farmId, seasonKey = _state.value.selectedSeasonKey)
        }
    }

    private fun selectSeason(seasonKey: String) {
        val farmId = _state.value.farmId
        _state.value = _state.value.copy(selectedSeasonKey = seasonKey)
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            fetchAnalytics(farmId = farmId, seasonKey = seasonKey)
        }
    }

    private suspend fun fetchAnalytics(farmId: String, seasonKey: String) {
        val currentAnalytics = _state.value.analytics
        _state.value = _state.value.copy(
            isLoading = true,
            error = null,
            selectedSeasonKey = seasonKey,
        )
        analyticsRepository.getFinanceAnalytics(farmId = farmId, season = seasonKey)
            .onSuccess { analytics ->
                _state.value = _state.value.copy(
                    analytics = analytics,
                    selectedSeasonKey = analytics.seasonKey,
                    isLoading = false,
                    error = null,
                )
            }
            .onFailure {
                _state.value = _state.value.copy(
                    analytics = currentAnalytics,
                    isLoading = false,
                    error = it.message ?: "Failed to load analytics",
                )
            }
    }
}
