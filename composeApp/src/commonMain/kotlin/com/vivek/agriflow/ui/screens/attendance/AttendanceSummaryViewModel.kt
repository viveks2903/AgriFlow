package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class AttendanceSummaryState(
    val summary: AttendanceSummaryResponse? = null,
    val selectedMonth: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed interface AttendanceSummaryAction {
    data class ChangeMonth(val month: String) : AttendanceSummaryAction
    data object LoadSummary : AttendanceSummaryAction
    data object ClearError : AttendanceSummaryAction
}

class AttendanceSummaryViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AttendanceSummaryState(
            selectedMonth = currentMonth(),
        )
    )
    val state: StateFlow<AttendanceSummaryState> = _state.asStateFlow()

    init {
        onAction(AttendanceSummaryAction.LoadSummary)
    }

    fun onAction(action: AttendanceSummaryAction) {
        when (action) {
            is AttendanceSummaryAction.ChangeMonth -> {
                _state.value = _state.value.copy(selectedMonth = action.month)
                loadSummary()
            }
            AttendanceSummaryAction.LoadSummary -> loadSummary()
            AttendanceSummaryAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadSummary() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    attendanceRepository.getAttendanceSummary(farmId, _state.value.selectedMonth)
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

    private fun currentMonth(): String {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        return "${today.year}-${today.monthNumber.toString().padStart(2, '0')}"
    }
}
