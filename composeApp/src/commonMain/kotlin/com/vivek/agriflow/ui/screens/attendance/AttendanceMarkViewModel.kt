package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.AttendanceStatus
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.network.dto.MarkAttendanceRequest
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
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

    private val _state = MutableStateFlow(AttendanceMarkState())
    val state: StateFlow<AttendanceMarkState> = _state.asStateFlow()

    init {
        onAction(AttendanceMarkAction.LoadEmployees)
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
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    _state.value = _state.value.copy(farmId = farmId, userId = user.id)
                    attendanceRepository.getEmployees(farmId)
                        .onSuccess { employees ->
                            val activeEmployees = employees.filter { it.isActive }
                            _state.value = _state.value.copy(
                                employees = activeEmployees,
                                isLoading = false,
                            )
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load employees",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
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
                    )
                )
            }
            val failures = results.filter { it.isFailure }
            if (failures.isEmpty()) {
                _state.value = _state.value.copy(
                    isSaving = false,
                    success = "Attendance saved for ${results.size} employees",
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
}
