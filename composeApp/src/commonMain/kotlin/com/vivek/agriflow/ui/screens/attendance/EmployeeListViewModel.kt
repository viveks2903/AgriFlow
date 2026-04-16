package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EmployeeListState(
    val employees: List<Employee> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed interface EmployeeListAction {
    data object LoadEmployees : EmployeeListAction
    data class DeactivateEmployee(val id: String) : EmployeeListAction
    data object ClearError : EmployeeListAction
}

class EmployeeListViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EmployeeListState())
    val state: StateFlow<EmployeeListState> = _state.asStateFlow()

    init {
        onAction(EmployeeListAction.LoadEmployees)
    }

    fun onAction(action: EmployeeListAction) {
        when (action) {
            EmployeeListAction.LoadEmployees -> loadEmployees()
            is EmployeeListAction.DeactivateEmployee -> deactivateEmployee(action.id)
            EmployeeListAction.ClearError -> _state.value = _state.value.copy(error = null)
        }
    }

    private fun loadEmployees() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    attendanceRepository.getEmployees(farmId)
                        .onSuccess { employees ->
                            _state.value = _state.value.copy(
                                employees = employees,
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
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to load user",
                    )
                }
        }
    }

    private fun deactivateEmployee(id: String) {
        viewModelScope.launch {
            attendanceRepository.deactivateEmployee(id)
                .onSuccess { loadEmployees() }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "Failed to deactivate")
                }
        }
    }
}
