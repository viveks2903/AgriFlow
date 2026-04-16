package com.vivek.agriflow.ui.screens.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.repository.AuthRepository
import com.vivek.agriflow.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class ExpenseState(
    val expenses: List<FarmExpense> = emptyList(),
    val date: String = "",
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val description: String = "",
    val amount: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val farmId: String? = null,
)

sealed interface ExpenseAction {
    data class UpdateDate(val date: String) : ExpenseAction
    data class UpdateCategory(val category: ExpenseCategory) : ExpenseAction
    data class UpdateDescription(val description: String) : ExpenseAction
    data class UpdateAmount(val amount: String) : ExpenseAction
    data object LoadExpenses : ExpenseAction
    data object SaveExpense : ExpenseAction
    data class DeleteExpense(val id: String) : ExpenseAction
    data object ClearError : ExpenseAction
    data object ClearSuccess : ExpenseAction
}

class ExpenseViewModel(
    private val financeRepository: FinanceRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        ExpenseState(
            date = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString(),
        )
    )
    val state: StateFlow<ExpenseState> = _state.asStateFlow()

    init {
        onAction(ExpenseAction.LoadExpenses)
    }

    fun onAction(action: ExpenseAction) {
        when (action) {
            is ExpenseAction.UpdateDate -> _state.value = _state.value.copy(date = action.date)
            is ExpenseAction.UpdateCategory -> _state.value = _state.value.copy(category = action.category)
            is ExpenseAction.UpdateDescription -> _state.value = _state.value.copy(description = action.description)
            is ExpenseAction.UpdateAmount -> _state.value = _state.value.copy(amount = action.amount)
            ExpenseAction.LoadExpenses -> loadExpenses()
            ExpenseAction.SaveExpense -> saveExpense()
            is ExpenseAction.DeleteExpense -> deleteExpense(action.id)
            ExpenseAction.ClearError -> _state.value = _state.value.copy(error = null)
            ExpenseAction.ClearSuccess -> _state.value = _state.value.copy(success = null)
        }
    }

    private fun loadExpenses() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            authRepository.getMe()
                .onSuccess { user ->
                    val farmId = user.farmId ?: return@onSuccess
                    _state.value = _state.value.copy(farmId = farmId)
                    financeRepository.getExpenses(farmId)
                        .onSuccess { expenses ->
                            _state.value = _state.value.copy(expenses = expenses, isLoading = false)
                        }
                        .onFailure {
                            _state.value = _state.value.copy(
                                isLoading = false,
                                error = it.message ?: "Failed to load expenses",
                            )
                        }
                }
                .onFailure {
                    _state.value = _state.value.copy(isLoading = false, error = it.message)
                }
        }
    }

    private fun saveExpense() {
        val s = _state.value
        val amount = s.amount.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _state.value = s.copy(error = "Enter a valid amount")
            return
        }
        if (s.description.isBlank()) {
            _state.value = s.copy(error = "Enter a description")
            return
        }
        val farmId = s.farmId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            financeRepository.addExpense(
                farmId,
                CreateExpenseRequest(
                    date = s.date,
                    category = s.category,
                    description = s.description,
                    amountRs = amount,
                ),
            )
                .onSuccess {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        success = "Expense saved",
                        description = "",
                        amount = "",
                    )
                    loadExpenses()
                }
                .onFailure {
                    _state.value = _state.value.copy(
                        isSaving = false,
                        error = it.message ?: "Failed to save expense",
                    )
                }
        }
    }

    private fun deleteExpense(id: String) {
        viewModelScope.launch {
            financeRepository.deleteExpense(id)
                .onSuccess { loadExpenses() }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "Failed to delete")
                }
        }
    }
}
