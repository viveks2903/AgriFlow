package com.vivek.agriflow.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.LoanReportRepository
import com.vivek.agriflow.reports.LoanReportSharer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoanReportState(
    val seasons: List<SeasonOption> = recentSeasonOptions(),
    val selectedSeasonKey: String = currentAgricultureSeasonKey(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val farmId: String? = null,
    val lastFileName: String? = null,
)

sealed interface LoanReportAction {
    data class SelectSeason(val seasonKey: String) : LoanReportAction
    data object Refresh : LoanReportAction
    data object GenerateAndShare : LoanReportAction
    data object ClearMessage : LoanReportAction
}

class LoanReportViewModel(
    private val authRepository: AuthRepository,
    private val loanReportRepository: LoanReportRepository,
    private val loanReportSharer: LoanReportSharer,
) : ViewModel() {
    private val _state = MutableStateFlow(LoanReportState())
    val state: StateFlow<LoanReportState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: LoanReportAction) {
        when (action) {
            is LoanReportAction.SelectSeason ->
                _state.value = _state.value.copy(selectedSeasonKey = action.seasonKey, error = null, success = null)
            LoanReportAction.Refresh -> bootstrap()
            LoanReportAction.GenerateAndShare -> generateAndShare()
            LoanReportAction.ClearMessage -> _state.value = _state.value.copy(error = null, success = null)
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, success = null)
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
                    _state.value = _state.value.copy(
                        farmId = farmId,
                        isLoading = false,
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun generateAndShare() {
        val farmId = _state.value.farmId
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isGenerating = true, error = null, success = null)
            loanReportRepository.downloadLoanReport(
                farmId = farmId,
                season = _state.value.selectedSeasonKey,
            ).onSuccess { report ->
                loanReportSharer.saveAndShare(report.fileName, report.bytes)
                    .onSuccess { message ->
                        _state.value = _state.value.copy(
                            isGenerating = false,
                            error = null,
                            success = message,
                            lastFileName = report.fileName,
                        )
                    }
                    .onFailure {
                        _state.value = _state.value.copy(
                            isGenerating = false,
                            error = it.message ?: "Report generated but could not be shared",
                            lastFileName = report.fileName,
                        )
                    }
            }.onFailure {
                _state.value = _state.value.copy(
                    isGenerating = false,
                    error = it.message ?: "Failed to generate loan report",
                )
            }
        }
    }
}
