package com.vivek.agriflow.ui.screens.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.FieldAlarm
import com.vivek.agriflow.repository.AlarmRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AlarmListState(
    val alarms: List<FieldAlarm> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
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

    private val _state = MutableStateFlow(AlarmListState())
    val state: StateFlow<AlarmListState> = _state.asStateFlow()

    init {
        onAction(AlarmListAction.LoadAlarms)
    }

    fun onAction(action: AlarmListAction) {
        when (action) {
            AlarmListAction.LoadAlarms -> loadAlarms()
            is AlarmListAction.DeleteAlarm -> deleteAlarm(action.id)
            AlarmListAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadAlarms() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    alarmRepository.getAlarms(farmId)
                        .onSuccess { alarms ->
                            _state.value = _state.value.copy(alarms = alarms, isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load alarms",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }

    private fun deleteAlarm(id: String) {
        viewModelScope.launch {
            alarmRepository.deleteAlarm(id)
                .onSuccess { loadAlarms() }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "Failed to delete")
                }
        }
    }
}
