package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.AttendanceStatus
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class AttendanceMarkState(
    val employees: List<Employee> = emptyList(),
    val attendanceMap: Map<String, AttendanceStatus> = emptyMap(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val farmId: String? = null,
    val userId: String? = null,
)

sealed interface AttendanceMarkAction {
    data object LoadEmployees : AttendanceMarkAction
    data class SetStatus(val employeeId: String, val status: AttendanceStatus) : AttendanceMarkAction
    data object SaveAttendance : AttendanceMarkAction
    data object ClearError : AttendanceMarkAction
    data object ClearSuccess : AttendanceMarkAction
}

class AttendanceMarkViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private var employeesJob: Job? = null

    private val _state = MutableStateFlow(AttendanceMarkState())
    val state: StateFlow<AttendanceMarkState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: AttendanceMarkAction) {
        when (action) {
            AttendanceMarkAction.LoadEmployees -> loadEmployees()
            is AttendanceMarkAction.SetStatus -> {
                val updated = _state.value.attendanceMap.toMutableMap()
                updated[action.employeeId] = action.status
                _state.value = _state.value.copy(attendanceMap = updated)
            }
            AttendanceMarkAction.SaveAttendance -> saveAttendance()
            AttendanceMarkAction.ClearError -> _state.value = _state.value.copy(error = null)
            AttendanceMarkAction.ClearSuccess -> _state.value = _state.value.copy(success = null)
        }
    }

    private fun loadEmployees() {
        val farmId = _state.value.farmId
        if (farmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            attendanceRepository.refreshEmployees(farmId)
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to refresh employees",
                    )
                }
        }
    }

    private fun saveAttendance() {
        val state = _state.value
        if (state.attendanceMap.isEmpty()) {
            _state.value = state.copy(error = "Mark attendance for at least one employee")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()
            val results = state.attendanceMap.map { (employeeId, status) ->
                attendanceRepository.markAttendance(
                    MarkAttendanceRequest(
                        employeeId = employeeId,
                        date = today,
                        status = status,
                        markedBy = state.userId,
                    )
                )
            }
            val failures = results.filter { it.isFailure }
            if (failures.isEmpty()) {
                _state.value = _state.value.copy(
                    isSaving = false,
                    success = "Attendance saved locally for ${results.size} employees",
                    attendanceMap = emptyMap(),
                )
            } else {
                _state.value = _state.value.copy(
                    isSaving = false,
                    error = "${failures.size} records failed to save",
                )
            }
        }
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
                    _state.value = _state.value.copy(farmId = resolvedFarmId, userId = user.id)
                    observeEmployees(resolvedFarmId)
                    attendanceRepository.refreshEmployees(resolvedFarmId)
                        .onFailure {
                            _state.value = _state.value.copy(
                                error = it.message ?: "Failed to refresh employees",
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

    private fun observeEmployees(farmId: String) {
        employeesJob?.cancel()
        employeesJob = viewModelScope.launch {
            attendanceRepository.observeEmployees(farmId).collectLatest { employees ->
                _state.value = _state.value.copy(
                    employees = employees.filter { it.isActive },
                    isLoading = false,
                )
            }
        }
    }
}
