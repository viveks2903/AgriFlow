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

data class DiseaseDetectState(
    val cropType: String = "RICE",
    val imageBase64: String? = null,
    val result: DiseaseResult? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed interface DiseaseDetectAction {
    data class UpdateCropType(val cropType: String) : DiseaseDetectAction
    data class SetImage(val base64: String) : DiseaseDetectAction
    data object Detect : DiseaseDetectAction
    data object ClearError : DiseaseDetectAction
    data object ClearResult : DiseaseDetectAction
}

class DiseaseDetectViewModel(
    private val diseaseRepository: DiseaseRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DiseaseDetectState())
    val state: StateFlow<DiseaseDetectState> = _state.asStateFlow()

    fun onAction(action: DiseaseDetectAction) {
        when (action) {
            is DiseaseDetectAction.UpdateCropType -> _state.value = _state.value.copy(cropType = action.cropType)
            is DiseaseDetectAction.SetImage -> _state.value = _state.value.copy(imageBase64 = action.base64)
            DiseaseDetectAction.Detect -> detect()
            DiseaseDetectAction.ClearError -> _state.value = _state.value.copy(error = null)
            DiseaseDetectAction.ClearResult -> _state.value = _state.value.copy(result = null)
        }
    }

    private fun detect() {
        val s = _state.value
        val image = s.imageBase64
        if (image == null) {
            _state.value = s.copy(error = "Please select an image first")
            return
        }
        if (s.cropType.isBlank()) {
            _state.value = s.copy(error = "Please select a crop type")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    diseaseRepository.detectDisease(image, s.cropType, farmId)
                        .onSuccess { result ->
                            _state.value = _state.value.copy(result = result, isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Detection failed",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }
}
