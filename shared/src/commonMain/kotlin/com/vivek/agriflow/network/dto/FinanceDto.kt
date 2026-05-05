package com.vivek.agriflow.network.dto

import com.vivek.agriflow.domain.enums.CropType
import com.vivek.agriflow.domain.enums.ExpenseCategory
import com.vivek.agriflow.domain.models.FarmExpense
import com.vivek.agriflow.domain.models.FarmIncome
import kotlinx.datetime.LocalDate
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

@Serializable
data class ExpenseResponse(
    val id: String,
    val farmId: String,
    val date: String,
    val category: String,
    val description: String? = null,
    val amountRs: Double,
    val cropSeasonId: String? = null,
)

@Serializable
data class IncomeResponse(
    val id: String,
    val farmId: String,
    val date: String,
    val cropType: String? = null,
    val quantityKg: Double? = null,
    val pricePerKgRs: Double? = null,
    val amountRs: Double,
    val buyer: String? = null,
)

@Serializable
data class FinanceSummaryApiResponse(
    val farmId: String,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val expensesByCategory: Map<String, Double>,
)

fun ExpenseResponse.toDomain(): FarmExpense =
    FarmExpense(
        id = id,
        farmId = farmId,
        date = LocalDate.parse(date),
        category = enumValues<ExpenseCategory>().firstOrNull { it.name == category } ?: ExpenseCategory.OTHER,
        description = description.orEmpty(),
        amountRs = amountRs,
        cropSeasonId = cropSeasonId,
    )

fun IncomeResponse.toDomain(): FarmIncome =
    FarmIncome(
        id = id,
        farmId = farmId,
        date = LocalDate.parse(date),
        cropType = enumValues<CropType>().firstOrNull { it.name == cropType } ?: CropType.OTHER,
        quantityKg = quantityKg ?: 0.0,
        pricePerKgRs = pricePerKgRs ?: 0.0,
        totalAmountRs = amountRs,
        buyer = buyer,
    )

fun FinanceSummaryApiResponse.toDomain(): FinanceSummaryResponse =
    FinanceSummaryResponse(
        farmId = farmId,
        totalExpenses = totalExpenses,
        totalIncome = totalIncome,
        profitLoss = profitLoss,
        expensesByCategory = expensesByCategory.mapNotNull { (key, value) ->
            enumValues<ExpenseCategory>().firstOrNull { it.name == key }?.let { it to value }
        }.toMap(),
    )
