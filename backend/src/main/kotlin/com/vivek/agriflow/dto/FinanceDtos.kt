package com.vivek.agriflow.dto

import java.time.LocalDate

data class CreateExpenseRequest(
    val date: LocalDate,
    val category: String,
    val description: String,
    val amountRs: Double,
    val cropSeasonId: String? = null,
)

data class ExpenseDto(
    val id: String,
    val farmId: String,
    val date: LocalDate,
    val category: String,
    val description: String?,
    val amountRs: Double,
    val cropSeasonId: String?,
)

data class CreateIncomeRequest(
    val date: LocalDate,
    val cropType: String,
    val quantityKg: Double,
    val pricePerKgRs: Double,
    val buyer: String? = null,
)

data class IncomeDto(
    val id: String,
    val farmId: String,
    val date: LocalDate,
    val cropType: String?,
    val quantityKg: Double?,
    val pricePerKgRs: Double?,
    val amountRs: Double,
    val buyer: String?,
)

data class FinanceSummaryDto(
    val farmId: String,
    val totalExpenses: Double,
    val totalIncome: Double,
    val profitLoss: Double,
    val expensesByCategory: Map<String, Double>,
)

fun com.vivek.agriflow.entity.FarmExpenseEntity.toDto() = ExpenseDto(
    id = id, farmId = farmId, date = date, category = category,
    description = description, amountRs = amountRs, cropSeasonId = cropSeasonId,
)

fun com.vivek.agriflow.entity.FarmIncomeEntity.toDto() = IncomeDto(
    id = id, farmId = farmId, date = date, cropType = cropType,
    quantityKg = quantityKg, pricePerKgRs = pricePerKgRs,
    amountRs = amountRs, buyer = buyer,
)
