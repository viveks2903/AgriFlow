package com.vivek.agriflow.repository

import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import com.vivek.agriflow.network.dto.CreateExpenseRequest
import com.vivek.agriflow.network.dto.CreateIncomeRequest
import com.vivek.agriflow.network.dto.FinanceSummaryResponse

interface FinanceRepository {
    suspend fun getExpenses(farmId: String, month: String? = null): Result<List<FarmExpense>>
    suspend fun addExpense(farmId: String, request: CreateExpenseRequest): Result<FarmExpense>
    suspend fun deleteExpense(id: String): Result<Unit>
    suspend fun getIncome(farmId: String, month: String? = null): Result<List<FarmIncome>>
    suspend fun addIncome(farmId: String, request: CreateIncomeRequest): Result<FarmIncome>
    suspend fun deleteIncome(id: String): Result<Unit>
    suspend fun getSummary(farmId: String, month: String? = null): Result<FinanceSummaryResponse>
}
