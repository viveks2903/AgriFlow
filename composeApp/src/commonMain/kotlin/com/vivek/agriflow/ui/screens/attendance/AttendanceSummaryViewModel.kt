package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.network.dto.AttendanceSummaryResponse
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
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
    private val selectedMonthFlow = MutableStateFlow(currentMonth())
    private var farmId: String? = null
    private var summaryJob: Job? = null

    private val _state = MutableStateFlow(
        AttendanceSummaryState(
            selectedMonth = currentMonth(),
        )
    )
    val state: StateFlow<AttendanceSummaryState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: AttendanceSummaryAction) {
        when (action) {
            is AttendanceSummaryAction.ChangeMonth -> {
                _state.value = _state.value.copy(
                    selectedMonth = action.month,
                    isLoading = true,
                    error = null,
                )
                selectedMonthFlow.value = action.month
                refreshSummary()
            }
            AttendanceSummaryAction.LoadSummary -> refreshSummary()
            AttendanceSummaryAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun refreshSummary() {
        val activeFarmId = farmId
        if (activeFarmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = _state.value.summary == null,
                error = null,
            )
            attendanceRepository.refreshEmployees(activeFarmId)
            attendanceRepository.refreshAttendanceMonth(activeFarmId, _state.value.selectedMonth)
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to refresh summary",
                    )
                }
        }
    }

    private fun currentMonth(): String {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        return "${today.year}-${today.monthNumber.toString().padStart(2, '0')}"
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            authRepository.getMe()
                .onSuccess { user ->
                    val resolvedFarmId = user.farmId
                    if (resolvedFarmId.isNullOrBlank()) {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = "No farm is linked to this account",
                        )
                        return@onSuccess
                    }
                    farmId = resolvedFarmId
                    observeSummary(resolvedFarmId)
                    refreshSummary()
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
            selectedMonthFlow
                .flatMapLatest { month ->
                    attendanceRepository.observeAttendanceSummary(farmId, month)
                }
                .collectLatest { summary ->
                    _state.value = _state.value.copy(
                        summary = summary,
                        isLoading = false,
                    )
                }
        }
    }
}
