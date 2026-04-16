package com.vivek.agriflow.ui.screens.disease

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.DiseaseResult
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.DiseaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiagnosisHistoryState(
    val diagnoses: List<DiseaseResult> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

class DiagnosisHistoryViewModel(
    private val diseaseRepository: DiseaseRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosisHistoryState())
    val state: StateFlow<DiagnosisHistoryState> = _state.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    diseaseRepository.getDiagnosisHistory(farmId)
                        .onSuccess { diagnoses ->
                            _state.value = _state.value.copy(
                                diagnoses = diagnoses,
                                isLoading = false,
                            )
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load history",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }
}
