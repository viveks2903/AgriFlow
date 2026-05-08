package com.vivek.agriflow.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.Field
import com.vivek.agriflow.network.dto.CropCalendarResponse
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.CropCalendarRepository
import com.vivek.agriflow.repository.FarmRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CropCalendarState(
    val fields: List<Field> = emptyList(),
    val selectedFieldId: String? = null,
    val data: CropCalendarResponse? = null,
    val farmId: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

sealed interface CropCalendarAction {
    data class SelectField(val fieldId: String) : CropCalendarAction
    data object Refresh : CropCalendarAction
    data object ClearMessage : CropCalendarAction
}

class CropCalendarViewModel(
    private val authRepository: AuthRepository,
    private val farmRepository: FarmRepository,
    private val cropCalendarRepository: CropCalendarRepository,
) : ViewModel() {
    private var fieldsJob: Job? = null

    private val _state = MutableStateFlow(CropCalendarState())
    val state: StateFlow<CropCalendarState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: CropCalendarAction) {
        when (action) {
            is CropCalendarAction.SelectField -> selectField(action.fieldId)
            CropCalendarAction.Refresh -> refresh()
            CropCalendarAction.ClearMessage -> _state.value = _state.value.copy(message = null)
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, message = null)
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
                    observeFields(farmId)

                    farmRepository.refreshFields(farmId)
                        .onSuccess {
                            if (_state.value.fields.isEmpty()) {
                                _state.value = _state.value.copy(isLoading = false)
                            }
                        }
                        .onFailure {
                            if (_state.value.fields.isEmpty()) {
                                _state.value = _state.value.copy(
                                    isLoading = false,
                                    error = it.message ?: "Failed to load fields",
                                )
                            } else {
                                _state.value = _state.value.copy(
                                    isLoading = false,
                                    error = it.message ?: "Failed to refresh fields",
                                )
                            }
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun observeFields(farmId: String) {
        fieldsJob?.cancel()
        fieldsJob = viewModelScope.launch {
            farmRepository.observeFields(farmId).collectLatest { fields ->
                val currentSelectedFieldId = _state.value.selectedFieldId
                val nextFieldId = when {
                    fields.isEmpty() -> null
                    currentSelectedFieldId != null && fields.any { it.id == currentSelectedFieldId } -> currentSelectedFieldId
                    else -> fields.first().id
                }
                val shouldLoadCalendar = nextFieldId != null &&
                    (nextFieldId != currentSelectedFieldId || _state.value.data?.fieldId != nextFieldId)

                _state.value = _state.value.copy(
                    fields = fields,
                    selectedFieldId = nextFieldId,
                    isLoading = _state.value.isLoading && fields.isEmpty() && _state.value.data == null,
                )

                if (shouldLoadCalendar) {
                    loadCalendar(fieldId = nextFieldId, farmId = farmId, preserveMessage = false)
                } else if (fields.isEmpty()) {
                    _state.value = _state.value.copy(isLoading = false)
                }
            }
        }
    }

    private fun selectField(fieldId: String) {
        val farmId = _state.value.farmId ?: return
        _state.value = _state.value.copy(selectedFieldId = fieldId, message = null)
        loadCalendar(fieldId = fieldId, farmId = farmId, preserveMessage = false)
    }

    private fun refresh() {
        val farmId = _state.value.farmId ?: return
        val fieldId = _state.value.selectedFieldId
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, message = null)
            farmRepository.refreshFields(farmId)
                .onFailure {
                    if (_state.value.fields.isEmpty()) {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = it.message ?: "Failed to refresh fields",
                        )
                    } else {
                        _state.value = _state.value.copy(
                            error = it.message ?: "Failed to refresh fields",
                        )
                    }
                }

            if (fieldId != null) {
                loadCalendar(fieldId = fieldId, farmId = farmId, preserveMessage = false)
            } else {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }

    private fun loadCalendar(
        fieldId: String,
        farmId: String,
        preserveMessage: Boolean,
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                error = null,
                message = if (preserveMessage) _state.value.message else null,
            )
            cropCalendarRepository.generateFieldCalendar(farmId, fieldId)
                .onSuccess { response ->
                    _state.value = _state.value.copy(
                        data = response,
                        selectedFieldId = fieldId,
                        isLoading = false,
                        error = null,
                        message = if (response.syncedAiAlarmCount > 0) {
                            "AI reminders synced for ${response.fieldName} (${response.syncedAiAlarmCount})"
                        } else {
                            "Calendar refreshed for ${response.fieldName}"
                        },
                    )
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = errorMessageFor(it.message),
                    )
                }
        }
    }

    private fun errorMessageFor(message: String?): String =
        when (message) {
            "No crop season found for this field" -> "Add a crop season for this field to generate its AI calendar"
            else -> message ?: "Failed to generate crop calendar"
        }
}
