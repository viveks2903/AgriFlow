package com.vivek.agriflow.ui.screens.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class AlarmListState(
    val alarms: List<FieldAlarm> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val farmId: String? = null,
)

sealed interface AlarmListAction {
    data object LoadAlarms : AlarmListAction
    data class DeleteAlarm(val id: String) : AlarmListAction
    data object ClearError : AlarmListAction
}

class AlarmListViewModel(
    private val alarmRepository: AlarmRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private var alarmsJob: Job? = null

    private val _state = MutableStateFlow(AlarmListState())
    val state: StateFlow<AlarmListState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: AlarmListAction) {
        when (action) {
            AlarmListAction.LoadAlarms -> loadAlarms()
            is AlarmListAction.DeleteAlarm -> deleteAlarm(action.id)
            AlarmListAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadAlarms() {
        val farmId = _state.value.farmId
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            alarmRepository.refreshAlarms(farmId)
                .onSuccess {
                    _state.value = _state.value.copy(isLoading = false)
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to refresh alarms",
                    )
                }
        }
    }

    private fun deleteAlarm(id: String) {
        viewModelScope.launch {
            alarmRepository.deleteAlarm(id)
                .onSuccess {
                    _state.value = _state.value.copy(error = null)
                }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "Failed to delete alarm")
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
                    observeAlarms(farmId)
                    alarmRepository.refreshAlarms(farmId)
                        .onSuccess {
                            _state.value = _state.value.copy(isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to refresh alarms",
                            )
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

    private fun observeAlarms(farmId: String) {
        alarmsJob?.cancel()
        alarmsJob = viewModelScope.launch {
            alarmRepository.observeAlarms(farmId).collectLatest { alarms ->
                _state.value = _state.value.copy(alarms = alarms)
            }
        }
    }
}
