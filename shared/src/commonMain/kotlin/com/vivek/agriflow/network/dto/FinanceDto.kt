package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.ExpenseCategory
import kotlinx.serialization.Serializable

@Serializable
data class CreateExpenseRequest(
    val date: String,
    val category: ExpenseCategory,
    val description: String,
    val amountRs: Double,
    val cropSeasonId: String? = null,
)

@Serializable
data class CreateIncomeRequest(
    val date: String,
    val cropType: CropType,
    val quantityKg: Double,
    val pricePerKgRs: Double,
    val buyer: String? = null,
)

@Serializable
data class FinanceSummaryResponse(
    val farmId: String,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val expensesByCategory: Map<ExpenseCategory, Double>,
)
