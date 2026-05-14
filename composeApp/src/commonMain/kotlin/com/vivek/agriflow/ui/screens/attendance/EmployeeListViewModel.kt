package com.vivek.agriflow.ui.screens.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.models.Employee
import com.vivek.agriflow.repository.AttendanceRepository
import com.vivek.agriflow.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class EmployeeListState(
    val employees: List<Employee> = emptyList(),
    val isLoading: Boolean = false,
    val isAddDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
)

sealed interface EmployeeListAction {
    data object LoadEmployees : EmployeeListAction
    data class DeactivateEmployee(val id: String) : EmployeeListAction
    data object ClearError : EmployeeListAction
    data object OpenAddDialog : EmployeeListAction
    data object DismissAddDialog : EmployeeListAction
    data class AddEmployee(
        val name: String,
        val phone: String,
        val role: String,
        val dailyWage: Double,
        val joinDate: LocalDate,
    ) : EmployeeListAction
}

class EmployeeListViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private var farmId: String? = null
    private var employeesJob: Job? = null

    private val _state = MutableStateFlow(EmployeeListState())
    val state: StateFlow<EmployeeListState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    fun onAction(action: EmployeeListAction) {
        when (action) {
            EmployeeListAction.LoadEmployees -> loadEmployees()
            is EmployeeListAction.DeactivateEmployee -> deactivateEmployee(action.id)
            EmployeeListAction.ClearError -> _state.value = _state.value.copy(error = null)
            EmployeeListAction.OpenAddDialog ->
                _state.value = _state.value.copy(isAddDialogOpen = true, error = null)
            EmployeeListAction.DismissAddDialog ->
                _state.value = _state.value.copy(isAddDialogOpen = false)
            is EmployeeListAction.AddEmployee -> addEmployee(action)
        }
    }

    private fun addEmployee(action: EmployeeListAction.AddEmployee) {
        val activeFarmId = farmId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val newEmployee = Employee(
                id = "",
                name = action.name.trim(),
                phone = action.phone.trim(),
                role = action.role,
                dailyWage = action.dailyWage,
                farmId = activeFarmId,
                joinDate = action.joinDate.takeIf { true } ?: today,
                isActive = true,
            )
            attendanceRepository.addEmployee(activeFarmId, newEmployee)
                .onSuccess {
                    _state.value = _state.value.copy(isSaving = false, isAddDialogOpen = false)
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        error = it.message ?: "Failed to add employee",
                    )
                }
        }
    }

    private fun loadEmployees() {
        val activeFarmId = farmId
        if (activeFarmId == null) {
            bootstrap()
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            attendanceRepository.refreshEmployees(activeFarmId)
                .onFailure {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = it.message ?: "Failed to refresh employees",
                    )
                }
        }
    }

    private fun deactivateEmployee(id: String) {
        viewModelScope.launch {
            attendanceRepository.deactivateEmployee(id)
                .onSuccess {
                    _state.value = _state.value.copy(error = null)
                }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "Failed to deactivate")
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
                    farmId = resolvedFarmId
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
                    employees = employees,
                    isLoading = false,
                )
            }
        }
    }
}
